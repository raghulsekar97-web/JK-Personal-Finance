package com.jk.personalfinance.data

import android.content.Context
import com.jk.personalfinance.model.Account
import com.jk.personalfinance.model.Category
import com.jk.personalfinance.model.FinanceYearData
import com.jk.personalfinance.model.Goal
import com.jk.personalfinance.model.MacroGroup
import com.jk.personalfinance.model.MonthClosingActual
import com.jk.personalfinance.model.TransactionEntry
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import java.io.File
import java.util.UUID

@Serializable
data class AppWorkbook(
    val activeYear: Int = 2027,
    val years: Map<Int, FinanceYearData> = mapOf(2027 to Demo2027Seed.create2027Demo()),
)

class FinanceRepository(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val storageFile = File(appContext.filesDir, "jk_personal_finance_workbook.json")

    private val _workbook = MutableStateFlow(loadWorkbook())
    val workbook: StateFlow<AppWorkbook> = _workbook.asStateFlow()

    private fun loadWorkbook(): AppWorkbook {
        if (!storageFile.exists()) {
            val initial = AppWorkbook()
            persist(initial)
            return initial
        }
        return runCatching {
            json.decodeFromString<AppWorkbook>(storageFile.readText())
        }.getOrElse {
            AppWorkbook()
        }
    }

    private fun persist(state: AppWorkbook) {
        scope.launch {
            val temp = File(appContext.filesDir, "jk_personal_finance_workbook.json.tmp")
            temp.writeText(json.encodeToString(state))
            if (!temp.renameTo(storageFile)) {
                storageFile.writeText(temp.readText())
                temp.delete()
            }
        }
    }

    private fun updateActiveYear(transform: (FinanceYearData) -> FinanceYearData) {
        val current = _workbook.value
        val activeData = current.years[current.activeYear] ?: Demo2027Seed.createCleanYear(current.activeYear)
        val updatedYear = transform(activeData)
        val next = current.copy(
            years = current.years + (current.activeYear to updatedYear),
        )
        _workbook.value = next
        persist(next)
    }

    fun switchYear(year: Int) {
        val current = _workbook.value
        val existing = current.years[year]
        val yearsMap = if (existing == null) {
            current.years + (year to Demo2027Seed.createCleanYear(year))
        } else {
            current.years
        }
        val next = current.copy(activeYear = year, years = yearsMap)
        _workbook.value = next
        persist(next)
    }

    fun upsertTransaction(entry: TransactionEntry) {
        updateActiveYear { data ->
            val exists = data.transactions.any { it.id == entry.id }
            val updated = if (exists) {
                data.transactions.map { if (it.id == entry.id) entry else it }
            } else {
                data.transactions + entry
            }
            data.copy(transactions = updated.sortedByDescending { it.dateIso })
        }
    }

    fun deleteTransaction(id: String) {
        updateActiveYear { data ->
            data.copy(transactions = data.transactions.filterNot { it.id == id })
        }
    }

    fun appendImportedTransactions(entries: List<TransactionEntry>) {
        if (entries.isEmpty()) return
        updateActiveYear { data ->
            data.copy(transactions = (data.transactions + entries).sortedByDescending { it.dateIso })
        }
    }

    fun updateMonthActualClosings(month: Int, closings: Map<String, Double>) {
        updateActiveYear { data ->
            val nextClosings = if (closings.isEmpty()) {
                data.monthClosings - month
            } else {
                data.monthClosings + (month to MonthClosingActual(month, closings))
            }
            data.copy(monthClosings = nextClosings)
        }
    }

    fun upsertGoal(goal: Goal) {
        updateActiveYear { data ->
            val exists = data.goals.any { it.id == goal.id }
            val updated = if (exists) {
                data.goals.map { if (it.id == goal.id) goal else it }
            } else {
                data.goals + goal
            }
            data.copy(goals = updated)
        }
    }

    fun deleteGoal(goalId: String) {
        updateActiveYear { data ->
            data.copy(
                goals = data.goals.filterNot { it.id == goalId },
                transactions = data.transactions.map {
                    if (it.goalId == goalId) it.copy(goalId = null) else it
                },
            )
        }
    }

    fun updateSetupBasics(
        openingReceivables: Double,
        targetSavingsRate: Double,
    ) {
        updateActiveYear { data ->
            data.copy(
                openingReceivables = openingReceivables,
                targetSavingsRate = targetSavingsRate.coerceIn(0.0, 1.0),
            )
        }
    }

    fun upsertAccount(account: Account) {
        updateActiveYear { data ->
            val exists = data.accounts.any { it.id == account.id }
            val updated = if (exists) {
                data.accounts.map { if (it.id == account.id) account else it }
            } else {
                data.accounts + account
            }
            data.copy(accounts = updated)
        }
    }

    fun upsertCategory(category: Category) {
        updateActiveYear { data ->
            val exists = data.categories.any { it.id == category.id }
            val updated = if (exists) {
                data.categories.map { if (it.id == category.id) category else it }
            } else {
                data.categories + category
            }
            data.copy(categories = updated)
        }
    }

    fun deleteCategory(categoryId: String) {
        updateActiveYear { data ->
            if (data.transactions.any { it.categoryId == categoryId }) {
                data
            } else {
                data.copy(categories = data.categories.filterNot { it.id == categoryId })
            }
        }
    }

    fun loadDemo2027() {
        val current = _workbook.value
        val next = current.copy(
            activeYear = 2027,
            years = current.years + (2027 to Demo2027Seed.create2027Demo()),
        )
        _workbook.value = next
        persist(next)
    }

    fun clearDemoTransactionsKeepSetup() {
        updateActiveYear { data ->
            data.copy(
                transactions = emptyList(),
                monthClosings = emptyMap(),
            )
        }
    }

    fun exportWorkbookJson(): String = json.encodeToString(_workbook.value)

    fun importWorkbookJson(rawJson: String): Boolean {
        return runCatching {
            val parsed = json.decodeFromString<AppWorkbook>(rawJson)
            if (parsed.years.isEmpty()) return false
            _workbook.value = parsed
            persist(parsed)
            true
        }.getOrDefault(false)
    }

    companion object {
        fun newId(prefix: String): String =
            "${prefix}_${UUID.randomUUID().toString().take(8)}"

        val USER_CREATABLE_GROUPS = listOf(
            MacroGroup.INCOME,
            MacroGroup.NEEDS,
            MacroGroup.WANTS,
            MacroGroup.DEBT_SERVICING,
            MacroGroup.INVESTMENT,
            MacroGroup.OTHERS,
        )
    }
}
