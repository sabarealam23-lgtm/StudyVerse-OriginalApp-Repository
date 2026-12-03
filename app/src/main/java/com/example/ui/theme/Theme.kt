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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.core.model.ThemePreference

private val StudyVerseDarkColorScheme = darkColorScheme(
    primary = SapphireBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = AmethystPurple,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF3B1B70),
    onSecondaryContainer = Color(0xFFF3E8FF),
    tertiary = CyanAurora,
    onTertiary = Color(0xFF042F2E),
    tertiaryContainer = Color(0xFF0E3A54),
    onTertiaryContainer = Color(0xFFCFFAFE),
    background = NavyBackground,
    onBackground = TextOnDarkPrimary,
    surface = NavySurface,
    onSurface = TextOnDarkPrimary,
    surfaceVariant = NavySurfaceVariant,
    onSurfaceVariant = TextOnDarkSecondary,
    surfaceContainerLowest = Color(0xFF050816),
    surfaceContainerLow = NavySurface,
    surfaceContainer = NavySurfaceVariant,
    surfaceContainerHigh = NavySurfaceHigh,
    surfaceContainerHighest = Color(0xFF26356B),
    outline = NavyOutline,
    outlineVariant = NavyOutlineSoft,
    error = ErrorRose,
    onError = Color.White,
    errorContainer = Color(0xFF4C0519),
    onErrorContainer = Color(0xFFFFE4E6)
)

private val StudyVerseLightColorScheme = lightColorScheme(
    primary = RoyalBlue,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDBEAFE),
    onPrimaryContainer = Color(0xFF1E3A8A),
    secondary = DeepViolet,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFEDE9FE),
    onSecondaryContainer = Color(0xFF4C1D95),
    tertiary = Color(0xFF0891B2),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFCFFAFE),
    onTertiaryContainer = Color(0xFF164E63),
    background = CloudBackground,
    onBackground = InkPrimary,
    surface = PorcelainSurface,
    onSurface = InkPrimary,
    surfaceVariant = LavenderSurfaceVariant,
    onSurfaceVariant = InkSecondary,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFF8FAFF),
    surfaceContainer = LavenderSurfaceVariant,
    surfaceContainerHigh = LavenderSurfaceHigh,
    surfaceContainerHighest = Color(0xFFD6DFFC),
    outline = LightOutline,
    outlineVariant = Color(0xFFE2E8F0),
    error = Color(0xFFE11D48),
    onError = Color.White,
    errorContainer = Color(0xFFFFE4E6),
    onErrorContainer = Color(0xFF881337)
)

val StudyVerseShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(30.dp)
)

@Immutable
data class StudyVerseExtendedColors(
    val isDark: Boolean,
    val brandGradient: Brush,
    val softGlowGradient: Brush,
    val cardBorder: Color,
    val success: Color,
    val warning: Color,
    val aiOrbGlow: Color
)

private val DarkExtendedColors = StudyVerseExtendedColors(
    isDark = true,
    brandGradient = Brush.linearGradient(
        colors = listOf(ElectricBlue, DeepViolet, AmethystPurple)
    ),
    softGlowGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFF151E45), NavyBackground)
    ),
    cardBorder = Color(0xFF283872),
    success = SuccessGreen,
    warning = WarningAmber,
    aiOrbGlow = Color(0xFF6366F1)
)

private val LightExtendedColors = StudyVerseExtendedColors(
    isDark = false,
    brandGradient = Brush.linearGradient(
        colors = listOf(RoyalBlue, DeepViolet, Color(0xFF9333EA))
    ),
    softGlowGradient = Brush.verticalGradient(
        colors = listOf(Color(0xFFE9EEFF), CloudBackground)
    ),
    cardBorder = Color(0xFFD5DDF7),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    aiOrbGlow = Color(0xFF4F46E5)
)

val LocalStudyVerseColors = staticCompositionLocalOf { DarkExtendedColors }

object StudyVerseTheme {
    val extended: StudyVerseExtendedColors
        @Composable get() = LocalStudyVerseColors.current
}

@Composable
fun StudyVerseTheme(
    themePreference: ThemePreference = ThemePreference.DARK,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themePreference) {
        ThemePreference.DARK -> true
        ThemePreference.LIGHT -> false
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
    }

    val colorScheme = if (useDarkTheme) StudyVerseDarkColorScheme else StudyVerseLightColorScheme
    val extendedColors = if (useDarkTheme) DarkExtendedColors else LightExtendedColors

    CompositionLocalProvider(LocalStudyVerseColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StudyVerseTypography,
            shapes = StudyVerseShapes,
            content = content
        )
    }
}
