package com.example.arioonefactor.utils

import com.example.arioonefactor.ui.components.SowdaAlertDialog
import com.example.arioonefactor.ui.components.SowdaIconButton
import com.example.arioonefactor.ui.components.SowdaSurface
import com.example.arioonefactor.ui.components.SowdaTextButton

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.arioonefactor.ui.screans.isShamsiLeapYear
import com.example.arioonefactor.ui.screans.normalizeShamsi
import com.example.arioonefactor.ui.screans.shamsiWeekdayIndex
import com.example.arioonefactor.ui.screans.shamsiAddDays

enum class CalendarViewMode { DAYS, MONTHS, YEARS }

/* ══════════════════════════════════════════════════════════════
 *  توابع تقویمی — همه از ShamsiDateUtils می‌آیند
 * ══════════════════════════════════════════════════════════════ */

/**
 * طول ماه شمسی.
 *   ماه ۱ تا ۶  → ۳۱ روز
 *   ماه ۷ تا ۱۱ → ۳۰ روز
 *   اسفند       → ۲۹ روز، در سال کبیسه ۳۰ روز
 */
fun persianMonthLength(year: Int, month: Int): Int = when (month) {
    in 1..6 -> 31
    in 7..11 -> 30
    else -> if (isShamsiLeapYear(year)) 30 else 29
}

/**
 * روز اول ماه در کدام ستون هفته می‌افتد؟
 * شنبه = ۰ ... جمعه = ۶
 */
fun firstWeekdayOfMonth(year: Int, month: Int): Int =
    shamsiWeekdayIndex(String.format(java.util.Locale.US, "%04d/%02d/01", year, month))

/* ══════════════════════════════════════════════════════════════
 *  دیالوگ انتخاب تاریخ
 * ══════════════════════════════════════════════════════════════ */

@Composable
fun PersianDatePickerDialog(
    maxYear: Int,
    maxMonth: Int,
    maxDay: Int,
    initialYear: Int,
    initialMonth: Int,
    initialDay: Int,
    minYear: Int = 1395,
    onDateSelected: (year: Int, month: Int, day: Int) -> Unit,
    onDismissRequest: () -> Unit
) {
    var selectedYear by remember { mutableIntStateOf(initialYear) }
    var selectedMonth by remember { mutableIntStateOf(initialMonth) }
    var selectedDay by remember { mutableIntStateOf(initialDay) }
    var viewMode by remember { mutableStateOf(CalendarViewMode.DAYS) }

    val persianMonths = remember {
        listOf(
            "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
            "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
        )
    }

    // ⭐ طول واقعی ماه انتخاب‌شده
    val monthLength = remember(selectedYear, selectedMonth) {
        persianMonthLength(selectedYear, selectedMonth)
    }

    // ⭐ سقف مجاز روز — یا طول ماه، یا تاریخ امروز اگر در همان ماه باشیم
    val maxDayAllowed = remember(selectedYear, selectedMonth, monthLength) {
        if (selectedYear == maxYear && selectedMonth == maxMonth)
            minOf(maxDay, monthLength)
        else monthLength
    }

    // اگر روز انتخابی از سقف بیشتر شد، برگردانش
    LaunchedEffect(maxDayAllowed) {
        if (selectedDay > maxDayAllowed) selectedDay = maxDayAllowed
    }

    // ⭐ روز اول ماه در کدام ستون است
    val firstWeekday = remember(selectedYear, selectedMonth) {
        firstWeekdayOfMonth(selectedYear, selectedMonth)
    }

    val canGoPrev = selectedYear > minYear || selectedMonth > 1
    val canGoNext = selectedYear < maxYear ||
            (selectedYear == maxYear && selectedMonth < maxMonth)

    SowdaAlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            SowdaTextButton(
                onClick = {
                    onDateSelected(selectedYear, selectedMonth, selectedDay)
                    onDismissRequest()
                }
            ) {
                Text("تایید", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            SowdaTextButton(onClick = onDismissRequest) { Text("انصراف") }
        },
        containerColor = MaterialTheme.colorScheme.background,
        title = {
            Text(
                PersianDateUtils.formatDateToDisplay(
                    selectedYear, selectedMonth, selectedDay
                ),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {

                // ─── نوار سال و ماه ───
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // ماه قبل
                    SowdaIconButton(
                        onClick = {
                            if (selectedMonth > 1) selectedMonth--
                            else if (selectedYear > minYear) {
                                selectedYear--
                                selectedMonth = 12
                            }
                        },
                        enabled = canGoPrev && viewMode == CalendarViewMode.DAYS,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            "ماه قبل",
                            tint = if (canGoPrev && viewMode == CalendarViewMode.DAYS)
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        HeaderChip(
                            text = persianMonths[selectedMonth - 1],
                            selected = viewMode == CalendarViewMode.MONTHS,
                            onClick = {
                                viewMode = if (viewMode == CalendarViewMode.MONTHS)
                                    CalendarViewMode.DAYS else CalendarViewMode.MONTHS
                            }
                        )
                        HeaderChip(
                            text = "$selectedYear",
                            selected = viewMode == CalendarViewMode.YEARS,
                            onClick = {
                                viewMode = if (viewMode == CalendarViewMode.YEARS)
                                    CalendarViewMode.DAYS else CalendarViewMode.YEARS
                            }
                        )
                    }

                    // ماه بعد
                    SowdaIconButton(
                        onClick = {
                            if (selectedMonth < 12) selectedMonth++
                            else if (selectedYear < maxYear) {
                                selectedYear++
                                selectedMonth = 1
                            }
                        },
                        enabled = canGoNext && viewMode == CalendarViewMode.DAYS,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            "ماه بعد",
                            tint = if (canGoNext && viewMode == CalendarViewMode.DAYS)
                                MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                        )
                    }
                }

                HorizontalDivider(
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                )
                Spacer(Modifier.height(12.dp))

                when (viewMode) {
                    CalendarViewMode.DAYS -> DaysGrid(
                        monthLength = monthLength,
                        firstWeekday = firstWeekday,
                        selectedDay = selectedDay,
                        maxDayAllowed = maxDayAllowed,
                        onDaySelected = { selectedDay = it }
                    )

                    CalendarViewMode.MONTHS -> MonthsGrid(
                        months = persianMonths,
                        selectedMonth = selectedMonth,
                        maxMonthAllowed = if (selectedYear == maxYear) maxMonth else 12,
                        onMonthSelected = {
                            selectedMonth = it
                            viewMode = CalendarViewMode.DAYS
                        }
                    )

                    CalendarViewMode.YEARS -> YearsGrid(
                        minYear = minYear,
                        maxYear = maxYear,
                        selectedYear = selectedYear,
                        onYearSelected = { y ->
                            selectedYear = y
                            if (y == maxYear && selectedMonth > maxMonth) {
                                selectedMonth = maxMonth
                            }
                            viewMode = CalendarViewMode.DAYS
                        }
                    )
                }
            }
        }
    )
}

@Composable
private fun HeaderChip(text: String, selected: Boolean, onClick: () -> Unit) {
    SowdaSurface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = if (selected)
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
        else Color.Transparent
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (selected) MaterialTheme.colorScheme.primary
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
        )
    }
}

/* ══════════════════════════════════════════════════════════════
 *  شبکهٔ روزها — با چیدمان درست
 * ══════════════════════════════════════════════════════════════ */

@Composable
private fun DaysGrid(
    monthLength: Int,
    firstWeekday: Int,
    selectedDay: Int,
    maxDayAllowed: Int,
    onDaySelected: (Int) -> Unit
) {
    val weekDays = remember { listOf("ش", "ی", "د", "س", "چ", "پ", "ج") }

    // ⭐ ساخت شبکه: خانه‌های خالی ابتدا + روزهای واقعی ماه
    //    null یعنی خانهٔ خالی
    val cells = remember(monthLength, firstWeekday) {
        buildList {
            repeat(firstWeekday) { add(null) }
            for (d in 1..monthLength) add(d)
            // تکمیل هفتهٔ آخر
            while (size % 7 != 0) add(null)
        }
    }
    val weeks = remember(cells) { cells.chunked(7) }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {

        // سرستون‌ها
        Row(modifier = Modifier.fillMaxWidth()) {
            weekDays.forEach { d ->
                Text(
                    text = d,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.45f)
                )
            }
        }

        Spacer(Modifier.height(2.dp))

        weeks.forEach { week ->
            Row(modifier = Modifier.fillMaxWidth()) {
                week.forEach { day ->
                    if (day == null) {
                        Spacer(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                        )
                    } else {
                        val isSelected = day == selectedDay
                        val isEnabled = day <= maxDayAllowed

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .padding(2.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isSelected) MaterialTheme.colorScheme.primary
                                    else Color.Transparent
                                )
                                .clickable(enabled = isEnabled) { onDaySelected(day) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$day",
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = if (isSelected) FontWeight.Bold
                                else FontWeight.Normal,
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                    !isEnabled -> MaterialTheme.colorScheme.onSurface
                                        .copy(alpha = 0.22f)
                                    else -> MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  شبکهٔ ماه‌ها
 * ══════════════════════════════════════════════════════════════ */

@Composable
private fun MonthsGrid(
    months: List<String>,
    selectedMonth: Int,
    maxMonthAllowed: Int,
    onMonthSelected: (Int) -> Unit
) {
    val rows = remember(months) {
        months.mapIndexed { i, name -> (i + 1) to name }.chunked(3)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        rows.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { (num, name) ->
                    val isSelected = num == selectedMonth
                    val isEnabled = num <= maxMonthAllowed

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                            )
                            .clickable(enabled = isEnabled) { onMonthSelected(num) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = name,
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = if (isSelected) FontWeight.Bold
                            else FontWeight.Normal,
                            color = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                !isEnabled -> MaterialTheme.colorScheme.onSurface
                                    .copy(alpha = 0.25f)
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  شبکهٔ سال‌ها — با اسکرول خودکار به سال انتخابی
 * ══════════════════════════════════════════════════════════════ */

@Composable
private fun YearsGrid(
    minYear: Int,
    maxYear: Int,
    selectedYear: Int,
    onYearSelected: (Int) -> Unit
) {
    val rows = remember(minYear, maxYear) {
        (minYear..maxYear).toList().chunked(3)
    }
    val listState = rememberLazyListState()

    // اسکرول خودکار به ردیف سال انتخاب‌شده
    LaunchedEffect(Unit) {
        val idx = rows.indexOfFirst { selectedYear in it }
        if (idx > 1) listState.scrollToItem(idx - 1)
    }

    LazyColumn(
        state = listState,
        modifier = Modifier.height(240.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(rows) { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { year ->
                    val isSelected = year == selectedYear
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurface.copy(alpha = 0.04f)
                            )
                            .clickable { onYearSelected(year) }
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$year",
                            style = MaterialTheme.typography.bodyMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimary
                            else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
}

/* ══════════════════════════════════════════════════════════════
 *  ابزار تاریخ
 * ══════════════════════════════════════════════════════════════ */

object PersianDateUtils {

    val months = listOf(
        "فروردین", "اردیبهشت", "خرداد", "تیر", "مرداد", "شهریور",
        "مهر", "آبان", "آذر", "دی", "بهمن", "اسفند"
    )

    /** "۹ مرداد ۱۴۰۵" — فقط برای نمایش */
    fun formatDateToDisplay(year: Int, month: Int, day: Int): String {
        if (month !in 1..12) return "$year/$month/$day"
        return "$day ${months[month - 1]} $year"
    }

    /** "1405/05/09" → "۹ مرداد ۱۴۰۵" — فقط برای نمایش */
    fun prettyDate(standard: String): String {
        val t = parseStandardDate(standard) ?: return standard
        return formatDateToDisplay(t.first, t.second, t.third)
    }

    /** "1405/5/9" یا "1405/05/09 | 14:30" → Triple(1405, 5, 9) */
    fun parseStandardDate(dateStr: String?): Triple<Int, Int, Int>? = try {
        val p = normalizeShamsi(dateStr).split("/").map { it.toInt() }
        if (p.size >= 3) Triple(p[0], p[1], p[2]) else null
    } catch (e: Exception) {
        null
    }

    /** Triple → "1405/05/09" */
    fun toStandard(year: Int, month: Int, day: Int): String =
        String.format(java.util.Locale.US, "%04d/%02d/%02d", year, month, day)

    /**
     * بازه‌های زمانی — خروجی فرمت استاندارد "yyyy/MM/dd"
     *
     * @param key          "Month" | "ThirtyDay" | "ThreeMonth" | "year" | "All"
     * @param todayStr     تاریخ امروز (هر فرمتی که normalizeShamsi بفهمد)
     * @param earliestStr  قدیمی‌ترین تاریخ سند مشتری — فقط برای "All"
     *
     * ── چرا ۳۰ روزه عوض شد؟ ──
     * قبلاً «۳۰ روزه» یعنی month - 1 بود، یعنی «یک ماه قبل».
     * ولی ماه‌های ۱ تا ۶ سی‌ویک روزه‌اند، پس یک ماه ≠ ۳۰ روز.
     *
     *   ۲۰ مرداد ۱۴۰۵ منهای ۳۰ روز  =  ۲۱ تیر ۱۴۰۵   (نه ۲۰ تیر)
     *   ۲۰ مرداد ۱۴۰۵ منهای ۹۰ روز  =  ۲۳ اردیبهشت ۱۴۰۵
     *
     * حالا با shamsiAddDays حساب می‌شود که دقیقاً روی JDN کار می‌کند،
     * پس طول ماه‌ها و سال کبیسه هر دو خودکار درست‌اند.
     */
    fun getIntervalDates(
        key: String,
        todayStr: String,
        earliestStr: String? = null
    ): Pair<String, String> {

        val (year, month, _) = parseStandardDate(todayStr) ?: Triple(1405, 1, 1)
        val today = normalizeShamsi(todayStr).ifBlank { toStandard(year, month, 1) }

        return when (key) {
            // از اول همین ماه تا امروز
            "Month" -> toStandard(year, month, 1) to today

            // ⭐ دقیقاً ۳۰ روز عقب  →  ۲۰ مرداد ۱۴۰۵ = ۲۱ تیر ۱۴۰۵
            "ThirtyDay" -> shamsiAddDays(today, -30) to today

            // ⭐ دقیقاً ۹۰ روز عقب  →  ۲۰ مرداد ۱۴۰۵ = ۲۳ اردیبهشت ۱۴۰۵
            "ThreeMonth" -> shamsiAddDays(today, -90) to today

            // از اول فروردین امسال تا امروز
            "year" -> toStandard(year, 1, 1) to today

            // از قدیمی‌ترین سند مشتری تا امروز
            "All" -> {
                val from = normalizeShamsi(earliestStr)
                (if (from.isNotBlank()) from else toStandard(year, 1, 1)) to today
            }

            else -> today to today
        }
    }
}
