package com.example.mining

import com.example.data.model.BudgetEntity
import com.example.data.model.ExpenseEntity
import com.example.data.preprocessing.DateUtils
import java.util.Locale

object ExpenseReportExporter {

    fun generateCsv(expenses: List<ExpenseEntity>): String {
        return buildString {
            appendLine("date,amount,category,merchant,payment_mode,note")
            for (e in expenses) {
                appendLine(
                    listOf(
                        escapeCsv(e.dateIso),
                        String.format(Locale.US, "%.2f", e.amount),
                        escapeCsv(e.category),
                        escapeCsv(e.merchant),
                        escapeCsv(e.paymentMode),
                        escapeCsv(e.note)
                    ).joinToString(",")
                )
            }
        }
    }

    fun generateAnalyticsReport(
        monthLabel: String,
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        kMeans: KMeansResult,
        apriori: AprioriResult,
        anomalies: IsolationForestResult
    ): String {
        return buildString {
            appendLine("==================================================")
            appendLine("           ADP TRACKER - FINANCIAL REPORT         ")
            appendLine("==================================================")
            appendLine("Period: $monthLabel")
            appendLine("Generated On: ${DateUtils.formatFriendlyDate(DateUtils.todayIso())}")
            appendLine("Total Entries: ${expenses.size}")
            appendLine("Total Spent: ${DateUtils.formatRupees(expenses.sumOf { it.amount })}")
            appendLine()

            appendLine("1. CATEGORY BREAKDOWN & BUDGET STATUS")
            appendLine("--------------------------------------------------")
            val byCategory = expenses.groupBy { it.category }
            val budgetMap = budgets.associateBy { it.category }
            val allCats = (byCategory.keys + budgetMap.keys).distinct().sorted()
            for (cat in allCats) {
                val spent = byCategory[cat]?.sumOf { it.amount } ?: 0.0
                val limit = budgetMap[cat]?.monthlyLimit
                if (limit != null && limit > 0) {
                    val pct = ((spent / limit) * 100).toInt()
                    val status = when {
                        spent > limit -> "OVER BUDGET"
                        pct >= 80 -> "NEAR LIMIT"
                        else -> "SAFE"
                    }
                    appendLine("- $cat: ${DateUtils.formatRupees(spent)} / ${DateUtils.formatRupees(limit)} ($pct% - $status)")
                } else if (spent > 0) {
                    appendLine("- $cat: ${DateUtils.formatRupees(spent)} (No budget set)")
                }
            }
            appendLine()

            appendLine("2. SPENDING PATTERNS (K-MEANS CLUSTERING)")
            appendLine("--------------------------------------------------")
            appendLine("Optimal Clusters (k): ${kMeans.optimalK} | Silhouette Score: ${String.format(Locale.US, "%.2f", kMeans.silhouetteScore)}")
            for (c in kMeans.clusters) {
                appendLine("* ${c.friendlyTitle} (${c.transactionCount} entries, Avg ${DateUtils.formatRupees(c.averageAmount)})")
                appendLine("  ${c.friendlySummary}")
            }
            appendLine()

            appendLine("3. FREQUENT CATEGORY PAIRS (APRIORI RULES)")
            appendLine("--------------------------------------------------")
            if (apriori.rules.isEmpty()) {
                appendLine("No strong recurring category pairs found yet.")
            } else {
                for (r in apriori.rules) {
                    appendLine("* ${r.antecedents.joinToString("+")} -> ${r.consequents.joinToString("+")} " +
                        "[Sup: ${(r.support * 100).toInt()}%, Conf: ${(r.confidence * 100).toInt()}%, Lift: ${String.format(Locale.US, "%.2f", r.lift)}]")
                    appendLine("  ${r.plainExplanation}")
                }
            }
            appendLine()

            appendLine("4. UNUSUAL SPENDING ALERTS (ISOLATION FOREST)")
            appendLine("--------------------------------------------------")
            if (anomalies.anomalies.isEmpty()) {
                appendLine("No unusual spending anomalies detected.")
            } else {
                for (a in anomalies.anomalies) {
                    appendLine("* [${a.expense.dateIso}] ${a.plainReason} (Anomaly Score: ${String.format(Locale.US, "%.2f", a.anomalyScore)})")
                }
            }
            appendLine()
            appendLine("Note: Analytical insights are decision-support summaries based on local entries.")
        }
    }

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(",") || value.contains("\"") || value.contains("\n")
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }
}
