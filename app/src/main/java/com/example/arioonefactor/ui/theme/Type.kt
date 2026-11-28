package com.example.arioonefactor.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.arioonefactor.R

val Vazirmatn = FontFamily(
    Font(R.font.vazirmatn_fd_light, FontWeight.Light),
    Font(R.font.vazirmatn_fd_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_fd_medium, FontWeight.Medium),
    Font(R.font.vazirmatn_fd_semibold, FontWeight.SemiBold),
    Font(R.font.vazirmatn_fd_bold, FontWeight.Bold)
)
// Set of Material typography styles to start with
val defaultTypography = Typography()

// ۲. اعمال فونت به تمام سطوح تایپوگرافی
val Typography = Typography(
    // --- DISPLAY: برای اعداد بزرگ فاکتور یا تیترهای خیلی درشت ---
    displayLarge = defaultTypography.displayLarge.copy(fontFamily = Vazirmatn),
    displayMedium = defaultTypography.displayMedium.copy(fontFamily = Vazirmatn),
    displaySmall = defaultTypography.displaySmall.copy(fontFamily = Vazirmatn),

    // --- HEADLINE: برای نام صفحات و تیترهای اصلی ---
    headlineLarge = defaultTypography.headlineLarge.copy(fontFamily = Vazirmatn),
    headlineMedium = defaultTypography.headlineMedium.copy(fontFamily = Vazirmatn),
    headlineSmall = defaultTypography.headlineSmall.copy(fontFamily = Vazirmatn),

    // --- TITLE: برای نام محصولات در لیست و هدر کارت‌ها ---
    titleLarge = defaultTypography.titleLarge.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Bold),
    titleMedium = defaultTypography.titleMedium.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium, fontSize = 18.sp),
    titleSmall = defaultTypography.titleSmall.copy(fontFamily = Vazirmatn),

    // --- BODY: متن اصلی برنامه‌ (سایزها را کمی بزرگتر کردم برای راحتی پدر) ---
    bodyLarge = defaultTypography.bodyLarge.copy(fontFamily = Vazirmatn, fontSize = 16.sp),
    bodyMedium = defaultTypography.bodyMedium.copy(fontFamily = Vazirmatn, fontSize = 14.sp),
    bodySmall = defaultTypography.bodySmall.copy(fontFamily = Vazirmatn, fontSize = 12.sp),

    // --- LABEL: برای متن روی دکمه‌ها و اطلاعات ریز ---
    labelLarge = defaultTypography.labelLarge.copy(fontFamily = Vazirmatn, fontWeight = FontWeight.Medium),
    labelMedium = defaultTypography.labelMedium.copy(fontFamily = Vazirmatn),
    labelSmall = defaultTypography.labelSmall.copy(fontFamily = Vazirmatn)
)

fun createTypography(fontScale: Float = 1f): Typography {

    val defaultTypography = Typography()

    return Typography(

        displayLarge = defaultTypography.displayLarge.copy(
            fontFamily = Vazirmatn,
            fontSize = defaultTypography.displayLarge.fontSize * fontScale,
            lineHeight = defaultTypography.displayLarge.lineHeight * fontScale
        ),

        displayMedium = defaultTypography.displayMedium.copy(
            fontFamily = Vazirmatn,
            fontSize = defaultTypography.displayMedium.fontSize * fontScale,
            lineHeight = defaultTypography.displayMedium.lineHeight * fontScale
        ),

        displaySmall = defaultTypography.displaySmall.copy(
            fontFamily = Vazirmatn,
            fontSize = defaultTypography.displaySmall.fontSize * fontScale,
            lineHeight = defaultTypography.displaySmall.lineHeight * fontScale
        ),

        headlineLarge = defaultTypography.headlineLarge.copy(
            fontFamily = Vazirmatn,
            fontSize = defaultTypography.headlineLarge.fontSize * fontScale,
            lineHeight = defaultTypography.headlineLarge.lineHeight * fontScale
        ),

        headlineMedium = defaultTypography.headlineMedium.copy(
            fontFamily = Vazirmatn,
            fontSize = defaultTypography.headlineMedium.fontSize * fontScale,
            lineHeight = defaultTypography.headlineMedium.lineHeight * fontScale
        ),

        headlineSmall = defaultTypography.headlineSmall.copy(
            fontFamily = Vazirmatn,
            fontSize = defaultTypography.headlineSmall.fontSize * fontScale,
            lineHeight = defaultTypography.headlineSmall.lineHeight * fontScale
        ),

        titleLarge = defaultTypography.titleLarge.copy(
            fontFamily = Vazirmatn,
            fontWeight = FontWeight.Bold,
            fontSize = 20.sp * fontScale,
            lineHeight = defaultTypography.titleLarge.lineHeight * fontScale
        ),

        titleMedium = defaultTypography.titleMedium.copy(
            fontFamily = Vazirmatn,
            fontWeight = FontWeight.Medium,
            fontSize = 15.sp * fontScale,
            lineHeight = defaultTypography.titleMedium.lineHeight * fontScale
        ),

        titleSmall = defaultTypography.titleSmall.copy(
            fontFamily = Vazirmatn,
            fontSize = defaultTypography.titleSmall.fontSize * fontScale,
            lineHeight = defaultTypography.titleSmall.lineHeight * fontScale
        ),

        bodyLarge = defaultTypography.bodyLarge.copy(
            fontFamily = Vazirmatn,
            fontSize = 15.sp * fontScale,
            lineHeight = defaultTypography.bodyLarge.lineHeight * fontScale
        ),

        bodyMedium = defaultTypography.bodyMedium.copy(
            fontFamily = Vazirmatn,
            fontSize = 13.sp * fontScale,
            lineHeight = defaultTypography.bodyMedium.lineHeight * fontScale
        ),

        bodySmall = defaultTypography.bodySmall.copy(
            fontFamily = Vazirmatn,
            fontSize = 12.sp * fontScale,
            lineHeight = defaultTypography.bodySmall.lineHeight * fontScale
        ),

        labelLarge = defaultTypography.labelLarge.copy(
            fontFamily = Vazirmatn,
            fontWeight = FontWeight.Medium,
            fontSize = defaultTypography.labelLarge.fontSize * fontScale,
            lineHeight = defaultTypography.labelLarge.lineHeight * fontScale
        ),

        labelMedium = defaultTypography.labelMedium.copy(
            fontFamily = Vazirmatn,
            fontSize = defaultTypography.labelMedium.fontSize * fontScale,
            lineHeight = defaultTypography.labelMedium.lineHeight * fontScale
        ),

        labelSmall = defaultTypography.labelSmall.copy(
            fontFamily = Vazirmatn,
            fontSize = defaultTypography.labelSmall.fontSize * fontScale,
            lineHeight = defaultTypography.labelSmall.lineHeight * fontScale
        )
    )
}
