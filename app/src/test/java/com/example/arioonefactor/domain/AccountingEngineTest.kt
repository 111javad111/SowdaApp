package com.example.arioonefactor.domain

import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.domain.jalali.JalaliCalendar.GregorianDate
import com.example.arioonefactor.domain.jalali.JalaliCalendar.JalaliDate
import com.example.arioonefactor.domain.money.AccountingEngine
import com.example.arioonefactor.domain.model.InvoiceLineInput
import com.example.arioonefactor.domain.model.PercentAndFlat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.math.BigDecimal

/**
 * Unit tests for the accounting engine + Jalali calendar.
 * Pure JVM tests — run with `./gradlew :app:testDebugUnitTest`.
 */
class AccountingEngineTest {

    private fun line(
        name: String = "کالا",
        qty: String = "1",
        unit: Long = 100_000L,
        buy: Long = 60_000L,
        returned: Boolean = false
    ) = InvoiceLineInput(
        productName = name,
        quantity = BigDecimal(qty),
        unitPriceToman = unit,
        buyPriceToman = buy,
        returned = returned
    )

    private fun totalsOf(result: AccountingEngine.Result): com.example.arioonefactor.domain.model.InvoiceTotals {
        assertTrue(result is AccountingEngine.Result.Ok)
        return (result as AccountingEngine.Result.Ok).totals
    }

    // ── Scenario 1: cash sale, fully paid ──────────────────────────────────
    @Test
    fun cashSale_fullyPaid() {
        val t = totalsOf(AccountingEngine.compute(listOf(line(qty = "2")), paidToman = 200_000L))
        assertEquals(200_000L, t.finalToman)
        assertEquals(0L, t.remainingToman)
        assertEquals(0L, t.customerBalanceEffect)
        assertEquals(80_000L, t.profitToman) // (100k-60k)*2
    }

    // ── Scenario 2: credit sale (نسیه), nothing paid ───────────────────────
    @Test
    fun creditSale_nothingPaid() {
        val t = totalsOf(AccountingEngine.compute(listOf(line()), paidToman = 0L))
        assertEquals(100_000L, t.remainingToman)
        assertEquals(100_000L, t.customerBalanceEffect)
    }

    // ── Scenario 3: partial payment ────────────────────────────────────────
    @Test
    fun partialPayment() {
        val t = totalsOf(
            AccountingEngine.compute(listOf(line(qty = "3")), paidToman = 120_000L)
        )
        assertEquals(300_000L, t.finalToman)
        assertEquals(180_000L, t.remainingToman)
    }

    // ── Scenario 4: full settlement of prior debt via overpay on invoice ───
    @Test
    fun overpayment_becomesCustomerCredit() {
        val t = totalsOf(AccountingEngine.compute(listOf(line()), paidToman = 150_000L))
        assertEquals(-50_000L, t.customerBalanceEffect) // balance decreases by 50k
    }

    // ── Scenario 5/6/7: discount, tax, wage composition ────────────────────
    @Test
    fun discountTaxWage_composition_matchesLegacyRule() {
        // base 1,000,000; discount 10% + 50k flat; tax 9% of BASE + 0; wage 20k
        val t = totalsOf(
            AccountingEngine.compute(
                lines = listOf(line(unit = 1_000_000L, buy = 0L)),
                discount = PercentAndFlat(BigDecimal("10"), 50_000L),
                tax = PercentAndFlat(BigDecimal("9"), 0L),
                wageToman = 20_000L,
                paidToman = 0L
            )
        )
        assertEquals(150_000L, t.discountToman)
        assertEquals(90_000L, t.taxToman) // percent of pre-discount base
        assertEquals(1_000_000L - 150_000L + 90_000L + 20_000L, t.finalToman)
    }

    // ── Returns net against base and negate profit ─────────────────────────
    @Test
    fun returns_netAgainstBase_andNegateProfit() {
        val t = totalsOf(
            AccountingEngine.compute(
                lines = listOf(
                    line(name = "sale", qty = "2"),
                    line(name = "ret", qty = "1", returned = true)
                ),
                paidToman = 0L
            )
        )
        assertEquals(100_000L, t.baseToman)
        assertEquals(40_000L, t.profitToman) // 80k sale profit − 40k returned profit
    }

    // ── Fractional quantity (weight goods): HALF_UP to whole Toman ─────────
    @Test
    fun fractionalQuantity_roundsHalfUp() {
        // 0.5 kg × 150_001 = 75_000.5 → 75_001 (legacy Float truncation gave 75_000)
        assertEquals(75_001L, AccountingEngine.lineTotal(BigDecimal("0.5"), 150_001L))
        // percent: 33% of 10_000 = 3_300 exactly
        assertEquals(3_300L, AccountingEngine.percentOf(10_000L, BigDecimal("33")))
        // 2.5% of 999 = 24.975 → 25
        assertEquals(25L, AccountingEngine.percentOf(999L, BigDecimal("2.5")))
    }

    // ── Validation ─────────────────────────────────────────────────────────
    @Test
    fun validation_rejectsBadInput() {
        assertTrue(
            AccountingEngine.compute(emptyList()) is AccountingEngine.Result.Error
        )
        assertTrue(
            AccountingEngine.compute(listOf(line(qty = "0"))) is AccountingEngine.Result.Error
        )
        assertTrue(
            AccountingEngine.compute(
                listOf(line(unit = 100L)),
                discount = PercentAndFlat(BigDecimal("101"), 0L)
            ) is AccountingEngine.Result.Error
        )
        assertTrue(
            AccountingEngine.compute(
                listOf(line(unit = 100L)),
                discount = PercentAndFlat(BigDecimal.ZERO, 101L)
            ) is AccountingEngine.Result.Error
        )
        assertTrue(
            AccountingEngine.compute(listOf(line()), paidToman = -1L) is AccountingEngine.Result.Error
        )
    }

    // ── Large money: no float drift ────────────────────────────────────────
    @Test
    fun largeAmounts_exact() {
        val t = totalsOf(
            AccountingEngine.compute(
                lines = listOf(line(qty = "12345.678", unit = 9_876_543_210L, buy = 0L)),
                tax = PercentAndFlat(BigDecimal("9.5"), 0L)
            )
        )
        // 12345.678 × 9_876_543_210 = 121_929_511_... exact BigDecimal HALF_UP
        val expectedBase = BigDecimal("12345.678")
            .multiply(BigDecimal.valueOf(9_876_543_210L))
            .setScale(0, java.math.RoundingMode.HALF_UP).toLong()
        assertEquals(expectedBase, t.baseToman)
    }
}

class JalaliCalendarTest {

    // Known conversions (official Nowruz dates):
    // 1402/01/01 = 2023-03-21 · 1403/01/01 = 2024-03-20 · 1404/01/01 = 2025-03-21
    // 1405/01/01 = 2026-03-21 · 1970-01-01 = 1348/10/11 · 1403 is a leap year.
    @Test
    fun knownConversions() {
        assertEquals(JalaliDate(1402, 1, 1), JalaliCalendar.fromGregorian(GregorianDate(2023, 3, 21)))
        assertEquals(JalaliDate(1403, 1, 1), JalaliCalendar.fromGregorian(GregorianDate(2024, 3, 20)))
        assertEquals(JalaliDate(1404, 1, 1), JalaliCalendar.fromGregorian(GregorianDate(2025, 3, 21)))
        assertEquals(JalaliDate(1405, 1, 1), JalaliCalendar.fromGregorian(GregorianDate(2026, 3, 21)))
        assertEquals(JalaliDate(1348, 10, 11), JalaliCalendar.fromGregorian(GregorianDate(1970, 1, 1)))
        assertEquals(JalaliDate(1403, 12, 30), JalaliCalendar.fromGregorian(GregorianDate(2025, 3, 20)))
    }

    @Test
    fun leapYearsAndMonthLengths() {
        assertTrue(JalaliCalendar.isLeapYear(1403))
        assertTrue(!JalaliCalendar.isLeapYear(1404))
        assertEquals(30, JalaliCalendar.monthLength(1403, 12))
        assertEquals(29, JalaliCalendar.monthLength(1404, 12))
        assertEquals(31, JalaliCalendar.monthLength(1405, 6))
        assertEquals(30, JalaliCalendar.monthLength(1405, 7))
    }

    @Test
    fun roundTrip_epochDay() {
        // Every day across 2023..2027 must round-trip Jalali->epochDay->Jalali.
        var day = JalaliCalendar.toEpochDay(JalaliDate(1402, 1, 1))
        val end = JalaliCalendar.toEpochDay(JalaliDate(1406, 1, 1))
        while (day < end) {
            val jd = JalaliCalendar.fromEpochDay(day)
            assertTrue(JalaliCalendar.isValidDate(jd))
            assertEquals(day, JalaliCalendar.toEpochDay(jd))
            val back = JalaliCalendar.fromGregorian(JalaliCalendar.toGregorian(jd))
            assertEquals(jd, back)
            day++
        }
    }

    @Test
    fun parse_acceptsPaddedAndLegacyUnpadded() {
        assertEquals(JalaliDate(1405, 8, 22), JalaliCalendar.parse("1405/08/22"))
        assertEquals(JalaliDate(1405, 8, 22), JalaliCalendar.parse("1405/8/22"))
        assertEquals(JalaliDate(1405, 8, 22), JalaliCalendar.parse("1405/8/22 | 16:30"))
        assertEquals(null, JalaliCalendar.parse("1405/13/40"))
        assertEquals(null, JalaliCalendar.parse("garbage"))
        assertEquals("1405/08/22", JalaliCalendar.format(JalaliDate(1405, 8, 22)))
    }

    @Test
    fun weekday_knownDates() {
        // 2025-03-21 was a Friday; 2024-03-20 was a Wednesday.
        assertEquals("جمعه", JalaliCalendar.weekdayNameFa(JalaliDate(1404, 1, 1)))
        assertEquals("چهارشنبه", JalaliCalendar.weekdayNameFa(JalaliDate(1403, 1, 1)))
    }
}
