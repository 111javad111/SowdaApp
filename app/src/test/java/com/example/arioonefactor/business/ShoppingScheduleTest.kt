package com.example.arioonefactor.business

import org.junit.Assert.*
import org.junit.Test
import java.util.Calendar

class ShoppingScheduleTest {
    @Test fun purchaseMathPreservesFractionalQuantitiesAndLargeIntegerPrices() {
        assertEquals(312_500L, PurchaseLine("چای", "۲٫۵", "کیلو", "۱۲۵۰۰۰").total())
        assertEquals(1_140_000L, listOf(PurchaseLine("دستگیره", "12", "عدد", "85000"), PurchaseLine("پیچ", "2", "بسته", "60000")).sumOf { it.total()!! })
        assertNull(PurchaseLine("چای", "-1", "عدد", "100").total())
        assertNull(PurchaseLine("چای", "1", "عدد", "-100").total())
        assertNull(PurchaseLine("چای", "NaN", "عدد", "100").total())
    }

    @Test fun repeatedShoppingScheduleAlwaysChoosesAFutureSelectedWeekday() {
        val start = Calendar.getInstance().apply { set(2026, Calendar.NOVEMBER, 16, 10, 0, 0); set(Calendar.MILLISECOND, 0) }.timeInMillis
        val next = nextShoppingDay(start, setOf(Calendar.MONDAY, Calendar.THURSDAY), 9, 30)!!
        val date = Calendar.getInstance().apply { timeInMillis = next }
        assertTrue(next > start)
        assertEquals(Calendar.THURSDAY, date.get(Calendar.DAY_OF_WEEK))
        assertEquals(9, date.get(Calendar.HOUR_OF_DAY))
        assertEquals(30, date.get(Calendar.MINUTE))
        assertNull(nextShoppingDay(start, emptySet(), 9, 30))
        assertNull(nextShoppingDay(start, setOf(Calendar.MONDAY), 24, 0))
    }
}
