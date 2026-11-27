package com.example.arioonefactor.ui.theme


import android.app.Activity
import android.content.ContextWrapper
import android.os.Build
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.luminance
import androidx.core.view.WindowCompat
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.material3.Shapes
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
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

    val colorScheme = (if (themeType == AppThemeType.DARK) darkColorScheme() else lightColorScheme()).copy(
        primary = appTheme.primary,
        onPrimary = if (themeType == AppThemeType.DARK) appTheme.background else appTheme.surface,
        secondary = appTheme.secondary,
        onSecondary = if (themeType == AppThemeType.DARK) appTheme.background else appTheme.textPrimary,
        secondaryContainer = appTheme.secondary.copy(alpha = .08f),
        onSecondaryContainer = appTheme.textPrimary,
        tertiary = appTheme.primary,
        onTertiary = if (themeType == AppThemeType.DARK) appTheme.background else appTheme.surface,
        tertiaryContainer = appTheme.primary.copy(alpha = .08f),
        onTertiaryContainer = appTheme.textPrimary,
        background = appTheme.background,
        onBackground = appTheme.textPrimary,
        surface = appTheme.surface,
        onSurface = appTheme.textPrimary,
        error = appTheme.error,
        onError = appTheme.onError,
        primaryContainer = appTheme.primary.copy(alpha = .08f),
        onPrimaryContainer = appTheme.textPrimary,
        surfaceVariant = appTheme.surface,
        onSurfaceVariant = appTheme.textPrimary.copy(alpha = .65f),
        outline = appTheme.textPrimary.copy(alpha = .18f),
        outlineVariant = appTheme.textPrimary.copy(alpha = .08f),
        surfaceTint = appTheme.primary,
        surfaceContainer = appTheme.surface,
        surfaceContainerHigh = appTheme.surface,
        surfaceContainerHighest = appTheme.surface,
        surfaceContainerLow = appTheme.background,
        surfaceContainerLowest = appTheme.background
    )

    val view = LocalView.current
    if (!view.isInEditMode) SideEffect {
        var owner = view.context
        while (owner is ContextWrapper && owner !is Activity) owner = owner.baseContext
        (owner as? Activity)?.window?.let { window ->
            @Suppress("DEPRECATION")
            window.statusBarColor = colorScheme.background.toArgb()
            @Suppress("DEPRECATION")
            window.navigationBarColor = colorScheme.background.toArgb()
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = colorScheme.background.luminance() > .5f
                isAppearanceLightNavigationBars = colorScheme.background.luminance() > .5f
            }
            if (Build.VERSION.SDK_INT >= 29) {
                window.isStatusBarContrastEnforced = false
                window.isNavigationBarContrastEnforced = false
            }
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = typography,
        shapes = Shapes(
            extraSmall = RoundedCornerShape(8.dp), small = RoundedCornerShape(12.dp),
            medium = RoundedCornerShape(16.dp), large = RoundedCornerShape(22.dp),
            extraLarge = RoundedCornerShape(28.dp)
        )
    ) {
        CompositionLocalProvider(LocalContentColor provides colorScheme.onSurface, content = content)
    }
}
