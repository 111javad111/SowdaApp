package com.example.arioonefactor.ui.theme

import androidx.compose.ui.graphics.Color

data class AppColors(
    val primary: Color,
    val primaryVariant: Color,
    val secondary: Color,
    val secondaryContainer: Color,
    val background: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val error: Color,
    val onError: Color,
    val box: Color,
    val textPrimary: Color,
    val textSecondary: Color
)

object ThemePalette {

//    fun caramelTheme(): AppColors {
//        return AppColors(
//            primary = Color(0xFFAD5C3C),
//            primaryVariant = Color(0xFFFFDDBB),
//            secondary = Color(0xC9AD5C3C),
//            secondaryContainer = Color(0xFFE2F0D1),
//            background = Color(0xFFFAF8F6),
//            surface = Color(0xFFFFFFFF),
//            surfaceVariant = Color(0xFFEBCEBE),
//            onError = Color(0x4FFF1B1B),
//            box = Color(0xFFF4F0EE),
//            textPrimary = Color(0xFF444444),
//            textSecondary = Color(0x662D2D2D)
//        )
//    }

//    fun purpleLightTheme(): AppColors {
//        return AppColors(
//            primary = Color(0xFF7E57C2),
//            primaryVariant = Color(0xFFD1C4E9),
//            secondary = Color(0xFF9C82CB),
//            secondaryContainer = Color(0xFFEDE7F6),
//            background = Color(0xFFF7F5FF),
//            surface = Color(0xFFFFFFFF),
//            surfaceVariant = Color(0xFFE6E0F8),
//            box = Color(0xFFF1EDFF),
//            onError = Color(0x4FFF1B1B),
//            textPrimary = Color(0xFF2E2A3B),
//            textSecondary = Color(0x663A3549)
//        )
//    }

    // 💰 تم سبز (مناسب اپ‌های مالی)
//    fun greenTheme(): AppColors {
//        return AppColors(
//            primary = Color(0xFF2E7D32),
//            primaryVariant = Color(0xFFC8E6C9),
//            secondary = Color(0xFF66BB6A),
//            secondaryContainer = Color(0xFFE8F5E9),
//            background = Color(0xFFF6FBF6),
//            surface = Color(0xFFFFFFFF),
//            surfaceVariant = Color(0xFFD7EFD9),
//            box = Color(0xFFEFF8F0),
//            onError = Color(0x4FFF1B1B),
//            textPrimary = Color(0xFF1E2D1E),
//            textSecondary = Color(0x661E2D1E)
//        )
//    }

    // 🌍 تم آبی (خیلی رایج در اپ‌ها)
    fun blueTheme(): AppColors {
        return AppColors(
            primary = Color(0xFF1976D2),
            primaryVariant = Color(0xFFBBDEFB),
            secondary = Color(0xFF42A5F5),
            secondaryContainer = Color(0xFFE3F2FD),
            background = Color(0xFFF5F9FF),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFD6E4FF),
            box = Color(0xFFEAF2FF),
            error = Color(0xFFBB2020),
            onError = Color(0x4FFF1B1B),
            textPrimary = Color(0xFF1A2A3A),
            textSecondary = Color(0x661A2A3A)
        )
    }



    fun grayTheme(): AppColors {
        return AppColors(
            primary = Color(0xFF607D8B),
            primaryVariant = Color(0xFFB0BEC5),
            secondary = Color(0xFFB0BEC5),
            secondaryContainer = Color(0xFFCFD8DC),
            background = Color(0xFFECEFF1),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFE0E0E0),
            box = Color(0xFFF5F5F5),
            error = Color(0xFFBB2020),
            onError = Color(0x4FFF1B1B),
            textPrimary = Color(0xFF1A2A3A),
            textSecondary = Color(0x66757575)
        )
    }



    fun darkTheme(): AppColors {
        return AppColors(
            primary = Color(0xFF90CAF9),            // آبی روشن — دیده‌شدن روی تیره
            primaryVariant = Color(0xFF1A2942),     // کانتینر تیره
            secondary = Color(0xFF64B5F6),          // آبی متوسط
            secondaryContainer = Color(0xFF16223A), // کانتینر آبی تیره
            background = Color(0xFF0F141C),         // پس‌زمینه خیلی تیره (مایل به آبی)
            surface = Color(0xFF1A212C),            // سطح کارت‌ها
            surfaceVariant = Color(0xFF242D3A),     // جداکننده‌ها
            box = Color(0xFF1E2530),
            error = Color(0xFFFF1B1B), // باکس ورودی‌ها
            onError = Color(0x4FFF1B1B),
            textPrimary = Color(0xFFE3EAF2),        // متن روشن (سفید آبی‌مایل)
            textSecondary = Color(0x99A8B5C6)       // متن ثانویه با opacity
        )
    }
}





