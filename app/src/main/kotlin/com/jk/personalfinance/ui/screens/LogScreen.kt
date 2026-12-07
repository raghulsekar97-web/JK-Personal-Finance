package com.jk.personalfinance.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jk.personalfinance.domain.FinanceEngine
import com.jk.personalfinance.model.MacroGroup
import com.jk.personalfinance.model.TransactionEntry
import com.jk.personalfinance.model.monthLabel
import com.jk.personalfinance.ui.FinanceUiState
import com.jk.personalfinance.ui.Formatters
import com.jk.personalfinance.ui.components.StatusPill
import com.jk.personalfinance.ui.components.macroColors
import com.jk.personalfinance.ui.theme.FinanceColors

@Composable
fun LogScreen(
    uiState: FinanceUiState,
    showOnlyIssuesInitial: Boolean,
    onEditTransaction: (TransactionEntry) -> Unit,
    modifier: Modifier = Modifier,
) {
    val data = uiState.yearData
    val categoryMap = remember(data.categories) { data.categories.associateBy { it.id } }
    val accountMap = remember(data.accounts) { data.accounts.associateBy { it.id } }
    val goalMap = remember(data.goals) { data.goals.associateBy { it.id } }

    var searchQuery by remember { mutableStateOf("") }
    var monthFilter by remember { mutableStateOf<Int?>(null) }
    var macroFilter by remember { mutableStateOf<MacroGroup?>(null) }
    var onlyIssues by remember(showOnlyIssuesInitial) { mutableStateOf(showOnlyIssuesInitial) }

    val filtered = remember(data, searchQuery, monthFilter, macroFilter, onlyIssues) {
        data.transactions
            .sortedByDescending { it.dateIso }
            .filter { tx ->
                val validation = FinanceEngine.validateTransaction(tx, data)
                val cat = categoryMap[tx.categoryId]
                val acc = accountMap[tx.accountId]
                val toAcc = tx.toAccountId?.let { accountMap[it] }
                val goal = tx.goalId?.let { goalMap[it] }

                val matchesMonth = monthFilter == null || validation.parsedDate?.monthValue == monthFilter
                val matchesMacro = macroFilter == null || cat?.macroGroup == macroFilter
                val matchesIssue = !onlyIssues || !validation.isOk
                val q = searchQuery.trim().lowercase()
                val matchesQuery = q.isEmpty() ||
                    cat?.name?.lowercase()?.contains(q) == true ||
                    acc?.name?.lowercase()?.contains(q) == true ||
                    toAcc?.name?.lowercase()?.contains(q) == true ||
                    goal?.name?.lowercase()?.contains(q) == true ||
                    tx.note.lowercase().contains(q) ||
                    tx.dateIso.contains(q)

                matchesMonth && matchesMacro && matchesIssue && matchesQuery
            }
    }

    Column(modifier = modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search category, note, account, goal...") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp),
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (uiState.dashboard.rowsNeedingAttention > 0 || onlyIssues) {
                FilterChip(
                    selected = onlyIssues,
                    onClick = { onlyIssues = !onlyIssues },
                    label = { Text("Needs attention (${uiState.dashboard.rowsNeedingAttention})") },
                )
            }
            FilterChip(
                selected = monthFilter == null,
                onClick = { monthFilter = null },
                label = { Text("All months") },
            )
            (1..12).forEach { m ->
                FilterChip(
                    selected = monthFilter == m,
                    onClick = { monthFilter = if (monthFilter == m) null else m },
                    label = { Text(monthLabel(m)) },
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 2.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = macroFilter == null,
                onClick = { macroFilter = null },
                label = { Text("All groups") },
            )
            MacroGroup.entries.forEach { group ->
                FilterChip(
                    selected = macroFilter == group,
                    onClick = { macroFilter = if (macroFilter == group) null else group },
                    label = { Text(group.displayName) },
                )
            }
        }

        Text(
            text = "${filtered.size} entries shown",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            items(filtered, key = { it.id }) { tx ->
                val validation = FinanceEngine.validateTransaction(tx, data)
                val cat = categoryMap[tx.categoryId]
                val accName = accountMap[tx.accountId]?.name ?: "?"
                val toAccName = tx.toAccountId?.let { accountMap[it]?.name }
                val goalName = tx.goalId?.let { goalMap[it]?.name }

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onEditTransaction(tx) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f).padding(end = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = cat?.name ?: "Unknown category",
                                    style = MaterialTheme.typography.bodyLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = tx.dateIso,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                Text("•", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = if (toAccName != null) "$accName → $toAccName" else accName,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                if (cat != null) {
                                    val (fg, bg) = macroColors(cat.macroGroup)
                                    StatusPill(cat.macroGroup.displayName, fg, bg)
                                }
                                if (!goalName.isNullOrBlank()) {
                                    StatusPill(goalName, FinanceColors.Investment, FinanceColors.InvestmentBg)
                                }
                                if (!validation.isOk) {
                                    StatusPill(validation.message, FinanceColors.Danger, FinanceColors.DangerBg)
                                }
                            }
                            if (tx.note.isNotBlank()) {
                                Text(
                                    text = tx.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }

                        val amountColor = when (cat?.macroGroup) {
                            MacroGroup.INCOME, MacroGroup.MONEY_RECOVERED -> FinanceColors.Positive
                            MacroGroup.INVESTMENT -> FinanceColors.Investment
                            MacroGroup.TRANSFER -> FinanceColors.Transfer
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        val prefix = when (cat?.macroGroup) {
                            MacroGroup.INCOME, MacroGroup.MONEY_RECOVERED -> "+"
                            MacroGroup.TRANSFER -> ""
                            else -> "-"
                        }
                        Text(
                            text = "$prefix${Formatters.inr(tx.amount)}",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = amountColor,
                        )
                    }
                }
            }
            item { Spacer(modifier = Modifier.height(76.dp)) }
        }
    }
}
