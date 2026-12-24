package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val ToyBoxColorScheme = lightColorScheme(
    primary = CoralPrimary,
    onPrimary = CreamPaper,
    primaryContainer = CoralLight,
    onPrimaryContainer = ToyInk,
    secondary = SkySecondary,
    onSecondary = CreamPaper,
    secondaryContainer = SkyLight,
    onSecondaryContainer = ToyInk,
    tertiary = StarYellow,
    onTertiary = ToyInk,
    tertiaryContainer = CreamCard,
    onTertiaryContainer = ToyInk,
    background = CreamPaper,
    onBackground = ToyInk,
    surface = CreamCard,
    onSurface = ToyInk,
    surfaceVariant = SunnyCloud,
    onSurfaceVariant = ToyInkSoft,
    outline = ToyInk,
    outlineVariant = ArenaWoodDark,
    error = ErrorCoral,
    onError = CreamPaper,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ToyInk
)

val ToyBoxShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

@Composable
fun LetterSmashTheme(
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = ToyBoxColorScheme,
        typography = Typography,
        shapes = ToyBoxShapes,
        content = content
    )
}
