package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val BusGoLightColorScheme = lightColorScheme(
    primary = CrimsonPrimary,
    onPrimary = Color.White,
    primaryContainer = CrimsonContainer,
    onPrimaryContainer = OnCrimsonContainer,
    secondary = NavySecondary,
    onSecondary = Color.White,
    secondaryContainer = NavyContainer,
    onSecondaryContainer = OnNavyContainer,
    tertiary = EmeraldTertiary,
    onTertiary = Color.White,
    tertiaryContainer = EmeraldContainer,
    onTertiaryContainer = OnEmeraldContainer,
    background = CanvasLight,
    onBackground = InkPrimary,
    surface = SurfaceWhite,
    onSurface = InkPrimary,
    surfaceVariant = SurfaceVariantLight,
    onSurfaceVariant = InkSecondary,
    outline = OutlineLight,
    outlineVariant = OutlineVariantLight,
    error = Color(0xFFB3261E),
    onError = Color.White
)

private val BusGoDarkColorScheme = darkColorScheme(
    primary = CrimsonLight,
    onPrimary = Color(0xFF690005),
    primaryContainer = CrimsonDark,
    onPrimaryContainer = CrimsonContainer,
    secondary = Color(0xFFBAC8E3),
    onSecondary = Color(0xFF0A1629),
    secondaryContainer = NavyLight,
    onSecondaryContainer = NavyContainer,
    tertiary = Color(0xFF5ADCA6),
    onTertiary = Color(0xFF003824),
    tertiaryContainer = Color(0xFF005236),
    onTertiaryContainer = EmeraldContainer,
    background = CanvasDark,
    onBackground = InkOnDark,
    surface = SurfaceDark,
    onSurface = InkOnDark,
    surfaceVariant = SurfaceVariantDark,
    onSurfaceVariant = InkSecondaryOnDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF3E4C63),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005)
)

val BusGoShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BusGoTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BusGoDarkColorScheme else BusGoLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = BusGoTypography,
        shapes = BusGoShapes,
        content = content
    )
}
