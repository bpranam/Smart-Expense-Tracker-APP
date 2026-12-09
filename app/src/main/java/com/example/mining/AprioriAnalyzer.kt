package com.example.mining

import com.example.data.model.ExpenseEntity
import com.example.data.preprocessing.DateUtils
import kotlin.math.roundToInt

data class AssociationRule(
    val antecedents: List<String>,
    val consequents: List<String>,
    val support: Double,
    val confidence: Double,
    val lift: Double,
    val plainExplanation: String
)

data class AprioriResult(
    val basketCount: Int,
    val basketUnitLabel: String,
    val minSupportUsed: Double,
    val minConfidenceUsed: Double,
    val rules: List<AssociationRule>
)

class AprioriAnalyzer {

    fun analyze(
        expenses: List<ExpenseEntity>,
        minSupport: Double = 0.20,
        minConfidence: Double = 0.50
    ): AprioriResult {
        if (expenses.size < 3) {
            return AprioriResult(0, "Weeks", minSupport, minConfidence, emptyList())
        }

        // Group transactions into weekly baskets; fallback to daily baskets if fewer than 3 distinct weeks
        val weeklyBaskets = expenses.groupBy { DateUtils.extractWeekBasketKey(it.dateIso) }
            .values
            .map { list -> list.map { it.category }.toSet() }
            .filter { it.isNotEmpty() }

        val useDailyFallback = weeklyBaskets.size < 3
        val baskets = if (useDailyFallback) {
            expenses.groupBy { it.dateIso }
                .values
                .map { list -> list.map { it.category }.toSet() }
                .filter { it.isNotEmpty() }
        } else {
            weeklyBaskets
        }

        val basketLabel = if (useDailyFallback) "Days" else "Weeks"
        val totalBaskets = baskets.size
        if (totalBaskets < 2) {
            return AprioriResult(totalBaskets, basketLabel, minSupport, minConfidence, emptyList())
        }

        val effectiveMinSupport = maxOf(minSupport, 2.0 / totalBaskets).coerceAtMost(0.8)

        fun supportOf(itemset: Set<String>): Double {
            val count = baskets.count { basket -> basket.containsAll(itemset) }
            return count.toDouble() / totalBaskets
        }

        // Step 1: Frequent 1-itemsets (L1)
        val allItems = baskets.flatten().distinct().sorted()
        val frequentItemsets = mutableMapOf<Set<String>, Double>()

        val l1 = mutableListOf<Set<String>>()
        for (item in allItems) {
            val set = setOf(item)
            val sup = supportOf(set)
            if (sup >= effectiveMinSupport) {
                l1.add(set)
                frequentItemsets[set] = sup
            }
        }

        // Step 2: Frequent 2-itemsets (L2)
        val l2 = mutableListOf<Set<String>>()
        for (i in l1.indices) {
            for (j in i + 1 until l1.size) {
                val candidate = l1[i] union l1[j]
                val sup = supportOf(candidate)
                if (sup >= effectiveMinSupport) {
                    l2.add(candidate)
                    frequentItemsets[candidate] = sup
                }
            }
        }

        // Step 3: Frequent 3-itemsets (L3) via Apriori join + prune
        val l3 = mutableListOf<Set<String>>()
        for (i in l2.indices) {
            for (j in i + 1 until l2.size) {
                val candidate = l2[i] union l2[j]
                if (candidate.size == 3 && !frequentItemsets.containsKey(candidate)) {
                    // Apriori pruning: all 2-subsets must be frequent
                    val itemsList = candidate.toList()
                    val allSubsetsFrequent = listOf(
                        setOf(itemsList[0], itemsList[1]),
                        setOf(itemsList[0], itemsList[2]),
                        setOf(itemsList[1], itemsList[2])
                    ).all { frequentItemsets.containsKey(it) }
                    if (allSubsetsFrequent) {
                        val sup = supportOf(candidate)
                        if (sup >= effectiveMinSupport) {
                            l3.add(candidate)
                            frequentItemsets[candidate] = sup
                        }
                    }
                }
            }
        }

        // Step 4: Generate association rules A -> B
        val rules = mutableListOf<AssociationRule>()
        val multiItemsets = l2 + l3

        for (itemset in multiItemsets) {
            val unionSupport = frequentItemsets[itemset] ?: continue
            val items = itemset.toList()

            // Generate all non-empty proper subsets as antecedents
            val subsets = nonEmptyProperSubsets(items)
            for (antecedent in subsets) {
                val consequent = itemset - antecedent
                val antSupport = frequentItemsets[antecedent] ?: supportOf(antecedent)
                val conSupport = frequentItemsets[consequent] ?: supportOf(consequent)
                if (antSupport <= 0.0 || conSupport <= 0.0) continue

                val confidence = unionSupport / antSupport
                val lift = confidence / conSupport

                if (confidence >= minConfidence && lift >= 1.0) {
                    val antText = antecedent.joinToString(" + ")
                    val conText = consequent.joinToString(" + ")
                    val pct = (confidence * 100).roundToInt()
                    val timeWord = if (useDailyFallback) "same day" else "same week"
                    val explanation =
                        "Whenever you spend on $antText, you also spend on $conText ($pct% of the time in the $timeWord)."

                    rules.add(
                        AssociationRule(
                            antecedents = antecedent.sorted(),
                            consequents = consequent.sorted(),
                            support = unionSupport,
                            confidence = confidence,
                            lift = lift,
                            plainExplanation = explanation
                        )
                    )
                }
            }
        }

        val sortedRules = rules
            .distinctBy { "${it.antecedents}->${it.consequents}" }
            .sortedWith(compareByDescending<AssociationRule> { it.lift }.thenByDescending { it.confidence })
            .take(8)

        return AprioriResult(
            basketCount = totalBaskets,
            basketUnitLabel = basketLabel,
            minSupportUsed = effectiveMinSupport,
            minConfidenceUsed = minConfidence,
            rules = sortedRules
        )
    }

    private fun nonEmptyProperSubsets(items: List<String>): List<Set<String>> {
        val result = mutableListOf<Set<String>>()
        val total = 1 shl items.size
        for (mask in 1 until total - 1) {
            val subset = mutableSetOf<String>()
            for (i in items.indices) {
                if ((mask and (1 shl i)) != 0) {
                    subset.add(items[i])
                }
            }
            result.add(subset)
        }
        return result
    }
}
