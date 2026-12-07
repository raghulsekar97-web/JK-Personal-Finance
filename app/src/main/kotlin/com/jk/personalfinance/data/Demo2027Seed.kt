package com.jk.personalfinance.data

import com.jk.personalfinance.model.Account
import com.jk.personalfinance.model.Category
import com.jk.personalfinance.model.FinanceYearData
import com.jk.personalfinance.model.Goal
import com.jk.personalfinance.model.MacroGroup
import com.jk.personalfinance.model.MonthClosingActual
import com.jk.personalfinance.model.TransactionEntry

object Demo2027Seed {
    fun create2027Demo(): FinanceYearData = FinanceYearData(
        year = 2027,
        openingReceivables = 4012.5,
        targetSavingsRate = 0.50,
        accounts = defaultAccounts(),
        categories = defaultCategories(),
        transactions = demoTransactions(),
        goals = defaultGoals(),
        monthClosings = mapOf(
            1 to MonthClosingActual(
                month = 1,
                accountClosings = mapOf(
                    "acc_bank" to 110391.0,
                    "acc_cash" to 1905.0,
                    "acc_food" to 5869.9,
                ),
            ),
            2 to MonthClosingActual(
                month = 2,
                accountClosings = mapOf(
                    "acc_bank" to 117353.0,
                    "acc_cash" to 2545.0,
                    "acc_food" to 7919.9,
                ),
            ),
        ),
    )

    fun createCleanYear(year: Int): FinanceYearData = FinanceYearData(
        year = year,
        openingReceivables = 0.0,
        targetSavingsRate = 0.50,
        accounts = listOf(
            Account("acc_bank", "Bank / UPI", 0.0),
            Account("acc_cash", "Cash", 0.0),
            Account("acc_food", "Food Card", 0.0),
        ),
        categories = defaultCategories(),
        transactions = emptyList(),
        goals = emptyList(),
        monthClosings = emptyMap(),
    )

    private fun defaultAccounts(): List<Account> = listOf(
        Account("acc_bank", "Bank / UPI", 123040.0),
        Account("acc_cash", "Cash", 765.0),
        Account("acc_food", "Food Card", 3819.9),
    )

    private fun defaultGoals(): List<Goal> = listOf(
        Goal("goal_buffer", "Short-term expense buffer", 700000.0, 12, 400000.0),
        Goal("goal_home", "Home – doors & furniture", 20000.0, 12, 0.0),
        Goal("goal_ac", "Air Conditioner", 40000.0, 12, 0.0),
    )

    private fun defaultCategories(): List<Category> = listOf(
        Category("cat_salary", "Salary (Net)", MacroGroup.INCOME, 96000.0, 0.0, null, "Expected net credit after tax/PF. Update after appraisal."),
        Category("cat_foodcard", "FoodCard Allowance", MacroGroup.INCOME, 4400.0, 0.0, null, "Credited to Food Card account"),
        Category("cat_reimburse", "Reimbursements", MacroGroup.INCOME, 0.0, 0.0, null, "Expense claims paid back to you"),
        Category("cat_passive", "Investment & Passive Income", MacroGroup.INCOME, 0.0, 11380.0, null, "Dividends, FD / savings interest (spread evenly if no month chosen)"),
        Category("cat_bonus", "Bonus / Windfall / Refund", MacroGroup.INCOME, 0.0, 0.0, null, "Bonus, tax refund, NSC/FD maturity, gifts"),
        Category("cat_other_inc", "Other Income", MacroGroup.INCOME, 0.0, 0.0, null, ""),
        Category("cat_rent", "Stay / Rent", MacroGroup.NEEDS, 8000.0, 0.0, null, "Rent + house expenses"),
        Category("cat_food", "Food & Groceries", MacroGroup.NEEDS, 5000.0, 0.0, null, "Funded via Food Card + Bank"),
        Category("cat_health", "Health & Personal Care", MacroGroup.NEEDS, 1500.0, 0.0, null, ""),
        Category("cat_utilities", "Utilities & Recharge", MacroGroup.NEEDS, 750.0, 0.0, null, "Bills, mobile recharge, toiletries"),
        Category("cat_transport", "Transport (Fuel/Bus)", MacroGroup.NEEDS, 750.0, 0.0, null, ""),
        Category("cat_edu", "Education & Upskilling", MacroGroup.NEEDS, 0.0, 10000.0, 3, "Yearly certification lump sum"),
        Category("cat_shopping", "Shopping & Dining", MacroGroup.WANTS, 1000.0, 0.0, null, ""),
        Category("cat_entertain", "Entertainment", MacroGroup.WANTS, 500.0, 0.0, null, ""),
        Category("cat_travel", "Travel & Vacation", MacroGroup.WANTS, 0.0, 10000.0, 12, "Annual holiday reserve"),
        Category("cat_durable", "Durable Goods & Furniture", MacroGroup.WANTS, 0.0, 10000.0, 6, "AC, furniture, appliances"),
        Category("cat_misc", "Misc / Buffer", MacroGroup.WANTS, 2500.0, 0.0, null, ""),
        Category("cat_emi", "Home Loan EMI", MacroGroup.DEBT_SERVICING, 22000.0, 0.0, null, "Auto-debit"),
        Category("cat_st_mf", "Short Term MF SIP", MacroGroup.INVESTMENT, 25000.0, 0.0, null, "Short-term goals"),
        Category("cat_lt_mf", "Long Term MF SIP", MacroGroup.INVESTMENT, 15000.0, 0.0, null, "Wealth creation"),
        Category("cat_stocks", "Direct Stocks SIP", MacroGroup.INVESTMENT, 10000.0, 0.0, null, ""),
        Category("cat_ppf", "PPF", MacroGroup.INVESTMENT, 7000.0, 0.0, null, ""),
        Category("cat_gold", "Gold Purchase", MacroGroup.INVESTMENT, 0.0, 0.0, null, "Lump-sum gold buys"),
        Category("cat_family", "Family Support", MacroGroup.OTHERS, 15000.0, 0.0, null, "Parental care"),
        Category("cat_lent", "Money Lent / To Be Reimbursed", MacroGroup.MONEY_LENT, 0.0, 0.0, null, "Paid for someone / lent. Creates a receivable"),
        Category("cat_recovered", "Money Recovered", MacroGroup.MONEY_RECOVERED, 0.0, 0.0, null, "When that money comes back"),
        Category("cat_transfer", "Account Transfer", MacroGroup.TRANSFER, 0.0, 0.0, null, "Bank→Cash withdrawal, loading Food Card… pick the 'To' account"),
    )

    private fun demoTransactions(): List<TransactionEntry> = listOf(
        TransactionEntry("tx_01", "2027-01-01", "cat_emi", 22000.0, "acc_bank", "EMI (demo)"),
        TransactionEntry("tx_02", "2027-01-01", "cat_rent", 8000.0, "acc_bank", "Rent (demo)"),
        TransactionEntry("tx_03", "2027-01-02", "cat_food", 1450.0, "acc_food", "(demo)"),
        TransactionEntry("tx_04", "2027-01-03", "cat_food", 600.0, "acc_cash", "(demo)"),
        TransactionEntry("tx_05", "2027-01-04", "cat_utilities", 399.0, "acc_bank", "Mobile recharge (demo)"),
        TransactionEntry("tx_06", "2027-01-06", "cat_transport", 260.0, "acc_cash", "Petrol + bus (demo)"),
        TransactionEntry("tx_07", "2027-01-08", "cat_transfer", 2000.0, "acc_bank", "ATM withdrawal (demo)", toAccountId = "acc_cash"),
        TransactionEntry("tx_08", "2027-01-09", "cat_health", 480.0, "acc_bank", "Fruits (demo)"),
        TransactionEntry("tx_09", "2027-01-10", "cat_shopping", 1200.0, "acc_bank", "(demo)"),
        TransactionEntry("tx_10", "2027-01-12", "cat_entertain", 350.0, "acc_bank", "Movie (demo)"),
        TransactionEntry("tx_11", "2027-01-15", "cat_food", 2900.0, "acc_bank", "Monthly groceries (demo)"),
        TransactionEntry("tx_12", "2027-01-18", "cat_misc", 900.0, "acc_bank", "(demo)"),
        TransactionEntry("tx_13", "2027-01-20", "cat_food", 900.0, "acc_food", "(demo)"),
        TransactionEntry("tx_14", "2027-01-20", "cat_lent", 1500.0, "acc_bank", "Friend – demo"),
        TransactionEntry("tx_15", "2027-01-24", "cat_family", 15000.0, "acc_bank", "Transferred (demo)"),
        TransactionEntry("tx_16", "2027-01-26", "cat_salary", 98440.0, "acc_bank", "Salary (demo)"),
        TransactionEntry("tx_17", "2027-01-26", "cat_foodcard", 4400.0, "acc_food", "(demo)"),
        TransactionEntry("tx_18", "2027-01-27", "cat_st_mf", 25000.0, "acc_bank", "SIP (demo)", goalId = "goal_buffer"),
        TransactionEntry("tx_19", "2027-01-27", "cat_lt_mf", 15000.0, "acc_bank", "SIP (demo)"),
        TransactionEntry("tx_20", "2027-01-27", "cat_stocks", 10000.0, "acc_bank", "Zerodha transfer (demo)"),
        TransactionEntry("tx_21", "2027-01-27", "cat_ppf", 7000.0, "acc_bank", "Manual deposit (demo)"),
        TransactionEntry("tx_22", "2027-01-28", "cat_passive", 700.0, "acc_bank", "Dividend (demo)"),
        TransactionEntry("tx_23", "2027-02-01", "cat_emi", 22000.0, "acc_bank", "EMI (demo)"),
        TransactionEntry("tx_24", "2027-02-01", "cat_rent", 8000.0, "acc_bank", "Rent (demo)"),
        TransactionEntry("tx_25", "2027-02-02", "cat_food", 1450.0, "acc_food", "(demo)"),
        TransactionEntry("tx_26", "2027-02-03", "cat_food", 600.0, "acc_cash", "(demo)"),
        TransactionEntry("tx_27", "2027-02-04", "cat_utilities", 399.0, "acc_bank", "Mobile recharge (demo)"),
        TransactionEntry("tx_28", "2027-02-06", "cat_transport", 260.0, "acc_cash", "Petrol + bus (demo)"),
        TransactionEntry("tx_29", "2027-02-08", "cat_transfer", 1500.0, "acc_bank", "ATM withdrawal (demo)", toAccountId = "acc_cash"),
        TransactionEntry("tx_30", "2027-02-09", "cat_health", 480.0, "acc_bank", "Fruits (demo)"),
        TransactionEntry("tx_31", "2027-02-10", "cat_shopping", 1200.0, "acc_bank", "(demo)"),
        TransactionEntry("tx_32", "2027-02-12", "cat_entertain", 350.0, "acc_bank", "Movie (demo)"),
        TransactionEntry("tx_33", "2027-02-14", "cat_travel", 4500.0, "acc_bank", "Weekend trip (demo)"),
        TransactionEntry("tx_34", "2027-02-15", "cat_food", 2900.0, "acc_bank", "Monthly groceries (demo)"),
        TransactionEntry("tx_35", "2027-02-16", "cat_recovered", 1500.0, "acc_bank", "Friend paid back (demo)"),
        TransactionEntry("tx_36", "2027-02-18", "cat_misc", 900.0, "acc_bank", "(demo)"),
        TransactionEntry("tx_37", "2027-02-19", "cat_bonus", 42000.0, "acc_bank", "Tax refund (demo)"),
        TransactionEntry("tx_38", "2027-02-20", "cat_food", 900.0, "acc_food", "(demo)"),
        TransactionEntry("tx_39", "2027-02-22", "cat_durable", 3800.0, "acc_bank", "Cooker + fan (demo)", goalId = "goal_home"),
        TransactionEntry("tx_40", "2027-02-24", "cat_family", 15000.0, "acc_bank", "Transferred (demo)"),
        TransactionEntry("tx_41", "2027-02-25", "cat_st_mf", 30000.0, "acc_bank", "Windfall to buffer (demo)", goalId = "goal_buffer"),
        TransactionEntry("tx_42", "2027-02-26", "cat_salary", 111801.0, "acc_bank", "Salary (demo)"),
        TransactionEntry("tx_43", "2027-02-26", "cat_foodcard", 4400.0, "acc_food", "(demo)"),
        TransactionEntry("tx_44", "2027-02-27", "cat_st_mf", 25000.0, "acc_bank", "SIP (demo)", goalId = "goal_buffer"),
        TransactionEntry("tx_45", "2027-02-27", "cat_lt_mf", 15000.0, "acc_bank", "SIP (demo)"),
        TransactionEntry("tx_46", "2027-02-27", "cat_stocks", 10000.0, "acc_bank", "Zerodha transfer (demo)"),
        TransactionEntry("tx_47", "2027-02-28", "cat_ppf", 7000.0, "acc_bank", "Manual deposit (demo)"),
        TransactionEntry("tx_48", "2027-02-28", "cat_salary", 100000.0, "acc_bank", ""),
    )
}
