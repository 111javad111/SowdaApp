package com.example.arioonefactor.repository

import com.example.arioonefactor.data.local.db.DataBase
import com.example.arioonefactor.data.local.db.dao.ProductSalesRow
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import javax.inject.Inject
import javax.inject.Singleton

/**
 * SQL-side aggregates for dashboard / analytics / product report.
 *
 * Replaces the legacy approach (loading every ReceiptItem into memory and
 * filtering by unpadded Jalali strings with a buggy prefix match — see
 * PHASE1_AUDIT defect #1/#6). Ranges are Jalali days converted to epoch-millis
 * bounds in Asia/Tehran (UTC+03:30, no DST since 2022) and matched against
 * `Receipt.createdAt`, which every receipt has.
 */
@Singleton
class ReportRepository @Inject constructor(
    private val db: DataBase
) {

    data class DayRange(val fromEpochDay: Long, val toEpochDayInclusive: Long) {
        fun toMillisBounds(): Pair<Long, Long> = Pair(
            JalaliCalendar.fromEpochDay(fromEpochDay).let {
                JalaliCalendar.startOfDayMillis(it, TEHRAN_OFFSET_MILLIS)
            },
            JalaliCalendar.fromEpochDay(toEpochDayInclusive).let {
                JalaliCalendar.startOfDayMillis(JalaliCalendar.addDays(it, 1), TEHRAN_OFFSET_MILLIS)
            }
        )
    }

    data class SalesSummary(
        val salesFinal: Long,
        val collected: Long,
        val returns: Long,
        val profit: Long,
        val invoiceCount: Int
    ) {
        val outstanding: Long get() = salesFinal - collected
    }

    fun todayJalali(nowMillis: Long = System.currentTimeMillis()): JalaliCalendar.JalaliDate =
        JalaliCalendar.fromEpochMillis(nowMillis, TEHRAN_OFFSET_MILLIS)

    fun todayRange(nowMillis: Long = System.currentTimeMillis()): DayRange {
        val day = JalaliCalendar.toEpochDay(todayJalali(nowMillis))
        return DayRange(day, day)
    }

    fun lastDaysRange(days: Int, nowMillis: Long = System.currentTimeMillis()): DayRange {
        val today = JalaliCalendar.toEpochDay(todayJalali(nowMillis))
        return DayRange(today - (days - 1).coerceAtLeast(0), today)
    }

    fun jalaliMonthRange(year: Int, month: Int): DayRange {
        val from = JalaliCalendar.toEpochDay(JalaliCalendar.JalaliDate(year, month, 1))
        val to = JalaliCalendar.toEpochDay(
            JalaliCalendar.JalaliDate(year, month, JalaliCalendar.monthLength(year, month))
        )
        return DayRange(from, to)
    }

    fun jalaliYearRange(year: Int): DayRange {
        val from = JalaliCalendar.toEpochDay(JalaliCalendar.JalaliDate(year, 1, 1))
        val to = JalaliCalendar.toEpochDay(JalaliCalendar.JalaliDate(year, 12, 31))
        return DayRange(from, to)
    }

    suspend fun salesSummary(range: DayRange): SalesSummary = withContext(Dispatchers.IO) {
        val (from, to) = range.toMillisBounds()
        SalesSummary(
            salesFinal = db.receiptDao().sumFinalInRange(from, to),
            collected = db.receiptDao().sumPaidInRange(from, to),
            returns = db.receiptItemDao().sumReturnsInRange(from, to),
            profit = db.receiptItemDao().sumProfitInRange(from, to),
            invoiceCount = db.receiptDao().countInRange(from, to)
        )
    }

    suspend fun productReport(range: DayRange): List<ProductSalesRow> = withContext(Dispatchers.IO) {
        val (from, to) = range.toMillisBounds()
        db.receiptItemDao().productSalesReport(from, to)
    }

    /** Daily sales-final series for charts (one point per Jalali day in range). */
    suspend fun dailySeries(range: DayRange): List<Pair<JalaliCalendar.JalaliDate, Long>> =
        withContext(Dispatchers.IO) {
            val out = mutableListOf<Pair<JalaliCalendar.JalaliDate, Long>>()
            var day = range.fromEpochDay
            while (day <= range.toEpochDayInclusive) {
                val jd = JalaliCalendar.fromEpochDay(day)
                val single = DayRange(day, day)
                val (from, to) = single.toMillisBounds()
                out.add(jd to db.receiptDao().sumFinalInRange(from, to))
                day++
            }
            out
        }

    companion object {
        const val TEHRAN_OFFSET_MILLIS: Long = LedgerRepository.TEHRAN_OFFSET_MILLIS
    }
}
