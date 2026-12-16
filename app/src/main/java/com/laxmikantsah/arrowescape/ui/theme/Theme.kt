package com.laxmikantsah.arrowescape.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.laxmikantsah.arrowescape.data.ThemeMode

val LocalArrowEscapeColors = staticCompositionLocalOf { LightArrowEscapeColors }

object ArrowEscapeTheme {
    val colors: ArrowEscapeColors
        @Composable
        @ReadOnlyComposable
        get() = LocalArrowEscapeColors.current
}

@Composable
fun ArrowEscapeTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val tokens = when (themeMode) {
        ThemeMode.SYSTEM -> if (systemDark) DarkArrowEscapeColors else LightArrowEscapeColors
        ThemeMode.LIGHT -> LightArrowEscapeColors
        ThemeMode.DARK -> DarkArrowEscapeColors
        ThemeMode.AMOLED -> AmoledArrowEscapeColors
    }

    val colorScheme = if (tokens.isDark) {
        darkColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.accentOn,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.tile,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.tileBorder,
            error = tokens.danger,
            onError = tokens.accentOn
        )
    } else {
        lightColorScheme(
            primary = tokens.accent,
            onPrimary = tokens.accentOn,
            background = tokens.background,
            onBackground = tokens.textPrimary,
            surface = tokens.surface,
            onSurface = tokens.textPrimary,
            surfaceVariant = tokens.tile,
            onSurfaceVariant = tokens.textSecondary,
            outline = tokens.tileBorder,
            error = tokens.danger,
            onError = tokens.accentOn
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as? Activity)?.window
            if (window != null) {
                WindowCompat.getInsetsController(window, view).apply {
                    isAppearanceLightStatusBars = !tokens.isDark
                    isAppearanceLightNavigationBars = !tokens.isDark
                }
            }
        }
    }

    CompositionLocalProvider(LocalArrowEscapeColors provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ArrowEscapeTypography,
            content = content
        )
    }
}
