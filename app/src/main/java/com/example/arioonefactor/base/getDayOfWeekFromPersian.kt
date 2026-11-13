package com.example.arioonefactor.base


import android.icu.util.Calendar
import android.icu.util.ULocale
import android.os.Build
import androidx.annotation.RequiresApi

@RequiresApi(Build.VERSION_CODES.N)
fun getDayOfWeekFromPersian(persianDateStr: String): String {
    return try {
        // تفکیک سال، ماه و روز
        val parts = persianDateStr.split("/")
        val year = parts[0].toInt()
        val month = parts[1].toInt()
        val day = parts[2].toInt()

        // ساخت کلندری با لوکال فارسی و تقویم شمسی
        val locale = ULocale("fa_IR@calendar=persian")

        // حالا این متد ULocale را به درستی می‌شناسد
        val calendar = Calendar.getInstance(locale)

        // ست کردن تاریخ
        calendar[Calendar.YEAR] = year
        calendar[Calendar.MONTH] = month - 1
        calendar[Calendar.DAY_OF_MONTH] = day

        // استخراج دقیق روز هفته
        when (calendar.get(Calendar.DAY_OF_WEEK)) {
            Calendar.SATURDAY -> "Saturday"
            Calendar.SUNDAY -> "Sunday"
            Calendar.MONDAY -> "Monday"
            Calendar.TUESDAY -> "Tuesday"
            Calendar.WEDNESDAY -> "Wednesday"
            Calendar.THURSDAY -> "Thursday"
            Calendar.FRIDAY -> "Friday"
            else -> "All"
        }
    } catch (e: Exception) {
        e.printStackTrace()
        "All"
    }
}

//@RequiresApi(Build.VERSION_CODES.N)
//fun getDayOfWeekFromPersian(persianDateStr: String): String {
//    return try {
//        // ۱. تفکیک سال، ماه و روز
//        val parts = persianDateStr.split("/")
//        val year = parts[0].toInt()
//        val month = parts[1].toInt()
//        val day = parts[2].toInt()
//
//        // ۲. ساخت کلندری با لوکال فارسی و تقویم شمسی
//        val locale = ULocale("fa_IR@calendar=persian")
//        val calendar = Calendar.getInstance(locale)
//
//        // توجه: در این کلاس، ماه‌ها از 0 شروع می‌شوند (فروردین = 0، اردیبهشت = 1)
//        calendar[Calendar.YEAR] = year
//        calendar[Calendar.MONTH] = month - 1
//        calendar[Calendar.DAY_OF_MONTH] = day
//
//        // ۳. استخراج دقیق روز هفته
//        when (calendar.get(Calendar.DAY_OF_WEEK)) {
//            Calendar.SATURDAY -> "Saturday"
//            Calendar.SUNDAY -> "Sunday"
//            Calendar.MONDAY -> "Monday"
//            Calendar.TUESDAY -> "Tuesday"
//            Calendar.WEDNESDAY -> "Wednesday"
//            Calendar.THURSDAY -> "Thursday"
//            Calendar.FRIDAY -> "Friday"
//            else -> "All"
//        }
//    } catch (e: Exception) {
//        e.printStackTrace()
//        "All" // در صورت بروز هرگونه خطا یا فرمت اشتباه، فیلتر اعمال نشود
//    }
//}