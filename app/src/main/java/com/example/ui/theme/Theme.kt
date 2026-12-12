package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val KattaSoatColorScheme = darkColorScheme(
    primary = CyberCyan,
    onPrimary = ObsidianVoid,
    primaryContainer = ObsidianCard,
    onPrimaryContainer = CrispWhite,
    secondary = WarmAmber,
    onSecondary = ObsidianVoid,
    secondaryContainer = ObsidianCardTop,
    onSecondaryContainer = CrispWhite,
    tertiary = EmeraldMint,
    background = ObsidianVoid,
    onBackground = CrispWhite,
    surface = ObsidianSurface,
    onSurface = CrispWhite,
    surfaceVariant = ObsidianCard,
    onSurfaceVariant = MutedSlate,
    outline = ObsidianBorder
)

@Composable
fun KattaSoatTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = KattaSoatColorScheme,
        typography = AppTypography,
        content = content
    )
}
