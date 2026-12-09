package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.CreditCard
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.QrCodeScanner
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ExpenseCategory
import com.example.data.model.ExpenseEntity
import com.example.data.model.PaymentMode
import com.example.data.preprocessing.DateUtils
import com.example.ui.theme.RoyalNavy
import com.example.ui.theme.SaffronOrange
import com.example.ui.theme.SaffronOrangeLight

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AddEditExpenseSheet(
    editingExpense: ExpenseEntity?,
    onDismiss: () -> Unit,
    onRepeatToday: ((ExpenseEntity) -> Unit)? = null,
    onSave: (
        dateRaw: String,
        amountRaw: String,
        categoryRaw: String,
        merchantRaw: String,
        paymentModeRaw: String,
        noteRaw: String
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var amountText by remember(editingExpense) {
        mutableStateOf(
            if (editingExpense != null) {
                if (editingExpense.amount % 1.0 == 0.0) editingExpense.amount.toInt().toString()
                else editingExpense.amount.toString()
            } else ""
        )
    }
    var selectedCategory by remember(editingExpense) {
        mutableStateOf(
            editingExpense?.let { ExpenseCategory.fromRaw(it.category).first } ?: ExpenseCategory.FOOD
        )
    }
    var selectedPayment by remember(editingExpense) {
        mutableStateOf(
            editingExpense?.let { PaymentMode.fromRaw(it.paymentMode) } ?: PaymentMode.CASH
        )
    }
    var merchantText by remember(editingExpense) {
        mutableStateOf(editingExpense?.merchant ?: "")
    }
    var dateText by remember(editingExpense) {
        mutableStateOf(editingExpense?.dateIso ?: DateUtils.todayIso())
    }
    var noteText by remember(editingExpense) {
        mutableStateOf(editingExpense?.note ?: "")
    }
    var showMoreOptions by remember(editingExpense) {
        mutableStateOf(editingExpense != null)
    }
    var amountError by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = if (editingExpense == null) "Add Expense" else "Update Expense",
                style = MaterialTheme.typography.headlineSmall,
                color = RoyalNavy,
                fontWeight = FontWeight.Bold
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = amountText,
                onValueChange = { input ->
                    amountText = input.filter { it.isDigit() || it == '.' }
                    amountError = false
                },
                label = { Text("Amount (₹)") },
                prefix = { Text("₹ ", fontWeight = FontWeight.Bold) },
                isError = amountError,
                supportingText = if (amountError) {
                    { Text("Enter an amount") }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            Spacer(modifier = Modifier.height(6.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(50, 100, 500, 1000).forEach { chipAmount ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SaffronOrangeLight,
                        modifier = Modifier.clickable {
                            val current = amountText.toDoubleOrNull() ?: 0.0
                            val next = current + chipAmount
                            amountText = if (next % 1.0 == 0.0) next.toInt().toString() else next.toString()
                            amountError = false
                        }
                    ) {
                        Text(
                            text = "+₹$chipAmount",
                            style = MaterialTheme.typography.labelLarge,
                            color = SaffronOrange,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }
                }
                if (amountText.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.clickable { amountText = "" }
                    ) {
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Pick Category",
                style = MaterialTheme.typography.titleSmall,
                color = RoyalNavy,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            val catRows = ExpenseCategory.entries.chunked(4)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                catRows.forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { cat ->
                            val isSelected = selectedCategory == cat
                            Column(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (isSelected) SaffronOrangeLight else MaterialTheme.colorScheme.surfaceVariant
                                    )
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) SaffronOrange else Color.Transparent,
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable { selectedCategory = cat }
                                    .padding(vertical = 10.dp, horizontal = 4.dp)
                                    .testTag("cat_pick_${cat.name.lowercase()}"),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = cat.icon,
                                    contentDescription = cat.displayName,
                                    tint = if (isSelected) SaffronOrange else cat.accentColor,
                                    modifier = Modifier.size(26.dp)
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = cat.displayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = "Paid By",
                style = MaterialTheme.typography.titleSmall,
                color = RoyalNavy,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                PaymentMode.entries.forEach { mode ->
                    val selected = selectedPayment == mode
                    val modeIcon = when (mode) {
                        PaymentMode.CASH -> Icons.Rounded.Payments
                        PaymentMode.UPI -> Icons.Rounded.QrCodeScanner
                        PaymentMode.CARD -> Icons.Rounded.CreditCard
                        PaymentMode.BANK_TRANSFER -> Icons.Rounded.AccountBalance
                    }
                    FilterChip(
                        selected = selected,
                        onClick = { selectedPayment = mode },
                        label = {
                            Text(
                                text = mode.displayName,
                                maxLines = 1,
                                style = MaterialTheme.typography.labelMedium
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = modeIcon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = RoyalNavy,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = merchantText,
                onValueChange = { merchantText = it },
                label = { Text("Shop / Item Name (Optional)") },
                singleLine = true,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_merchant_input")
            )

            TextButton(
                onClick = { showMoreOptions = !showMoreOptions },
                modifier = Modifier.align(Alignment.Start)
            ) {
                Text(if (showMoreOptions) "Hide Date & Note" else "Change Date or Add Note")
                Icon(
                    imageVector = if (showMoreOptions) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null
                )
            }

            AnimatedVisibility(visible = showMoreOptions) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val today = DateUtils.todayIso()
                        val yesterday = DateUtils.shiftDaysFromToday(-1)
                        FilterChip(
                            selected = dateText == today,
                            onClick = { dateText = today },
                            label = { Text("Today") }
                        )
                        FilterChip(
                            selected = dateText == yesterday,
                            onClick = { dateText = yesterday },
                            label = { Text("Yesterday") }
                        )
                        OutlinedTextField(
                            value = dateText,
                            onValueChange = { dateText = it },
                            label = { Text("Date") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    OutlinedTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = { Text("Note (Optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(50.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        val parsed = amountText.toDoubleOrNull()
                        if (parsed == null || parsed <= 0.0) {
                            amountError = true
                            return@Button
                        }
                        onSave(
                            dateText,
                            amountText,
                            selectedCategory.displayName,
                            merchantText,
                            selectedPayment.displayName,
                            noteText
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SaffronOrange),
                    modifier = Modifier
                        .weight(1.6f)
                        .height(50.dp)
                        .testTag("save_expense_button")
                ) {
                    Text(
                        text = if (editingExpense == null) "Save" else "Update",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            if (editingExpense != null && onRepeatToday != null) {
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onRepeatToday(editingExpense) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp)
                ) {
                    Text("Repeat Same Spend for Today", fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}
