package com.jk.personalfinance.data

import com.jk.personalfinance.domain.FinanceEngine
import com.jk.personalfinance.model.FinanceYearData
import com.jk.personalfinance.model.TransactionEntry
import java.util.UUID

object CsvCodec {
    private const val HEADER =
        "Date,Category,Amount,Account,Note,To account,Goal,Month #,Macro group,Check"

    fun exportLogCsv(data: FinanceYearData): String {
        val categoryMap = data.categories.associateBy { it.id }
        val accountMap = data.accounts.associateBy { it.id }
        val goalMap = data.goals.associateBy { it.id }

        val sb = StringBuilder()
        sb.appendLine(HEADER)
        for (tx in data.transactions.sortedBy { it.dateIso }) {
            val validation = FinanceEngine.validateTransaction(tx, data)
            val categoryName = categoryMap[tx.categoryId]?.name.orEmpty()
            val accountName = accountMap[tx.accountId]?.name.orEmpty()
            val toAccountName = tx.toAccountId?.let { accountMap[it]?.name }.orEmpty()
            val goalName = tx.goalId?.let { goalMap[it]?.name }.orEmpty()
            val monthStr = validation.parsedDate?.monthValue?.toString().orEmpty()
            val macroName = validation.category?.macroGroup?.displayName.orEmpty()

            val row = listOf(
                tx.dateIso,
                categoryName,
                formatCsvAmount(tx.amount),
                accountName,
                tx.note,
                toAccountName,
                goalName,
                monthStr,
                macroName,
                validation.message,
            ).joinToString(",") { escapeCsv(it) }
            sb.appendLine(row)
        }
        return sb.toString()
    }

    data class CsvImportResult(
        val imported: List<TransactionEntry>,
        val skippedRows: List<String>,
    )

    fun importLogCsv(csvText: String, data: FinanceYearData): CsvImportResult {
        val categoryByName = data.categories.associateBy { it.name.trim().lowercase() }
        val accountByName = data.accounts.associateBy { it.name.trim().lowercase() }
        val goalByName = data.goals.associateBy { it.name.trim().lowercase() }

        val imported = mutableListOf<TransactionEntry>()
        val skipped = mutableListOf<String>()

        val lines = csvText.lineSequence().map { it.trimEnd('\r') }.filter { it.isNotBlank() }.toList()
        for ((index, line) in lines.withIndex()) {
            val cols = parseCsvLine(line)
            if (index == 0 && cols.firstOrNull()?.equals("Date", ignoreCase = true) == true) {
                continue
            }
            val dateStr = cols.getOrNull(0)?.trim().orEmpty()
            val categoryStr = cols.getOrNull(1)?.trim().orEmpty()
            val amountStr = cols.getOrNull(2)?.trim()?.replace(",", "")?.replace("₹", "").orEmpty()
            val accountStr = cols.getOrNull(3)?.trim().orEmpty()
            val noteStr = cols.getOrNull(4)?.trim().orEmpty()
            val toAccountStr = cols.getOrNull(5)?.trim().orEmpty()
            val goalStr = cols.getOrNull(6)?.trim().orEmpty()

            val amount = amountStr.toDoubleOrNull()
            val category = categoryByName[categoryStr.lowercase()]
            val account = accountByName[accountStr.lowercase()]
            val toAccount = if (toAccountStr.isNotEmpty()) accountByName[toAccountStr.lowercase()] else null
            val goal = if (goalStr.isNotEmpty()) goalByName[goalStr.lowercase()] else null

            if (dateStr.isEmpty() || amount == null || category == null || account == null) {
                skipped += "Row ${index + 1}: missing/unknown date, category '$categoryStr', amount, or account '$accountStr'"
                continue
            }

            imported += TransactionEntry(
                id = "tx_${UUID.randomUUID().toString().take(8)}",
                dateIso = dateStr,
                categoryId = category.id,
                amount = amount,
                accountId = account.id,
                note = noteStr,
                toAccountId = toAccount?.id,
                goalId = goal?.id,
            )
        }
        return CsvImportResult(imported = imported, skippedRows = skipped)
    }

    private fun formatCsvAmount(value: Double): String =
        if (value % 1.0 == 0.0) value.toLong().toString() else value.toString()

    private fun escapeCsv(value: String): String {
        val needsQuotes = value.contains(',') || value.contains('"') || value.contains('\n')
        return if (needsQuotes) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    internal fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                c == ',' && !inQuotes -> {
                    result += current.toString()
                    current.clear()
                }
                else -> current.append(c)
            }
            i++
        }
        result += current.toString()
        return result
    }
}
