package com.example.arioonefactor.base

import android.icu.util.Calendar
import android.icu.util.ULocale
import android.os.Build
import androidx.annotation.RequiresApi
import javax.inject.Inject
import android.icu.text.SimpleDateFormat // 👈 این ایمپورت را اضافه کن

class PersianDate @Inject constructor(){

    // تقویم را بر اساس لوکال ایران و تقویم شمسی تنظیم می‌کنیم
    @RequiresApi(Build.VERSION_CODES.N)
    private val locale = ULocale("fa_IR@calendar=persian")
    @RequiresApi(Build.VERSION_CODES.N)
    private var calendar: Calendar = Calendar.getInstance(locale)

    /** Use one fresh calendar snapshot, including when the process survives midnight. */
    fun today(): String {
        val now = Calendar.getInstance(locale)
        return java.lang.String.format(java.util.Locale.US, "%04d/%02d/%02d",
            now.get(Calendar.YEAR), now.get(Calendar.MONTH) + 1, now.get(Calendar.DAY_OF_MONTH))
    }

    fun nowTime(): String {
        val now = Calendar.getInstance(locale)
        return java.lang.String.format(java.util.Locale.US, "%02d:%02d:%02d",
            now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE), now.get(Calendar.SECOND))
    }

    // متدی برای به‌روزرسانی زمان به لحظه فعلی سیستم
    @RequiresApi(Build.VERSION_CODES.N)
    fun updateToNow() {
        calendar = Calendar.getInstance(locale)
    }

    val year: Int
        @RequiresApi(Build.VERSION_CODES.N)
        get() = calendar.get(Calendar.YEAR)

    // ماه‌ها در تقویم از 0 شروع می‌شوند، بنابراین با 1 جمع می‌کنیم
    val month: Int
        @RequiresApi(Build.VERSION_CODES.N)
        get() = calendar.get(Calendar.MONTH) + 1

    val dayOfMonth: Int
        @RequiresApi(Build.VERSION_CODES.N)
        get() = calendar.get(Calendar.DAY_OF_MONTH)

    val hour: Int
        @RequiresApi(Build.VERSION_CODES.N)
        get() = calendar.get(Calendar.HOUR_OF_DAY) // فرمت 24 ساعته

    val minute: Int
        @RequiresApi(Build.VERSION_CODES.N)
        get() = calendar.get(Calendar.MINUTE)

    val second: Int
        @RequiresApi(Build.VERSION_CODES.N)
        get() = calendar.get(Calendar.SECOND)

    // دریافت نام روز هفته به صورت رشته (String)
    val dayOfWeekName: String
        @RequiresApi(Build.VERSION_CODES.N)
        get() {
            return when (calendar.get(Calendar.DAY_OF_WEEK)) {
                Calendar.SATURDAY -> "شنبه"
                Calendar.SUNDAY -> "یک‌شنبه"
                Calendar.MONDAY -> "دوشنبه"
                Calendar.TUESDAY -> "سه‌شنبه"
                Calendar.WEDNESDAY -> "چهارشنبه"
                Calendar.THURSDAY -> "پنج‌شنبه"
                Calendar.FRIDAY -> "جمعه"
                else -> "نامشخص"
            }
        }

    // یک خروجی فرمت شده و آماده برای نمایش
    val formattedDateTime: String
        @RequiresApi(Build.VERSION_CODES.N)
        get() = "$dayOfWeekName $year/$month/$dayOfMonth - $hour:$minute:$second"



    val monthName: String
        @RequiresApi(Build.VERSION_CODES.N)
        get() {
            // فرمت "MMMM" نام کامل ماه را به زبان لوکال (فارسی) برمی‌گرداند
            val formatter = SimpleDateFormat("MMMM", locale)
            return formatter.format(calendar.time)
        }
}
