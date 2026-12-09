package com.example.mining

import com.example.data.model.ExpenseEntity
import com.example.data.preprocessing.DateUtils
import kotlin.math.ceil
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.sqrt
import kotlin.random.Random

data class AnomalyAlert(
    val expense: ExpenseEntity,
    val anomalyScore: Double,
    val ratioToTypical: Double,
    val plainReason: String
)

data class IsolationForestResult(
    val totalEvaluated: Int,
    val thresholdUsed: Double,
    val anomalies: List<AnomalyAlert>
)

/**
 * Pure Kotlin implementation of Isolation Forest (Liu et al., 2008)
 * for detecting unusually high or atypical spending transactions.
 */
class IsolationForestAnalyzer(
    private val numTrees: Int = 100,
    private val scoreThreshold: Double = 0.58
) {

    private sealed class ITreeNode {
        data class Internal(
            val splitFeature: Int,
            val splitValue: Double,
            val left: ITreeNode,
            val right: ITreeNode
        ) : ITreeNode()

        data class External(val size: Int) : ITreeNode()
    }

    fun analyze(expenses: List<ExpenseEntity>): IsolationForestResult {
        if (expenses.size < 6) {
            return IsolationForestResult(expenses.size, scoreThreshold, emptyList())
        }

        val globalMedian = medianOf(expenses.map { it.amount })
        val categoryGroups = expenses.groupBy { it.category }
        val categoryMedians = categoryGroups.mapValues { (_, list) -> medianOf(list.map { it.amount }) }
        val categoryCounts = categoryGroups.mapValues { (_, list) -> list.size }

        val rawFeatures = expenses.map { e ->
            val catMed = (categoryMedians[e.category] ?: globalMedian).coerceAtLeast(1.0)
            doubleArrayOf(
                ln(1.0 + e.amount),
                e.amount / catMed,
                (categoryCounts[e.category] ?: 1).toDouble()
            )
        }

        val scaled = standardize(rawFeatures)
        val n = scaled.size
        val sampleSize = minOf(256, n)
        val maxDepth = ceil(ln(sampleSize.toDouble()) / ln(2.0)).toInt().coerceAtLeast(1)

        val rng = Random(2026)
        val forest = List(numTrees) {
            val subsample = if (n <= sampleSize) {
                scaled
            } else {
                scaled.shuffled(rng).take(sampleSize)
            }
            buildTree(subsample, currentDepth = 0, maxDepth = maxDepth, rng = rng)
        }

        val cNorm = averagePathLengthUnseen(sampleSize)
        val alerts = mutableListOf<AnomalyAlert>()

        for (i in expenses.indices) {
            val expense = expenses[i]
            val avgPath = forest.sumOf { pathLength(scaled[i], it, 0) } / numTrees.toDouble()
            val score = 2.0.pow(-avgPath / cNorm)

            val catMedian = (categoryMedians[expense.category] ?: globalMedian).coerceAtLeast(1.0)
            val catRatio = expense.amount / catMedian
            val globalRatio = expense.amount / globalMedian.coerceAtLeast(1.0)
            val isSignificantHighOutlier = catRatio >= 2.2 || globalRatio >= 2.5

            if (score >= scoreThreshold && isSignificantHighOutlier) {
                val displayRatio = maxOf(catRatio, globalRatio)
                val typicalRef = if (catRatio >= globalRatio) {
                    "your usual ${expense.category} spend (${DateUtils.formatRupees(catMedian)})"
                } else {
                    "your usual spending (${DateUtils.formatRupees(globalMedian)})"
                }
                val reason = "${DateUtils.formatRupees(expense.amount)} at ${expense.merchant} is " +
                    String.format(java.util.Locale.US, "%.1f", displayRatio) +
                    "x higher than $typicalRef."
                alerts.add(
                    AnomalyAlert(
                        expense = expense,
                        anomalyScore = score.coerceIn(0.0, 1.0),
                        ratioToTypical = displayRatio,
                        plainReason = reason
                    )
                )
            }
        }

        return IsolationForestResult(
            totalEvaluated = expenses.size,
            thresholdUsed = scoreThreshold,
            anomalies = alerts.sortedByDescending { it.anomalyScore }
        )
    }

    private fun buildTree(
        data: List<DoubleArray>,
        currentDepth: Int,
        maxDepth: Int,
        rng: Random
    ): ITreeNode {
        if (currentDepth >= maxDepth || data.size <= 1) {
            return ITreeNode.External(data.size)
        }

        val dims = data.first().size
        val validFeatures = (0 until dims).filter { f ->
            val minVal = data.minOf { it[f] }
            val maxVal = data.maxOf { it[f] }
            maxVal - minVal > 1e-9
        }

        if (validFeatures.isEmpty()) {
            return ITreeNode.External(data.size)
        }

        val splitFeature = validFeatures[rng.nextInt(validFeatures.size)]
        val minVal = data.minOf { it[splitFeature] }
        val maxVal = data.maxOf { it[splitFeature] }
        val splitValue = minVal + rng.nextDouble() * (maxVal - minVal)

        val leftData = data.filter { it[splitFeature] < splitValue }
        val rightData = data.filter { it[splitFeature] >= splitValue }

        if (leftData.isEmpty() || rightData.isEmpty()) {
            return ITreeNode.External(data.size)
        }

        return ITreeNode.Internal(
            splitFeature = splitFeature,
            splitValue = splitValue,
            left = buildTree(leftData, currentDepth + 1, maxDepth, rng),
            right = buildTree(rightData, currentDepth + 1, maxDepth, rng)
        )
    }

    private fun pathLength(point: DoubleArray, node: ITreeNode, depth: Int): Double {
        return when (node) {
            is ITreeNode.External -> depth + averagePathLengthUnseen(node.size)
            is ITreeNode.Internal -> {
                if (point[node.splitFeature] < node.splitValue) {
                    pathLength(point, node.left, depth + 1)
                } else {
                    pathLength(point, node.right, depth + 1)
                }
            }
        }
    }

    private fun averagePathLengthUnseen(n: Int): Double {
        return when {
            n <= 1 -> 0.0
            n == 2 -> 1.0
            else -> {
                val harmonic = ln((n - 1).toDouble()) + 0.5772156649
                2.0 * harmonic - (2.0 * (n - 1).toDouble() / n.toDouble())
            }
        }
    }

    private fun standardize(features: List<DoubleArray>): List<DoubleArray> {
        val dims = features.first().size
        val n = features.size
        val means = DoubleArray(dims)
        val stds = DoubleArray(dims)

        for (d in 0 until dims) {
            means[d] = features.sumOf { it[d] } / n
            val variance = features.sumOf { (it[d] - means[d]) * (it[d] - means[d]) } / n
            stds[d] = sqrt(variance).let { if (it < 1e-6) 1.0 else it }
        }

        return features.map { row ->
            DoubleArray(dims) { d -> (row[d] - means[d]) / stds[d] }
        }
    }

    private fun medianOf(values: List<Double>): Double {
        if (values.isEmpty()) return 0.0
        val sorted = values.sorted()
        val mid = sorted.size / 2
        return if (sorted.size % 2 == 0) {
            (sorted[mid - 1] + sorted[mid]) / 2.0
        } else {
            sorted[mid]
        }
    }
}
