package com.example.arioonefactor.domain.jalali

/**
 * Pure-Kotlin Jalali (Persian) calendar — no Android dependencies.
 *
 * Arithmetic Persian calendar (Jalaali algorithm, 33-year cycle breaks),
 * the same rules ICU's `fa_IR@calendar=persian` uses for modern dates, so
 * values stay consistent with the legacy `PersianDate` strings already
 * stored in user databases. Gregorian side uses Howard Hinnant's
 * days-from-civil algorithm (exact, proleptic Gregorian).
 *
 * Canonical storage format produced here is ZERO-PADDED `yyyy/MM/dd`
 * (legacy rows may be unpadded like `1405/2/13`; parsers accept both).
 */
object JalaliCalendar {

    data class JalaliDate(val year: Int, val month: Int, val day: Int) {
        override fun toString(): String = format(this)
    }

    data class GregorianDate(val year: Int, val month: Int, val day: Int)

    val monthNamesFa = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    /** Saturday-first weekday names (index 0 = Saturday). */
    val weekdayNamesFa = listOf(
        "شنبه", "یک‌شنبه", "دوشنبه", "سه‌شنبه", "چهارشنبه", "پنج‌شنبه", "جمعه"
    )

    private val breaks = intArrayOf(
        -61, 9, 38, 199, 426, 686, 756, 818, 1111, 1181, 1210,
        1635, 2060, 2097, 2192, 2262, 2324, 2394, 2456, 3178
    )

    private fun div(a: Int, b: Int): Int = a / b
    private fun mod(a: Int, b: Int): Int = a - (a / b) * b

    private fun floorDiv(a: Long, b: Long): Long {
        val q = a / b
        return if (a % b != 0L && (a xor b) < 0) q - 1 else q
    }

    // ───────────────────────── Gregorian ⇄ epoch day ─────────────────────────

    /** Days since 1970-01-01 (Hinnant days_from_civil). */
    fun daysFromCivil(y0: Int, m: Int, d: Int): Long {
        var y = y0
        y -= if (m <= 2) 1 else 0
        val era = floorDiv(y.toLong(), 400)
        val yoe = y - era * 400                       // [0, 399]
        val doy = (153 * (if (m > 2) m - 3 else m + 9) + 2) / 5 + d - 1
        val doe = yoe * 365 + yoe / 4 - yoe / 100 + doy
        return era * 146097 + doe - 719468
    }

    /** Inverse of [daysFromCivil]. */
    fun civilFromDays(z0: Long): GregorianDate {
        val z = z0 + 719468
        val era = floorDiv(z, 146097)
        val doe = z - era * 146097                    // [0, 146096]
        val yoe = (doe - doe / 1460 + doe / 36524 - doe / 146096) / 365
        var y = yoe + era * 400
        val doy = doe - (365 * yoe + yoe / 4 - yoe / 100)
        val mp = (5 * doy + 2) / 153                  // [0, 11]
        val d = doy - (153 * mp + 2) / 5 + 1          // [1, 31]
        val m = if (mp < 10) mp + 3 else mp - 9       // [1, 12]
        if (m <= 2) y += 1
        return GregorianDate(y.toInt(), m.toInt(), d.toInt())
    }

    private const val JDN_OF_EPOCH = 2440588L         // Julian day number of 1970-01-01

    fun gregorianToJdn(g: GregorianDate): Long =
        daysFromCivil(g.year, g.month, g.day) + JDN_OF_EPOCH

    fun jdnToGregorian(jdn: Long): GregorianDate = civilFromDays(jdn - JDN_OF_EPOCH)

    // ───────────────────────── Jalali core (Jalaali) ─────────────────────────

    /** Years-since-leap from the Jalaali breaks algorithm (0 ⇒ leap year). */
    private fun jalCalLeap(jy: Int): Int {
        require(jy >= breaks[0] && jy < breaks.last()) { "Jalali year out of supported range: $jy" }
        var jp = breaks[0]
        var jump = 0
        var i = 1
        while (i < breaks.size) {
            val jm = breaks[i]
            jump = jm - jp
            if (jy < jm) break
            jp = jm
            i++
        }
        var n = jy - jp
        if (jump - n < 6) n = n - jump + div(jump + 4, 33) * 33
        var leap = mod(mod(n + 1, 33) - 1, 4)
        if (leap == -1) leap = 4
        return leap
    }

    /**
     * Julian day number of Farvardin 1 of [jy].
     *
     * Computed from a verified anchor — 1403/01/01 = 2024-03-20 (official
     * Nowruz) — by counting leap years outward with [jalCalLeap]. This avoids
     * the Gregorian-leap bookkeeping of the classic `march` formula and is
     * exact for the whole supported break range; cost is O(|jy − 1403|).
     */
    fun farvardinJdn(jy: Int): Long {
        val anchorYear = 1403
        val anchorJdn = gregorianToJdn(GregorianDate(2024, 3, 20))
        if (jy == anchorYear) return anchorJdn
        var days = 0L
        if (jy > anchorYear) {
            for (y in anchorYear until jy) days += if (isLeapYear(y)) 366L else 365L
        } else {
            for (y in jy until anchorYear) days -= if (isLeapYear(y)) 366L else 365L
        }
        return anchorJdn + days
    }

    /** Julian day number of a Jalali date. */
    fun jalaliToJdn(jd: JalaliDate): Long {
        val dayOfYear0 = (jd.month - 1) * 31 - div(jd.month, 7) * (jd.month - 7) + jd.day - 1
        return farvardinJdn(jd.year) + dayOfYear0
    }

    /** Jalali date of a Julian day number. */
    fun jdnToJalali(jdn: Long): JalaliDate {
        var jy = jdnToGregorian(jdn).year - 621
        while (jdn < farvardinJdn(jy)) jy--
        while (jdn >= farvardinJdn(jy + 1)) jy++
        val k = (jdn - farvardinJdn(jy)).toInt()
        return if (k < 186) {
            JalaliDate(jy, 1 + div(k, 31), mod(k, 31) + 1)
        } else {
            val k2 = k - 186
            JalaliDate(jy, 7 + div(k2, 30), mod(k2, 30) + 1)
        }
    }

    // ───────────────────────── Public API ─────────────────────────

    fun isLeapYear(jy: Int): Boolean = jalCal(jy).leap == 0

    fun monthLength(jy: Int, jm: Int): Int = when (jm) {
        in 1..6 -> 31
        in 7..11 -> 30
        12 -> if (isLeapYear(jy)) 30 else 29
        else -> throw IllegalArgumentException("Jalali month out of range: $jm")
    }

    fun yearLength(jy: Int): Int = if (isLeapYear(jy)) 366 else 365

    fun isValidDate(jd: JalaliDate): Boolean =
        jd.month in 1..12 && jd.day in 1..monthLength(jd.year, jd.month)

    /** Days since 1970-01-01 (UTC) for a Jalali calendar day. */
    fun toEpochDay(jd: JalaliDate): Long = jalaliToJdn(jd) - JDN_OF_EPOCH

    fun fromEpochDay(epochDay: Long): JalaliDate = jdnToJalali(epochDay + JDN_OF_EPOCH)

    fun fromGregorian(g: GregorianDate): JalaliDate = jdnToJalali(gregorianToJdn(g))

    fun toGregorian(jd: JalaliDate): GregorianDate = jdnToGregorian(jalaliToJdn(jd))

    fun fromEpochMillis(epochMillis: Long, offsetMillis: Long = 0L): JalaliDate {
        val epochDay = floorDiv(epochMillis + offsetMillis, 86_400_000L)
        return fromEpochDay(epochDay)
    }

    /** Start-of-day epoch millis (UTC+offset) for a Jalali date. */
    fun startOfDayMillis(jd: JalaliDate, offsetMillis: Long = 0L): Long =
        toEpochDay(jd) * 86_400_000L - offsetMillis

    fun addDays(jd: JalaliDate, days: Long): JalaliDate = fromEpochDay(toEpochDay(jd) + days)

    /** Saturday=0 … Friday=6 (1970-01-01 was Thursday → offset 5). */
    fun weekdayIndex(jd: JalaliDate): Int {
        val epochDay = toEpochDay(jd)
        val thuBased = mod(epochDay.toInt(), 7)
        // epochDay 0 = Thursday (index 5 when Saturday=0)
        val idx = (thuBased + 5) % 7
        return if (idx < 0) idx + 7 else idx
    }

    fun weekdayNameFa(jd: JalaliDate): String = weekdayNamesFa[weekdayIndex(jd)]

    fun monthNameFa(jm: Int): String = monthNamesFa[jm - 1]

    /** Canonical zero-padded storage form: `1405/08/22`. */
    fun format(jd: JalaliDate): String =
        "${jd.year.toString().padStart(4, '0')}/${jd.month.toString().padStart(2, '0')}/${jd.day.toString().padStart(2, '0')}"

    /** Display form: `۲۲ آبان ۱۴۰۵` (Latin digits; presentation layer localises). */
    fun formatLong(jd: JalaliDate): String = "${jd.day} ${monthNameFa(jd.month)} ${jd.year}"

    /** Accepts padded (`1405/08/22`), legacy unpadded (`1405/8/22`), and `1405/08/22 | 14:30`. */
    fun parse(text: String?): JalaliDate? {
        if (text.isNullOrBlank()) return null
        val head = text.substringBefore('|').trim()
        val parts = head.split('/').map { it.trim().filter { c -> c.isDigit() } }
        if (parts.size < 3 || parts.any { it.isEmpty() }) return null
        val jd = runCatching {
            JalaliDate(parts[0].toInt(), parts[1].toInt(), parts[2].toInt())
        }.getOrNull() ?: return null
        return if (isValidDate(jd)) jd else null
    }

    /** First day (JDN) of Jalali year [jy] — exposed for range queries. */
    fun yearStartJdn(jy: Int): Long = farvardinJdn(jy)
}
