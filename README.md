# JK Personal Finance

An offline-first Android app (Kotlin + Jetpack Compose + Material 3) converted directly from the **2027 Personal Finance Tracker** Google Sheet.

## Features Mapped from the Spreadsheet

- **Dashboard**: YTD Income, Spending, Invested, Saved & Invested %, Liquid Balance, Months Covered, Receivables Pending, 50/30/20 Health Check, Budget Health Check, and Monthly Cash Flow Trend chart.
- **Log**: Single ledger of all money movements (Date, Category, Positive Amount, Account, optional Note, Transfer destination account, optional Goal) with automatic Month #, Macro group, validation (`Check`), search, and filters.
- **Reports**:
  - **Month View**: Macro group and category Budget vs Actual, Variance (`+ = good`), `% used`, and status badges (`Met`, `Watch`, `Over`, `On budget`, `On target`, `Unbudgeted`, `On track`, `Short`).
  - **Yearly Matrix**: Category × Jan–Dec Actual and Budget matrices with Year totals and `% used`.
- **Accounts**: Month-by-month Opening, In, Out, Calculated Closing, editable Actual Closing balances, Reconciliation Difference (`Actual – Calc`), and balance carry-forward.
- **Goals**: Sinking funds automatically updated from Log rows tagged to a goal, tracking Remaining gap, `% funded`, and Needed/month.
- **Setup & Sync**: Multi-year switcher, 1-Jan opening balances/receivables, editable categories & lump-sum budgets, Google Sheet Log CSV Export/Import, JSON Backup/Restore, and 2027 demo data reset/clear.

## Tech Stack

- **Language:** Kotlin
- **UI:** Jetpack Compose + Material 3
- **Persistence:** Local JSON workbook (`kotlinx-serialization-json`)
- **Build:** AGP 9.0.1, Gradle 9.1.0, `minSdk = 26`, `targetSdk = 36`

## Build & Test

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug
```

## License

Licensed under the [MIT License](LICENSE).
