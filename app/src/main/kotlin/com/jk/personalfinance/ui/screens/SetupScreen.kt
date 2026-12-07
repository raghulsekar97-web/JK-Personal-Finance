package com.jk.personalfinance.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jk.personalfinance.data.FinanceRepository
import com.jk.personalfinance.model.Account
import com.jk.personalfinance.model.Category
import com.jk.personalfinance.model.MacroGroup
import com.jk.personalfinance.model.monthLabel
import com.jk.personalfinance.ui.FinanceUiState
import com.jk.personalfinance.ui.Formatters
import com.jk.personalfinance.ui.components.DropdownSelector
import com.jk.personalfinance.ui.components.SectionCard

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SetupScreen(
    uiState: FinanceUiState,
    onBack: () -> Unit,
    onSwitchYear: (Int) -> Unit,
    onUpdateBasics: (Double, Double) -> Unit,
    onUpsertAccount: (Account) -> Unit,
    onUpsertCategory: (Category) -> Unit,
    onDeleteCategory: (String) -> Unit,
    onExportCsv: () -> Unit,
    onImportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onImportJson: () -> Unit,
    onClearTransactions: () -> Unit,
    onLoadDemo2027: () -> Unit,
) {
    val data = uiState.yearData
    var receivablesText by remember(data.year, data.openingReceivables) {
        mutableStateOf(data.openingReceivables.toString())
    }
    var targetPctText by remember(data.year, data.targetSavingsRate) {
        mutableStateOf((data.targetSavingsRate * 100.0).toInt().toString())
    }

    var editingAccount by remember { mutableStateOf<Account?>(null) }
    var creatingAccount by remember { mutableStateOf(false) }
    var editingCategory by remember { mutableStateOf<Category?>(null) }
    var creatingCategory by remember { mutableStateOf(false) }
    var confirmAction by remember { mutableStateOf<String?>(null) }
    var showAddYearDialog by remember { mutableStateOf(false) }

    if (creatingAccount || editingAccount != null) {
        AccountEditDialog(
            initial = editingAccount,
            onDismiss = {
                creatingAccount = false
                editingAccount = null
            },
            onSave = { acc ->
                onUpsertAccount(acc)
                creatingAccount = false
                editingAccount = null
            },
        )
    }

    if (creatingCategory || editingCategory != null) {
        CategoryEditDialog(
            initial = editingCategory,
            canDelete = editingCategory != null && data.transactions.none { it.categoryId == editingCategory?.id },
            onDismiss = {
                creatingCategory = false
                editingCategory = null
            },
            onSave = { cat ->
                onUpsertCategory(cat)
                creatingCategory = false
                editingCategory = null
            },
            onDelete = editingCategory?.let { cat ->
                {
                    onDeleteCategory(cat.id)
                    editingCategory = null
                }
            },
        )
    }

    if (showAddYearDialog) {
        var newYearText by remember { mutableStateOf((uiState.activeYear + 1).toString()) }
        AlertDialog(
            onDismissRequest = { showAddYearDialog = false },
            title = { Text("Create / Switch Year") },
            text = {
                OutlinedTextField(
                    value = newYearText,
                    onValueChange = { newYearText = it },
                    label = { Text("Year (e.g. 2026, 2027, 2028)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                )
            },
            confirmButton = {
                val yr = newYearText.toIntOrNull()
                TextButton(
                    enabled = yr != null && yr in 2000..2100,
                    onClick = {
                        if (yr != null) onSwitchYear(yr)
                        showAddYearDialog = false
                    },
                ) { Text("Open") }
            },
            dismissButton = {
                TextButton(onClick = { showAddYearDialog = false }) { Text("Cancel") }
            },
        )
    }

    if (confirmAction != null) {
        val isClear = confirmAction == "clear"
        AlertDialog(
            onDismissRequest = { confirmAction = null },
            title = { Text(if (isClear) "Clear All Transactions?" else "Load 2027 Demo Data?") },
            text = {
                Text(
                    if (isClear) {
                        "This removes all Log entries and month-end actual closings for ${uiState.activeYear}, keeping your Accounts and Category budgets."
                    } else {
                        "This resets the 2027 workbook to the original Google Sheet demo data."
                    },
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (isClear) onClearTransactions() else onLoadDemo2027()
                        confirmAction = null
                    },
                ) { Text("Confirm") }
            },
            dismissButton = {
                TextButton(onClick = { confirmAction = null }) { Text("Cancel") }
            },
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Setup & Data (${uiState.activeYear})") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                SectionCard(title = "Active Year") {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        uiState.availableYears.forEach { yr ->
                            FilterChip(
                                selected = yr == uiState.activeYear,
                                onClick = { onSwitchYear(yr) },
                                label = { Text(yr.toString()) },
                            )
                        }
                        OutlinedButton(onClick = { showAddYearDialog = true }) {
                            Text("+ Year")
                        }
                    }
                }
            }

            item {
                SectionCard(
                    title = "1-Jan Opening Settings",
                    subtitle = "Receivables carry-over & savings rate target",
                ) {
                    OutlinedTextField(
                        value = receivablesText,
                        onValueChange = { receivablesText = it },
                        label = { Text("Receivables pending on 1-Jan (₹)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = targetPctText,
                        onValueChange = { targetPctText = it },
                        label = { Text("Target % of income saved & invested") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            val rec = receivablesText.toDoubleOrNull() ?: data.openingReceivables
                            val rate = (targetPctText.toDoubleOrNull() ?: 50.0) / 100.0
                            onUpdateBasics(rec, rate)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Save Opening Settings")
                    }
                }
            }

            item {
                SectionCard(
                    title = "Accounts (1-Jan Opening Balances)",
                    headerAction = {
                        TextButton(onClick = { creatingAccount = true }) { Text("+ Add") }
                    },
                ) {
                    data.accounts.forEach { acc ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { editingAccount = acc }
                                .padding(vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(acc.name, fontWeight = FontWeight.Medium)
                            Text(
                                text = Formatters.inr(acc.openingBalance),
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.SemiBold,
                            )
                        }
                    }
                }
            }

            item {
                SectionCard(
                    title = "Google Sheets CSV & JSON Backup",
                    subtitle = "Export or import Log CSV matching your Google Sheet columns, or back up the entire workbook.",
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = onExportCsv, modifier = Modifier.weight(1f)) {
                            Text("Export Log CSV")
                        }
                        OutlinedButton(onClick = onImportCsv, modifier = Modifier.weight(1f)) {
                            Text("Import Log CSV")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(onClick = onExportJson, modifier = Modifier.weight(1f)) {
                            Text("Backup JSON")
                        }
                        OutlinedButton(onClick = onImportJson, modifier = Modifier.weight(1f)) {
                            Text("Restore JSON")
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { confirmAction = "clear" },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Clear Log Rows")
                        }
                        OutlinedButton(
                            onClick = { confirmAction = "demo" },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("Load 2027 Demo")
                        }
                    }
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Categories & Budgets (${data.categories.size})",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Button(onClick = { creatingCategory = true }) {
                        Text("+ Category")
                    }
                }
            }

            items(data.categories, key = { it.id }) { cat ->
                SectionCard(
                    modifier = Modifier.clickable { editingCategory = cat },
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(cat.name, fontWeight = FontWeight.SemiBold)
                            Text(
                                text = buildString {
                                    append(cat.macroGroup.displayName)
                                    if (cat.yearlyLumpSum > 0) {
                                        append(" • Lump ${Formatters.inr(cat.yearlyLumpSum, false)} ")
                                        append(cat.lumpMonth?.let { "(${monthLabel(it)})" } ?: "(evenly)")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = "${Formatters.inr(cat.monthlyAmount, false)}/mo",
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = "Yr: ${Formatters.inr(cat.yearlyTotal, false)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            item { Spacer(modifier = Modifier.height(32.dp)) }
        }
    }
}

@Composable
private fun AccountEditDialog(
    initial: Account?,
    onDismiss: () -> Unit,
    onSave: (Account) -> Unit,
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var opening by remember(initial) { mutableStateOf(initial?.openingBalance?.toString() ?: "0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Account" else "Edit Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account name") },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = opening,
                    onValueChange = { opening = it },
                    label = { Text("1-Jan Opening Balance (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        Account(
                            id = initial?.id ?: FinanceRepository.newId("acc"),
                            name = name.trim(),
                            openingBalance = opening.toDoubleOrNull() ?: 0.0,
                        ),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun CategoryEditDialog(
    initial: Category?,
    canDelete: Boolean,
    onDismiss: () -> Unit,
    onSave: (Category) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var macroGroup by remember(initial) { mutableStateOf(initial?.macroGroup ?: MacroGroup.NEEDS) }
    var monthly by remember(initial) { mutableStateOf(initial?.monthlyAmount?.toLong()?.toString() ?: "0") }
    var lump by remember(initial) { mutableStateOf(initial?.yearlyLumpSum?.toLong()?.toString() ?: "0") }
    var lumpMonth by remember(initial) { mutableStateOf(initial?.lumpMonth) }
    var notes by remember(initial) { mutableStateOf(initial?.notes.orEmpty()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "New Category" else "Edit Category") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Category name") },
                    singleLine = true,
                )
                DropdownSelector(
                    label = "Macro group",
                    selectedText = macroGroup.displayName,
                    items = if (initial != null && initial.macroGroup !in FinanceRepository.USER_CREATABLE_GROUPS) {
                        listOf(initial.macroGroup)
                    } else {
                        FinanceRepository.USER_CREATABLE_GROUPS
                    },
                    itemLabel = { it.displayName },
                    onSelect = { macroGroup = it },
                )
                OutlinedTextField(
                    value = monthly,
                    onValueChange = { monthly = it },
                    label = { Text("Monthly amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                OutlinedTextField(
                    value = lump,
                    onValueChange = { lump = it },
                    label = { Text("Yearly lump sum (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                )
                val monthItems = listOf<Int?>(null) + (1..12).toList()
                DropdownSelector(
                    label = "Lump month",
                    selectedText = lumpMonth?.let { monthLabel(it) } ?: "Spread evenly",
                    items = monthItems,
                    itemLabel = { it?.let { m -> monthLabel(m) } ?: "Spread evenly" },
                    onSelect = { lumpMonth = it },
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes") },
                )
                if (canDelete && onDelete != null) {
                    OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                        Text("Delete Unused Category")
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        Category(
                            id = initial?.id ?: FinanceRepository.newId("cat"),
                            name = name.trim(),
                            macroGroup = macroGroup,
                            monthlyAmount = monthly.toDoubleOrNull() ?: 0.0,
                            yearlyLumpSum = lump.toDoubleOrNull() ?: 0.0,
                            lumpMonth = lumpMonth,
                            notes = notes.trim(),
                        ),
                    )
                },
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
