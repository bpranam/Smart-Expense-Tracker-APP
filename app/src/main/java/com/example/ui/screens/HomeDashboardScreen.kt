package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AddCircle
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntity
import com.example.data.preprocessing.DateUtils
import com.example.ui.SmartExpenseUiState
import com.example.ui.components.DigitalPassbookHeroCard
import com.example.ui.components.QuickActionTileData
import com.example.ui.components.QuickActionTileItem
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.AzureBlue
import com.example.ui.theme.AzureBlueLight
import com.example.ui.theme.IceBlueContainer
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SaffronOrange
import com.example.ui.theme.SaffronOrangeLight
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SafeGreenBg

@Composable
fun HomeDashboardScreen(
    uiState: SmartExpenseUiState,
    onToggleMask: () -> Unit,
    onAddExpense: () -> Unit,
    onOpenPassbook: () -> Unit,
    onOpenBudgets: () -> Unit,
    onOpenInsights: () -> Unit,
    onImportCsv: () -> Unit,
    onExportReport: () -> Unit,
    onLoadSampleData: () -> Unit,
    onEditExpense: (ExpenseEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    val periodLabel = if (uiState.selectedMonthKey == "ALL") {
        "All Time"
    } else {
        DateUtils.formatMonthDisplay(uiState.selectedMonthKey)
    }

    val primaryActions = listOf(
        QuickActionTileData(
            title = "My Data",
            icon = Icons.AutoMirrored.Rounded.ReceiptLong,
            containerColor = IceBlueContainer,
            iconTint = RoyalNavy,
            testTag = "tile_passbook",
            onClick = onOpenPassbook
        ),
        QuickActionTileData(
            title = "Budgets",
            icon = Icons.Rounded.AccountBalanceWallet,
            containerColor = SafeGreenBg,
            iconTint = SafeGreen,
            testTag = "tile_budgets",
            onClick = onOpenBudgets
        ),
        QuickActionTileData(
            title = "Smart Check",
            icon = Icons.Rounded.AutoGraph,
            containerColor = AzureBlueLight,
            iconTint = AzureBlue,
            badgeCount = uiState.activeAnomalies.size,
            testTag = "tile_insights",
            onClick = onOpenInsights
        ),
        QuickActionTileData(
            title = "Upload CSV",
            icon = Icons.Rounded.UploadFile,
            containerColor = SaffronOrangeLight,
            iconTint = SaffronOrange,
            testTag = "tile_import_csv",
            onClick = onImportCsv
        )
    )

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Clean Navy Banking Account Summary Card
            item {
                DigitalPassbookHeroCard(
                    periodTitle = periodLabel.uppercase(),
                    totalSpent = uiState.totalSpentInMonth,
                    totalBudget = uiState.totalMonthlyBudget,
                    budgetRemaining = uiState.budgetRemaining,
                    entryCount = uiState.filteredExpenses.size,
                    alertCount = uiState.activeAnomalies.size,
                    isMasked = uiState.isAmountMasked,
                    onToggleMask = onToggleMask,
                    onAddExpenseClick = onAddExpense,
                    onAlertsClick = onOpenInsights
                )
            }

            // 2. Simple 4-Tile Banking Action Strip
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        primaryActions.forEach { tile ->
                            QuickActionTileItem(
                                tile = tile,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }

            // 3. Empty State OR Clean Alert + Last 3 Entries
            if (uiState.allExpenses.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_empty_passbook_1796846855643),
                                contentDescription = "Empty expense records illustration",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(16.dp))
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Text(
                                text = "Start Tracking Your Money",
                                style = MaterialTheme.typography.titleLarge,
                                color = RoyalNavy,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Tap 'Add New Expense' above, or try Demo Data to see how it works.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onLoadSampleData,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("empty_load_sample_button")
                                ) {
                                    Text("Try Demo")
                                }
                                Button(
                                    onClick = onAddExpense,
                                    colors = ButtonDefaults.buttonColors(containerColor = SaffronOrange),
                                    modifier = Modifier
                                        .weight(1.2f)
                                        .height(48.dp)
                                        .testTag("empty_add_expense_button")
                                ) {
                                    Icon(Icons.Rounded.AddCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Expense")
                                }
                            }
                        }
                    }
                }
            } else {
                uiState.activeAnomalies.firstOrNull()?.let { topAlert ->
                    item {
                        Card(
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = AlertRedBg),
                            modifier = Modifier
                                .fillMaxWidth()
                                .border(1.dp, AlertRed.copy(alpha = 0.25f), RoundedCornerShape(18.dp))
                                .clickable(onClick = onOpenInsights)
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(AlertRed),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.WarningAmber,
                                        contentDescription = "Alert",
                                        tint = Color.White
                                    )
                                }
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Big Spend Alert",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = AlertRed,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = topAlert.plainReason,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color(0xFF7F1D1D),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = "Check alert",
                                    tint = AlertRed
                                )
                            }
                        }
                    }
                }

                // Recent 3 Entries Card
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Recent Expenses",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RoyalNavy,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(onClick = onOpenPassbook) {
                                    Text("View All", color = SaffronOrange, fontWeight = FontWeight.Bold)
                                }
                            }

                            uiState.filteredExpenses.take(3).forEach { item ->
                                val cat = ExpenseCategory.fromRaw(item.category).first
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .clickable { onEditExpense(item) }
                                        .padding(vertical = 8.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(cat.accentColor.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = cat.icon,
                                            contentDescription = cat.displayName,
                                            tint = cat.accentColor
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.merchant,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${DateUtils.formatFriendlyDate(item.dateIso)} • ${item.paymentMode}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant
                                    ) {
                                        Text(
                                            text = if (uiState.isAmountMasked) "₹ •••" else DateUtils.formatRupees(item.amount),
                                            style = MaterialTheme.typography.titleSmall,
                                            color = RoyalNavy,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}
