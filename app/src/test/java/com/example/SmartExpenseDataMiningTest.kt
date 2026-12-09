package com.example

import com.example.data.preprocessing.ExpensePreprocessor
import com.example.data.preprocessing.SampleDataProvider
import com.example.mining.AprioriAnalyzer
import com.example.mining.ExpenseReportExporter
import com.example.mining.IsolationForestAnalyzer
import com.example.mining.KMeansAnalyzer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SmartExpenseDataMiningTest {

    @Test
    fun `preprocessor cleans csv standardizes categories and removes duplicates`() {
        val csv = """
            date,amount,category,merchant,payment_mode,note
            05/12/2026,"₹1,250.00",groceries,Annapurna Kirana,gpay,Monthly ration
            2026-12-05,1250,Food,Annapurna Kirana,UPI,Duplicate entry
            06-12-2026,950,seeds,Kisan Agro,Cash,Crop seeds
            07/12/2026,-50,Food,Invalid Negative,Cash,Should skip
            ,300,Travel,Missing Date,Cash,Should skip
        """.trimIndent()

        val preprocessor = ExpensePreprocessor()
        val report = preprocessor.preprocessCsv(csv, emptyList())

        assertEquals(5, report.totalRowsRead)
        assertEquals(2, report.validRecords)
        assertEquals(1, report.duplicatesRemoved)
        assertEquals(2, report.skippedInvalidRows)
        assertTrue(report.categoriesStandardized >= 2)

        val first = report.cleanedExpenses[0]
        assertEquals("2026-12-05", first.dateIso)
        assertEquals("2026-12", first.monthKey)
        assertEquals("Food", first.category)
        assertEquals("UPI", first.paymentMode)
        assertEquals(1250.0, first.amount, 0.01)

        val second = report.cleanedExpenses[1]
        assertEquals("2026-12-06", second.dateIso)
        assertEquals("Farm & Work", second.category)
    }

    @Test
    fun `kmeans clustering selects optimal k and groups all sample expenses`() {
        val samples = SampleDataProvider.generateSampleExpenses()
        val analyzer = KMeansAnalyzer()
        val result = analyzer.analyze(samples)

        assertTrue(result.optimalK in 2..4)
        assertTrue(result.clusters.size == result.optimalK)
        assertEquals(samples.size, result.clusters.sumOf { it.transactionCount })
        assertTrue(result.silhouetteScore > -1.0)
    }

    @Test
    fun `apriori mines recurring category associations with valid metrics`() {
        val samples = SampleDataProvider.generateSampleExpenses()
        val analyzer = AprioriAnalyzer()
        val result = analyzer.analyze(samples)

        assertTrue(result.basketCount >= 3)
        assertTrue(result.rules.isNotEmpty())
        result.rules.forEach { rule ->
            assertTrue(rule.support > 0.0 && rule.support <= 1.0)
            assertTrue(rule.confidence >= 0.5 && rule.confidence <= 1.0)
            assertTrue(rule.lift >= 1.0)
        }
    }

    @Test
    fun `isolation forest flags large atypical outlier transactions`() {
        val samples = SampleDataProvider.generateSampleExpenses()
        val analyzer = IsolationForestAnalyzer()
        val result = analyzer.analyze(samples)

        assertEquals(samples.size, result.totalEvaluated)
        assertTrue(result.anomalies.isNotEmpty())
        assertTrue(
            "Expected high tractor repair outlier to be flagged",
            result.anomalies.any { it.expense.amount >= 5000.0 }
        )
    }

    @Test
    fun `report exporter generates non empty csv and analytics report`() {
        val samples = SampleDataProvider.generateSampleExpenses()
        val budgets = SampleDataProvider.defaultBudgets()
        val km = KMeansAnalyzer().analyze(samples)
        val ap = AprioriAnalyzer().analyze(samples)
        val iso = IsolationForestAnalyzer().analyze(samples)

        val csv = ExpenseReportExporter.generateCsv(samples)
        assertTrue(csv.startsWith("date,amount,category,merchant,payment_mode,note"))

        val report = ExpenseReportExporter.generateAnalyticsReport(
            monthLabel = "Dec 2026",
            expenses = samples,
            budgets = budgets,
            kMeans = km,
            apriori = ap,
            anomalies = iso
        )
        assertTrue(report.contains("K-MEANS CLUSTERING"))
        assertTrue(report.contains("APRIORI RULES"))
        assertTrue(report.contains("ISOLATION FOREST"))
    }
}
