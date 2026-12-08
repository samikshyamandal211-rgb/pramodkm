package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val DarkResearchColorScheme = darkColorScheme(
    primary = Teal500,
    onPrimary = Navy950,
    primaryContainer = Teal900,
    onPrimaryContainer = Teal400,
    secondary = Gold500,
    onSecondary = Navy950,
    secondaryContainer = Color(0xFF2B2410),
    onSecondaryContainer = Gold400,
    tertiary = Teal400,
    onTertiary = Navy950,
    background = Navy900,
    onBackground = Slate50,
    surface = Navy850,
    onSurface = Slate50,
    surfaceVariant = Navy800,
    onSurfaceVariant = Slate300,
    surfaceContainerLowest = Navy950,
    surfaceContainerLow = Navy900,
    surfaceContainer = Navy850,
    surfaceContainerHigh = Navy800,
    surfaceContainerHighest = Navy700,
    outline = Navy600,
    outlineVariant = Color(0xFF213659),
    error = CoralError,
    onError = Navy950
)

private val LightResearchColorScheme = lightColorScheme(
    primary = Teal600,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD2F5EE),
    onPrimaryContainer = Color(0xFF003832),
    secondary = Gold600,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFAF0CE),
    onSecondaryContainer = Color(0xFF3E3004),
    tertiary = Navy700,
    onTertiary = Color.White,
    background = Slate50,
    onBackground = Navy900,
    surface = Color.White,
    onSurface = Navy900,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate700,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Slate50,
    surfaceContainer = Slate100,
    surfaceContainerHigh = Slate200,
    surfaceContainerHighest = Slate300,
    outline = Slate400,
    outlineVariant = Slate200,
    error = CrimsonError,
    onError = Color.White
)

val ResearchShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun ResearchFlashTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkResearchColorScheme else LightResearchColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = ResearchShapes,
        content = content
    )
}
