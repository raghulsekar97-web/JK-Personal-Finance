package com.jk.personalfinance.ui.screens

import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.jk.personalfinance.domain.MonthlySeriesPoint
import com.jk.personalfinance.model.monthLabel
import com.jk.personalfinance.ui.FinanceUiState
import com.jk.personalfinance.ui.Formatters
import com.jk.personalfinance.ui.components.KpiCard
import com.jk.personalfinance.ui.components.SectionCard
import com.jk.personalfinance.ui.components.StatusPill
import com.jk.personalfinance.ui.theme.FinanceColors
import kotlin.math.max

@Composable
fun DashboardScreen(
    uiState: FinanceUiState,
    onOpenAttentionRows: () -> Unit,
    onOpenGoals: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val dash = uiState.dashboard
    val goals = uiState.goalsReport
    val throughLabel = if (dash.dataThroughMonth > 0) {
        "${monthLabel(dash.dataThroughMonth)} ${uiState.activeYear}"
    } else {
        "No entries yet"
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Data through: $throughLabel",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val attentionOk = dash.rowsNeedingAttention == 0
                StatusPill(
                    text = if (attentionOk) "Log: 0 issues" else "${dash.rowsNeedingAttention} log issues",
                    textColor = if (attentionOk) FinanceColors.Positive else FinanceColors.Danger,
                    backgroundColor = if (attentionOk) FinanceColors.PositiveBg else FinanceColors.DangerBg,
                    modifier = if (!attentionOk) Modifier.clickable(onClick = onOpenAttentionRows) else Modifier,
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KpiCard(
                    title = "INCOME (YTD)",
                    value = Formatters.inr(dash.incomeYtd),
                    subtitle = "Plan: ${Formatters.inr(dash.incomePlanToDate, false)}",
                    accentColor = FinanceColors.Positive,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    title = "SPENDING (YTD)",
                    value = Formatters.inr(dash.spendingYtd),
                    subtitle = "Plan: ${Formatters.inr(dash.spendingPlanToDate, false)}",
                    accentColor = FinanceColors.Danger,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KpiCard(
                    title = "INVESTED (YTD)",
                    value = Formatters.inr(dash.investedYtd),
                    subtitle = "Plan: ${Formatters.inr(dash.investedPlanToDate, false)}",
                    accentColor = FinanceColors.Investment,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    title = "SAVED & INVESTED %",
                    value = Formatters.percent(dash.savedAndInvestedRate),
                    subtitle = "Target: ${Formatters.percent(dash.targetSavingsRate, 0)}",
                    accentColor = if (dash.savedAndInvestedRate >= dash.targetSavingsRate) {
                        FinanceColors.Positive
                    } else {
                        FinanceColors.Warning
                    },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KpiCard(
                    title = "LIQUID BALANCE",
                    value = Formatters.inr(dash.liquidBalance),
                    subtitle = "${Formatters.number(dash.monthsCovered, 1)} months covered",
                    accentColor = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                )
                KpiCard(
                    title = "RECEIVABLES PENDING",
                    value = Formatters.inr(dash.receivablesPending),
                    subtitle = "Money others owe you",
                    accentColor = FinanceColors.Info,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        item {
            SectionCard(
                title = "50 / 30 / 20 Check",
                subtitle = "% of income (Actual YTD vs Yearly Plan)",
            ) {
                dash.ruleChecks.forEach { row ->
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${row.macroGroup.displayName} (${row.guideLabel})",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "${Formatters.percent(row.actualPercentOfIncome)} / Plan ${Formatters.percent(row.plannedPercentOfIncome)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                                StatusPill(
                                    text = if (row.isOk) "OK" else "Check",
                                    textColor = if (row.isOk) FinanceColors.Positive else FinanceColors.Danger,
                                    backgroundColor = if (row.isOk) FinanceColors.PositiveBg else FinanceColors.DangerBg,
                                )
                            }
                        }
                        LinearProgressIndicator(
                            progress = { row.actualPercentOfIncome.toFloat().coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(4.dp)),
                            color = if (row.isOk) MaterialTheme.colorScheme.primary else FinanceColors.Danger,
                            trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        )
                    }
                }
            }
        }

        item {
            SectionCard(
                title = "Monthly Cash Flow Trend",
                subtitle = "Income vs Spending vs Invested (${uiState.activeYear})",
            ) {
                MonthlyTrendChart(
                    points = uiState.yearlyReport.monthlySeries,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    LegendDot("Income", FinanceColors.Positive)
                    LegendDot("Spending", FinanceColors.Danger)
                    LegendDot("Invested", FinanceColors.Investment)
                }
            }
        }

        item {
            SectionCard(
                title = "Budget Health Check",
                subtitle = "Your yearly monthly-average plan",
            ) {
                HealthMetricRow("Planned monthly income (avg)", Formatters.inr(dash.plannedMonthlyIncomeAvg))
                HealthMetricRow("Planned monthly outflow (avg)", Formatters.inr(dash.plannedMonthlyOutflowAvg))
                HorizontalDivider()
                HealthMetricRow(
                    label = "Planned monthly surplus / (gap)",
                    value = Formatters.inr(dash.plannedMonthlySurplusOrGap),
                    valueColor = if (dash.plannedMonthlySurplusOrGap >= 0) FinanceColors.Positive else FinanceColors.Warning,
                )
                if (dash.plannedMonthlySurplusOrGap < 0) {
                    Text(
                        text = "Gap must come from windfalls, bonuses, or existing savings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        if (goals.items.isNotEmpty()) {
            item {
                SectionCard(
                    title = "Goals Snapshot",
                    subtitle = "${Formatters.inr(goals.totalFunded)} of ${Formatters.inr(goals.totalTarget)} funded",
                    headerAction = {
                        Text(
                            text = Formatters.percent(goals.overallPercentFunded),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable(onClick = onOpenGoals),
                        )
                    },
                ) {
                    LinearProgressIndicator(
                        progress = { goals.overallPercentFunded.toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                }
            }
        }

        item { Spacer(modifier = Modifier.height(72.dp)) }
    }
}

@Composable
private fun HealthMetricRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = valueColor,
        )
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Canvas(modifier = Modifier.height(10.dp).width(10.dp)) {
            drawCircle(color = color)
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}

@Composable
private fun MonthlyTrendChart(
    points: List<MonthlySeriesPoint>,
    modifier: Modifier = Modifier,
) {
    val maxVal = max(
        1.0,
        points.maxOfOrNull { max(it.income, max(it.spending, it.invested)) } ?: 1.0,
    )
    val gridColor = MaterialTheme.colorScheme.outlineVariant

    Column(modifier = modifier) {
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val h = size.height
                val w = size.width
                val slotWidth = w / 12f
                val barWidth = (slotWidth * 0.22f).coerceAtLeast(3f)

                for (step in 1..3) {
                    val y = h * (1f - step / 3f)
                    drawLine(
                        color = gridColor.copy(alpha = 0.5f),
                        start = Offset(0f, y),
                        end = Offset(w, y),
                        strokeWidth = 1f,
                    )
                }

                points.forEachIndexed { idx, pt ->
                    val startX = idx * slotWidth + slotWidth * 0.12f
                    val values = listOf(
                        pt.income to FinanceColors.Positive,
                        pt.spending to FinanceColors.Danger,
                        pt.invested to FinanceColors.Investment,
                    )
                    values.forEachIndexed { barIdx, (value, color) ->
                        val ratio = (value / maxVal).toFloat().coerceIn(0f, 1f)
                        val barH = ratio * (h - 6f)
                        if (barH > 0.5f) {
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(startX + barIdx * (barWidth + 2f), h - barH),
                                size = Size(barWidth, barH),
                                cornerRadius = CornerRadius(3f, 3f),
                            )
                        }
                    }
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            (1..12).forEach { m ->
                Text(
                    text = monthLabel(m).take(1),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
