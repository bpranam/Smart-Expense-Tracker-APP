package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Badge
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.preprocessing.DateUtils
import com.example.ui.CategorySummary
import com.example.ui.MonthlyTrendPoint
import com.example.ui.theme.AlertRed
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.RoyalNavyLight
import com.example.ui.theme.SaffronOrange
import com.example.ui.theme.SaffronOrangeDeep
import com.example.ui.theme.SafeGreen
import com.example.ui.theme.WarnAmber

@Composable
fun BankingTopHeader(
    selectedMonthKey: String,
    availableMonths: List<String>,
    onSelectMonth: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var monthMenuOpen by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.horizontalGradient(
                    colors = listOf(SaffronOrange, SaffronOrangeDeep)
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RoyalNavy),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AccountBalanceWallet,
                        contentDescription = "ADP Tracker logo",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "ADP Tracker",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White
                    )
                    Text(
                        text = "Expense Data & Smart Insights",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f)
                    )
                }
            }

            Box {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = RoyalNavy.copy(alpha = 0.92f),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clickable { monthMenuOpen = true }
                        .testTag("month_selector_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = "Select month",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (selectedMonthKey == "ALL") "All Months" else DateUtils.formatMonthDisplay(selectedMonthKey),
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                        Icon(
                            imageVector = Icons.Rounded.ExpandMore,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                DropdownMenu(
                    expanded = monthMenuOpen,
                    onDismissRequest = { monthMenuOpen = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("All Months") },
                        onClick = {
                            onSelectMonth("ALL")
                            monthMenuOpen = false
                        }
                    )
                    availableMonths.forEach { mKey ->
                        DropdownMenuItem(
                            text = { Text(DateUtils.formatMonthDisplay(mKey)) },
                            onClick = {
                                onSelectMonth(mKey)
                                monthMenuOpen = false
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DigitalPassbookHeroCard(
    periodTitle: String,
    totalSpent: Double,
    totalBudget: Double,
    budgetRemaining: Double,
    entryCount: Int,
    alertCount: Int,
    isMasked: Boolean,
    onToggleMask: () -> Unit,
    onAddExpenseClick: () -> Unit,
    onAlertsClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(24.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(RoyalNavy, RoyalNavyLight),
                    start = Offset(0f, 0f),
                    end = Offset(900f, 600f)
                )
            )
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "TOTAL SPENT • $periodTitle",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f),
                        letterSpacing = 0.6.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (isMasked) "₹ •••••" else DateUtils.formatRupees(totalSpent),
                            style = MaterialTheme.typography.displaySmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        IconButton(
                            onClick = onToggleMask,
                            modifier = Modifier.testTag("toggle_amount_mask_button")
                        ) {
                            Icon(
                                imageVector = if (isMasked) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                contentDescription = if (isMasked) "Show amounts" else "Hide amounts",
                                tint = Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }
                }

                if (alertCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SaffronOrange,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onAlertsClick)
                            .testTag("hero_alert_pill")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.WarningAmber,
                                contentDescription = "Unusual spending alerts",
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = "$alertCount Alert${if (alertCount > 1) "s" else ""}",
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Simple 2-metric summary row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color.White.copy(alpha = 0.12f))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = if (budgetRemaining >= 0) "Budget Left" else "Over Budget",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = if (isMasked) "₹ ••••" else DateUtils.formatRupees(kotlin.math.abs(budgetRemaining)),
                        style = MaterialTheme.typography.titleMedium,
                        color = if (budgetRemaining >= 0) Color(0xFF86EFAC) else Color(0xFFFCA5A5),
                        fontWeight = FontWeight.Bold
                    )
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        text = "Saved Entries",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = "$entryCount",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Surface(
                shape = RoundedCornerShape(14.dp),
                color = SaffronOrange,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .clickable(onClick = onAddExpenseClick)
                    .testTag("hero_add_expense_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Add New Expense",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

data class QuickActionTileData(
    val title: String,
    val icon: ImageVector,
    val containerColor: Color,
    val iconTint: Color,
    val badgeCount: Int = 0,
    val testTag: String,
    val onClick: () -> Unit
)

@Composable
fun QuickActionTileItem(
    tile: QuickActionTileData,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable(onClick = tile.onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp)
            .testTag(tile.testTag),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.TopEnd) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(tile.containerColor)
                    .border(
                        width = 1.dp,
                        color = tile.iconTint.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(16.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = tile.icon,
                    contentDescription = tile.title,
                    tint = tile.iconTint,
                    modifier = Modifier.size(28.dp)
                )
            }
            if (tile.badgeCount > 0) {
                Badge(
                    containerColor = AlertRed,
                    contentColor = Color.White
                ) {
                    Text(
                        text = tile.badgeCount.toString(),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = tile.title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
fun CategoryDonutBreakdownChart(
    summaries: List<CategorySummary>,
    totalSpent: Double,
    modifier: Modifier = Modifier
) {
    val active = summaries.filter { it.spent > 0.0 }
    if (active.isEmpty() || totalSpent <= 0.0) return

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier.size(130.dp),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(118.dp)) {
                val strokeWidth = 22.dp.toPx()
                var startAngle = -90f
                val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                active.forEach { item ->
                    val sweep = ((item.spent / totalSpent) * 360.0).toFloat().coerceAtLeast(3f)
                    drawArc(
                        color = item.category.accentColor,
                        startAngle = startAngle,
                        sweepAngle = sweep - 2f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                    )
                    startAngle += sweep
                }
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Total",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = DateUtils.formatRupees(totalSpent),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            active.take(5).forEach { item ->
                val pct = ((item.spent / totalSpent) * 100).toInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(item.category.accentColor)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = item.category.displayName,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = "$pct% • ${DateUtils.formatRupees(item.spent)}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MonthlyTrendBarChart(
    points: List<MonthlyTrendPoint>,
    modifier: Modifier = Modifier
) {
    if (points.isEmpty()) return
    val maxVal = points.maxOf { it.totalSpent }.coerceAtLeast(1.0)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(168.dp),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom
    ) {
        points.forEachIndexed { idx, pt ->
            val fraction = (pt.totalSpent / maxVal).toFloat().coerceIn(0.08f, 1f)
            val isLatest = idx == points.lastIndex
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Bottom
            ) {
                Text(
                    text = DateUtils.formatRupees(pt.totalSpent),
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isLatest) SaffronOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = if (isLatest) FontWeight.Bold else FontWeight.Medium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .width(28.dp)
                        .height((105f * fraction).dp)
                        .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                        .background(
                            if (isLatest) SaffronOrange else RoyalNavyLight
                        )
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = pt.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}

fun budgetHealthColor(health: com.example.ui.BudgetHealth): Color = when (health) {
    com.example.ui.BudgetHealth.SAFE -> SafeGreen
    com.example.ui.BudgetHealth.NEAR_LIMIT -> WarnAmber
    com.example.ui.BudgetHealth.OVER_BUDGET -> AlertRed
}
