package com.jk.personalfinance.model

import kotlinx.serialization.Serializable

@Serializable
enum class MacroGroup(
    val displayName: String,
    val isInflow: Boolean = false,
    val isSpending: Boolean = false,
    val isOutflowFromAccount: Boolean = false,
    val higherIsGoodInBudget: Boolean = false,
) {
    INCOME(
        displayName = "Income",
        isInflow = true,
        higherIsGoodInBudget = true,
    ),
    NEEDS(
        displayName = "Needs",
        isSpending = true,
        isOutflowFromAccount = true,
    ),
    WANTS(
        displayName = "Wants",
        isSpending = true,
        isOutflowFromAccount = true,
    ),
    DEBT_SERVICING(
        displayName = "Debt Servicing",
        isSpending = true,
        isOutflowFromAccount = true,
    ),
    INVESTMENT(
        displayName = "Investment",
        isOutflowFromAccount = true,
        higherIsGoodInBudget = true,
    ),
    OTHERS(
        displayName = "Others",
        isSpending = true,
        isOutflowFromAccount = true,
    ),
    MONEY_LENT(
        displayName = "Money Lent",
        isOutflowFromAccount = true,
    ),
    MONEY_RECOVERED(
        displayName = "Money Recovered",
        isInflow = true,
    ),
    TRANSFER(
        displayName = "Transfer",
    );

    companion object {
        fun fromDisplayName(value: String): MacroGroup? =
            entries.firstOrNull { it.displayName.equals(value.trim(), ignoreCase = true) }
    }
}

@Serializable
data class Account(
    val id: String,
    val name: String,
    val openingBalance: Double,
)

@Serializable
data class Category(
    val id: String,
    val name: String,
    val macroGroup: MacroGroup,
    val monthlyAmount: Double = 0.0,
    val yearlyLumpSum: Double = 0.0,
    val lumpMonth: Int? = null,
    val notes: String = "",
) {
    val yearlyTotal: Double
        get() = monthlyAmount * 12.0 + yearlyLumpSum

    fun budgetForMonth(month: Int): Double {
        if (month !in 1..12) return 0.0
        val lumpForMonth = when {
            yearlyLumpSum == 0.0 -> 0.0
            lumpMonth == null -> yearlyLumpSum / 12.0
            lumpMonth == month -> yearlyLumpSum
            else -> 0.0
        }
        return monthlyAmount + lumpForMonth
    }
}

@Serializable
data class TransactionEntry(
    val id: String,
    val dateIso: String,
    val categoryId: String,
    val amount: Double,
    val accountId: String,
    val note: String = "",
    val toAccountId: String? = null,
    val goalId: String? = null,
)

@Serializable
data class Goal(
    val id: String,
    val name: String,
    val targetCost: Double,
    val targetMonth: Int,
    val startingBalance: Double,
)

@Serializable
data class MonthClosingActual(
    val month: Int,
    val accountClosings: Map<String, Double> = emptyMap(),
)

@Serializable
data class FinanceYearData(
    val year: Int = 2027,
    val openingReceivables: Double = 0.0,
    val targetSavingsRate: Double = 0.50,
    val accounts: List<Account> = emptyList(),
    val categories: List<Category> = emptyList(),
    val transactions: List<TransactionEntry> = emptyList(),
    val goals: List<Goal> = emptyList(),
    val monthClosings: Map<Int, MonthClosingActual> = emptyMap(),
)

val MONTH_ABBREVIATIONS = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec",
)

fun monthLabel(month: Int): String =
    MONTH_ABBREVIATIONS.getOrElse(month - 1) { "M$month" }
