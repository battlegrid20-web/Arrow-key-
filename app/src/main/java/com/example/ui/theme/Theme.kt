package com.example.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color

private val ArrowFlowColorScheme = lightColorScheme(
    primary = CaramelPrimary,
    onPrimary = Color.White,
    primaryContainer = CaramelSoft,
    onPrimaryContainer = ChocolateText,
    secondary = HardPurple,
    onSecondary = Color.White,
    secondaryContainer = HardPurpleSoft,
    onSecondaryContainer = ChocolateText,
    tertiary = DropBlue,
    onTertiary = Color.White,
    background = CreamBackground,
    onBackground = ChocolateText,
    surface = CreamSurface,
    onSurface = ChocolateText,
    surfaceVariant = CreamSurfaceVariant,
    onSurfaceVariant = ChocolateMuted,
    outline = DividerWarm,
    error = CoralError,
    onError = Color.White
)

@Composable
fun ArrowFlowTheme(
    fontScale: Float = 1.0f,
    content: @Composable () -> Unit
) {
    val typography = remember(fontScale) { buildArrowFlowTypography(fontScale) }
    MaterialTheme(
        colorScheme = ArrowFlowColorScheme,
        typography = typography,
        content = content
    )
}
