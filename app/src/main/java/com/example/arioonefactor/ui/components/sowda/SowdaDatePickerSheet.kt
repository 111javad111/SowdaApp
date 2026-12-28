package com.example.arioonefactor.ui.components.sowda

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.unit.dp
import com.example.arioonefactor.domain.jalali.JalaliCalendar
import com.example.arioonefactor.ui.theme.sowda.LocalSowdaSurfaces
import com.example.arioonefactor.ui.theme.sowda.SowdaShapes
import com.example.arioonefactor.ui.theme.sowda.neuPressed
import com.example.arioonefactor.ui.theme.sowda.neuRaised

/**
 * Jalali date picker bottom sheet (Stitch `sowda_date_picker`).
 * Unlike the legacy [com.example.arioonefactor.utils.PersianDatePickerDialog],
 * future dates are allowed (needed for invoice due dates / reminders).
 * Pure domain calendar — Saturday-first grid, Persian month names.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SowdaDatePickerSheet(
    initial: JalaliCalendar.JalaliDate,
    onDateSelected: (JalaliCalendar.JalaliDate) -> Unit,
    onDismissRequest: () -> Unit,
    title: String = "انتخاب تاریخ"
) {
    val surfaces = LocalSowdaSurfaces.current
    var year by remember { mutableIntStateOf(initial.year) }
    var month by remember { mutableIntStateOf(initial.month) }
    var day by remember { mutableIntStateOf(initial.day) }

    fun clampDay() {
        day = day.coerceIn(1, JalaliCalendar.monthLength(year, month))
    }

    ModalBottomSheet(
        onDismissRequest = onDismissRequest,
        containerColor = surfaces.canvas
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp)
                .padding(bottom = 24.dp)
        ) {
            Text(title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                JalaliCalendar.formatLong(JalaliCalendar.JalaliDate(year, month, day)),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(18.dp))
            // Month navigation
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = {
                    month -= 1; if (month < 1) { month = 12; year -= 1 }; clampDay()
                }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "ماه قبل", tint = surfaces.textPrimary) }
                Text(
                    "${JalaliCalendar.monthNameFa(month)} ${year.toString().toFaDigits()}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = surfaces.textPrimary
                )
                IconButton(onClick = {
                    month += 1; if (month > 12) { month = 1; year += 1 }; clampDay()
                }) { Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "ماه بعد", tint = surfaces.textPrimary) }
            }

            // Year stepper
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center, modifier = Modifier.fillMaxWidth()) {
                IconButton(onClick = { year -= 1; clampDay() }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "سال قبل", tint = surfaces.textHelper)
                }
                Text(year.toString().toFaDigits(), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = surfaces.textPrimary)
                IconButton(onClick = { year += 1; clampDay() }) {
                    Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "سال بعد", tint = surfaces.textHelper)
                }
            }

            Spacer(Modifier.height(14.dp))
            // Weekday header (Saturday first)
            Row(modifier = Modifier.fillMaxWidth()) {
                JalaliCalendar.weekdayNamesFa.forEach { name ->
                    Text(
                        name.take(2),
                        style = MaterialTheme.typography.labelSmall,
                        color = surfaces.textHelper,
                        modifier = Modifier.weight(1f),
                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            // Day grid
            val firstWeekday = JalaliCalendar.weekdayIndex(JalaliCalendar.JalaliDate(year, month, 1))
            val daysInMonth = JalaliCalendar.monthLength(year, month)
            val cells = firstWeekday + daysInMonth
            val rows = (cells + 6) / 7
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (r in 0 until rows) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                        for (c in 0..6) {
                            val dayNum = r * 7 + c - firstWeekday + 1
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp)
                                    .clip(SowdaShapes.Card)
                                    .then(
                                        when {
                                            dayNum in 1..daysInMonth && dayNum == day ->
                                                Modifier.background(MaterialTheme.colorScheme.primary, SowdaShapes.Card)
                                            dayNum in 1..daysInMonth ->
                                                Modifier.neuRaised(surfaces, SowdaShapes.Card, elevation = 3f)
                                            else -> Modifier.neuPressed(surfaces, SowdaShapes.Card)
                                        }
                                    )
                                    .clickable(enabled = dayNum in 1..daysInMonth) { day = dayNum },
                                contentAlignment = Alignment.Center
                            ) {
                                if (dayNum in 1..daysInMonth) {
                                    Text(
                                        dayNum.toString().toFaDigits(),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        color = if (dayNum == day) Color.White else surfaces.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(20.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                SowdaNeuButton(
                    text = "امروز",
                    onClick = {
                        val now = JalaliCalendar.fromEpochMillis(
                            System.currentTimeMillis(),
                            com.example.arioonefactor.repository.LedgerRepository.TEHRAN_OFFSET_MILLIS
                        )
                        year = now.year; month = now.month; day = now.day
                    },
                    modifier = Modifier.weight(1f)
                )
                SowdaPrimaryButton(
                    text = "تأیید تاریخ",
                    onClick = { onDateSelected(JalaliCalendar.JalaliDate(year, month, day)) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}
