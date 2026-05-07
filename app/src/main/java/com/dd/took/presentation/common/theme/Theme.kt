package com.dd.took.presentation.common.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf

private val LightColors = lightColorScheme(
    primary = TookLightColors.accent,
    onPrimary = TookLightColors.white,
    primaryContainer = TookLightColors.accentLight,
    onPrimaryContainer = TookLightColors.accentDark,
    secondary = TookLightColors.accentDark,
    onSecondary = TookLightColors.white,
    secondaryContainer = TookLightColors.bgAccent,
    onSecondaryContainer = TookLightColors.accentDark,
    tertiary = TookLightColors.textSec,
    onTertiary = TookLightColors.white,
    tertiaryContainer = TookLightColors.bgMuted,
    onTertiaryContainer = TookLightColors.text,
    background = TookLightColors.bg,
    onBackground = TookLightColors.text,
    surface = TookLightColors.bg,
    onSurface = TookLightColors.text,
    surfaceVariant = TookLightColors.bgMuted,
    onSurfaceVariant = TookLightColors.textSec,
    surfaceContainer = TookLightColors.bgCard,
    surfaceContainerHigh = TookLightColors.bgCard,
    outline = TookLightColors.border,
    error = TookLightColors.danger,
    errorContainer = TookLightColors.dangerBg,
)

private val DarkColors = darkColorScheme(
    primary = TookDarkColors.accent,
    onPrimary = TookDarkColors.black,
    primaryContainer = TookDarkColors.accentLight,
    onPrimaryContainer = TookDarkColors.accentDark,
    secondary = TookDarkColors.accentDark,
    onSecondary = TookDarkColors.black,
    secondaryContainer = TookDarkColors.bgAccent,
    onSecondaryContainer = TookDarkColors.accentDark,
    tertiary = TookDarkColors.textSec,
    onTertiary = TookDarkColors.black,
    tertiaryContainer = TookDarkColors.bgMuted,
    onTertiaryContainer = TookDarkColors.text,
    background = TookDarkColors.bg,
    onBackground = TookDarkColors.text,
    surface = TookDarkColors.bg,
    onSurface = TookDarkColors.text,
    surfaceVariant = TookDarkColors.bgMuted,
    onSurfaceVariant = TookDarkColors.textSec,
    surfaceContainer = TookDarkColors.bgCard,
    surfaceContainerHigh = TookDarkColors.bgCard,
    outline = TookDarkColors.border,
    error = TookDarkColors.danger,
    errorContainer = TookDarkColors.dangerBg,
)

val LocalTookColors = staticCompositionLocalOf { TookLightColors }

@Composable
fun TookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit,
) {
    val colorScheme = if (darkTheme) DarkColors else LightColors
    val tookColors = if (darkTheme) TookDarkColors else TookLightColors

    CompositionLocalProvider(LocalTookColors provides tookColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = TookTypography,
            shapes = TookShapes,
            content = content,
        )
    }
}
