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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.jk.personalfinance.data.FinanceRepository
import com.jk.personalfinance.model.Goal
import com.jk.personalfinance.model.monthLabel
import com.jk.personalfinance.ui.FinanceUiState
import com.jk.personalfinance.ui.Formatters
import com.jk.personalfinance.ui.components.DropdownSelector
import com.jk.personalfinance.ui.components.SectionCard
import com.jk.personalfinance.ui.components.StatusPill
import com.jk.personalfinance.ui.theme.FinanceColors

@Composable
fun GoalsScreen(
    uiState: FinanceUiState,
    onUpsertGoal: (Goal) -> Unit,
    onDeleteGoal: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val report = uiState.goalsReport
    var editingGoal by remember { mutableStateOf<Goal?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }

    if (showCreateDialog || editingGoal != null) {
        GoalEditDialog(
            initial = editingGoal,
            onDismiss = {
                showCreateDialog = false
                editingGoal = null
            },
            onSave = { goal ->
                onUpsertGoal(goal)
                showCreateDialog = false
                editingGoal = null
            },
            onDelete = editingGoal?.let { g ->
                {
                    onDeleteGoal(g.id)
                    editingGoal = null
                }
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
                title = "Sinking Funds & Goals",
                subtitle = "'Saved in ${uiState.activeYear}' updates automatically from Log rows linked to each goal.",
                headerAction = {
                    Button(onClick = { showCreateDialog = true }) {
                        Text("+ Goal")
                    }
                },
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text("Total target: ${Formatters.inr(report.totalTarget)}", style = MaterialTheme.typography.bodySmall)
                    Text(
                        text = "${Formatters.inr(report.totalFunded)} (${Formatters.percent(report.overallPercentFunded)})",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
                LinearProgressIndicator(
                    progress = { report.overallPercentFunded.toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
            }
        }

        items(report.items, key = { it.goal.id }) { item ->
            SectionCard(
                title = item.goal.name,
                subtitle = "Target: ${Formatters.inr(item.goal.targetCost)} by ${monthLabel(item.goal.targetMonth)}",
                headerAction = {
                    StatusPill(
                        text = if (item.isCompleted) "Completed" else "In progress",
                        textColor = if (item.isCompleted) FinanceColors.Positive else FinanceColors.Info,
                        backgroundColor = if (item.isCompleted) FinanceColors.PositiveBg else FinanceColors.InfoBg,
                    )
                },
                modifier = Modifier.clickable { editingGoal = item.goal },
            ) {
                LinearProgressIndicator(
                    progress = { item.percentFunded.toFloat().coerceIn(0f, 1f) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    color = if (item.isCompleted) FinanceColors.Positive else MaterialTheme.colorScheme.primary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Start ${Formatters.inr(item.goal.startingBalance)} + Saved ${Formatters.inr(item.savedInYear)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = Formatters.percent(item.percentFunded),
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Gap: ${Formatters.inr(item.remainingGap)}",
                        style = MaterialTheme.typography.bodySmall,
                        fontWeight = FontWeight.Medium,
                    )
                    Text(
                        text = "Needed/mo: ${Formatters.inr(item.neededPerMonth)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = FinanceColors.Investment,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun GoalEditDialog(
    initial: Goal?,
    onDismiss: () -> Unit,
    onSave: (Goal) -> Unit,
    onDelete: (() -> Unit)?,
) {
    var name by remember(initial) { mutableStateOf(initial?.name.orEmpty()) }
    var targetCost by remember(initial) { mutableStateOf(initial?.targetCost?.toLong()?.toString().orEmpty()) }
    var targetMonth by remember(initial) { mutableIntStateOf(initial?.targetMonth ?: 12) }
    var startingBalance by remember(initial) { mutableStateOf(initial?.startingBalance?.toLong()?.toString() ?: "0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "Add Goal" else "Edit Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                OutlinedTextField(
                    value = targetCost,
                    onValueChange = { targetCost = it },
                    label = { Text("Target cost (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                DropdownSelector(
                    label = "Target month",
                    selectedText = monthLabel(targetMonth),
                    items = (1..12).toList(),
                    itemLabel = { monthLabel(it) },
                    onSelect = { targetMonth = it },
                )
                OutlinedTextField(
                    value = startingBalance,
                    onValueChange = { startingBalance = it },
                    label = { Text("Starting balance (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                )
                if (onDelete != null) {
                    OutlinedButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                        Text("Delete Goal")
                    }
                }
            }
        },
        confirmButton = {
            val targetVal = targetCost.toDoubleOrNull()
            TextButton(
                enabled = name.isNotBlank() && targetVal != null && targetVal > 0.0,
                onClick = {
                    onSave(
                        Goal(
                            id = initial?.id ?: FinanceRepository.newId("goal"),
                            name = name.trim(),
                            targetCost = targetVal ?: 0.0,
                            targetMonth = targetMonth,
                            startingBalance = startingBalance.toDoubleOrNull() ?: 0.0,
                        ),
                    )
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
