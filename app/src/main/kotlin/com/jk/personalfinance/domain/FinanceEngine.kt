package com.jk.personalfinance.domain

import com.jk.personalfinance.model.Account
import com.jk.personalfinance.model.Category
import com.jk.personalfinance.model.FinanceYearData
import com.jk.personalfinance.model.Goal
import com.jk.personalfinance.model.MacroGroup
import com.jk.personalfinance.model.TransactionEntry
import java.time.LocalDate
import kotlin.math.max

data class TransactionValidation(
    val isOk: Boolean,
    val message: String,
    val parsedDate: LocalDate?,
    val category: Category?,
)

enum class BudgetStatus(val label: String) {
    NONE("—"),
    MET("Met"),
    SHORT("Short"),
    EXTRA("Extra"),
    ON_TARGET("On target"),
    BELOW_TARGET("Below target"),
    ON_BUDGET("On budget"),
    OVER("Over"),
    WATCH("Watch"),
    ON_TRACK("On track"),
    UNBUDGETED("Unbudgeted"),
}

data class BudgetComparisonRow(
    val id: String,
    val label: String,
    val macroGroup: MacroGroup?,
    val budget: Double,
    val actual: Double,
    val variance: Double,
    val percentUsed: Double?,
    val status: BudgetStatus,
)

data class MonthReport(
    val month: Int,
    val macroRows: List<BudgetComparisonRow>,
    val netRow: BudgetComparisonRow,
    val categoryRows: List<BudgetComparisonRow>,
)

data class YearlyCategoryRow(
    val category: Category,
    val monthlyActuals: List<Double>,
    val monthlyBudgets: List<Double>,
    val yearActual: Double,
    val yearBudget: Double,
    val percentUsed: Double?,
)

data class MonthlySeriesPoint(
    val month: Int,
    val income: Double,
    val spending: Double,
    val invested: Double,
    val netLiquidChange: Double,
    val savedInvestedRate: Double?,
    val closingLiquid: Double,
)

data class YearlyReport(
    val categoryRows: List<YearlyCategoryRow>,
    val macroMonthlyActuals: Map<MacroGroup, List<Double>>,
    val macroMonthlyBudgets: Map<MacroGroup, List<Double>>,
    val monthlySeries: List<MonthlySeriesPoint>,
)

data class AccountMonthCell(
    val account: Account,
    val opening: Double,
    val inflow: Double,
    val outflow: Double,
    val calculatedClosing: Double,
    val actualClosing: Double?,
    val carriedForward: Double,
)

data class AccountMonthRow(
    val month: Int,
    val cells: List<AccountMonthCell>,
    val totalCalculatedClosing: Double,
    val totalActualClosing: Double?,
    val difference: Double?,
    val totalCarriedForward: Double,
)

data class AccountYearTotals(
    val account: Account,
    val totalInflow: Double,
    val totalOutflow: Double,
)

data class AccountsReconciliationReport(
    val months: List<AccountMonthRow>,
    val yearTotals: List<AccountYearTotals>,
)

data class GoalProgress(
    val goal: Goal,
    val savedInYear: Double,
    val totalFunded: Double,
    val remainingGap: Double,
    val percentFunded: Double,
    val neededPerMonth: Double,
    val isCompleted: Boolean,
)

data class GoalsReport(
    val totalTarget: Double,
    val totalFunded: Double,
    val overallPercentFunded: Double,
    val items: List<GoalProgress>,
)

data class RuleCheckRow(
    val macroGroup: MacroGroup,
    val actualPercentOfIncome: Double,
    val plannedPercentOfIncome: Double,
    val guideLabel: String,
    val isOk: Boolean,
)

data class DashboardSummary(
    val dataThroughMonth: Int,
    val rowsNeedingAttention: Int,
    val incomeYtd: Double,
    val incomePlanToDate: Double,
    val spendingYtd: Double,
    val spendingPlanToDate: Double,
    val investedYtd: Double,
    val investedPlanToDate: Double,
    val savedAndInvestedRate: Double,
    val targetSavingsRate: Double,
    val liquidBalance: Double,
    val monthsCovered: Double,
    val receivablesPending: Double,
    val plannedMonthlyIncomeAvg: Double,
    val plannedMonthlyOutflowAvg: Double,
    val plannedMonthlySurplusOrGap: Double,
    val ruleChecks: List<RuleCheckRow>,
)

object FinanceEngine {
    private val REPORT_MACRO_ORDER = listOf(
        MacroGroup.INCOME,
        MacroGroup.NEEDS,
        MacroGroup.WANTS,
        MacroGroup.DEBT_SERVICING,
        MacroGroup.INVESTMENT,
        MacroGroup.OTHERS,
    )

    fun validateTransaction(
        entry: TransactionEntry,
        data: FinanceYearData,
    ): TransactionValidation {
        val accountIds = data.accounts.map { it.id }.toSet()
        val category = data.categories.firstOrNull { it.id == entry.categoryId }
        val parsedDate = runCatching { LocalDate.parse(entry.dateIso) }.getOrNull()

        val error = when {
            parsedDate == null -> "Invalid date"
            parsedDate.year != data.year -> "Date year (${parsedDate.year}) != ${data.year}"
            category == null -> "Pick a valid category"
            entry.amount <= 0.0 -> "Amount must be > 0"
            entry.accountId !in accountIds -> "Pick a valid account"
            category.macroGroup == MacroGroup.TRANSFER -> when {
                entry.toAccountId.isNullOrBlank() || entry.toAccountId !in accountIds ->
                    "Pick 'To account' for transfer"
                entry.toAccountId == entry.accountId ->
                    "Transfer 'To account' must differ"
                else -> null
            }
            !entry.toAccountId.isNullOrBlank() -> "'To account' is for transfers only"
            !entry.goalId.isNullOrBlank() && data.goals.none { it.id == entry.goalId } ->
                "Unknown goal selected"
            else -> null
        }

        return TransactionValidation(
            isOk = error == null,
            message = error ?: "OK",
            parsedDate = parsedDate,
            category = category,
        )
    }

    fun lastMonthWithData(data: FinanceYearData): Int {
        var maxMonth = 0
        for (tx in data.transactions) {
            val validation = validateTransaction(tx, data)
            val month = validation.parsedDate?.monthValue ?: continue
            if (validation.parsedDate.year == data.year && month > maxMonth) {
                maxMonth = month
            }
        }
        return maxMonth
    }

    fun computeMonthReport(data: FinanceYearData, month: Int): MonthReport {
        val categoryMap = data.categories.associateBy { it.id }
        val monthTxs = transactionsForMonth(data, month)

        val actualByCategory = mutableMapOf<String, Double>()
        val actualByMacro = mutableMapOf<MacroGroup, Double>()

        for (tx in monthTxs) {
            val cat = categoryMap[tx.categoryId] ?: continue
            actualByCategory[cat.id] = (actualByCategory[cat.id] ?: 0.0) + tx.amount
            actualByMacro[cat.macroGroup] = (actualByMacro[cat.macroGroup] ?: 0.0) + tx.amount
        }

        val macroRows = REPORT_MACRO_ORDER.map { group ->
            val budget = data.categories
                .filter { it.macroGroup == group }
                .sumOf { it.budgetForMonth(month) }
            val actual = actualByMacro[group] ?: 0.0
            buildComparisonRow(
                id = group.name,
                label = group.displayName,
                macroGroup = group,
                budget = budget,
                actual = actual,
            )
        }

        val budgetIncome = macroRows.first { it.macroGroup == MacroGroup.INCOME }.budget
        val budgetOutflows = macroRows
            .filter { it.macroGroup != MacroGroup.INCOME }
            .sumOf { it.budget }
        val actualIncome = macroRows.first { it.macroGroup == MacroGroup.INCOME }.actual
        val actualOutflows = macroRows
            .filter { it.macroGroup != MacroGroup.INCOME }
            .sumOf { it.actual }

        val netBudget = budgetIncome - budgetOutflows
        val netActual = actualIncome - actualOutflows
        val netRow = BudgetComparisonRow(
            id = "NET",
            label = "Net (income – all outflows)",
            macroGroup = null,
            budget = netBudget,
            actual = netActual,
            variance = netActual - netBudget,
            percentUsed = null,
            status = if (netActual >= netBudget) BudgetStatus.ON_TRACK else BudgetStatus.WATCH,
        )

        val categoryRows = data.categories.map { category ->
            buildComparisonRow(
                id = category.id,
                label = category.name,
                macroGroup = category.macroGroup,
                budget = category.budgetForMonth(month),
                actual = actualByCategory[category.id] ?: 0.0,
            )
        }

        return MonthReport(
            month = month,
            macroRows = macroRows,
            netRow = netRow,
            categoryRows = categoryRows,
        )
    }

    fun computeAccountReconciliation(data: FinanceYearData): AccountsReconciliationReport {
        val categoryMap = data.categories.associateBy { it.id }
        val inflowByMonthAccount = mutableMapOf<Pair<Int, String>, Double>()
        val outflowByMonthAccount = mutableMapOf<Pair<Int, String>, Double>()

        for (tx in data.transactions) {
            val validation = validateTransaction(tx, data)
            val date = validation.parsedDate ?: continue
            if (date.year != data.year) continue
            val cat = categoryMap[tx.categoryId] ?: continue
            val month = date.monthValue

            when {
                cat.macroGroup.isInflow -> {
                    val key = month to tx.accountId
                    inflowByMonthAccount[key] = (inflowByMonthAccount[key] ?: 0.0) + tx.amount
                }
                cat.macroGroup.isOutflowFromAccount -> {
                    val key = month to tx.accountId
                    outflowByMonthAccount[key] = (outflowByMonthAccount[key] ?: 0.0) + tx.amount
                }
                cat.macroGroup == MacroGroup.TRANSFER -> {
                    val outKey = month to tx.accountId
                    outflowByMonthAccount[outKey] = (outflowByMonthAccount[outKey] ?: 0.0) + tx.amount
                    val destId = tx.toAccountId
                    if (!destId.isNullOrBlank()) {
                        val inKey = month to destId
                        inflowByMonthAccount[inKey] = (inflowByMonthAccount[inKey] ?: 0.0) + tx.amount
                    }
                }
            }
        }

        val previousClosing = data.accounts.associate { it.id to it.openingBalance }.toMutableMap()
        val monthRows = mutableListOf<AccountMonthRow>()
        val totalInByAccount = mutableMapOf<String, Double>()
        val totalOutByAccount = mutableMapOf<String, Double>()

        for (month in 1..12) {
            val actualEntry = data.monthClosings[month]?.accountClosings.orEmpty()
            val cells = data.accounts.map { account ->
                val opening = previousClosing[account.id] ?: account.openingBalance
                val inflow = inflowByMonthAccount[month to account.id] ?: 0.0
                val outflow = outflowByMonthAccount[month to account.id] ?: 0.0
                val calculated = opening + inflow - outflow
                val actual = actualEntry[account.id]
                val carriedForward = actual ?: calculated

                previousClosing[account.id] = carriedForward
                totalInByAccount[account.id] = (totalInByAccount[account.id] ?: 0.0) + inflow
                totalOutByAccount[account.id] = (totalOutByAccount[account.id] ?: 0.0) + outflow

                AccountMonthCell(
                    account = account,
                    opening = opening,
                    inflow = inflow,
                    outflow = outflow,
                    calculatedClosing = calculated,
                    actualClosing = actual,
                    carriedForward = carriedForward,
                )
            }

            val totalCalculated = cells.sumOf { it.calculatedClosing }
            val anyActualEntered = cells.any { it.actualClosing != null }
            val totalActual = if (anyActualEntered) {
                cells.sumOf { it.actualClosing ?: it.calculatedClosing }
            } else {
                null
            }
            val difference = totalActual?.let { it - totalCalculated }

            monthRows += AccountMonthRow(
                month = month,
                cells = cells,
                totalCalculatedClosing = totalCalculated,
                totalActualClosing = totalActual,
                difference = difference,
                totalCarriedForward = cells.sumOf { it.carriedForward },
            )
        }

        val yearTotals = data.accounts.map { account ->
            AccountYearTotals(
                account = account,
                totalInflow = totalInByAccount[account.id] ?: 0.0,
                totalOutflow = totalOutByAccount[account.id] ?: 0.0,
            )
        }

        return AccountsReconciliationReport(
            months = monthRows,
            yearTotals = yearTotals,
        )
    }

    fun computeYearlyReport(
        data: FinanceYearData,
        reconciliation: AccountsReconciliationReport = computeAccountReconciliation(data),
    ): YearlyReport {
        val categoryMap = data.categories.associateBy { it.id }
        val actualByCategoryMonth = mutableMapOf<Pair<String, Int>, Double>()
        val actualByMacroMonth = mutableMapOf<Pair<MacroGroup, Int>, Double>()

        for (tx in data.transactions) {
            val validation = validateTransaction(tx, data)
            val date = validation.parsedDate ?: continue
            if (date.year != data.year) continue
            val cat = categoryMap[tx.categoryId] ?: continue
            val month = date.monthValue

            val catKey = cat.id to month
            actualByCategoryMonth[catKey] = (actualByCategoryMonth[catKey] ?: 0.0) + tx.amount

            val macroKey = cat.macroGroup to month
            actualByMacroMonth[macroKey] = (actualByMacroMonth[macroKey] ?: 0.0) + tx.amount
        }

        val categoryRows = data.categories.map { cat ->
            val monthlyActuals = (1..12).map { m -> actualByCategoryMonth[cat.id to m] ?: 0.0 }
            val monthlyBudgets = (1..12).map { m -> cat.budgetForMonth(m) }
            val yearActual = monthlyActuals.sum()
            val yearBudget = monthlyBudgets.sum()
            val percentUsed = if (yearBudget > 0.0) yearActual / yearBudget else null
            YearlyCategoryRow(
                category = cat,
                monthlyActuals = monthlyActuals,
                monthlyBudgets = monthlyBudgets,
                yearActual = yearActual,
                yearBudget = yearBudget,
                percentUsed = percentUsed,
            )
        }

        val macroMonthlyActuals = MacroGroup.entries.associateWith { group ->
            (1..12).map { m -> actualByMacroMonth[group to m] ?: 0.0 }
        }
        val macroMonthlyBudgets = MacroGroup.entries.associateWith { group ->
            val cats = data.categories.filter { it.macroGroup == group }
            (1..12).map { m -> cats.sumOf { it.budgetForMonth(m) } }
        }

        val monthlySeries = (1..12).map { m ->
            val idx = m - 1
            val income = macroMonthlyActuals[MacroGroup.INCOME]!![idx]
            val spending = MacroGroup.entries
                .filter { it.isSpending }
                .sumOf { macroMonthlyActuals[it]!![idx] }
            val invested = macroMonthlyActuals[MacroGroup.INVESTMENT]!![idx]
            val lent = macroMonthlyActuals[MacroGroup.MONEY_LENT]!![idx]
            val recovered = macroMonthlyActuals[MacroGroup.MONEY_RECOVERED]!![idx]
            val netLiquid = income + recovered - spending - invested - lent
            val savedRate = if (income > 0.0) (income - spending) / income else null
            val closingLiquid = reconciliation.months[idx].totalCarriedForward

            MonthlySeriesPoint(
                month = m,
                income = income,
                spending = spending,
                invested = invested,
                netLiquidChange = netLiquid,
                savedInvestedRate = savedRate,
                closingLiquid = closingLiquid,
            )
        }

        return YearlyReport(
            categoryRows = categoryRows,
            macroMonthlyActuals = macroMonthlyActuals,
            macroMonthlyBudgets = macroMonthlyBudgets,
            monthlySeries = monthlySeries,
        )
    }

    fun computeGoalsReport(
        data: FinanceYearData,
        lastMonth: Int = lastMonthWithData(data),
    ): GoalsReport {
        val savedByGoal = mutableMapOf<String, Double>()
        for (tx in data.transactions) {
            val goalId = tx.goalId ?: continue
            val validation = validateTransaction(tx, data)
            if (validation.parsedDate?.year == data.year) {
                savedByGoal[goalId] = (savedByGoal[goalId] ?: 0.0) + tx.amount
            }
        }

        val items = data.goals.map { goal ->
            val saved = savedByGoal[goal.id] ?: 0.0
            val totalFunded = goal.startingBalance + saved
            val remainingGap = max(0.0, goal.targetCost - totalFunded)
            val percentFunded = if (goal.targetCost > 0.0) totalFunded / goal.targetCost else 0.0
            val monthsRemaining = max(1, goal.targetMonth - lastMonth)
            val neededPerMonth = if (remainingGap <= 0.0) 0.0 else remainingGap / monthsRemaining

            GoalProgress(
                goal = goal,
                savedInYear = saved,
                totalFunded = totalFunded,
                remainingGap = remainingGap,
                percentFunded = percentFunded,
                neededPerMonth = neededPerMonth,
                isCompleted = remainingGap <= 0.0,
            )
        }

        val totalTarget = items.sumOf { it.goal.targetCost }
        val totalFunded = items.sumOf { it.totalFunded }
        val overallPercent = if (totalTarget > 0.0) totalFunded / totalTarget else 0.0

        return GoalsReport(
            totalTarget = totalTarget,
            totalFunded = totalFunded,
            overallPercentFunded = overallPercent,
            items = items,
        )
    }

    fun computeDashboard(data: FinanceYearData): DashboardSummary {
        val lastMonth = lastMonthWithData(data)
        val reconciliation = computeAccountReconciliation(data)
        val yearly = computeYearlyReport(data, reconciliation)

        val rowsNeedingAttention = data.transactions.count { !validateTransaction(it, data).isOk }

        val activeMonthsRange = if (lastMonth > 0) 0 until lastMonth else IntRange.EMPTY

        fun actualYtd(group: MacroGroup): Double =
            yearly.macroMonthlyActuals[group]?.sum() ?: 0.0

        fun planToDate(group: MacroGroup): Double {
            val budgets = yearly.macroMonthlyBudgets[group] ?: return 0.0
            return activeMonthsRange.sumOf { budgets[it] }
        }

        val incomeYtd = actualYtd(MacroGroup.INCOME)
        val incomePlanToDate = planToDate(MacroGroup.INCOME)

        val spendingGroups = MacroGroup.entries.filter { it.isSpending }
        val spendingYtd = spendingGroups.sumOf { actualYtd(it) }
        val spendingPlanToDate = spendingGroups.sumOf { planToDate(it) }

        val investedYtd = actualYtd(MacroGroup.INVESTMENT)
        val investedPlanToDate = planToDate(MacroGroup.INVESTMENT)

        val savedAndInvestedRate = if (incomeYtd > 0.0) {
            (incomeYtd - spendingYtd) / incomeYtd
        } else {
            0.0
        }

        val liquidBalance = if (lastMonth > 0) {
            reconciliation.months[lastMonth - 1].totalCarriedForward
        } else {
            data.accounts.sumOf { it.openingBalance }
        }

        val avgMonthlySpending = if (lastMonth > 0) spendingYtd / lastMonth else 0.0
        val monthsCovered = if (avgMonthlySpending > 0.0) liquidBalance / avgMonthlySpending else 0.0

        val receivablesPending = data.openingReceivables +
            actualYtd(MacroGroup.MONEY_LENT) -
            actualYtd(MacroGroup.MONEY_RECOVERED)

        val totalPlannedIncomeYear = yearly.macroMonthlyBudgets[MacroGroup.INCOME]?.sum() ?: 0.0
        val totalPlannedOutflowsYear = REPORT_MACRO_ORDER
            .filter { it != MacroGroup.INCOME }
            .sumOf { group -> yearly.macroMonthlyBudgets[group]?.sum() ?: 0.0 }

        val plannedMonthlyIncomeAvg = totalPlannedIncomeYear / 12.0
        val plannedMonthlyOutflowAvg = totalPlannedOutflowsYear / 12.0
        val plannedMonthlySurplusOrGap = plannedMonthlyIncomeAvg - plannedMonthlyOutflowAvg

        fun pctActual(group: MacroGroup): Double =
            if (incomeYtd > 0.0) actualYtd(group) / incomeYtd else 0.0

        fun pctPlanned(group: MacroGroup): Double {
            val yearBudget = yearly.macroMonthlyBudgets[group]?.sum() ?: 0.0
            return if (totalPlannedIncomeYear > 0.0) yearBudget / totalPlannedIncomeYear else 0.0
        }

        val needsPct = pctActual(MacroGroup.NEEDS)
        val wantsPct = pctActual(MacroGroup.WANTS)
        val debtPct = pctActual(MacroGroup.DEBT_SERVICING)
        val investPct = pctActual(MacroGroup.INVESTMENT)

        val ruleChecks = listOf(
            RuleCheckRow(
                macroGroup = MacroGroup.NEEDS,
                actualPercentOfIncome = needsPct,
                plannedPercentOfIncome = pctPlanned(MacroGroup.NEEDS),
                guideLabel = "≤ 50%",
                isOk = needsPct <= 0.50,
            ),
            RuleCheckRow(
                macroGroup = MacroGroup.WANTS,
                actualPercentOfIncome = wantsPct,
                plannedPercentOfIncome = pctPlanned(MacroGroup.WANTS),
                guideLabel = "≤ 30%",
                isOk = wantsPct <= 0.30,
            ),
            RuleCheckRow(
                macroGroup = MacroGroup.DEBT_SERVICING,
                actualPercentOfIncome = debtPct,
                plannedPercentOfIncome = pctPlanned(MacroGroup.DEBT_SERVICING),
                guideLabel = "≤ 20%",
                isOk = debtPct <= 0.20,
            ),
            RuleCheckRow(
                macroGroup = MacroGroup.INVESTMENT,
                actualPercentOfIncome = investPct,
                plannedPercentOfIncome = pctPlanned(MacroGroup.INVESTMENT),
                guideLabel = "≥ 20%",
                isOk = incomeYtd == 0.0 || investPct >= 0.20,
            ),
        )

        return DashboardSummary(
            dataThroughMonth = lastMonth,
            rowsNeedingAttention = rowsNeedingAttention,
            incomeYtd = incomeYtd,
            incomePlanToDate = incomePlanToDate,
            spendingYtd = spendingYtd,
            spendingPlanToDate = spendingPlanToDate,
            investedYtd = investedYtd,
            investedPlanToDate = investedPlanToDate,
            savedAndInvestedRate = savedAndInvestedRate,
            targetSavingsRate = data.targetSavingsRate,
            liquidBalance = liquidBalance,
            monthsCovered = monthsCovered,
            receivablesPending = receivablesPending,
            plannedMonthlyIncomeAvg = plannedMonthlyIncomeAvg,
            plannedMonthlyOutflowAvg = plannedMonthlyOutflowAvg,
            plannedMonthlySurplusOrGap = plannedMonthlySurplusOrGap,
            ruleChecks = ruleChecks,
        )
    }

    private fun transactionsForMonth(data: FinanceYearData, month: Int): List<TransactionEntry> =
        data.transactions.filter { tx ->
            val parsed = runCatching { LocalDate.parse(tx.dateIso) }.getOrNull()
            parsed != null && parsed.year == data.year && parsed.monthValue == month
        }

    private fun buildComparisonRow(
        id: String,
        label: String,
        macroGroup: MacroGroup?,
        budget: Double,
        actual: Double,
    ): BudgetComparisonRow {
        val higherIsGood = macroGroup?.higherIsGoodInBudget == true
        val variance = if (higherIsGood) actual - budget else budget - actual
        val percentUsed = if (budget > 0.0) actual / budget else null
        val status = computeStatus(macroGroup, budget, actual, percentUsed)

        return BudgetComparisonRow(
            id = id,
            label = label,
            macroGroup = macroGroup,
            budget = budget,
            actual = actual,
            variance = variance,
            percentUsed = percentUsed,
            status = status,
        )
    }

    private fun computeStatus(
        macroGroup: MacroGroup?,
        budget: Double,
        actual: Double,
        percentUsed: Double?,
    ): BudgetStatus {
        if (budget == 0.0 && actual == 0.0) return BudgetStatus.NONE

        return when (macroGroup) {
            MacroGroup.INCOME -> when {
                budget == 0.0 && actual > 0.0 -> BudgetStatus.EXTRA
                actual >= budget -> BudgetStatus.MET
                else -> BudgetStatus.SHORT
            }
            MacroGroup.INVESTMENT -> when {
                actual >= budget -> BudgetStatus.ON_TARGET
                else -> BudgetStatus.BELOW_TARGET
            }
            MacroGroup.NEEDS,
            MacroGroup.WANTS,
            MacroGroup.DEBT_SERVICING,
            MacroGroup.OTHERS -> when {
                budget == 0.0 && actual > 0.0 -> BudgetStatus.UNBUDGETED
                actual > budget -> BudgetStatus.OVER
                actual == budget -> BudgetStatus.ON_BUDGET
                (percentUsed ?: 0.0) >= 0.85 -> BudgetStatus.WATCH
                else -> BudgetStatus.ON_TRACK
            }
            MacroGroup.MONEY_LENT,
            MacroGroup.MONEY_RECOVERED,
            MacroGroup.TRANSFER,
            null -> BudgetStatus.NONE
        }
    }
}
