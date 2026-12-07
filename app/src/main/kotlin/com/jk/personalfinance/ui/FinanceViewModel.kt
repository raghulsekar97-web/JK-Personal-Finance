package com.jk.personalfinance.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jk.personalfinance.data.AppWorkbook
import com.jk.personalfinance.data.CsvCodec
import com.jk.personalfinance.data.FinanceRepository
import com.jk.personalfinance.domain.AccountsReconciliationReport
import com.jk.personalfinance.domain.DashboardSummary
import com.jk.personalfinance.domain.FinanceEngine
import com.jk.personalfinance.domain.GoalsReport
import com.jk.personalfinance.domain.MonthReport
import com.jk.personalfinance.domain.YearlyReport
import com.jk.personalfinance.model.Account
import com.jk.personalfinance.model.Category
import com.jk.personalfinance.model.FinanceYearData
import com.jk.personalfinance.model.Goal
import com.jk.personalfinance.model.TransactionEntry
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate

enum class AppTab(val label: String) {
    DASHBOARD("Dashboard"),
    LOG("Log"),
    REPORTS("Reports"),
    ACCOUNTS("Accounts"),
    GOALS("Goals"),
}

data class FinanceUiState(
    val activeYear: Int = 2027,
    val availableYears: List<Int> = listOf(2027),
    val yearData: FinanceYearData = FinanceYearData(),
    val selectedMonth: Int = 2,
    val dashboard: DashboardSummary = FinanceEngine.computeDashboard(FinanceYearData()),
    val monthReport: MonthReport = FinanceEngine.computeMonthReport(FinanceYearData(), 2),
    val yearlyReport: YearlyReport = FinanceEngine.computeYearlyReport(FinanceYearData()),
    val accountsReport: AccountsReconciliationReport = FinanceEngine.computeAccountReconciliation(FinanceYearData()),
    val goalsReport: GoalsReport = FinanceEngine.computeGoalsReport(FinanceYearData()),
)

class FinanceViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = FinanceRepository(application)
    private val selectedMonthOverride = MutableStateFlow<Int?>(null)

    val uiState: StateFlow<FinanceUiState> = combine(
        repository.workbook,
        selectedMonthOverride,
    ) { workbook: AppWorkbook, monthOverride: Int? ->
        val data = workbook.years[workbook.activeYear] ?: FinanceYearData(year = workbook.activeYear)
        val lastMonth = FinanceEngine.lastMonthWithData(data)
        val effectiveMonth = (monthOverride ?: if (lastMonth > 0) lastMonth else LocalDate.now().monthValue)
            .coerceIn(1, 12)
        val accountsReport = FinanceEngine.computeAccountReconciliation(data)
        val yearlyReport = FinanceEngine.computeYearlyReport(data, accountsReport)
        val dashboard = FinanceEngine.computeDashboard(data)
        val monthReport = FinanceEngine.computeMonthReport(data, effectiveMonth)
        val goalsReport = FinanceEngine.computeGoalsReport(data, lastMonth)

        FinanceUiState(
            activeYear = workbook.activeYear,
            availableYears = workbook.years.keys.sorted(),
            yearData = data,
            selectedMonth = effectiveMonth,
            dashboard = dashboard,
            monthReport = monthReport,
            yearlyReport = yearlyReport,
            accountsReport = accountsReport,
            goalsReport = goalsReport,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = FinanceUiState(),
    )

    fun selectMonth(month: Int) {
        selectedMonthOverride.value = month.coerceIn(1, 12)
    }

    fun switchYear(year: Int) {
        selectedMonthOverride.value = null
        repository.switchYear(year)
    }

    fun upsertTransaction(entry: TransactionEntry) = repository.upsertTransaction(entry)
    fun deleteTransaction(id: String) = repository.deleteTransaction(id)
    fun updateMonthClosings(month: Int, closings: Map<String, Double>) =
        repository.updateMonthActualClosings(month, closings)
    fun upsertGoal(goal: Goal) = repository.upsertGoal(goal)
    fun deleteGoal(goalId: String) = repository.deleteGoal(goalId)
    fun updateSetupBasics(openingReceivables: Double, targetSavingsRate: Double) =
        repository.updateSetupBasics(openingReceivables, targetSavingsRate)
    fun upsertAccount(account: Account) = repository.upsertAccount(account)
    fun upsertCategory(category: Category) = repository.upsertCategory(category)
    fun deleteCategory(categoryId: String) = repository.deleteCategory(categoryId)
    fun loadDemo2027() {
        selectedMonthOverride.value = null
        repository.loadDemo2027()
    }
    fun clearTransactionsKeepSetup() {
        selectedMonthOverride.value = null
        repository.clearDemoTransactionsKeepSetup()
    }

    fun exportLogCsv(): String = CsvCodec.exportLogCsv(uiState.value.yearData)

    fun importLogCsv(csvText: String): CsvCodec.CsvImportResult {
        val result = CsvCodec.importLogCsv(csvText, uiState.value.yearData)
        repository.appendImportedTransactions(result.imported)
        return result
    }

    fun exportBackupJson(): String = repository.exportWorkbookJson()
    fun importBackupJson(rawJson: String): Boolean = repository.importWorkbookJson(rawJson)
}
