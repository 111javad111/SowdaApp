package com.example.arioonefactor.ui.theme.sowda

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * "Sculpted Ledger" design tokens — transcribed 1:1 from
 * `sculpted_ledger/DESIGN.md` (the Stitch single source of truth).
 * Material-3 roles use the DESIGN.md frontmatter palette; the structural
 * canvas is the neumorphic slab `#E6ECF5` (light) / `#0F141C` (dark).
 */
object SowdaColors {

    // Structural canvas (DESIGN.md "Canvas & Structural Backgrounds")
    val CanvasLight = Color(0xFFE6ECF5)
    val CanvasDark = Color(0xFF0F141C)
    val DarkCard = Color(0xFF1A212C)

    // Brand & functional accents (DESIGN.md "Brand & Functional Accents")
    val PrimaryBlue = Color(0xFF1976D2)
    val PrimaryBlueDeep = Color(0xFF1565C0)
    val PrimaryBlueDark = Color(0xFF004BA0)
    val SecondaryGreen = Color(0xFF00897B)
    val TertiaryRed = Color(0xFFD32F2F)
    val NeutralSlate = Color(0xFF607D8B)

    // Text hierarchy on canvas (WCAG: #1A2533 ≈ 11.2:1, #475E6C > 4.8:1)
    val TextPrimaryLight = Color(0xFF1A2533)
    val TextHelperLight = Color(0xFF475E6C)
    val TextPrimaryDark = Color(0xFFE3EAF2)
    val TextHelperDark = Color(0xFF9FB0BE)

    // Neumorphic shadow tints (light theme, 135° RTL light model)
    val NeuShadowLight = Color(0xFFFFFFFF)
    val NeuShadowDark = Color(0xFFB8C4D9) // rgba(184,196,217,…)
    val NeuShadowDarkStrong = Color(0xFFA6B4C8)

    /** Light Material-3 scheme mapped from DESIGN.md frontmatter. */
    val LightScheme: ColorScheme = lightColorScheme(
        primary = Color(0xFF005DAC),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF1976D2),
        onPrimaryContainer = Color(0xFFFFFDFF),
        inversePrimary = Color(0xFFA5C8FF),
        secondary = Color(0xFF006B5F),
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = Color(0xFF8DF5E4),
        onSecondaryContainer = Color(0xFF007165),
        tertiary = Color(0xFFB7181F),
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = Color(0xFFDB3534),
        onTertiaryContainer = Color(0xFFFFFDFF),
        error = Color(0xFFBA1A1A),
        onError = Color(0xFFFFFFFF),
        errorContainer = Color(0xFFFFDAD6),
        onErrorContainer = Color(0xFF93000A),
        background = CanvasLight,
        onBackground = Color(0xFF001F2A),
        surface = Color(0xFFF4FAFF),
        onSurface = Color(0xFF001F2A),
        surfaceVariant = Color(0xFFC9E7F7),
        onSurfaceVariant = Color(0xFF414752),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFE6F6FF),
        surfaceContainer = Color(0xFFD9F2FF),
        surfaceContainerHigh = Color(0xFFCEEDFD),
        surfaceContainerHighest = Color(0xFFC9E7F7),
        inverseSurface = Color(0xFF163440),
        inverseOnSurface = Color(0xFFE0F4FF),
        outline = Color(0xFF717783),
        outlineVariant = Color(0xFFC1C6D4),
        surfaceTint = Color(0xFF005FAF)
    )

    /** Dark scheme — DESIGN.md dark canvas `#0F141C` / card `#1A212C`. */
    val DarkScheme: ColorScheme = darkColorScheme(
        primary = Color(0xFF90CAF9),
        onPrimary = Color(0xFF0B2B4D),
        primaryContainer = Color(0xFF1A4E7E),
        onPrimaryContainer = Color(0xFFE3F2FF),
        inversePrimary = Color(0xFF005DAC),
        secondary = Color(0xFF8DF5E4),
        onSecondary = Color(0xFF00332C),
        secondaryContainer = Color(0xFF005048),
        onSecondaryContainer = Color(0xFFBFF5E9),
        tertiary = Color(0xFFFFB3AC),
        onTertiary = Color(0xFF5F0608),
        tertiaryContainer = Color(0xFF93000A),
        onTertiaryContainer = Color(0xFFFFDAD6),
        error = Color(0xFFFFB4AB),
        onError = Color(0xFF690005),
        errorContainer = Color(0xFF93000A),
        onErrorContainer = Color(0xFFFFDAD6),
        background = CanvasDark,
        onBackground = TextPrimaryDark,
        surface = DarkCard,
        onSurface = TextPrimaryDark,
        surfaceVariant = Color(0xFF242D3A),
        onSurfaceVariant = Color(0xFFB7C2CF),
        surfaceContainerLowest = Color(0xFF0A0F16),
        surfaceContainerLow = Color(0xFF141B26),
        surfaceContainer = Color(0xFF1A212C),
        surfaceContainerHigh = Color(0xFF202836),
        surfaceContainerHighest = Color(0xFF2A3548),
        inverseSurface = TextPrimaryDark,
        inverseOnSurface = Color(0xFF163440),
        outline = Color(0xFF8A94A3),
        outlineVariant = Color(0xFF3A4454),
        surfaceTint = Color(0xFFA5C8FF)
    )
}

/**
 * Active neumorphic surfaces for the current composition.
 * Screens read these via [LocalSowdaSurfaces] (provided by the theme) or,
 * equivalently, derive from MaterialTheme.colorScheme + these constants.
 */
data class SowdaSurfaces(
    val canvas: Color,
    val raisedTopLeft: Color,
    val raisedBottomRight: Color,
    val insetTopLeft: Color,
    val insetBottomRight: Color,
    val primaryGradientTop: Color,
    val primaryGradientBottom: Color,
    val primaryShadow: Color,
    val textPrimary: Color,
    val textHelper: Color
) {
    companion object {
        val Light = SowdaSurfaces(
            canvas = SowdaColors.CanvasLight,
            raisedTopLeft = Color(0xFFFFFFFF).copy(alpha = 0.85f),
            raisedBottomRight = Color(0xFFB8C4D9).copy(alpha = 0.65f),
            insetTopLeft = Color(0xFFFFFFFF).copy(alpha = 0.85f),
            insetBottomRight = Color(0xFFB8C4D9).copy(alpha = 0.65f),
            primaryGradientTop = SowdaColors.PrimaryBlue,
            primaryGradientBottom = SowdaColors.PrimaryBlueDeep,
            primaryShadow = Color(0xFF1565C0).copy(alpha = 0.40f),
            textPrimary = SowdaColors.TextPrimaryLight,
            textHelper = SowdaColors.TextHelperLight
        )
        val Dark = SowdaSurfaces(
            canvas = SowdaColors.CanvasDark,
            raisedTopLeft = Color(0xFFFFFFFF).copy(alpha = 0.08f),
            raisedBottomRight = Color(0xFF000000).copy(alpha = 0.85f),
            insetTopLeft = Color(0xFF000000).copy(alpha = 0.85f),
            insetBottomRight = Color(0xFFFFFFFF).copy(alpha = 0.05f),
            primaryGradientTop = Color(0xFF2B7FD4),
            primaryGradientBottom = SowdaColors.PrimaryBlueDeep,
            primaryShadow = Color(0xFF000000).copy(alpha = 0.60f),
            textPrimary = SowdaColors.TextPrimaryDark,
            textHelper = SowdaColors.TextHelperDark
        )
    }
}
