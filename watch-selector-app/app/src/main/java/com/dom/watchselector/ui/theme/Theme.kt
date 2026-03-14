package com.dom.watchselector.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val DarkColors = darkColorScheme(
    primary = Color(0xFFD0A94C),
    onPrimary = Color(0xFF111317),
    secondary = Color(0xFF94A0B2),
    tertiary = Color(0xFF6E7A8C),
    background = Color(0xFF090B0F),
    surface = Color(0xFF161C24),
    onBackground = Color(0xFFFFFFFF),
    onSurface = Color(0xFFFFFFFF)
)

private val LightColors = lightColorScheme(
    primary = Color(0xFF9A7423),
    onPrimary = Color(0xFFFFFFFF),
    secondary = Color(0xFF526074),
    tertiary = Color(0xFF69778C),
    background = Color(0xFFF4F5F7),
    surface = Color(0xFFFFFFFF),
    onBackground = Color(0xFF171A20),
    onSurface = Color(0xFF171A20)
)

@Composable
fun WatchSelectorTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkColors else LightColors,
        typography = AppTypography,
        content = content
    )
}
