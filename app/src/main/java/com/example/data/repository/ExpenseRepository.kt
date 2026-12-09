package com.example.data.repository

import com.example.data.local.BudgetDao
import com.example.data.local.ExpenseDao
import com.example.data.model.BudgetEntity
import com.example.data.model.ExpenseEntity
import com.example.data.preprocessing.ExpensePreprocessor
import com.example.data.preprocessing.PreprocessingReport
import com.example.data.preprocessing.SampleDataProvider
import kotlinx.coroutines.flow.Flow

class ExpenseRepository(
    private val expenseDao: ExpenseDao,
    private val budgetDao: BudgetDao,
    private val preprocessor: ExpensePreprocessor = ExpensePreprocessor()
) {
    val expensesStream: Flow<List<ExpenseEntity>> = expenseDao.observeAllExpenses()
    val budgetsStream: Flow<List<BudgetEntity>> = budgetDao.observeAllBudgets()

    suspend fun ensureDefaultBudgetsSeeded() {
        val current = budgetDao.getAllBudgetsOnce()
        if (current.isEmpty()) {
            budgetDao.upsertBudgets(SampleDataProvider.defaultBudgets())
        }
    }

    suspend fun addCleanedExpense(
        dateRaw: String,
        amountRaw: String,
        categoryRaw: String,
        merchantRaw: String,
        paymentModeRaw: String,
        noteRaw: String = ""
    ): Boolean {
        val cleaned = preprocessor.cleanSingleExpense(
            dateRaw = dateRaw,
            amountRaw = amountRaw,
            categoryRaw = categoryRaw,
            merchantRaw = merchantRaw,
            paymentModeRaw = paymentModeRaw,
            noteRaw = noteRaw
        ) ?: return false
        expenseDao.insertExpense(cleaned)
        return true
    }

    suspend fun updateExpense(expense: ExpenseEntity) {
        expenseDao.updateExpense(expense)
    }

    suspend fun deleteExpense(id: Long) {
        expenseDao.deleteExpenseById(id)
    }

    suspend fun setAnomalyDismissed(id: Long, dismissed: Boolean) {
        expenseDao.setAnomalyDismissed(id, dismissed)
    }

    suspend fun saveBudget(category: String, limit: Double) {
        if (limit > 0.0) {
            budgetDao.upsertBudget(BudgetEntity(category = category, monthlyLimit = limit))
        }
    }

    suspend fun importCsv(csvContent: String): PreprocessingReport {
        val existing = expenseDao.getAllExpensesOnce()
        val report = preprocessor.preprocessCsv(csvContent, existing)
        if (report.cleanedExpenses.isNotEmpty()) {
            expenseDao.insertExpenses(report.cleanedExpenses)
        }
        return report
    }

    suspend fun loadSampleData(): PreprocessingReport {
        val existing = expenseDao.getAllExpensesOnce()
        val samples = SampleDataProvider.generateSampleExpenses()
        val existingKeys = existing.mapTo(HashSet()) {
            "${it.dateIso}|${it.amount}|${it.category}|${it.merchant}"
        }
        val toInsert = samples.filter {
            !existingKeys.contains("${it.dateIso}|${it.amount}|${it.category}|${it.merchant}")
        }
        if (toInsert.isNotEmpty()) {
            expenseDao.insertExpenses(toInsert)
        }
        ensureDefaultBudgetsSeeded()
        return PreprocessingReport(
            totalRowsRead = samples.size,
            validRecords = toInsert.size,
            skippedInvalidRows = 0,
            duplicatesRemoved = samples.size - toInsert.size,
            categoriesStandardized = 0,
            cleanedExpenses = toInsert
        )
    }

    suspend fun clearAllExpenses() {
        expenseDao.deleteAllExpenses()
    }
}
