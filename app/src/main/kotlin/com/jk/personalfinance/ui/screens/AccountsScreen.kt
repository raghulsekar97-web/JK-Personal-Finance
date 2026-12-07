package com.jk.personalfinance.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jk.personalfinance.domain.AccountMonthRow
import com.jk.personalfinance.model.monthLabel
import com.jk.personalfinance.ui.FinanceUiState
import com.jk.personalfinance.ui.Formatters
import com.jk.personalfinance.ui.components.SectionCard
import com.jk.personalfinance.ui.components.StatusPill
import com.jk.personalfinance.ui.theme.FinanceColors
import kotlin.math.abs

@Composable
fun AccountsScreen(
    uiState: FinanceUiState,
    onSaveMonthClosings: (Int, Map<String, Double>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val report = uiState.accountsReport
    var editingMonthRow by remember { mutableStateOf<AccountMonthRow?>(null) }

    editingMonthRow?.let { row ->
        MonthClosingDialog(
            year = uiState.activeYear,
            row = row,
            onDismiss = { editingMonthRow = null },
            onSave = { closings ->
                onSaveMonthClosings(row.month, closings)
                editingMonthRow = null
            },
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            SectionCard(
                title = "Month-End Reconciliation",
                subtitle = "Type your real closing balances at month end. Difference near ₹0 means your Log is complete.",
            ) {
                Text(
                    text = "Current liquid balance: ${Formatters.inr(uiState.dashboard.liquidBalance)}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
        }

        item {
            SectionCard(
                title = "${uiState.activeYear} Account Flow Totals",
            ) {
                report.yearTotals.forEach { tot ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(tot.account.name, fontWeight = FontWeight.Medium)
                        Text(
                            text = "In ${Formatters.inr(tot.totalInflow, false)}  •  Out ${Formatters.inr(tot.totalOutflow, false)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }

        items(report.months, key = { it.month }) { monthRow ->
            val diff = monthRow.difference
            SectionCard(
                title = "${monthLabel(monthRow.month)} ${uiState.activeYear}",
                subtitle = "Calc total: ${Formatters.inr(monthRow.totalCalculatedClosing)} • Carried forward: ${Formatters.inr(monthRow.totalCarriedForward)}",
                headerAction = {
                    if (diff != null) {
                        val isClose = abs(diff) < 1.0
                        StatusPill(
                            text = "Diff ${Formatters.inr(diff)}",
                            textColor = if (isClose) FinanceColors.Positive else FinanceColors.Warning,
                            backgroundColor = if (isClose) FinanceColors.PositiveBg else FinanceColors.WarningBg,
                        )
                    } else {
                        StatusPill(
                            text = "No actuals",
                            textColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            backgroundColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                },
            ) {
                monthRow.cells.forEach { cell ->
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = cell.account.name,
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = if (cell.actualClosing != null) {
                                    "Actual: ${Formatters.inr(cell.actualClosing)}"
                                } else {
                                    "Calc: ${Formatters.inr(cell.calculatedClosing)}"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                color = if (cell.actualClosing != null) FinanceColors.Info else MaterialTheme.colorScheme.onSurface,
                            )
                        }
                        Text(
                            text = "Open ${Formatters.inr(cell.opening)}  +In ${Formatters.inr(cell.inflow)}  -Out ${Formatters.inr(cell.outflow)}  = ${Formatters.inr(cell.calculatedClosing)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    HorizontalDivider()
                }
                OutlinedButton(
                    onClick = { editingMonthRow = monthRow },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (monthRow.totalActualClosing == null) "Enter Actual Closing Balances" else "Edit Actual Closing Balances")
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun MonthClosingDialog(
    year: Int,
    row: AccountMonthRow,
    onDismiss: () -> Unit,
    onSave: (Map<String, Double>) -> Unit,
) {
    val inputs = remember(row.month) {
        mutableStateMapOf<String, String>().apply {
            row.cells.forEach { cell ->
                put(cell.account.id, cell.actualClosing?.toString() ?: "")
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${monthLabel(row.month)} $year Actual Closings") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Leave blank to use the calculated closing balance.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                row.cells.forEach { cell ->
                    OutlinedTextField(
                        value = inputs[cell.account.id].orEmpty(),
                        onValueChange = { inputs[cell.account.id] = it },
                        label = { Text("${cell.account.name} (Calc: ${Formatters.inr(cell.calculatedClosing)})") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val result = mutableMapOf<String, Double>()
                    inputs.forEach { (accId, text) ->
                        text.trim().toDoubleOrNull()?.let { result[accId] = it }
                    }
                    onSave(result)
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        },
    )
}
