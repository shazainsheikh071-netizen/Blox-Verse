package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BloxColorScheme = darkColorScheme(
    primary = NeonCyan,
    onPrimary = VoxelNavyDeep,
    primaryContainer = VoxelNavyElevated,
    onPrimaryContainer = NeonCyan,
    secondary = ElectricCoral,
    onSecondary = Color.White,
    secondaryContainer = ElectricCoralDark,
    onSecondaryContainer = Color.White,
    tertiary = SunnyGold,
    onTertiary = VoxelNavyDeep,
    background = VoxelNavyDeep,
    onBackground = TextPrimary,
    surface = VoxelNavySurface,
    onSurface = TextPrimary,
    surfaceVariant = VoxelNavyCard,
    onSurfaceVariant = TextSecondary,
    outline = DividerStroke,
    error = Mm2Crimson,
    onError = Color.White
)

private val BloxShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BloxVerseTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = BloxColorScheme,
        typography = Typography,
        shapes = BloxShapes,
        content = content
    )
}
