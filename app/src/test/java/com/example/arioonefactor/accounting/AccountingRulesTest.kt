package com.example.arioonefactor.accounting

import org.junit.Assert.*
import org.junit.Test

class AccountingRulesTest {
    @Test fun linePricesPreserveIntegerPrecision() {
        assertEquals(100000001L, AccountingRules.lineTotal(100000001L, 1f))
        assertEquals(250L, AccountingRules.lineTotal(100L, 2.5f))
        assertEquals(33L, AccountingRules.lineTotal(101L, 0.33f))
        assertTrue(runCatching { AccountingRules.lineTotal(Long.MAX_VALUE, 2f) }.isFailure)
        assertTrue(runCatching { AccountingRules.lineTotal(1, Float.NaN) }.isFailure)
    }
    @Test fun percentageCalculationsUseIntegerPrecision() {
        assertEquals(1000000L, AccountingRules.percentageAmount(100000001L, 1))
        assertEquals(99L, AccountingRules.percentageAmount(199L, 50))
        assertEquals(-99L, AccountingRules.percentageAmount(-199L, 50))
    }
    @Test fun returnsSubtractRatherThanInflateSales() {
        assertEquals(80L, AccountingRules.netSale(100, false) + AccountingRules.netSale(20, true))
        assertEquals(-20L, AccountingRules.netSale(20, true))
        assertEquals(0L, AccountingRules.netSale(100, false) + AccountingRules.netSale(100, true))
    }
    @Test fun normalizesOldUnpaddedAndLocalizedDates() {
        assertEquals("1405/02/05", AccountingRules.normalizeDate("1405/2/5"))
        assertEquals("1405/02/05", AccountingRules.normalizeDate("۱۴۰۵/۲/۵"))
        assertEquals("1405/02/05", AccountingRules.normalizeDate("١٤٠٥-٢-٥ 12:00"))
        assertEquals("1405/02/05", AccountingRules.normalizeDate(" 1405.2.5 "))
    }
    @Test fun rejectsMalformedDates() {
        listOf(null, "", "1405", "1405/0/5", "1405/13/5", "1405/7/31", "1405/2/0", "abc/2/3", "1405/1/1/2").forEach {
            assertEquals("", AccountingRules.normalizeDate(it))
        }
    }
    @Test fun dateKeysSortChronologically() {
        val dates = listOf("1405/10/1", "1405/2/5", "1404/12/29").map { AccountingRules.normalizeDate(it) }.sorted()
        assertEquals(listOf("1404/12/29", "1405/02/05", "1405/10/01"), dates)
    }
    @Test fun moneyDoesNotUseFloatingPoint() {
        assertEquals(123456789012L, AccountingRules.positiveMoney("۱۲۳۴۵۶۷۸۹۰۱۲"))
        assertEquals(123L, AccountingRules.positiveMoney("١٢٣"))
        listOf("", "0", "-1", "1.5", "1e6", "9223372036854775808", "1000000000001", "1,000").forEach {
            assertNull(AccountingRules.positiveMoney(it))
        }
    }
    @Test fun csvEscapesQuotesCommasAndNewlines() {
        assertEquals("\"hello,\"\"world\"\"\nnext\"", AccountingRules.csvCell("hello,\"world\"\nnext"))
    }
    @Test fun csvDefusesSpreadsheetFormulas() {
        listOf("=1+1", "+cmd", "-cmd", "@SUM(A1)", "  =1", "\t=1").forEach {
            assertTrue(AccountingRules.csvCell(it).startsWith("\"'"))
        }
        assertEquals("\"عنوان\"", AccountingRules.csvCell("عنوان"))
    }
}
