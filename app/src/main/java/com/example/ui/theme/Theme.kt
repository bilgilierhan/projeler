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

private val HaberDarkColorScheme = darkColorScheme(
    primary = ElectricCyanLight,
    onPrimary = EditorialNavy,
    primaryContainer = ElectricCyanDarkContainer,
    onPrimaryContainer = ElectricCyanSoft,
    secondary = TurkishCrimson,
    onSecondary = Color.White,
    secondaryContainer = TurkishCrimsonDarkContainer,
    onSecondaryContainer = TurkishCrimsonSoft,
    tertiary = EducationEmerald,
    onTertiary = EditorialNavy,
    tertiaryContainer = EducationEmeraldDarkContainer,
    onTertiaryContainer = EducationEmeraldSoft,
    background = DeskDark,
    onBackground = InkLight,
    surface = CardDark,
    onSurface = InkLight,
    surfaceVariant = CardElevatedDark,
    onSurfaceVariant = InkMutedDark,
    outline = OutlineDark,
    outlineVariant = Color(0xFF1D294A),
    error = TurkishCrimson,
    onError = Color.White
)

private val HaberLightColorScheme = lightColorScheme(
    primary = EditorialNavy,
    onPrimary = Color.White,
    primaryContainer = ElectricCyanSoft,
    onPrimaryContainer = EditorialNavy,
    secondary = TurkishCrimson,
    onSecondary = Color.White,
    secondaryContainer = TurkishCrimsonSoft,
    onSecondaryContainer = TurkishCrimsonDarkContainer,
    tertiary = EducationEmerald,
    onTertiary = Color.White,
    tertiaryContainer = EducationEmeraldSoft,
    onTertiaryContainer = EducationEmeraldDarkContainer,
    background = PaperLight,
    onBackground = InkDark,
    surface = CardLight,
    onSurface = InkDark,
    surfaceVariant = CardElevatedLight,
    onSurfaceVariant = InkMutedLight,
    outline = OutlineLight,
    outlineVariant = Color(0xFFE2E8F0),
    error = TurkishCrimson,
    onError = Color.White
)

val HaberShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)

@Composable
fun HaberAITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) HaberDarkColorScheme else HaberLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = HaberTypography,
        shapes = HaberShapes,
        content = content
    )
}
