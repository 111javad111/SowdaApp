package com.example.arioonefactor.ui.theme.sowda

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.arioonefactor.ui.theme.Vazirmatn

/**
 * DESIGN.md typography scale (Vazirmatn), scaled by the user's font-size
 * preference. Replaces the older ad-hoc scale for the Sculpted Ledger theme.
 */
fun sowdaTypography(fontScale: Float = 1f): Typography {
    fun s(size: Float, weight: FontWeight, line: Float) = TextStyle(
        fontFamily = Vazirmatn,
        fontWeight = weight,
        fontSize = (size * fontScale).sp,
        lineHeight = (line * fontScale).sp
    )
    return Typography(
        displayLarge = s(32f, FontWeight.ExtraBold, 44f),
        displayMedium = s(26f, FontWeight.ExtraBold, 36f),
        displaySmall = s(22f, FontWeight.ExtraBold, 32f),
        headlineLarge = s(22f, FontWeight.Bold, 32f),
        headlineMedium = s(18f, FontWeight.Bold, 28f),
        headlineSmall = s(16f, FontWeight.SemiBold, 24f),
        titleLarge = s(18f, FontWeight.Bold, 28f),
        titleMedium = s(15f, FontWeight.SemiBold, 24f),
        titleSmall = s(13f, FontWeight.SemiBold, 20f),
        bodyLarge = s(15f, FontWeight.Medium, 24f),
        bodyMedium = s(13f, FontWeight.Normal, 22f),
        bodySmall = s(11f, FontWeight.Normal, 18f),
        labelLarge = s(13f, FontWeight.SemiBold, 20f),
        labelMedium = s(11f, FontWeight.SemiBold, 16f),
        labelSmall = s(10f, FontWeight.Medium, 14f)
    )
}
