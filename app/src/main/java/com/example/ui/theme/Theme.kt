package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

@Immutable
data class ExtendedColors(
    val blueprintGrid: Color,
    val blueprintBg: Color,
    val blueprintLine: Color,
    val blueprintAccent: Color,
    val blueprintDim: Color,
    val slopeSafe: Color,
    val slopeSafeContainer: Color,
    val slopeCaution: Color,
    val slopeCautionContainer: Color,
    val slopeSteep: Color,
    val slopeSteepContainer: Color,
    val isDark: Boolean
)

val LightExtendedColors = ExtendedColors(
    blueprintGrid = Color(0xFFD5E1EE),
    blueprintBg = Color(0xFFF0F5FA),
    blueprintLine = Color(0xFF1A3A57),
    blueprintAccent = Color(0xFFD9580A),
    blueprintDim = Color(0xFF4F6982),
    slopeSafe = SlopeSafeLight,
    slopeSafeContainer = SlopeSafeContainerLight,
    slopeCaution = SlopeCautionLight,
    slopeCautionContainer = SlopeCautionContainerLight,
    slopeSteep = SlopeSteepLight,
    slopeSteepContainer = SlopeSteepContainerLight,
    isDark = false
)

val DarkExtendedColors = ExtendedColors(
    blueprintGrid = Color(0xFF1E3247),
    blueprintBg = Color(0xFF0E1D2C),
    blueprintLine = Color(0xFFA8C9EC),
    blueprintAccent = Color(0xFFFF8E47),
    blueprintDim = Color(0xFF6B8BAE),
    slopeSafe = SlopeSafeDark,
    slopeSafeContainer = SlopeSafeContainerDark,
    slopeCaution = SlopeCautionDark,
    slopeCautionContainer = SlopeCautionContainerDark,
    slopeSteep = SlopeSteepDark,
    slopeSteepContainer = SlopeSteepContainerDark,
    isDark = true
)

val LocalExtendedColors = staticCompositionLocalOf { LightExtendedColors }

private val ApexLightColorScheme = lightColorScheme(
    primary = SafetyAmberLight,
    onPrimary = OnSafetyAmberLight,
    primaryContainer = SafetyAmberContainerLight,
    onPrimaryContainer = OnSafetyAmberContainerLight,
    secondary = BlueprintSlateLight,
    onSecondary = OnBlueprintSlateLight,
    secondaryContainer = BlueprintSlateContainerLight,
    onSecondaryContainer = OnBlueprintSlateContainerLight,
    tertiary = SteelTealLight,
    onTertiary = OnSteelTealLight,
    tertiaryContainer = SteelTealContainerLight,
    onTertiaryContainer = OnSteelTealContainerLight,
    background = JobsiteBgLight,
    onBackground = JobsiteOnSurfaceLight,
    surface = JobsiteSurfaceLight,
    onSurface = JobsiteOnSurfaceLight,
    surfaceVariant = JobsiteSurfaceLowLight,
    onSurfaceVariant = JobsiteOnSurfaceVariantLight,
    surfaceContainerLowest = JobsiteSurfaceLight,
    surfaceContainerLow = JobsiteSurfaceLowLight,
    surfaceContainer = JobsiteSurfaceLight,
    surfaceContainerHigh = JobsiteSurfaceHighLight,
    surfaceContainerHighest = Color(0xFFD8E0E8),
    outline = JobsiteOutlineLight,
    outlineVariant = JobsiteOutlineVariantLight
)

private val ApexDarkColorScheme = darkColorScheme(
    primary = SafetyAmberDark,
    onPrimary = OnSafetyAmberDark,
    primaryContainer = SafetyAmberContainerDark,
    onPrimaryContainer = OnSafetyAmberContainerDark,
    secondary = BlueprintSlateDark,
    onSecondary = OnBlueprintSlateDark,
    secondaryContainer = BlueprintSlateContainerDark,
    onSecondaryContainer = OnBlueprintSlateContainerDark,
    tertiary = SteelTealDark,
    onTertiary = OnSteelTealDark,
    tertiaryContainer = SteelTealContainerDark,
    onTertiaryContainer = OnSteelTealContainerDark,
    background = JobsiteBgDark,
    onBackground = JobsiteOnSurfaceDark,
    surface = JobsiteSurfaceDark,
    onSurface = JobsiteOnSurfaceDark,
    surfaceVariant = JobsiteSurfaceLowDark,
    onSurfaceVariant = JobsiteOnSurfaceVariantDark,
    surfaceContainerLowest = Color(0xFF0A0F15),
    surfaceContainerLow = JobsiteSurfaceLowDark,
    surfaceContainer = JobsiteSurfaceDark,
    surfaceContainerHigh = JobsiteSurfaceHighDark,
    surfaceContainerHighest = Color(0xFF2B3A4A),
    outline = JobsiteOutlineDark,
    outlineVariant = JobsiteOutlineVariantDark
)

val ApexShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun ApexRoofTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) ApexDarkColorScheme else ApexLightColorScheme
    val extendedColors = if (darkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalExtendedColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ApexTypography,
            shapes = ApexShapes,
            content = content
        )
    }
}

object ApexTheme {
    val extended: ExtendedColors
        @Composable get() = LocalExtendedColors.current
}
