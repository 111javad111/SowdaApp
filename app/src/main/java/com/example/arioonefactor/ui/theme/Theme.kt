package com.example.arioonefactor.ui.theme


import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import com.example.arioonefactor.ui.theme.sowda.LocalSowdaSurfaces
import com.example.arioonefactor.ui.theme.sowda.SowdaColors
import com.example.arioonefactor.ui.theme.sowda.SowdaSurfaces
import com.example.arioonefactor.ui.theme.sowda.sowdaTypography
import com.example.arioonefactor.data.local.store.AppThemeType


@Composable
fun AriooneFactorTheme(
    fontScale: Float = 1f,
    themeType: AppThemeType,
    content: @Composable () -> Unit
) {

    // Sowda 2.0: BLUE and DARK now use the Sculpted Ledger design system
    // (Stitch DESIGN.md). DARK previously (bug) still built a lightColorScheme.
    // GRAY keeps the legacy palette for existing user preference compatibility.
    when (themeType) {
        AppThemeType.BLUE -> {
            MaterialTheme(
                colorScheme = SowdaColors.LightScheme,
                typography = remember(fontScale) { sowdaTypography(fontScale) }
            ) {
                CompositionLocalProvider(LocalSowdaSurfaces provides SowdaSurfaces.Light) {
                    content()
                }
            }
        }
        AppThemeType.DARK -> {
            MaterialTheme(
                colorScheme = SowdaColors.DarkScheme,
                typography = remember(fontScale) { sowdaTypography(fontScale) }
            ) {
                CompositionLocalProvider(LocalSowdaSurfaces provides SowdaSurfaces.Dark) {
                    content()
                }
            }
        }
        AppThemeType.GRAY -> {
            val appTheme = ThemePalette.grayTheme()
            MaterialTheme(
                colorScheme = lightColorScheme(
                    primary = appTheme.primary,
                    onPrimary = appTheme.surfaceVariant,
                    secondary = appTheme.secondary,
                    secondaryContainer = appTheme.secondaryContainer,
                    background = appTheme.background,
                    onBackground = appTheme.textPrimary,
                    surface = appTheme.surface,
                    onSurface = appTheme.textPrimary,
                    error = appTheme.error,
                    onError = appTheme.onError,
                    primaryContainer = appTheme.primaryVariant
                ),
                typography = remember(fontScale) { createTypography(fontScale) }
            ) {
                CompositionLocalProvider(LocalSowdaSurfaces provides SowdaSurfaces.Light) {
                    content()
                }
            }
        }
    }
}
