package com.drgnmusc.dragonmusic.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val DragonDarkColorScheme = darkColorScheme(
    primary = DragonCyan,
    secondary = DragonPurple,
    tertiary = DragonPink,
    background = DarkBackground,
    surface = DarkSurface,
    surfaceVariant = DarkSurfaceVariant,
    onPrimary = DarkBackground,
    onSecondary = TextPrimary,
    onBackground = TextPrimary,
    onSurface = TextPrimary,
    onSurfaceVariant = TextSecondary
)

@Composable
fun DragonMusicTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = DragonDarkColorScheme,
        typography = Typography,
        content = content
    )
}
