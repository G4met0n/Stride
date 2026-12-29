package com.meatproxy.habittracker.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK,
    OLED_BLACK,
}

@Immutable
data class StrideExtendedColors(
    val cardSurface: Color,
    val cardBorder: Color,
    val emptyTile: Color,
    val freeDayDot: Color,
    val relapseColor: Color,
    val mutedText: Color,
    val isDark: Boolean,
    val isOled: Boolean,
)

private val LightExtendedColors = StrideExtendedColors(
    cardSurface = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE8EBF0),
    emptyTile = Color(0xFFEBEDF0),
    freeDayDot = Color(0xFF9AA3B2),
    relapseColor = Color(0xFFE53935),
    mutedText = Color(0xFF6B7280),
    isDark = false,
    isOled = false,
)

private val DarkExtendedColors = StrideExtendedColors(
    cardSurface = Color(0xFF17181C),
    cardBorder = Color(0xFF262830),
    emptyTile = Color(0xFF24262E),
    freeDayDot = Color(0xFF6B7280),
    relapseColor = Color(0xFFFF5252),
    mutedText = Color(0xFF9CA3AF),
    isDark = true,
    isOled = false,
)

private val OledExtendedColors = StrideExtendedColors(
    cardSurface = Color(0xFF0A0A0C),
    cardBorder = Color(0xFF1C1C22),
    emptyTile = Color(0xFF1A1A20),
    freeDayDot = Color(0xFF5A6070),
    relapseColor = Color(0xFFFF5252),
    mutedText = Color(0xFF8E95A3),
    isDark = true,
    isOled = true,
)

val LocalStrideColors = staticCompositionLocalOf { LightExtendedColors }

private val LightColorScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF111827),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE5E7EB),
    onPrimaryContainer = Color(0xFF111827),
    secondary = Color(0xFF10B981),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF6F7F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF1F3F6),
    onSurfaceVariant = Color(0xFF64748B),
    outline = Color(0xFFE2E8F0),
    outlineVariant = Color(0xFFEDF0F5),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
)

private val DarkColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFF9FAFB),
    onPrimary = Color(0xFF0F172A),
    primaryContainer = Color(0xFF272932),
    onPrimaryContainer = Color(0xFFF9FAFB),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF064E3B),
    background = Color(0xFF0E0F12),
    onBackground = Color(0xFFF3F4F6),
    surface = Color(0xFF17181C),
    onSurface = Color(0xFFF3F4F6),
    surfaceVariant = Color(0xFF20222A),
    onSurfaceVariant = Color(0xFF9CA3AF),
    outline = Color(0xFF2D303A),
    outlineVariant = Color(0xFF22242C),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

private val OledBlackColorScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFFFFFFF),
    onPrimary = Color(0xFF000000),
    primaryContainer = Color(0xFF18181E),
    onPrimaryContainer = Color(0xFFFFFFFF),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF000000),
    background = Color(0xFF000000),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF0A0A0C),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF121216),
    onSurfaceVariant = Color(0xFF8E95A3),
    outline = Color(0xFF22222A),
    outlineVariant = Color(0xFF16161C),
    error = Color(0xFFFF5252),
    onError = Color(0xFF000000),
)

val StrideTypography = Typography(
    headlineLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.5).sp,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 22.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.25).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 18.sp,
        lineHeight = 24.sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 15.sp,
        lineHeight = 20.sp,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 18.sp,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 13.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
    ),
)

@Composable
fun StrideTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val (colorScheme, extendedColors) = when (themeMode) {
        ThemeMode.LIGHT -> LightColorScheme to LightExtendedColors
        ThemeMode.DARK -> DarkColorScheme to DarkExtendedColors
        ThemeMode.OLED_BLACK -> OledBlackColorScheme to OledExtendedColors
        ThemeMode.SYSTEM -> if (systemDark) {
            DarkColorScheme to DarkExtendedColors
        } else {
            LightColorScheme to LightExtendedColors
        }
    }

    CompositionLocalProvider(LocalStrideColors provides extendedColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = StrideTypography,
            content = content,
        )
    }
}

object StrideThemeTokens {
    val colors: StrideExtendedColors
        @Composable get() = LocalStrideColors.current
}
