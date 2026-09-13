package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AnimeColorScheme = darkColorScheme(
    primary = AnimePrimaryViolet,
    onPrimary = Color.White,
    primaryContainer = AnimeDarkSurfaceElevated,
    onPrimaryContainer = AnimePrimaryViolet,
    secondary = AnimePrimaryPink,
    onSecondary = Color.White,
    tertiary = AnimeAccentIndigo,
    onTertiary = Color.White,
    background = AnimeDarkBackground,
    onBackground = AnimeTextPrimary,
    surface = AnimeDarkSurface,
    onSurface = AnimeTextPrimary,
    surfaceVariant = AnimeDarkSurfaceVariant,
    onSurfaceVariant = AnimeTextSecondary,
    outline = AnimeBorder,
    error = AnimeError,
    onError = Color.White
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit,
) {
    MaterialTheme(
        colorScheme = AnimeColorScheme,
        typography = Typography,
        content = content
    )
}

