package com.jk.personalfinance.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jk.personalfinance.data.FinanceRepository
import com.jk.personalfinance.domain.FinanceEngine
import com.jk.personalfinance.model.FinanceYearData
import com.jk.personalfinance.model.MacroGroup
import com.jk.personalfinance.model.TransactionEntry
import com.jk.personalfinance.ui.components.DropdownSelector
import com.jk.personalfinance.ui.components.StatusPill
import com.jk.personalfinance.ui.theme.FinanceColors
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LogEntrySheet(
    yearData: FinanceYearData,
    initialEntry: TransactionEntry?,
    onDismiss: () -> Unit,
    onSave: (TransactionEntry) -> Unit,
    onDelete: ((String) -> Unit)?,
) {
    val defaultDate = remember(yearData.year) {
        val today = LocalDate.now()
        if (today.year == yearData.year) today else LocalDate.of(yearData.year, 1, 1)
    }

    var dateIso by remember(initialEntry) {
        mutableStateOf(initialEntry?.dateIso ?: defaultDate.toString())
    }
    var selectedCategoryId by remember(initialEntry) {
        mutableStateOf(
            initialEntry?.categoryId
                ?: yearData.categories.firstOrNull { it.macroGroup == MacroGroup.NEEDS }?.id
                ?: yearData.categories.firstOrNull()?.id.orEmpty(),
        )
    }
    var amountText by remember(initialEntry) {
        mutableStateOf(
            initialEntry?.amount?.let {
                if (it % 1.0 == 0.0) it.toLong().toString() else it.toString()
            } ?: "",
        )
    }
    var selectedAccountId by remember(initialEntry) {
        mutableStateOf(
            initialEntry?.accountId ?: yearData.accounts.firstOrNull()?.id.orEmpty(),
        )
    }
    var toAccountId by remember(initialEntry) {
        mutableStateOf(initialEntry?.toAccountId)
    }
    var goalId by remember(initialEntry) {
        mutableStateOf(initialEntry?.goalId)
    }
    var note by remember(initialEntry) {
        mutableStateOf(initialEntry?.note.orEmpty())
    }
    var showDatePicker by remember { mutableStateOf(false) }

    val selectedCategory = yearData.categories.firstOrNull { it.id == selectedCategoryId }
    val isTransfer = selectedCategory?.macroGroup == MacroGroup.TRANSFER
    val selectedAccount = yearData.accounts.firstOrNull { it.id == selectedAccountId }
    val selectedToAccount = yearData.accounts.firstOrNull { it.id == toAccountId }
    val selectedGoal = yearData.goals.firstOrNull { it.id == goalId }

    val draftEntry = TransactionEntry(
        id = initialEntry?.id ?: FinanceRepository.newId("tx"),
        dateIso = dateIso.trim(),
        categoryId = selectedCategoryId,
        amount = amountText.toDoubleOrNull() ?: 0.0,
        accountId = selectedAccountId,
        note = note.trim(),
        toAccountId = if (isTransfer) toAccountId else null,
        goalId = goalId,
    )
    val validation = FinanceEngine.validateTransaction(draftEntry, yearData)

    if (showDatePicker) {
        val initialMillis = runCatching {
            LocalDate.parse(dateIso).atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
        }.getOrNull()
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { millis ->
                            dateIso = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate().toString()
                        }
                        showDatePicker = false
                    },
                ) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            },
        ) {
            DatePicker(state = pickerState)
        }
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (initialEntry == null) "Log Money Movement" else "Edit Log Entry",
                    fontWeight = FontWeight.Bold,
                )
                StatusPill(
                    text = if (validation.isOk) "Check: OK" else validation.message,
                    textColor = if (validation.isOk) FinanceColors.Positive else FinanceColors.Danger,
                    backgroundColor = if (validation.isOk) FinanceColors.PositiveBg else FinanceColors.DangerBg,
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f),
                )
                OutlinedButton(
                    onClick = { showDatePicker = true },
                    modifier = Modifier.padding(top = 8.dp),
                ) {
                    Text("Pick")
                }
            }

            DropdownSelector(
                label = "Category",
                selectedText = selectedCategory?.name ?: "Select category",
                items = yearData.categories,
                itemLabel = { "${it.name} (${it.macroGroup.displayName})" },
                supportingText = selectedCategory?.let { "Macro group: ${it.macroGroup.displayName}" },
                onSelect = { cat ->
                    selectedCategoryId = cat.id
                    if (cat.macroGroup != MacroGroup.TRANSFER) {
                        toAccountId = null
                    } else if (toAccountId == null || toAccountId == selectedAccountId) {
                        toAccountId = yearData.accounts.firstOrNull { it.id != selectedAccountId }?.id
                    }
                },
            )

            OutlinedTextField(
                value = amountText,
                onValueChange = { amountText = it },
                label = { Text("Amount (₹) — always positive") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
            )

            DropdownSelector(
                label = if (isTransfer) "From Account" else "Account",
                selectedText = selectedAccount?.name ?: "Select account",
                items = yearData.accounts,
                itemLabel = { it.name },
                onSelect = { acc ->
                    selectedAccountId = acc.id
                    if (isTransfer && toAccountId == acc.id) {
                        toAccountId = yearData.accounts.firstOrNull { it.id != acc.id }?.id
                    }
                },
            )

            if (isTransfer) {
                DropdownSelector(
                    label = "To Account (transfers only)",
                    selectedText = selectedToAccount?.name ?: "Select destination account",
                    items = yearData.accounts.filter { it.id != selectedAccountId },
                    itemLabel = { it.name },
                    onSelect = { acc -> toAccountId = acc.id },
                )
            }

            if (yearData.goals.isNotEmpty()) {
                val goalOptions = listOf<com.jk.personalfinance.model.Goal?>(null) + yearData.goals
                DropdownSelector(
                    label = "Goal (optional)",
                    selectedText = selectedGoal?.name ?: "None",
                    items = goalOptions,
                    itemLabel = { it?.name ?: "None" },
                    onSelect = { goal -> goalId = goal?.id },
                )
            }

            OutlinedTextField(
                value = note,
                onValueChange = { note = it },
                label = { Text("Note (optional)") },
                modifier = Modifier.fillMaxWidth(),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (initialEntry != null && onDelete != null) {
                    OutlinedButton(
                        onClick = { onDelete(initialEntry.id) },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Delete")
                    }
                }
                Button(
                    onClick = { onSave(draftEntry) },
                    enabled = validation.isOk,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(if (initialEntry == null) "Save Entry" else "Update")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
