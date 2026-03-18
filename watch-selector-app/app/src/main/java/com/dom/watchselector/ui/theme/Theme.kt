package com.dom.watchselector.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val WatchColorScheme = darkColorScheme(
    primary = Gold,
    onPrimary = MidnightBlack,
    secondary = Bronze,
    onSecondary = Ivory,
    tertiary = Champagne,
    background = MidnightBlack,
    onBackground = Ivory,
    surface = Carbon,
    onSurface = Ivory,
    surfaceVariant = Slate,
    onSurfaceVariant = Mist,
    outline = Steel
)

@Composable
fun WatchSelectorTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = WatchColorScheme,
        typography = AppTypography,
        content = content
    )
}
