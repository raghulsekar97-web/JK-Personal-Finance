package com.jk.personalfinance.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.jk.personalfinance.domain.BudgetComparisonRow
import com.jk.personalfinance.model.monthLabel
import com.jk.personalfinance.ui.FinanceUiState
import com.jk.personalfinance.ui.Formatters
import com.jk.personalfinance.ui.components.BudgetStatusPill
import com.jk.personalfinance.ui.components.SectionCard
import com.jk.personalfinance.ui.theme.FinanceColors

@Composable
fun ReportsScreen(
    uiState: FinanceUiState,
    onSelectMonth: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    var selectedSubTab by remember { mutableIntStateOf(0) }

    Column(modifier = modifier.fillMaxSize()) {
        SecondaryTabRow(selectedTabIndex = selectedSubTab) {
            Tab(
                selected = selectedSubTab == 0,
                onClick = { selectedSubTab = 0 },
                text = { Text("Month View") },
            )
            Tab(
                selected = selectedSubTab == 1,
                onClick = { selectedSubTab = 1 },
                text = { Text("Yearly Matrix") },
            )
        }

        if (selectedSubTab == 0) {
            MonthViewTab(
                uiState = uiState,
                onSelectMonth = onSelectMonth,
            )
        } else {
            YearlyReportTab(uiState = uiState)
        }
    }
}

@Composable
private fun MonthViewTab(
    uiState: FinanceUiState,
    onSelectMonth: (Int) -> Unit,
) {
    val report = uiState.monthReport

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                (1..12).forEach { m ->
                    FilterChip(
                        selected = uiState.selectedMonth == m,
                        onClick = { onSelectMonth(m) },
                        label = { Text(monthLabel(m)) },
                    )
                }
            }
        }

        item {
            SectionCard(
                title = "${monthLabel(report.month)} ${uiState.activeYear} — Macro Summary",
                subtitle = "Variance (+ = good)",
            ) {
                report.macroRows.forEach { row ->
                    ComparisonItemRow(row)
                    HorizontalDivider()
                }
                val net = report.netRow
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = net.label,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "Plan ${Formatters.inr(net.budget)} • Var ${Formatters.inr(net.variance)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Text(
                        text = Formatters.inr(net.actual),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (net.actual >= 0) FinanceColors.Positive else FinanceColors.Danger,
                    )
                }
            }
        }

        item {
            Text(
                text = "Category Breakdown",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
            )
        }

        items(report.categoryRows, key = { it.id }) { row ->
            SectionCard {
                ComparisonItemRow(row)
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun ComparisonItemRow(row: BudgetComparisonRow) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = row.label,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f),
            )
            BudgetStatusPill(row.status)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Budget: ${Formatters.inr(row.budget)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "Actual: ${Formatters.inr(row.actual)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
            )
            val varColor = when {
                row.variance > 0.5 -> FinanceColors.Positive
                row.variance < -0.5 -> FinanceColors.Danger
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            }
            Text(
                text = "Var: ${if (row.variance > 0) "+" else ""}${Formatters.inr(row.variance)}",
                style = MaterialTheme.typography.bodySmall,
                fontWeight = FontWeight.Medium,
                color = varColor,
            )
        }
        row.percentUsed?.let { pct ->
            Text(
                text = "${Formatters.percent(pct)} of budget used",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun YearlyReportTab(uiState: FinanceUiState) {
    var showBudgetMatrix by remember { mutableStateOf(false) }
    val yearly = uiState.yearlyReport
    val hScroll = rememberScrollState()

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            FilterChip(
                selected = !showBudgetMatrix,
                onClick = { showBudgetMatrix = false },
                label = { Text("A. Actual (₹)") },
            )
            FilterChip(
                selected = showBudgetMatrix,
                onClick = { showBudgetMatrix = true },
                label = { Text("B. Budget (₹)") },
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(MaterialTheme.colorScheme.surfaceVariant)
                .padding(vertical = 8.dp, horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Category",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.width(136.dp),
            )
            Row(modifier = Modifier.horizontalScroll(hScroll)) {
                (1..12).forEach { m ->
                    Text(
                        text = monthLabel(m),
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(74.dp),
                    )
                }
                Text(
                    text = "Year Total",
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.End,
                    modifier = Modifier.width(88.dp),
                )
                if (!showBudgetMatrix) {
                    Text(
                        text = "Budget",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(88.dp),
                    )
                    Text(
                        text = "% Used",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.End,
                        modifier = Modifier.width(64.dp),
                    )
                }
            }
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            items(yearly.categoryRows, key = { it.category.id }) { row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp, horizontal = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.width(136.dp).padding(end = 6.dp)) {
                        Text(
                            text = row.category.name,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = row.category.macroGroup.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                        )
                    }
                    Row(modifier = Modifier.horizontalScroll(hScroll)) {
                        val values = if (showBudgetMatrix) row.monthlyBudgets else row.monthlyActuals
                        values.forEach { v ->
                            Text(
                                text = if (v == 0.0) "0" else Formatters.inr(v, false),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(74.dp),
                            )
                        }
                        Text(
                            text = Formatters.inr(if (showBudgetMatrix) row.yearBudget else row.yearActual, false),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.End,
                            modifier = Modifier.width(88.dp),
                        )
                        if (!showBudgetMatrix) {
                            Text(
                                text = Formatters.inr(row.yearBudget, false),
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(88.dp),
                            )
                            Text(
                                text = row.percentUsed?.let { Formatters.percent(it, 0) } ?: "—",
                                style = MaterialTheme.typography.bodySmall,
                                textAlign = TextAlign.End,
                                modifier = Modifier.width(64.dp),
                            )
                        }
                    }
                }
                HorizontalDivider()
            }
            item { Spacer(modifier = Modifier.height(72.dp)) }
        }
    }
}
