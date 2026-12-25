package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val DigSafeLightColorScheme = lightColorScheme(
    primary = BentoInk,
    onPrimary = BentoWhite,
    primaryContainer = BentoVolt,
    onPrimaryContainer = BentoInk,
    secondary = TealAccent,
    onSecondary = Color.White,
    secondaryContainer = TealContainer,
    onSecondaryContainer = Color(0xFF063B34),
    tertiary = WarningAmber,
    onTertiary = Color.White,
    tertiaryContainer = WarningAmberContainer,
    onTertiaryContainer = Color(0xFF7C2D12),
    error = CriticalRed,
    onError = Color.White,
    errorContainer = CriticalRedContainer,
    onErrorContainer = Color(0xFF7F1D1D),
    background = GovBackground,
    onBackground = BentoInk,
    surface = GovSurface,
    onSurface = BentoInk,
    surfaceVariant = GovSurfaceVariant,
    onSurfaceVariant = Color(0xFF4A4A57),
    outline = SlateBorder,
    outlineVariant = SlateSubtle,
    inverseSurface = DeepNavy,
    inverseOnSurface = Color.White
)

private val DigSafeDarkColorScheme = darkColorScheme(
    primary = BentoVolt,
    onPrimary = BentoInk,
    primaryContainer = Color(0xFF282A0E),
    onPrimaryContainer = BentoVolt,
    secondary = BentoGreen,
    onSecondary = BentoInk,
    secondaryContainer = Color(0xFF0F2D1D),
    onSecondaryContainer = BentoGreen,
    tertiary = BentoPink,
    onTertiary = BentoInk,
    tertiaryContainer = Color(0xFF331426),
    onTertiaryContainer = BentoPink,
    error = Color(0xFFFF6B81),
    onError = BentoInk,
    errorContainer = Color(0xFF3B121B),
    onErrorContainer = Color(0xFFFFD6DC),
    background = DarkBackground,
    onBackground = DarkTextPrimary,
    surface = DarkSurface,
    onSurface = DarkTextPrimary,
    surfaceVariant = DarkSurfaceVariant,
    onSurfaceVariant = DarkTextSecondary,
    outline = Color(0xFF292933),
    outlineVariant = Color(0xFF1D1D25),
    inverseSurface = BentoWhite,
    inverseOnSurface = BentoInk
)

// Generous, smooth modern bento corners inspired by the reference design
val DigSafeShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

private fun responsiveTypography(screenWidthDp: Int): Typography {
    val scale = when {
        screenWidthDp < 350 -> 0.91f
        screenWidthDp < 390 -> 0.96f
        screenWidthDp >= 600 -> 1.06f
        else -> 1.0f
    }
    fun spScaled(base: Float) = (base * scale).sp
    val base = DigSafeTypography
    return base.copy(
        displaySmall = base.displaySmall.copy(fontSize = spScaled(30f), lineHeight = spScaled(34f)),
        headlineMedium = base.headlineMedium.copy(fontSize = spScaled(24f), lineHeight = spScaled(29f)),
        headlineSmall = base.headlineSmall.copy(fontSize = spScaled(19f), lineHeight = spScaled(24f)),
        titleLarge = base.titleLarge.copy(fontSize = spScaled(17f), lineHeight = spScaled(22f)),
        titleMedium = base.titleMedium.copy(fontSize = spScaled(15f), lineHeight = spScaled(20f)),
        titleSmall = base.titleSmall.copy(fontSize = spScaled(13.5f), lineHeight = spScaled(18f)),
        bodyLarge = base.bodyLarge.copy(fontSize = spScaled(14.5f), lineHeight = spScaled(20f)),
        bodyMedium = base.bodyMedium.copy(fontSize = spScaled(13f), lineHeight = spScaled(18f)),
        bodySmall = base.bodySmall.copy(fontSize = spScaled(12f), lineHeight = spScaled(16f)),
        labelLarge = base.labelLarge.copy(fontSize = spScaled(12f), lineHeight = spScaled(15f)),
        labelMedium = base.labelMedium.copy(fontSize = spScaled(11.5f), lineHeight = spScaled(14f)),
        labelSmall = base.labelSmall.copy(fontSize = spScaled(10f), lineHeight = spScaled(13f))
    )
}

@Composable
fun DigSafeTheme(
    darkTheme: Boolean = false,
    language: AppLanguage = AppLanguage.EN,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DigSafeDarkColorScheme else DigSafeLightColorScheme
    val widthDp = LocalConfiguration.current.screenWidthDp
    val typography = remember(widthDp) { responsiveTypography(widthDp) }
    val strings = remember(language) { stringsFor(language) }

    CompositionLocalProvider(
        LocalIsDarkTheme provides darkTheme,
        LocalAppStrings provides strings
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            shapes = DigSafeShapes,
            content = content
        )
    }
}
