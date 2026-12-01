package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val OmniUseDarkColorScheme = darkColorScheme(
    primary = Indigo500,
    onPrimary = Color.White,
    primaryContainer = Indigo600,
    onPrimaryContainer = Color.White,
    secondary = Violet500,
    onSecondary = Color.White,
    secondaryContainer = Obsidian800,
    onSecondaryContainer = Indigo300,
    tertiary = Emerald400,
    onTertiary = Obsidian950,
    background = Obsidian950,
    onBackground = TextPrimary,
    surface = Obsidian900,
    onSurface = TextPrimary,
    surfaceVariant = Obsidian850,
    onSurfaceVariant = TextSecondary,
    outline = Obsidian700,
    outlineVariant = Obsidian800,
    error = Rose400,
    onError = Obsidian950
)

private val OmniUseShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp)
)

@Composable
fun OmniUseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = OmniUseDarkColorScheme,
        typography = OmniUseTypography,
        shapes = OmniUseShapes,
        content = content
    )
}
