package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.VerifiedUser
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.ExpenseCategory
import com.example.data.preprocessing.DateUtils
import com.example.ui.SmartExpenseUiState
import com.example.ui.components.CategoryDonutBreakdownChart
import com.example.ui.components.MonthlyTrendBarChart
import com.example.ui.theme.AlertRed
import com.example.ui.theme.AlertRedBg
import com.example.ui.theme.IceBlueContainer
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SaffronOrange
import com.example.ui.theme.SaffronOrangeLight
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.SafeGreenBg
import java.util.Locale

@Composable
fun InsightsScreen(
    uiState: SmartExpenseUiState,
    onDismissAnomaly: (Long) -> Unit,
    onDownloadAnalyticsReport: () -> Unit,
    onDownloadCsv: () -> Unit,
    onLoadSampleData: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showTechDetails by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Simple Header + Download Buttons
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = RoyalNavy),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Smart Money Check",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Simple patterns & warnings from your saved expenses.",
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.85f)
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Button(
                                onClick = onDownloadAnalyticsReport,
                                enabled = uiState.allExpenses.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronOrange),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("download_report_button")
                            ) {
                                Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Save Report")
                            }
                            OutlinedButton(
                                onClick = onDownloadCsv,
                                enabled = uiState.allExpenses.isNotEmpty(),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .testTag("download_csv_button")
                            ) {
                                Text("Save CSV", color = Color.White)
                            }
                        }
                    }
                }
            }

            if (uiState.allExpenses.isEmpty()) {
                item {
                    Card(
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No expense data yet",
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Add a few expenses or load Demo Data to see charts, spending habits, and alerts.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = onLoadSampleData,
                                colors = ButtonDefaults.buttonColors(containerColor = SaffronOrange)
                            ) {
                                Text("Load Demo Data")
                            }
                        }
                    }
                }
            } else {
                // Plain-English 1-Box Takeaway
                item {
                    val topCat = uiState.categorySummaries.firstOrNull { it.spent > 0.0 }
                    val topRule = uiState.aprioriResult.rules.firstOrNull()
                    val alertCount = uiState.activeAnomalies.size
                    val story = buildString {
                        if (topCat != null) {
                            append("You spent the most on ${topCat.category.displayName} (${DateUtils.formatRupees(topCat.spent)}). ")
                        }
                        if (topRule != null) {
                            append("${topRule.antecedents.joinToString("+")} & ${topRule.consequents.joinToString("+")} are often bought together. ")
                        }
                        append(
                            if (alertCount > 0) "Please check $alertCount big spend alert${if (alertCount > 1) "s" else ""} below."
                            else "All entries look normal."
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SaffronOrangeLight,
                        modifier = Modifier
                            .fillMaxWidth()
                            .border(1.dp, SaffronOrange.copy(alpha = 0.25f), RoundedCornerShape(16.dp))
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text(
                                text = "In Short",
                                style = MaterialTheme.typography.titleSmall,
                                color = SaffronOrange,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = story,
                                style = MaterialTheme.typography.bodyMedium,
                                color = RoyalNavy,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                // 1. Unusual Spending Alerts (Isolation Forest)
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("isolation_forest_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (uiState.activeAnomalies.isNotEmpty()) AlertRedBg else SafeGreenBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = if (uiState.activeAnomalies.isNotEmpty()) Icons.Rounded.WarningAmber else Icons.Rounded.VerifiedUser,
                                        contentDescription = null,
                                        tint = if (uiState.activeAnomalies.isNotEmpty()) AlertRed else SafeGreen
                                    )
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "1. Big Spend Alerts",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RoyalNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            if (uiState.activeAnomalies.isEmpty()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = SafeGreenBg,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Rounded.CheckCircleOutline, contentDescription = null, tint = SafeGreen)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = "Everything looks normal. No sudden high spending.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = Color(0xFF14532D)
                                        )
                                    }
                                }
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                    uiState.activeAnomalies.forEach { alert ->
                                        Surface(
                                            shape = RoundedCornerShape(14.dp),
                                            color = AlertRedBg,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .border(1.dp, AlertRed.copy(alpha = 0.2f), RoundedCornerShape(14.dp))
                                        ) {
                                            Column(modifier = Modifier.padding(12.dp)) {
                                                Text(
                                                    text = "${alert.expense.merchant} • ${DateUtils.formatFriendlyDate(alert.expense.dateIso)}",
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = AlertRed,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Spacer(modifier = Modifier.height(4.dp))
                                                Text(
                                                    text = alert.plainReason,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = Color(0xFF7F1D1D)
                                                )
                                                Spacer(modifier = Modifier.height(8.dp))
                                                OutlinedButton(
                                                    onClick = { onDismissAnomaly(alert.expense.id) },
                                                    modifier = Modifier.height(36.dp)
                                                ) {
                                                    Text("Looks Okay", style = MaterialTheme.typography.labelMedium)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 2. Charts (Monthly + Category)
                item {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "2. Spending Charts",
                                style = MaterialTheme.typography.titleMedium,
                                color = RoyalNavy,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            MonthlyTrendBarChart(points = uiState.monthlyTrends)
                            if (uiState.totalSpentInMonth > 0.0) {
                                Spacer(modifier = Modifier.height(16.dp))
                                CategoryDonutBreakdownChart(
                                    summaries = uiState.categorySummaries,
                                    totalSpent = uiState.totalSpentInMonth
                                )
                            }
                        }
                    }
                }

                // 3. Spending Groups (K-Means)
                item {
                    val km = uiState.kMeansResult
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("kmeans_clusters_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(IceBlueContainer),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Hub, contentDescription = null, tint = RoyalNavy)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "3. Your Spending Groups",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RoyalNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                km.clusters.forEach { cluster ->
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = cluster.friendlyTitle,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = RoyalNavy,
                                                    fontWeight = FontWeight.Bold
                                                )
                                                Text(
                                                    text = "${cluster.transactionCount} entries • ${cluster.topCategories.take(2).joinToString(", ")}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(8.dp),
                                                color = SaffronOrangeLight
                                            ) {
                                                Text(
                                                    text = "Avg ${DateUtils.formatRupees(cluster.averageAmount)}",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = SaffronOrange,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 4. Bought Together (Apriori)
                item {
                    val ap = uiState.aprioriResult
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("apriori_rules_card")
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(SaffronOrangeLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Link, contentDescription = null, tint = SaffronOrange)
                                }
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = "4. Bought Together",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = RoyalNavy,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            if (ap.rules.isEmpty()) {
                                Text(
                                    text = "Add expenses over a few weeks to see which items you usually buy together.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    ap.rules.take(4).forEach { rule ->
                                        val antCat = ExpenseCategory.fromRaw(rule.antecedents.first()).first
                                        val conCat = ExpenseCategory.fromRaw(rule.consequents.first()).first
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                                    modifier = Modifier.weight(1f)
                                                ) {
                                                    Icon(antCat.icon, contentDescription = null, tint = antCat.accentColor, modifier = Modifier.size(18.dp))
                                                    Text(
                                                        text = rule.antecedents.joinToString("+"),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = RoyalNavy,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                    Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, tint = SaffronOrange, modifier = Modifier.size(16.dp))
                                                    Icon(conCat.icon, contentDescription = null, tint = conCat.accentColor, modifier = Modifier.size(18.dp))
                                                    Text(
                                                        text = rule.consequents.joinToString("+"),
                                                        style = MaterialTheme.typography.titleSmall,
                                                        color = SaffronOrange,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                                Text(
                                                    text = "${(rule.confidence * 100).toInt()}%",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = RoyalNavy,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(6.dp))
                            TextButton(
                                onClick = { showTechDetails = !showTechDetails },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(if (showTechDetails) "Hide Method Info" else "Show Data Mining Details")
                                Icon(
                                    imageVector = if (showTechDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                                    contentDescription = null
                                )
                            }

                            AnimatedVisibility(visible = showTechDetails) {
                                val km = uiState.kMeansResult
                                val iso = uiState.isolationForestResult
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = IceBlueContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "• K-Means++: k=${km.optimalK} (Silhouette ${String.format(Locale.US, "%.2f", km.silhouetteScore)})\n" +
                                            "• Apriori: ${ap.basketCount} ${ap.basketUnitLabel.lowercase()}, ${ap.rules.size} rules (minSup=${(ap.minSupportUsed * 100).toInt()}%, minConf=${(ap.minConfidenceUsed * 100).toInt()}%)\n" +
                                            "• Isolation Forest: 100 trees, ${iso.totalEvaluated} records checked",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = RoyalNavy,
                                        modifier = Modifier.padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(24.dp)) }
        }
    }
}
