package com.jk.personalfinance.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvCodecTest {
    @Test
    fun exportAndReimportPreservesAllDemoTransactions() {
        val demo = Demo2027Seed.create2027Demo()
        val csv = CsvCodec.exportLogCsv(demo)
        val result = CsvCodec.importLogCsv(csv, demo)

        assertTrue(result.skippedRows.isEmpty())
        assertEquals(demo.transactions.size, result.imported.size)

        val transferOriginal = demo.transactions.first { it.id == "tx_07" }
        val transferImported = result.imported.first {
            it.dateIso == transferOriginal.dateIso && it.amount == transferOriginal.amount
        }
        assertEquals(transferOriginal.accountId, transferImported.accountId)
        assertEquals(transferOriginal.toAccountId, transferImported.toAccountId)
        assertEquals(transferOriginal.note, transferImported.note)
    }
}
