package com.dd.took.presentation.common.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val LightColors = lightColorScheme(
    primary = Coral40,
    primaryContainer = Coral90,
    secondary = Indigo40,
    secondaryContainer = Indigo90,
    tertiary = Orange40,
    tertiaryContainer = Orange90,
    background = NeutralGray99,
    surface = NeutralGray99,
    onPrimary = NeutralGray99,
    onSecondary = NeutralGray99,
    onBackground = NeutralGray10,
    onSurface = NeutralGray10,
)

private val DarkColors = darkColorScheme(
    primary = Coral80,
    primaryContainer = Coral40,
    secondary = Indigo80,
    secondaryContainer = Indigo40,
    tertiary = Orange80,
    tertiaryContainer = Orange40,
    background = NeutralGray10,
    surface = NeutralGray10,
    onPrimary = NeutralGray10,
    onSecondary = NeutralGray10,
    onBackground = NeutralGray90,
    onSurface = NeutralGray90,
)

@Composable
fun TookTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColors
        else -> LightColors
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = TookTypography,
        content = content,
    )
}
