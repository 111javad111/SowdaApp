package com.example.arioonefactor.ui.theme


import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import com.example.arioonefactor.data.local.store.AppThemeType


@Composable
fun AriooneFactorTheme(
    fontScale: Float = 1f,
    themeType: AppThemeType,
    content: @Composable () -> Unit
) {

    val typography = remember(fontScale) {
        createTypography(fontScale)
    }

    val appTheme = when (themeType) {
//        AppThemeType.CARAMEL -> ThemePalette.caramelTheme()
//        AppThemeType.PURPLE -> ThemePalette.purpleLightTheme()
//        AppThemeType.GREEN -> ThemePalette.greenTheme()
        AppThemeType.BLUE -> ThemePalette.blueTheme()
        AppThemeType.GRAY -> ThemePalette.grayTheme()
        AppThemeType.DARK -> ThemePalette.darkTheme()
    }

    val colorScheme = lightColorScheme(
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
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        content = content
    )
}
