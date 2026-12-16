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

private val DigSafeLightColorScheme = lightColorScheme(
    primary = InfraBlue,
    onPrimary = Color.White,
    primaryContainer = InfraBlueLight,
    onPrimaryContainer = DeepNavy,
    secondary = TealAccent,
    onSecondary = Color.White,
    secondaryContainer = TealContainer,
    onSecondaryContainer = Color(0xFF064E3B),
    tertiary = WarningAmber,
    onTertiary = Color.White,
    tertiaryContainer = WarningAmberContainer,
    onTertiaryContainer = Color(0xFF78350F),
    error = CriticalRed,
    onError = Color.White,
    errorContainer = CriticalRedContainer,
    onErrorContainer = Color(0xFF7F1D1D),
    background = GovBackground,
    onBackground = DeepNavy,
    surface = GovSurface,
    onSurface = DeepNavy,
    surfaceVariant = GovSurfaceVariant,
    onSurfaceVariant = SlateInk,
    outline = SlateBorder,
    outlineVariant = SlateSubtle,
    inverseSurface = DeepNavy,
    inverseOnSurface = Color.White
)

private val DigSafeDarkColorScheme = darkColorScheme(
    primary = Color(0xFF60A5FA),
    onPrimary = DeepNavyDark,
    primaryContainer = Color(0xFF1E3A8A),
    onPrimaryContainer = Color(0xFFDBEAFE),
    secondary = Color(0xFF2DD4BF),
    onSecondary = Color(0xFF042F2E),
    secondaryContainer = Color(0xFF115E59),
    onSecondaryContainer = Color(0xFFCCFBF1),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF451A03),
    tertiaryContainer = Color(0xFF78350F),
    onTertiaryContainer = Color(0xFFFEF3C7),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF334155),
    outlineVariant = Color(0xFF1E293B),
    inverseSurface = GovSurface,
    inverseOnSurface = DeepNavy
)

val DigSafeShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(20.dp)
)

@Composable
fun DigSafeTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DigSafeDarkColorScheme else DigSafeLightColorScheme
    MaterialTheme(
        colorScheme = colorScheme,
        typography = DigSafeTypography,
        shapes = DigSafeShapes,
        content = content
    )
}
