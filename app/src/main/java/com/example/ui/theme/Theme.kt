package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.prefs.AccentColorOption
import com.example.data.prefs.AppThemeMode

data class AikoVisualThemeConfig(
    val isDark: Boolean = true,
    val primaryAccent: Color = NeonPurple,
    val secondaryAccent: Color = ElectricBlue,
    val tertiaryAccent: Color = NeonMagenta,
    val cardBackground: Color = GlassSurface,
    val cardBorder: Color = GlassBorder,
    val titleColor: Color = TextPrimary,
    val subtitleColor: Color = TextSecondary,
    val highContrast: Boolean = false,
    val animationsEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true
)

val LocalAikoVisualConfig = staticCompositionLocalOf { AikoVisualThemeConfig() }

val AikoShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(36.dp)
)

private fun resolveAccents(option: AccentColorOption): Triple<Color, Color, Color> = when (option) {
    AccentColorOption.PURPLE_BLUE -> Triple(NeonPurple, ElectricBlue, NeonMagenta)
    AccentColorOption.EMERALD_CYBER -> Triple(Color(0xFF10B981), Color(0xFF06B6D4), Color(0xFF34D399))
    AccentColorOption.ROSE_MAGENTA -> Triple(Color(0xFFEC4899), Color(0xFF8B5CF6), Color(0xFFF43F5E))
    AccentColorOption.SOLAR_GOLD -> Triple(Color(0xFFF59E0B), Color(0xFFA855F7), Color(0xFFFB923C))
    AccentColorOption.CYAN_MATRIX -> Triple(Color(0xFF00E5FF), Color(0xFF3B82F6), Color(0xFF22D3EE))
}

private fun scaledTypography(scale: Float): Typography {
    val s = scale.coerceIn(0.85f, 1.45f)
    return Typography(
        displayLarge = AikoTypography.displayLarge.copy(fontSize = AikoTypography.displayLarge.fontSize * s, lineHeight = AikoTypography.displayLarge.lineHeight * s),
        headlineMedium = AikoTypography.headlineMedium.copy(fontSize = AikoTypography.headlineMedium.fontSize * s, lineHeight = AikoTypography.headlineMedium.lineHeight * s),
        titleLarge = AikoTypography.titleLarge.copy(fontSize = AikoTypography.titleLarge.fontSize * s, lineHeight = AikoTypography.titleLarge.lineHeight * s),
        titleMedium = AikoTypography.titleMedium.copy(fontSize = AikoTypography.titleMedium.fontSize * s, lineHeight = AikoTypography.titleMedium.lineHeight * s),
        bodyLarge = AikoTypography.bodyLarge.copy(fontSize = AikoTypography.bodyLarge.fontSize * s, lineHeight = AikoTypography.bodyLarge.lineHeight * s),
        bodyMedium = AikoTypography.bodyMedium.copy(fontSize = AikoTypography.bodyMedium.fontSize * s, lineHeight = AikoTypography.bodyMedium.lineHeight * s),
        labelLarge = AikoTypography.labelLarge.copy(fontSize = AikoTypography.labelLarge.fontSize * s, lineHeight = AikoTypography.labelLarge.lineHeight * s),
        labelSmall = AikoTypography.labelSmall.copy(fontSize = AikoTypography.labelSmall.fontSize * s, lineHeight = AikoTypography.labelSmall.lineHeight * s)
    )
}

@Composable
fun AikoAiTheme(
    themeMode: AppThemeMode = AppThemeMode.DARK,
    accentOption: AccentColorOption = AccentColorOption.PURPLE_BLUE,
    fontScale: Float = 1.0f,
    largeText: Boolean = false,
    highContrast: Boolean = false,
    animationsEnabled: Boolean = true,
    hapticFeedbackEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        AppThemeMode.DARK -> true
        AppThemeMode.LIGHT -> false
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val (pAccent, sAccent, tAccent) = resolveAccents(accentOption)
    val effectiveScale = fontScale * (if (largeText) 1.15f else 1.0f)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = pAccent,
            onPrimary = TextPrimary,
            primaryContainer = NeonViolet,
            onPrimaryContainer = TextPrimary,
            secondary = sAccent,
            onSecondary = DeepBlack,
            secondaryContainer = CosmicMidnight,
            onSecondaryContainer = SkyGlow,
            tertiary = tAccent,
            onTertiary = TextPrimary,
            background = if (highContrast) Color.Black else DeepBlack,
            onBackground = Color.White,
            surface = if (highContrast) Color(0xFF0A0914) else CosmicMidnight,
            onSurface = Color.White,
            surfaceVariant = if (highContrast) Color(0xEE181430) else GlassSurface,
            onSurfaceVariant = if (highContrast) Color(0xFFE2E8F0) else TextSecondary,
            outline = if (highContrast) sAccent else GlassBorder,
            error = DangerCrimson,
            onError = TextPrimary
        )
    } else {
        lightColorScheme(
            primary = pAccent,
            onPrimary = Color.White,
            primaryContainer = pAccent.copy(alpha = 0.16f),
            onPrimaryContainer = Color(0xFF1E1B4B),
            secondary = sAccent,
            onSecondary = Color.White,
            secondaryContainer = sAccent.copy(alpha = 0.14f),
            onSecondaryContainer = Color(0xFF0F172A),
            tertiary = tAccent,
            onTertiary = Color.White,
            background = Color(0xFFF3F4FA),
            onBackground = Color(0xFF0F172A),
            surface = Color.White,
            onSurface = Color(0xFF0F172A),
            surfaceVariant = Color(0xFFE8ECF7),
            onSurfaceVariant = if (highContrast) Color(0xFF1E293B) else Color(0xFF475569),
            outline = if (highContrast) pAccent else Color(0xFFCBD5E1),
            error = DangerCrimson,
            onError = Color.White
        )
    }

    val visualConfig = AikoVisualThemeConfig(
        isDark = isDark,
        primaryAccent = pAccent,
        secondaryAccent = sAccent,
        tertiaryAccent = tAccent,
        cardBackground = if (isDark) {
            if (highContrast) Color(0xF215122B) else GlassSurface
        } else {
            if (highContrast) Color.White else Color(0xE6FFFFFF)
        },
        cardBorder = if (highContrast) sAccent else if (isDark) GlassBorder else pAccent.copy(alpha = 0.28f),
        titleColor = if (isDark) TextPrimary else Color(0xFF0F172A),
        subtitleColor = if (isDark) (if (highContrast) Color(0xFFE2E8F0) else TextSecondary) else Color(0xFF475569),
        highContrast = highContrast,
        animationsEnabled = animationsEnabled,
        hapticFeedbackEnabled = hapticFeedbackEnabled
    )

    CompositionLocalProvider(LocalAikoVisualConfig provides visualConfig) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = scaledTypography(effectiveScale),
            shapes = AikoShapes,
            content = content
        )
    }
}
