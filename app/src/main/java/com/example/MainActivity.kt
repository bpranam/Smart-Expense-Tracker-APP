package com.example

import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ReceiptLong
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AutoGraph
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.ExpenseEntity
import com.example.data.preprocessing.DateUtils
import com.example.data.preprocessing.SampleDataProvider
import com.example.ui.SmartExpenseViewModel
import com.example.ui.components.AddEditExpenseSheet
import com.example.ui.components.BankingTopHeader
import com.example.ui.screens.BudgetsScreen
import com.example.ui.screens.HomeDashboardScreen
import com.example.ui.screens.InsightsScreen
import com.example.ui.screens.PassbookScreen
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SaffronOrange
import com.example.ui.theme.SaffronOrangeLight
import com.example.ui.theme.SmartExpenseTheme

enum class AppTab(
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME("Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    PASSBOOK("My Data", Icons.AutoMirrored.Rounded.ReceiptLong, Icons.AutoMirrored.Outlined.ReceiptLong, "nav_passbook"),
    BUDGETS("Budgets", Icons.Rounded.AccountBalanceWallet, Icons.Outlined.AccountBalanceWallet, "nav_budgets"),
    INSIGHTS("Insights", Icons.Rounded.AutoGraph, Icons.Outlined.AutoGraph, "nav_insights")
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            SmartExpenseTheme {
                SmartExpenseApp()
            }
        }
    }
}

@Composable
fun SmartExpenseApp(
    viewModel: SmartExpenseViewModel = viewModel()
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showAddEditSheet by remember { mutableStateOf(false) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }
    var showCsvDialog by remember { mutableStateOf(false) }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(uiState.statusMessage) {
        val msg = uiState.statusMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearStatusMessage()
        }
    }

    if (currentTab != AppTab.HOME) {
        BackHandler {
            currentTab = AppTab.HOME
        }
    }

    val csvImportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val content = context.contentResolver.openInputStream(uri)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                if (!content.isNullOrBlank()) {
                    viewModel.importCsvText(content)
                    currentTab = AppTab.PASSBOOK
                } else {
                    viewModel.notifyExportResult("The selected CSV file was empty.")
                }
            } catch (_: Exception) {
                viewModel.notifyExportResult("Could not read the selected file.")
            }
        }
    }

    val csvExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val csvData = viewModel.buildCsvExport()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(csvData)
                }
                viewModel.notifyExportResult("CSV file saved successfully.")
            } catch (_: Exception) {
                viewModel.notifyExportResult("Could not save CSV file.")
            }
        }
    }

    val templateExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val template = SampleDataProvider.sampleCsvTemplate()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(template)
                }
                viewModel.notifyExportResult("Sample CSV template saved.")
            } catch (_: Exception) {
                viewModel.notifyExportResult("Could not save CSV template.")
            }
        }
    }

    val reportExportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/plain")
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                val reportText = viewModel.buildAnalyticsReportText()
                context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                    it.write(reportText)
                }
                viewModel.notifyExportResult("ADP Tracker Report saved.")
            } catch (_: Exception) {
                viewModel.notifyExportResult("Could not save report file.")
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 720.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                BankingTopHeader(
                    selectedMonthKey = uiState.selectedMonthKey,
                    availableMonths = uiState.availableMonths,
                    onSelectMonth = viewModel::selectMonth
                )
            },
            floatingActionButton = {
                if (currentTab == AppTab.PASSBOOK) {
                    ExtendedFloatingActionButton(
                        onClick = {
                            editingExpense = null
                            showAddEditSheet = true
                        },
                        containerColor = SaffronOrange,
                        contentColor = Color.White,
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                        text = { Text("Add Spend", fontWeight = FontWeight.Bold) },
                        modifier = Modifier.testTag("fab_add_expense")
                    )
                }
            },
            bottomBar = {
                if (!useNavigationRail) {
                    NavigationBar(
                        containerColor = Color.White,
                        tonalElevation = 8.dp
                    ) {
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val alertCount = if (tab == AppTab.INSIGHTS) uiState.activeAnomalies.size else 0
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (alertCount > 0) {
                                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                                    Text(alertCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = {
                                    Text(
                                        text = tab.label,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = SaffronOrange,
                                    selectedTextColor = RoyalNavy,
                                    indicatorColor = SaffronOrangeLight,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    NavigationRail(
                        containerColor = Color.White,
                        modifier = Modifier
                            .fillMaxHeight()
                            .safeDrawingPadding()
                    ) {
                        Spacer(modifier = Modifier.height(12.dp))
                        AppTab.entries.forEach { tab ->
                            val selected = currentTab == tab
                            val alertCount = if (tab == AppTab.INSIGHTS) uiState.activeAnomalies.size else 0
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (alertCount > 0) {
                                                Badge(containerColor = MaterialTheme.colorScheme.error) {
                                                    Text(alertCount.toString())
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = tab.label
                                        )
                                    }
                                },
                                label = { Text(tab.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = SaffronOrange,
                                    selectedTextColor = RoyalNavy,
                                    indicatorColor = SaffronOrangeLight
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                when (currentTab) {
                    AppTab.HOME -> HomeDashboardScreen(
                        uiState = uiState,
                        onToggleMask = viewModel::toggleAmountMask,
                        onAddExpense = {
                            editingExpense = null
                            showAddEditSheet = true
                        },
                        onOpenPassbook = { currentTab = AppTab.PASSBOOK },
                        onOpenBudgets = { currentTab = AppTab.BUDGETS },
                        onOpenInsights = { currentTab = AppTab.INSIGHTS },
                        onImportCsv = { showCsvDialog = true },
                        onExportReport = {
                            reportExportLauncher.launch("smart_expense_report_${DateUtils.todayIso()}.txt")
                        },
                        onLoadSampleData = viewModel::loadSampleData,
                        onEditExpense = { expense ->
                            editingExpense = expense
                            showAddEditSheet = true
                        }
                    )

                    AppTab.PASSBOOK -> PassbookScreen(
                        uiState = uiState,
                        onSearchChange = viewModel::updateSearchQuery,
                        onSelectCategory = viewModel::selectCategoryFilter,
                        onEditExpense = { expense ->
                            editingExpense = expense
                            showAddEditSheet = true
                        },
                        onDeleteExpense = viewModel::deleteExpense,
                        onImportCsv = { showCsvDialog = true },
                        onExportCsv = {
                            csvExportLauncher.launch("smart_expenses_${DateUtils.todayIso()}.csv")
                        },
                        onDismissPreprocessingBanner = viewModel::dismissPreprocessingBanner,
                        onAddExpense = {
                            editingExpense = null
                            showAddEditSheet = true
                        },
                        onClearAllExpenses = viewModel::clearAllExpenses
                    )

                    AppTab.BUDGETS -> BudgetsScreen(
                        uiState = uiState,
                        onSaveBudget = viewModel::saveBudget
                    )

                    AppTab.INSIGHTS -> InsightsScreen(
                        uiState = uiState,
                        onDismissAnomaly = viewModel::dismissAnomaly,
                        onDownloadAnalyticsReport = {
                            reportExportLauncher.launch("smart_expense_report_${DateUtils.todayIso()}.txt")
                        },
                        onDownloadCsv = {
                            csvExportLauncher.launch("smart_expenses_${DateUtils.todayIso()}.csv")
                        },
                        onLoadSampleData = viewModel::loadSampleData
                    )
                }
            }
        }
    }

    if (showAddEditSheet) {
        AddEditExpenseSheet(
            editingExpense = editingExpense,
            onDismiss = {
                showAddEditSheet = false
                editingExpense = null
            },
            onRepeatToday = { item ->
                viewModel.saveExpense(
                    editingExpense = null,
                    dateRaw = DateUtils.todayIso(),
                    amountRaw = item.amount.toString(),
                    categoryRaw = item.category,
                    merchantRaw = item.merchant,
                    paymentModeRaw = item.paymentMode,
                    noteRaw = item.note
                )
                showAddEditSheet = false
                editingExpense = null
            },
            onSave = { dateRaw, amountRaw, catRaw, merchantRaw, payRaw, noteRaw ->
                viewModel.saveExpense(
                    editingExpense = editingExpense,
                    dateRaw = dateRaw,
                    amountRaw = amountRaw,
                    categoryRaw = catRaw,
                    merchantRaw = merchantRaw,
                    paymentModeRaw = payRaw,
                    noteRaw = noteRaw
                )
                showAddEditSheet = false
                editingExpense = null
            }
        )
    }

    if (showCsvDialog) {
        AlertDialog(
            onDismissRequest = { showCsvDialog = false },
            shape = RoundedCornerShape(22.dp),
            title = {
                Text(
                    text = "Import Expense CSV",
                    color = RoyalNavy,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Upload any CSV file with columns: date, amount, category, merchant, payment_mode. Duplicates and messy category names are cleaned automatically.",
                        style = MaterialTheme.typography.bodySmall
                    )
                    Button(
                        onClick = {
                            showCsvDialog = false
                            csvImportLauncher.launch(
                                arrayOf(
                                    "text/csv",
                                    "text/comma-separated-values",
                                    "text/plain",
                                    "application/csv",
                                    "*/*"
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = SaffronOrange),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Choose CSV File from Phone")
                    }
                    OutlinedButton(
                        onClick = {
                            showCsvDialog = false
                            templateExportLauncher.launch("smart_expense_template.csv")
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Download Sample CSV Template")
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showCsvDialog = false }) {
                    Text("Close")
                }
            }
        )
    }
}
