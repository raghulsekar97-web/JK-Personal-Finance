package com.jk.personalfinance.domain

import com.jk.personalfinance.data.Demo2027Seed
import com.jk.personalfinance.model.MacroGroup
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class FinanceEngineTest {
    private val demoData = Demo2027Seed.create2027Demo()

    @Test
    fun dashboardMatchesSpreadsheetNumbersExactly() {
        val summary = FinanceEngine.computeDashboard(demoData)

        assertEquals(2, summary.dataThroughMonth)
        assertEquals(0, summary.rowsNeedingAttention)
        assertEquals(361741.0, summary.incomeYtd, 0.01)
        assertEquals(202696.67, summary.incomePlanToDate, 0.1)
        assertEquals(117178.0, summary.spendingYtd, 0.01)
        assertEquals(114000.0, summary.spendingPlanToDate, 0.01)
        assertEquals(144000.0, summary.investedYtd, 0.01)
        assertEquals(114000.0, summary.investedPlanToDate, 0.01)
        assertEquals(0.6760721068, summary.savedAndInvestedRate, 1e-6)
        assertEquals(127817.9, summary.liquidBalance, 0.01)
        assertEquals(2.181602349, summary.monthsCovered, 1e-6)
        assertEquals(4012.5, summary.receivablesPending, 0.01)

        assertEquals(101348.3333, summary.plannedMonthlyIncomeAvg, 0.01)
        assertEquals(116500.0, summary.plannedMonthlyOutflowAvg, 0.01)
        assertEquals(-15151.66667, summary.plannedMonthlySurplusOrGap, 0.01)

        val needs = summary.ruleChecks.first { it.macroGroup == MacroGroup.NEEDS }
        val wants = summary.ruleChecks.first { it.macroGroup == MacroGroup.WANTS }
        val debt = summary.ruleChecks.first { it.macroGroup == MacroGroup.DEBT_SERVICING }
        val invest = summary.ruleChecks.first { it.macroGroup == MacroGroup.INVESTMENT }

        assertEquals(0.0828714467, needs.actualPercentOfIncome, 1e-6)
        assertEquals(0.03649019602, wants.actualPercentOfIncome, 1e-6)
        assertEquals(0.1216339867, debt.actualPercentOfIncome, 1e-6)
        assertEquals(0.3980748657, invest.actualPercentOfIncome, 1e-6)
        assertTrue(summary.ruleChecks.all { it.isOk })
    }

    @Test
    fun febMonthViewMatchesSpreadsheet() {
        val feb = FinanceEngine.computeMonthReport(demoData, 2)

        val income = feb.macroRows.first { it.macroGroup == MacroGroup.INCOME }
        val needs = feb.macroRows.first { it.macroGroup == MacroGroup.NEEDS }
        val wants = feb.macroRows.first { it.macroGroup == MacroGroup.WANTS }
        val investment = feb.macroRows.first { it.macroGroup == MacroGroup.INVESTMENT }

        assertEquals(258201.0, income.actual, 0.01)
        assertEquals(BudgetStatus.MET, income.status)
        assertEquals(14989.0, needs.actual, 0.01)
        assertEquals(BudgetStatus.WATCH, needs.status)
        assertEquals(10750.0, wants.actual, 0.01)
        assertEquals(BudgetStatus.OVER, wants.status)
        assertEquals(87000.0, investment.actual, 0.01)
        assertEquals(BudgetStatus.ON_TARGET, investment.status)

        assertEquals(-12651.66667, feb.netRow.budget, 0.01)
        assertEquals(108462.0, feb.netRow.actual, 0.01)
    }

    @Test
    fun accountReconciliationMatchesJanAndFeb() {
        val report = FinanceEngine.computeAccountReconciliation(demoData)
        val jan = report.months[0]
        val feb = report.months[1]

        assertEquals(118225.9, jan.totalCalculatedClosing, 0.01)
        assertEquals(118165.9, jan.totalActualClosing!!, 0.01)
        assertEquals(-60.0, jan.difference!!, 0.01)

        assertEquals(228127.9, feb.totalCalculatedClosing, 0.01)
        assertEquals(127817.9, feb.totalActualClosing!!, 0.01)
        assertEquals(-100310.0, feb.difference!!, 0.01)

        val bankYear = report.yearTotals.first { it.account.id == "acc_bank" }
        assertEquals(354441.0, bankYear.totalInflow, 0.01)
        assertEquals(259758.0, bankYear.totalOutflow, 0.01)
    }

    @Test
    fun goalsProgressMatchesSpreadsheet() {
        val goals = FinanceEngine.computeGoalsReport(demoData)

        assertEquals(760000.0, goals.totalTarget, 0.01)
        assertEquals(483800.0, goals.totalFunded, 0.01)
        assertEquals(0.6365789474, goals.overallPercentFunded, 1e-6)

        val buffer = goals.items.first { it.goal.id == "goal_buffer" }
        val home = goals.items.first { it.goal.id == "goal_home" }
        val ac = goals.items.first { it.goal.id == "goal_ac" }

        assertEquals(80000.0, buffer.savedInYear, 0.01)
        assertEquals(22000.0, buffer.neededPerMonth, 0.01)
        assertEquals(3800.0, home.savedInYear, 0.01)
        assertEquals(1620.0, home.neededPerMonth, 0.01)
        assertEquals(4000.0, ac.neededPerMonth, 0.01)
    }

    @Test
    fun transferValidationCatchesMissingDestination() {
        val badTransfer = demoData.transactions.first { it.id == "tx_07" }.copy(toAccountId = null)
        val result = FinanceEngine.validateTransaction(badTransfer, demoData)
        assertFalse(result.isOk)
    }
}
