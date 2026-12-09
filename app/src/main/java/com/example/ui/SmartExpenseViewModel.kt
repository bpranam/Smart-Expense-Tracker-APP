package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.local.SmartExpenseDatabase
import com.example.data.model.BudgetEntity
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntity
import com.example.data.preprocessing.DateUtils
import com.example.data.preprocessing.PreprocessingReport
import com.example.data.repository.ExpenseRepository
import com.example.mining.AnomalyAlert
import com.example.mining.AprioriAnalyzer
import com.example.mining.AprioriResult
import com.example.mining.ExpenseReportExporter
import com.example.mining.IsolationForestAnalyzer
import com.example.mining.IsolationForestResult
import com.example.mining.KMeansAnalyzer
import com.example.mining.KMeansResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class BudgetHealth {
    SAFE, NEAR_LIMIT, OVER_BUDGET
}

data class CategorySummary(
    val category: ExpenseCategory,
    val spent: Double,
    val budgetLimit: Double,
    val transactionCount: Int,
    val ratio: Float,
    val health: BudgetHealth
)

data class MonthlyTrendPoint(
    val monthKey: String,
    val label: String,
    val totalSpent: Double,
    val count: Int
)

data class SmartExpenseUiState(
    val isLoading: Boolean = true,
    val allExpenses: List<ExpenseEntity> = emptyList(),
    val filteredExpenses: List<ExpenseEntity> = emptyList(),
    val availableMonths: List<String> = listOf(DateUtils.currentMonthKey()),
    val selectedMonthKey: String = DateUtils.currentMonthKey(),
    val selectedCategoryFilter: String = "ALL",
    val searchQuery: String = "",
    val isAmountMasked: Boolean = false,
    val totalSpentInMonth: Double = 0.0,
    val totalSpentFiltered: Double = 0.0,
    val totalMonthlyBudget: Double = 0.0,
    val budgetRemaining: Double = 0.0,
    val categorySummaries: List<CategorySummary> = emptyList(),
    val monthlyTrends: List<MonthlyTrendPoint> = emptyList(),
    val budgets: List<BudgetEntity> = emptyList(),
    val kMeansResult: KMeansResult = KMeansResult(0, 0.0, emptyMap(), emptyList(), 0),
    val aprioriResult: AprioriResult = AprioriResult(0, "Weeks", 0.2, 0.5, emptyList()),
    val isolationForestResult: IsolationForestResult = IsolationForestResult(0, 0.58, emptyList()),
    val activeAnomalies: List<AnomalyAlert> = emptyList(),
    val flaggedExpenseIds: Set<Long> = emptySet(),
    val lastPreprocessingReport: PreprocessingReport? = null,
    val statusMessage: String? = null
)

private data class FilterState(
    val selectedMonthKey: String = DateUtils.currentMonthKey(),
    val selectedCategoryFilter: String = "ALL",
    val searchQuery: String = "",
    val isAmountMasked: Boolean = false,
    val lastReport: PreprocessingReport? = null,
    val statusMessage: String? = null
)

private data class MiningCache(
    val signature: Int = 0,
    val kMeans: KMeansResult = KMeansResult(0, 0.0, emptyMap(), emptyList(), 0),
    val apriori: AprioriResult = AprioriResult(0, "Weeks", 0.2, 0.5, emptyList()),
    val isolation: IsolationForestResult = IsolationForestResult(0, 0.58, emptyList())
)

class SmartExpenseViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: ExpenseRepository
    private val kMeansAnalyzer = KMeansAnalyzer()
    private val aprioriAnalyzer = AprioriAnalyzer()
    private val isolationForestAnalyzer = IsolationForestAnalyzer()

    private val filterState = MutableStateFlow(FilterState())
    private var miningCache = MiningCache()

    init {
        val db = SmartExpenseDatabase.getInstance(application)
        repository = ExpenseRepository(db.expenseDao(), db.budgetDao())
        viewModelScope.launch {
            repository.ensureDefaultBudgetsSeeded()
        }
    }

    val uiState: StateFlow<SmartExpenseUiState> = combine(
        repository.expensesStream,
        repository.budgetsStream,
        filterState
    ) { expenses, budgets, filters ->
        withContext(Dispatchers.Default) {
            buildUiState(expenses, budgets, filters)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SmartExpenseUiState()
    )

    private fun buildUiState(
        expenses: List<ExpenseEntity>,
        budgets: List<BudgetEntity>,
        filters: FilterState
    ): SmartExpenseUiState {
        val currentMonth = DateUtils.currentMonthKey()
        val distinctMonths = (expenses.map { it.monthKey } + currentMonth)
            .distinct()
            .sortedDescending()

        val activeMonth = if (filters.selectedMonthKey == "ALL" || distinctMonths.contains(filters.selectedMonthKey)) {
            filters.selectedMonthKey
        } else {
            distinctMonths.firstOrNull() ?: currentMonth
        }

        val monthExpenses = if (activeMonth == "ALL") {
            expenses
        } else {
            expenses.filter { it.monthKey == activeMonth }
        }

        val filtered = monthExpenses.filter { item ->
            val catOk = filters.selectedCategoryFilter == "ALL" ||
                item.category.equals(filters.selectedCategoryFilter, ignoreCase = true)
            val q = filters.searchQuery.trim()
            val queryOk = q.isEmpty() ||
                item.merchant.contains(q, ignoreCase = true) ||
                item.category.contains(q, ignoreCase = true) ||
                item.paymentMode.contains(q, ignoreCase = true) ||
                item.note.contains(q, ignoreCase = true)
            catOk && queryOk
        }

        val budgetMap = budgets.associateBy { it.category }
        val spentByCategory = monthExpenses.groupBy { it.category }
            .mapValues { (_, list) -> list.sumOf { it.amount } }
        val countByCategory = monthExpenses.groupBy { it.category }
            .mapValues { (_, list) -> list.size }

        val categorySummaries = ExpenseCategory.entries.map { cat ->
            val spent = spentByCategory[cat.displayName] ?: 0.0
            val limit = budgetMap[cat.displayName]?.monthlyLimit ?: cat.defaultBudget
            val count = countByCategory[cat.displayName] ?: 0
            val ratio = if (limit > 0) (spent / limit).toFloat() else 0f
            val health = when {
                limit > 0 && spent > limit -> BudgetHealth.OVER_BUDGET
                limit > 0 && ratio >= 0.8f -> BudgetHealth.NEAR_LIMIT
                else -> BudgetHealth.SAFE
            }
            CategorySummary(
                category = cat,
                spent = spent,
                budgetLimit = limit,
                transactionCount = count,
                ratio = ratio,
                health = health
            )
        }.sortedByDescending { it.spent }

        val monthSpentTotal = monthExpenses.sumOf { it.amount }
        val totalBudget = categorySummaries.sumOf { it.budgetLimit }
        val multiplier = if (activeMonth == "ALL") distinctMonths.size.coerceAtLeast(1) else 1
        val effectiveBudget = totalBudget * multiplier

        val monthlyTrends = expenses.groupBy { it.monthKey }
            .entries
            .sortedBy { it.key }
            .takeLast(6)
            .map { (mKey, list) ->
                MonthlyTrendPoint(
                    monthKey = mKey,
                    label = DateUtils.formatMonthDisplay(mKey),
                    totalSpent = list.sumOf { it.amount },
                    count = list.size
                )
            }

        val sig = expenses.hashCode()
        val cache = if (miningCache.signature == sig && expenses.isNotEmpty()) {
            miningCache
        } else {
            val km = kMeansAnalyzer.analyze(expenses)
            val ap = aprioriAnalyzer.analyze(expenses)
            val iso = isolationForestAnalyzer.analyze(expenses)
            MiningCache(sig, km, ap, iso).also { miningCache = it }
        }

        val activeAnomalies = cache.isolation.anomalies.filter { !it.expense.isAnomalyDismissed }
        val flaggedIds = activeAnomalies.mapTo(HashSet()) { it.expense.id }

        return SmartExpenseUiState(
            isLoading = false,
            allExpenses = expenses,
            filteredExpenses = filtered,
            availableMonths = distinctMonths,
            selectedMonthKey = activeMonth,
            selectedCategoryFilter = filters.selectedCategoryFilter,
            searchQuery = filters.searchQuery,
            isAmountMasked = filters.isAmountMasked,
            totalSpentInMonth = monthSpentTotal,
            totalSpentFiltered = filtered.sumOf { it.amount },
            totalMonthlyBudget = effectiveBudget,
            budgetRemaining = effectiveBudget - monthSpentTotal,
            categorySummaries = categorySummaries,
            monthlyTrends = monthlyTrends,
            budgets = budgets,
            kMeansResult = cache.kMeans,
            aprioriResult = cache.apriori,
            isolationForestResult = cache.isolation,
            activeAnomalies = activeAnomalies,
            flaggedExpenseIds = flaggedIds,
            lastPreprocessingReport = filters.lastReport,
            statusMessage = filters.statusMessage
        )
    }

    fun selectMonth(monthKey: String) {
        filterState.update { it.copy(selectedMonthKey = monthKey) }
    }

    fun selectCategoryFilter(category: String) {
        filterState.update { it.copy(selectedCategoryFilter = category) }
    }

    fun updateSearchQuery(query: String) {
        filterState.update { it.copy(searchQuery = query) }
    }

    fun toggleAmountMask() {
        filterState.update { it.copy(isAmountMasked = !it.isAmountMasked) }
    }

    fun clearStatusMessage() {
        filterState.update { it.copy(statusMessage = null) }
    }

    fun dismissPreprocessingBanner() {
        filterState.update { it.copy(lastReport = null) }
    }

    fun saveExpense(
        editingExpense: ExpenseEntity?,
        dateRaw: String,
        amountRaw: String,
        categoryRaw: String,
        merchantRaw: String,
        paymentModeRaw: String,
        noteRaw: String
    ) {
        viewModelScope.launch {
            if (editingExpense == null) {
                val ok = repository.addCleanedExpense(
                    dateRaw = dateRaw,
                    amountRaw = amountRaw,
                    categoryRaw = categoryRaw,
                    merchantRaw = merchantRaw,
                    paymentModeRaw = paymentModeRaw,
                    noteRaw = noteRaw
                )
                filterState.update {
                    it.copy(
                        statusMessage = if (ok) "Expense saved to your records." else "Please enter a valid amount."
                    )
                }
            } else {
                val preprocessor = com.example.data.preprocessing.ExpensePreprocessor()
                val cleaned = preprocessor.cleanSingleExpense(
                    dateRaw = dateRaw,
                    amountRaw = amountRaw,
                    categoryRaw = categoryRaw,
                    merchantRaw = merchantRaw,
                    paymentModeRaw = paymentModeRaw,
                    noteRaw = noteRaw
                )
                if (cleaned != null) {
                    repository.updateExpense(
                        cleaned.copy(
                            id = editingExpense.id,
                            isAnomalyDismissed = editingExpense.isAnomalyDismissed,
                            createdAt = editingExpense.createdAt
                        )
                    )
                    filterState.update { it.copy(statusMessage = "Expense updated.") }
                } else {
                    filterState.update { it.copy(statusMessage = "Please enter a valid amount.") }
                }
            }
        }
    }

    fun deleteExpense(id: Long) {
        viewModelScope.launch {
            repository.deleteExpense(id)
            filterState.update { it.copy(statusMessage = "Entry deleted.") }
        }
    }

    fun dismissAnomaly(expenseId: Long) {
        viewModelScope.launch {
            repository.setAnomalyDismissed(expenseId, true)
            filterState.update { it.copy(statusMessage = "Marked as safe.") }
        }
    }

    fun saveBudget(category: String, newLimit: Double) {
        viewModelScope.launch {
            repository.saveBudget(category, newLimit)
            filterState.update {
                it.copy(statusMessage = "$category budget set to ${DateUtils.formatRupees(newLimit)}.")
            }
        }
    }

    fun importCsvText(csvContent: String) {
        viewModelScope.launch {
            val report = withContext(Dispatchers.Default) {
                repository.importCsv(csvContent)
            }
            filterState.update {
                it.copy(
                    lastReport = report,
                    statusMessage = report.toPlainSummary()
                )
            }
        }
    }

    fun loadSampleData() {
        viewModelScope.launch {
            val report = withContext(Dispatchers.Default) {
                repository.loadSampleData()
            }
            filterState.update {
                it.copy(
                    selectedMonthKey = DateUtils.currentMonthKey(),
                    lastReport = report,
                    statusMessage = if (report.validRecords > 0) {
                        "Loaded ${report.validRecords} sample records across 3 months."
                    } else {
                        "Sample records are already loaded."
                    }
                )
            }
        }
    }

    fun clearAllExpenses() {
        viewModelScope.launch {
            repository.clearAllExpenses()
            filterState.update {
                it.copy(
                    lastReport = null,
                    statusMessage = "All expense records cleared."
                )
            }
        }
    }

    fun buildCsvExport(): String {
        val state = uiState.value
        val list = if (state.filteredExpenses.isNotEmpty()) state.filteredExpenses else state.allExpenses
        return ExpenseReportExporter.generateCsv(list)
    }

    fun buildAnalyticsReportText(): String {
        val state = uiState.value
        val monthLabel = if (state.selectedMonthKey == "ALL") {
            "All Recorded Months"
        } else {
            DateUtils.formatMonthDisplay(state.selectedMonthKey)
        }
        return ExpenseReportExporter.generateAnalyticsReport(
            monthLabel = monthLabel,
            expenses = state.filteredExpenses.ifEmpty { state.allExpenses },
            budgets = state.budgets,
            kMeans = state.kMeansResult,
            apriori = state.aprioriResult,
            anomalies = state.isolationForestResult
        )
    }

    fun notifyExportResult(message: String) {
        filterState.update { it.copy(statusMessage = message) }
    }
}
