package com.example.arioonefactor.accounting

import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import org.junit.Assert.*
import org.junit.Test

class SalesAnalyticsTest {
    private fun line(date: String, returned: Boolean = false, unit: String = "عدد") = ReceiptItem(
        productName = "نمونه", type = unit, quantity = 2f, unitPrice = 100,
        totalPrice = 200, profit = if (returned) -40 else 40, returned = returned, date = date)

    @Test fun paddedAndLegacyAndLocalizedDatesShareTheSameMonth() {
        listOf("1405/08/02", "1405/8/2", "۱۴۰۵/۸/۲", "١٤٠٥-٨-٢").forEach {
            assertTrue(SalesAnalytics.inMonth(it, "1405/08"))
        }
        assertFalse(SalesAnalytics.inMonth("1405/09/02", "1405/08"))
    }
    @Test fun everyDayIsPresentAndReturnsAreSubtractedOnce() {
        val result = SalesAnalytics.days(listOf(line("1405/8/2"), line("1405/08/02", true), line("1405/09/02")), "1405/08", 30)
        assertEquals(30, result.size)
        assertEquals(0L, result[0].grossSales)
        assertEquals(200L, result[1].grossSales)
        assertEquals(200L, result[1].returnedAmount)
        assertEquals(40L, result[1].returnedProfit)
        assertEquals(1, result[1].returnedCount)
    }
    @Test fun reportUsesInclusiveRangeAndSeparatesUnits() {
        val result = SalesAnalytics.products(listOf(line("1405/08/02"), line("1405/8/2", true),
            line("1405/08/02", unit = "کیلوگرم"), line("1405/08/03")), "1405/08/02", "1405/08/02")
        assertEquals(2, result.size)
        val count = result.first { it.unit == "عدد" }
        assertEquals(0.0, count.netQuantity, 0.00001)
        assertEquals(0L, count.netSales)
        assertEquals(0L, count.profit)
    }
    @Test fun jalaliMonthNavigationCrossesYearBoundaries() {
        assertEquals("1404/12", SalesAnalytics.shiftMonth("1405/01", -1))
        assertEquals("1406/01", SalesAnalytics.shiftMonth("1405/12", 1))
        assertEquals("1405/09", SalesAnalytics.shiftMonth("1405/08", 1))
    }
}
