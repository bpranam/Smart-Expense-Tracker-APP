package com.example.mining

import com.example.data.model.ExpenseEntity
import kotlin.math.ln
import kotlin.math.sqrt
import kotlin.random.Random

data class SpendingCluster(
    val clusterId: Int,
    val friendlyTitle: String,
    val friendlySummary: String,
    val transactionCount: Int,
    val totalAmount: Double,
    val averageAmount: Double,
    val topCategories: List<String>,
    val sampleMerchants: List<String>
)

data class KMeansResult(
    val optimalK: Int,
    val silhouetteScore: Double,
    val evaluatedKCount: Map<Int, Double>,
    val clusters: List<SpendingCluster>,
    val totalTransactionsAnalyzed: Int
)

class KMeansAnalyzer {

    fun analyze(expenses: List<ExpenseEntity>): KMeansResult {
        if (expenses.size < 4) {
            return KMeansResult(
                optimalK = if (expenses.isEmpty()) 0 else 1,
                silhouetteScore = 0.0,
                evaluatedKCount = emptyMap(),
                clusters = if (expenses.isEmpty()) emptyList() else listOf(
                    SpendingCluster(
                        clusterId = 0,
                        friendlyTitle = "All Recorded Spending",
                        friendlySummary = "Add at least 4 expenses so ADP Tracker can group your spending habits.",
                        transactionCount = expenses.size,
                        totalAmount = expenses.sumOf { it.amount },
                        averageAmount = expenses.map { it.amount }.average(),
                        topCategories = expenses.groupingBy { it.category }.eachCount()
                            .entries.sortedByDescending { it.value }.take(3).map { it.key },
                        sampleMerchants = expenses.map { it.merchant }.distinct().take(3)
                    )
                ),
                totalTransactionsAnalyzed = expenses.size
            )
        }

        val categoryTotals = expenses.groupingBy { it.category }
            .fold(0.0) { acc, item -> acc + item.amount }
        val categoryCounts = expenses.groupingBy { it.category }.eachCount()

        val rawFeatures = expenses.map { e ->
            doubleArrayOf(
                ln(1.0 + e.amount),
                ln(1.0 + (categoryTotals[e.category] ?: e.amount)),
                (categoryCounts[e.category] ?: 1).toDouble()
            )
        }

        val scaledFeatures = standardizeFeatures(rawFeatures)
        val distinctPointCount = scaledFeatures.map { it.joinToString(",") }.distinct().size
        val maxK = minOf(4, distinctPointCount - 1)

        if (maxK < 2) {
            return KMeansResult(
                optimalK = 1,
                silhouetteScore = 0.0,
                evaluatedKCount = mapOf(1 to 0.0),
                clusters = listOf(buildCluster(0, expenses)),
                totalTransactionsAnalyzed = expenses.size
            )
        }

        val silhouetteMap = linkedMapOf<Int, Double>()
        var bestK = 2
        var bestScore = Double.NEGATIVE_INFINITY
        var bestAssignments = IntArray(expenses.size)

        for (k in 2..maxK) {
            val assignments = runKMeansPlusPlus(scaledFeatures, k, seed = 42 + k)
            val score = computeSilhouetteScore(scaledFeatures, assignments, k)
            silhouetteMap[k] = score
            if (score > bestScore) {
                bestScore = score
                bestK = k
                bestAssignments = assignments
            }
        }

        val grouped = expenses.indices.groupBy { bestAssignments[it] }
            .map { (clusterIdx, indices) ->
                val members = indices.map { expenses[it] }
                clusterIdx to members
            }
            .sortedBy { (_, members) -> members.map { it.amount }.average() }

        val finalClusters = grouped.mapIndexed { orderedIdx, (_, members) ->
            buildCluster(orderedIdx, members, totalClusters = grouped.size)
        }

        return KMeansResult(
            optimalK = bestK,
            silhouetteScore = bestScore.coerceIn(-1.0, 1.0),
            evaluatedKCount = silhouetteMap,
            clusters = finalClusters,
            totalTransactionsAnalyzed = expenses.size
        )
    }

    private fun buildCluster(
        orderedIdx: Int,
        members: List<ExpenseEntity>,
        totalClusters: Int = 1
    ): SpendingCluster {
        val total = members.sumOf { it.amount }
        val avg = total / members.size
        val topCategories = members.groupingBy { it.category }
            .eachCount()
            .entries
            .sortedByDescending { it.value }
            .take(3)
            .map { it.key }
        val merchants = members.map { it.merchant }.distinct().take(3)

        val (title, summary) = when {
            totalClusters == 1 -> "General Spending Group" to "Your main spending entries grouped together."
            orderedIdx == 0 -> "Small Daily Needs" to "Frequent low-cost day-to-day spends like ${topCategories.firstOrNull() ?: "essentials"}."
            orderedIdx == totalClusters - 1 -> "Large & Heavy Purchases" to "Bigger one-time spends mainly in ${topCategories.firstOrNull() ?: "major items"}."
            orderedIdx == 1 -> "Regular Household & Bills" to "Steady medium-sized payments across ${topCategories.joinToString(" & ")}."
            else -> "Seasonal & Periodic Needs" to "Planned periodic spending in ${topCategories.joinToString(" & ")}."
        }

        return SpendingCluster(
            clusterId = orderedIdx,
            friendlyTitle = title,
            friendlySummary = summary,
            transactionCount = members.size,
            totalAmount = total,
            averageAmount = avg,
            topCategories = topCategories,
            sampleMerchants = merchants
        )
    }

    private fun standardizeFeatures(features: List<DoubleArray>): List<DoubleArray> {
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

    private fun runKMeansPlusPlus(
        points: List<DoubleArray>,
        k: Int,
        seed: Int
    ): IntArray {
        val rng = Random(seed)
        val n = points.size
        val dims = points.first().size
        val centroids = mutableListOf<DoubleArray>()

        // 1. Choose first centroid uniformly
        centroids.add(points[rng.nextInt(n)].copyOf())

        // 2. Choose remaining k-1 centroids with probability proportional to D(x)^2
        while (centroids.size < k) {
            val distancesSq = DoubleArray(n) { idx ->
                centroids.minOf { c -> squaredDistance(points[idx], c) }
            }
            val sumSq = distancesSq.sum()
            if (sumSq <= 1e-9) {
                centroids.add(points[rng.nextInt(n)].copyOf())
            } else {
                var r = rng.nextDouble() * sumSq
                var chosen = n - 1
                for (i in 0 until n) {
                    r -= distancesSq[i]
                    if (r <= 0.0) {
                        chosen = i
                        break
                    }
                }
                centroids.add(points[chosen].copyOf())
            }
        }

        val assignments = IntArray(n) { -1 }
        repeat(50) {
            var changed = false
            for (i in 0 until n) {
                var bestCluster = 0
                var bestDist = Double.POSITIVE_INFINITY
                for (cIdx in 0 until k) {
                    val dist = squaredDistance(points[i], centroids[cIdx])
                    if (dist < bestDist) {
                        bestDist = dist
                        bestCluster = cIdx
                    }
                }
                if (assignments[i] != bestCluster) {
                    assignments[i] = bestCluster
                    changed = true
                }
            }
            if (!changed) return assignments

            // Update centroids
            val sums = Array(k) { DoubleArray(dims) }
            val counts = IntArray(k)
            for (i in 0 until n) {
                val c = assignments[i]
                counts[c]++
                for (d in 0 until dims) {
                    sums[c][d] += points[i][d]
                }
            }
            for (cIdx in 0 until k) {
                if (counts[cIdx] > 0) {
                    for (d in 0 until dims) {
                        centroids[cIdx][d] = sums[cIdx][d] / counts[cIdx]
                    }
                }
            }
        }
        return assignments
    }

    private fun computeSilhouetteScore(
        points: List<DoubleArray>,
        assignments: IntArray,
        k: Int
    ): Double {
        val n = points.size
        val clusterGroups = (0 until k).map { c -> points.indices.filter { assignments[it] == c } }
        if (clusterGroups.any { it.isEmpty() }) return -1.0

        var totalSilhouette = 0.0
        for (i in 0 until n) {
            val ownCluster = assignments[i]
            val ownMembers = clusterGroups[ownCluster]
            val a = if (ownMembers.size <= 1) {
                0.0
            } else {
                ownMembers.filter { it != i }.sumOf { j -> euclideanDistance(points[i], points[j]) } /
                    (ownMembers.size - 1)
            }

            var b = Double.POSITIVE_INFINITY
            for (otherCluster in 0 until k) {
                if (otherCluster == ownCluster) continue
                val otherMembers = clusterGroups[otherCluster]
                val avgDist = otherMembers.sumOf { j -> euclideanDistance(points[i], points[j]) } /
                    otherMembers.size
                if (avgDist < b) b = avgDist
            }

            val denom = maxOf(a, b)
            val s = if (denom <= 1e-9) 0.0 else (b - a) / denom
            totalSilhouette += s
        }
        return totalSilhouette / n
    }

    private fun squaredDistance(a: DoubleArray, b: DoubleArray): Double {
        var sum = 0.0
        for (i in a.indices) {
            val diff = a[i] - b[i]
            sum += diff * diff
        }
        return sum
    }

    private fun euclideanDistance(a: DoubleArray, b: DoubleArray): Double = sqrt(squaredDistance(a, b))
}
