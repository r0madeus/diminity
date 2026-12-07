package com.r0madeus.diminity.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import com.r0madeus.diminity.data.AppThemeMode

private val LocalDiminityColors = staticCompositionLocalOf { DarkMonochromeTokens }

object DiminityColors {
    val current: DiminityColorTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalDiminityColors.current
}

private fun DiminityColorTokens.toDarkColorScheme() = darkColorScheme(
    primary = accentPrimary,
    onPrimary = onAccentPrimary,
    primaryContainer = elevated,
    onPrimaryContainer = inkPrimary,
    secondary = inkSecondary,
    onSecondary = canvas,
    background = canvas,
    onBackground = inkPrimary,
    surface = surface,
    onSurface = inkPrimary,
    surfaceVariant = elevated,
    onSurfaceVariant = inkSecondary,
    outline = borderStrong,
    outlineVariant = border,
    error = signalRec,
    onError = inkPrimary,
    errorContainer = elevated,
    onErrorContainer = signalRec,
)

private fun DiminityColorTokens.toLightColorScheme() = lightColorScheme(
    primary = accentPrimary,
    onPrimary = onAccentPrimary,
    primaryContainer = elevated,
    onPrimaryContainer = inkPrimary,
    secondary = inkSecondary,
    onSecondary = canvas,
    background = canvas,
    onBackground = inkPrimary,
    surface = surface,
    onSurface = inkPrimary,
    surfaceVariant = elevated,
    onSurfaceVariant = inkSecondary,
    outline = borderStrong,
    outlineVariant = border,
    error = signalRec,
    onError = canvas,
    errorContainer = elevated,
    onErrorContainer = signalRec,
)

@Composable
fun DiminityTheme(
    themeMode: AppThemeMode = AppThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
    }

    val tokens = if (darkTheme) DarkMonochromeTokens else LightMonochromeTokens
    val colorScheme = if (darkTheme) {
        tokens.toDarkColorScheme()
    } else {
        tokens.toLightColorScheme()
    }

    CompositionLocalProvider(LocalDiminityColors provides tokens) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
