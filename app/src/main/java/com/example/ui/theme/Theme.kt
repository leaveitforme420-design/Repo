package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val StudioLightColorScheme = lightColorScheme(
    primary = StudioInk,
    onPrimary = Color.White,
    primaryContainer = StudioSurfaceAlt,
    onPrimaryContainer = StudioInk,
    secondary = EmeraldSolid,
    onSecondary = Color.White,
    secondaryContainer = EmeraldBg,
    onSecondaryContainer = EmeraldText,
    tertiary = FbBlue,
    onTertiary = Color.White,
    tertiaryContainer = FbBlueBg,
    onTertiaryContainer = FbBlue,
    background = StudioBg,
    onBackground = StudioInk,
    surface = StudioSurface,
    onSurface = StudioInk,
    surfaceVariant = StudioSurfaceAlt,
    onSurfaceVariant = StudioInkMuted,
    outline = StudioBorderStrong,
    outlineVariant = StudioBorder,
    error = RedSolid,
    onError = Color.White,
    errorContainer = RedBg,
    onErrorContainer = RedText
)

private val StudioShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun CrossPostStudioTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = StudioLightColorScheme,
        typography = StudioTypography,
        shapes = StudioShapes,
        content = content
    )
}
