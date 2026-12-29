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

enum class ThemeMode(
    val displayName: String,
    val isDarkFixed: Boolean?,
    val previewBackgroundHex: Long,
    val previewCardHex: Long,
    val previewAccentHex: Long,
) {
    SYSTEM(
        displayName = "System",
        isDarkFixed = null,
        previewBackgroundHex = 0xFF1E293B,
        previewCardHex = 0xFFF8FAFC,
        previewAccentHex = 0xFF10B981,
    ),

    // Light themes
    LIGHT(
        displayName = "Crisp Light",
        isDarkFixed = false,
        previewBackgroundHex = 0xFFF6F7F9,
        previewCardHex = 0xFFFFFFFF,
        previewAccentHex = 0xFF10B981,
    ),
    LIGHT_PAPER(
        displayName = "Warm Paper",
        isDarkFixed = false,
        previewBackgroundHex = 0xFFF8F4EC,
        previewCardHex = 0xFFFFFDF9,
        previewAccentHex = 0xFFD97706,
    ),
    LIGHT_OCEAN(
        displayName = "Ocean Breeze",
        isDarkFixed = false,
        previewBackgroundHex = 0xFFF1F6FA,
        previewCardHex = 0xFFFFFFFF,
        previewAccentHex = 0xFF0284C7,
    ),
    LIGHT_SAGE(
        displayName = "Matcha Sage",
        isDarkFixed = false,
        previewBackgroundHex = 0xFFF2F7F4,
        previewCardHex = 0xFFFCFEFD,
        previewAccentHex = 0xFF16A34A,
    ),
    LIGHT_LAVENDER(
        displayName = "Lavender Mist",
        isDarkFixed = false,
        previewBackgroundHex = 0xFFF5F3FA,
        previewCardHex = 0xFFFDFCFF,
        previewAccentHex = 0xFF7C3AED,
    ),
    LIGHT_ROSE(
        displayName = "Rose Quartz",
        isDarkFixed = false,
        previewBackgroundHex = 0xFFFBF3F5,
        previewCardHex = 0xFFFFFCFD,
        previewAccentHex = 0xFFE11D48,
    ),

    // Dark themes
    DARK(
        displayName = "Carbon Dark",
        isDarkFixed = true,
        previewBackgroundHex = 0xFF0E0F12,
        previewCardHex = 0xFF17181C,
        previewAccentHex = 0xFF34D399,
    ),
    OLED_BLACK(
        displayName = "Pure Black OLED",
        isDarkFixed = true,
        previewBackgroundHex = 0xFF000000,
        previewCardHex = 0xFF0A0A0C,
        previewAccentHex = 0xFF34D399,
    ),
    DARK_MIDNIGHT(
        displayName = "Midnight Ocean",
        isDarkFixed = true,
        previewBackgroundHex = 0xFF0B1220,
        previewCardHex = 0xFF131E33,
        previewAccentHex = 0xFF38BDF8,
    ),
    DARK_NORD(
        displayName = "Nord Frost",
        isDarkFixed = true,
        previewBackgroundHex = 0xFF242933,
        previewCardHex = 0xFF2E3440,
        previewAccentHex = 0xFF88C0D0,
    ),
    DARK_FOREST(
        displayName = "Forest Pine",
        isDarkFixed = true,
        previewBackgroundHex = 0xFF0B140F,
        previewCardHex = 0xFF122019,
        previewAccentHex = 0xFF34D399,
    ),
    DARK_PLUM(
        displayName = "Plum Nebula",
        isDarkFixed = true,
        previewBackgroundHex = 0xFF120D1A,
        previewCardHex = 0xFF1C1528,
        previewAccentHex = 0xFFC084FC,
    ),
    DARK_EMBER(
        displayName = "Amber Espresso",
        isDarkFixed = true,
        previewBackgroundHex = 0xFF140F0C,
        previewCardHex = 0xFF201813,
        previewAccentHex = 0xFFF59E0B,
    ),
    DARK_CRIMSON(
        displayName = "Crimson Slate",
        isDarkFixed = true,
        previewBackgroundHex = 0xFF140E11,
        previewCardHex = 0xFF1F161B,
        previewAccentHex = 0xFFFB7185,
    );

    fun resolvedIsDark(systemDark: Boolean): Boolean = isDarkFixed ?: systemDark

    fun resolvedThemeAccentHex(systemDark: Boolean): Long = when (this) {
        SYSTEM -> if (systemDark) DARK.previewAccentHex else LIGHT.previewAccentHex
        else -> previewAccentHex
    }

    companion object {
        val lightThemes: List<ThemeMode> = entries.filter { it.isDarkFixed == false }
        val darkThemes: List<ThemeMode> = entries.filter { it.isDarkFixed == true }
    }
}

enum class DisplayDensity {
    COMFORTABLE,
    COMPACT,
}

@Immutable
data class StrideSpacing(
    val density: DisplayDensity,
    val cardPaddingHorizontal: androidx.compose.ui.unit.Dp,
    val cardPaddingVertical: androidx.compose.ui.unit.Dp,
    val listItemGap: androidx.compose.ui.unit.Dp,
)

private val ComfortableSpacing = StrideSpacing(
    density = DisplayDensity.COMFORTABLE,
    cardPaddingHorizontal = androidx.compose.ui.unit.Dp(12f),
    cardPaddingVertical = androidx.compose.ui.unit.Dp(10f),
    listItemGap = androidx.compose.ui.unit.Dp(8f),
)

private val CompactSpacing = StrideSpacing(
    density = DisplayDensity.COMPACT,
    cardPaddingHorizontal = androidx.compose.ui.unit.Dp(10f),
    cardPaddingVertical = androidx.compose.ui.unit.Dp(6f),
    listItemGap = androidx.compose.ui.unit.Dp(5f),
)

val LocalStrideSpacing = staticCompositionLocalOf { ComfortableSpacing }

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
    val themeAccent: Color = Color(0xFF10B981),
)

// --- Light Palettes ---

private val LightExtendedColors = StrideExtendedColors(
    cardSurface = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFE8EBF0),
    emptyTile = Color(0xFFEBEDF0),
    freeDayDot = Color(0xFF9AA3B2),
    relapseColor = Color(0xFFE53935),
    mutedText = Color(0xFF6B7280),
    isDark = false,
    isOled = false,
    themeAccent = Color(0xFF10B981),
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

private val LightPaperExtended = StrideExtendedColors(
    cardSurface = Color(0xFFFFFDF9),
    cardBorder = Color(0xFFE8DFD1),
    emptyTile = Color(0xFFEDE5D8),
    freeDayDot = Color(0xFFA69885),
    relapseColor = Color(0xFFDC2626),
    mutedText = Color(0xFF786B5D),
    isDark = false,
    isOled = false,
    themeAccent = Color(0xFFD97706),
)

private val LightPaperScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF92400E),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFEF3C7),
    onPrimaryContainer = Color(0xFF451A03),
    secondary = Color(0xFFD97706),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF8F4EC),
    onBackground = Color(0xFF292018),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF292018),
    surfaceVariant = Color(0xFFF2EBDF),
    onSurfaceVariant = Color(0xFF786B5D),
    outline = Color(0xFFE2D7C6),
    outlineVariant = Color(0xFFEDE5D8),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
)

private val LightOceanExtended = StrideExtendedColors(
    cardSurface = Color(0xFFFFFFFF),
    cardBorder = Color(0xFFDCE7F2),
    emptyTile = Color(0xFFE3EDF6),
    freeDayDot = Color(0xFF8EA5BD),
    relapseColor = Color(0xFFE11D48),
    mutedText = Color(0xFF5A718A),
    isDark = false,
    isOled = false,
    themeAccent = Color(0xFF0284C7),
)

private val LightOceanScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF0369A1),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0F2FE),
    onPrimaryContainer = Color(0xFF0C4A6E),
    secondary = Color(0xFF0284C7),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF1F6FA),
    onBackground = Color(0xFF0C2238),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0C2238),
    surfaceVariant = Color(0xFFE8F1F8),
    onSurfaceVariant = Color(0xFF5A718A),
    outline = Color(0xFFD4E2EE),
    outlineVariant = Color(0xFFE3EDF6),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
)

private val LightSageExtended = StrideExtendedColors(
    cardSurface = Color(0xFFFCFEFD),
    cardBorder = Color(0xFFDCE8E0),
    emptyTile = Color(0xFFE2EFE7),
    freeDayDot = Color(0xFF8DA696),
    relapseColor = Color(0xFFDC2626),
    mutedText = Color(0xFF5A7263),
    isDark = false,
    isOled = false,
    themeAccent = Color(0xFF16A34A),
)

private val LightSageScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF15803D),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFDCFCE7),
    onPrimaryContainer = Color(0xFF14532D),
    secondary = Color(0xFF16A34A),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF2F7F4),
    onBackground = Color(0xFF132A1D),
    surface = Color(0xFFFCFEFD),
    onSurface = Color(0xFF132A1D),
    surfaceVariant = Color(0xFFE7F2EB),
    onSurfaceVariant = Color(0xFF5A7263),
    outline = Color(0xFFD4E4DA),
    outlineVariant = Color(0xFFE2EFE7),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
)

private val LightLavenderExtended = StrideExtendedColors(
    cardSurface = Color(0xFFFDFCFF),
    cardBorder = Color(0xFFE3DCF2),
    emptyTile = Color(0xFFEAE4F7),
    freeDayDot = Color(0xFF9C91B8),
    relapseColor = Color(0xFFE11D48),
    mutedText = Color(0xFF6B6285),
    isDark = false,
    isOled = false,
    themeAccent = Color(0xFF7C3AED),
)

private val LightLavenderScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFF6D28D9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFEDE9FE),
    onPrimaryContainer = Color(0xFF3B0764),
    secondary = Color(0xFF7C3AED),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFF5F3FA),
    onBackground = Color(0xFF1F1638),
    surface = Color(0xFFFDFCFF),
    onSurface = Color(0xFF1F1638),
    surfaceVariant = Color(0xFFEEEAF7),
    onSurfaceVariant = Color(0xFF6B6285),
    outline = Color(0xFFDED6EE),
    outlineVariant = Color(0xFFEAE4F7),
    error = Color(0xFFDC2626),
    onError = Color(0xFFFFFFFF),
)

private val LightRoseExtended = StrideExtendedColors(
    cardSurface = Color(0xFFFFFCFD),
    cardBorder = Color(0xFFF0DCE2),
    emptyTile = Color(0xFFF5E5EA),
    freeDayDot = Color(0xFFB8919E),
    relapseColor = Color(0xFFB91C1C),
    mutedText = Color(0xFF825D6A),
    isDark = false,
    isOled = false,
    themeAccent = Color(0xFFE11D48),
)

private val LightRoseScheme: ColorScheme = lightColorScheme(
    primary = Color(0xFFBE123C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFFFE4E6),
    onPrimaryContainer = Color(0xFF4C0519),
    secondary = Color(0xFFE11D48),
    onSecondary = Color(0xFFFFFFFF),
    background = Color(0xFFFBF3F5),
    onBackground = Color(0xFF33111C),
    surface = Color(0xFFFFFCFD),
    onSurface = Color(0xFF33111C),
    surfaceVariant = Color(0xFFF6E9ED),
    onSurfaceVariant = Color(0xFF825D6A),
    outline = Color(0xFFECD5DC),
    outlineVariant = Color(0xFFF5E5EA),
    error = Color(0xFFB91C1C),
    onError = Color(0xFFFFFFFF),
)

// --- Dark Palettes ---

private val DarkExtendedColors = StrideExtendedColors(
    cardSurface = Color(0xFF17181C),
    cardBorder = Color(0xFF262830),
    emptyTile = Color(0xFF24262E),
    freeDayDot = Color(0xFF6B7280),
    relapseColor = Color(0xFFFF5252),
    mutedText = Color(0xFF9CA3AF),
    isDark = true,
    isOled = false,
    themeAccent = Color(0xFF34D399),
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

private val OledExtendedColors = StrideExtendedColors(
    cardSurface = Color(0xFF0A0A0C),
    cardBorder = Color(0xFF1C1C22),
    emptyTile = Color(0xFF1A1A20),
    freeDayDot = Color(0xFF5A6070),
    relapseColor = Color(0xFFFF5252),
    mutedText = Color(0xFF8E95A3),
    isDark = true,
    isOled = true,
    themeAccent = Color(0xFF34D399),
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

private val DarkMidnightExtended = StrideExtendedColors(
    cardSurface = Color(0xFF131E33),
    cardBorder = Color(0xFF223352),
    emptyTile = Color(0xFF1B2B47),
    freeDayDot = Color(0xFF647D9E),
    relapseColor = Color(0xFFFF5C77),
    mutedText = Color(0xFF94A8C4),
    isDark = true,
    isOled = false,
    themeAccent = Color(0xFF38BDF8),
)

private val DarkMidnightScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF062033),
    primaryContainer = Color(0xFF1B3354),
    onPrimaryContainer = Color(0xFFE0F2FE),
    secondary = Color(0xFF38BDF8),
    onSecondary = Color(0xFF062033),
    background = Color(0xFF0B1220),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF131E33),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF1A2842),
    onSurfaceVariant = Color(0xFF94A8C4),
    outline = Color(0xFF2A3E61),
    outlineVariant = Color(0xFF1E2E4A),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

private val DarkNordExtended = StrideExtendedColors(
    cardSurface = Color(0xFF2E3440),
    cardBorder = Color(0xFF434C5E),
    emptyTile = Color(0xFF3B4252),
    freeDayDot = Color(0xFF7B88A1),
    relapseColor = Color(0xFFBF616A),
    mutedText = Color(0xFFA5B1C6),
    isDark = true,
    isOled = false,
    themeAccent = Color(0xFF88C0D0),
)

private val DarkNordScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF88C0D0),
    onPrimary = Color(0xFF1B2430),
    primaryContainer = Color(0xFF3B4659),
    onPrimaryContainer = Color(0xFFECEFF4),
    secondary = Color(0xFF88C0D0),
    onSecondary = Color(0xFF1B2430),
    background = Color(0xFF242933),
    onBackground = Color(0xFFECEFF4),
    surface = Color(0xFF2E3440),
    onSurface = Color(0xFFECEFF4),
    surfaceVariant = Color(0xFF3B4252),
    onSurfaceVariant = Color(0xFFA5B1C6),
    outline = Color(0xFF4C566A),
    outlineVariant = Color(0xFF3E4656),
    error = Color(0xFFBF616A),
    onError = Color(0xFFFFFFFF),
)

private val DarkForestExtended = StrideExtendedColors(
    cardSurface = Color(0xFF122019),
    cardBorder = Color(0xFF1F382B),
    emptyTile = Color(0xFF1A2E24),
    freeDayDot = Color(0xFF628571),
    relapseColor = Color(0xFFF87171),
    mutedText = Color(0xFF8FB09C),
    isDark = true,
    isOled = false,
    themeAccent = Color(0xFF34D399),
)

private val DarkForestScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFF34D399),
    onPrimary = Color(0xFF042619),
    primaryContainer = Color(0xFF193829),
    onPrimaryContainer = Color(0xFFD1FAE5),
    secondary = Color(0xFF34D399),
    onSecondary = Color(0xFF042619),
    background = Color(0xFF0B140F),
    onBackground = Color(0xFFECFDF5),
    surface = Color(0xFF122019),
    onSurface = Color(0xFFECFDF5),
    surfaceVariant = Color(0xFF192B22),
    onSurfaceVariant = Color(0xFF8FB09C),
    outline = Color(0xFF264435),
    outlineVariant = Color(0xFF1C3328),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

private val DarkPlumExtended = StrideExtendedColors(
    cardSurface = Color(0xFF1C1528),
    cardBorder = Color(0xFF322547),
    emptyTile = Color(0xFF281E3A),
    freeDayDot = Color(0xFF8371A3),
    relapseColor = Color(0xFFFB7185),
    mutedText = Color(0xFFA99BC2),
    isDark = true,
    isOled = false,
    themeAccent = Color(0xFFC084FC),
)

private val DarkPlumScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFC084FC),
    onPrimary = Color(0xFF260D42),
    primaryContainer = Color(0xFF32214A),
    onPrimaryContainer = Color(0xFFF3E8FF),
    secondary = Color(0xFFC084FC),
    onSecondary = Color(0xFF260D42),
    background = Color(0xFF120D1A),
    onBackground = Color(0xFFF5F3FF),
    surface = Color(0xFF1C1528),
    onSurface = Color(0xFFF5F3FF),
    surfaceVariant = Color(0xFF251C36),
    onSurfaceVariant = Color(0xFFA99BC2),
    outline = Color(0xFF3B2D54),
    outlineVariant = Color(0xFF2B2040),
    error = Color(0xFFFB7185),
    onError = Color(0xFF4C0519),
)

private val DarkEmberExtended = StrideExtendedColors(
    cardSurface = Color(0xFF201813),
    cardBorder = Color(0xFF382A21),
    emptyTile = Color(0xFF2E221B),
    freeDayDot = Color(0xFF8C7362),
    relapseColor = Color(0xFFEF4444),
    mutedText = Color(0xFFB59F8E),
    isDark = true,
    isOled = false,
    themeAccent = Color(0xFFF59E0B),
)

private val DarkEmberScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFF59E0B),
    onPrimary = Color(0xFF2B1702),
    primaryContainer = Color(0xFF3B2714),
    onPrimaryContainer = Color(0xFFFEF3C7),
    secondary = Color(0xFFF59E0B),
    onSecondary = Color(0xFF2B1702),
    background = Color(0xFF140F0C),
    onBackground = Color(0xFFFAF5F0),
    surface = Color(0xFF201813),
    onSurface = Color(0xFFFAF5F0),
    surfaceVariant = Color(0xFF2A2019),
    onSurfaceVariant = Color(0xFFB59F8E),
    outline = Color(0xFF453429),
    outlineVariant = Color(0xFF33261E),
    error = Color(0xFFF87171),
    onError = Color(0xFF450A0A),
)

private val DarkCrimsonExtended = StrideExtendedColors(
    cardSurface = Color(0xFF1F161B),
    cardBorder = Color(0xFF382630),
    emptyTile = Color(0xFF2E1F27),
    freeDayDot = Color(0xFF8F6C7D),
    relapseColor = Color(0xFFFF4D6D),
    mutedText = Color(0xFFB596A5),
    isDark = true,
    isOled = false,
    themeAccent = Color(0xFFFB7185),
)

private val DarkCrimsonScheme: ColorScheme = darkColorScheme(
    primary = Color(0xFFFB7185),
    onPrimary = Color(0xFF330611),
    primaryContainer = Color(0xFF421C29),
    onPrimaryContainer = Color(0xFFFFE4E6),
    secondary = Color(0xFFFB7185),
    onSecondary = Color(0xFF330611),
    background = Color(0xFF140E11),
    onBackground = Color(0xFFFDF2F4),
    surface = Color(0xFF1F161B),
    onSurface = Color(0xFFFDF2F4),
    surfaceVariant = Color(0xFF2B1E25),
    onSurfaceVariant = Color(0xFFB596A5),
    outline = Color(0xFF47303C),
    outlineVariant = Color(0xFF33222B),
    error = Color(0xFFFF4D6D),
    onError = Color(0xFF330611),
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
    displayDensity: DisplayDensity = DisplayDensity.COMFORTABLE,
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val (colorScheme, extendedColors) = when (themeMode) {
        ThemeMode.LIGHT -> LightColorScheme to LightExtendedColors
        ThemeMode.LIGHT_PAPER -> LightPaperScheme to LightPaperExtended
        ThemeMode.LIGHT_OCEAN -> LightOceanScheme to LightOceanExtended
        ThemeMode.LIGHT_SAGE -> LightSageScheme to LightSageExtended
        ThemeMode.LIGHT_LAVENDER -> LightLavenderScheme to LightLavenderExtended
        ThemeMode.LIGHT_ROSE -> LightRoseScheme to LightRoseExtended
        ThemeMode.DARK -> DarkColorScheme to DarkExtendedColors
        ThemeMode.OLED_BLACK -> OledBlackColorScheme to OledExtendedColors
        ThemeMode.DARK_MIDNIGHT -> DarkMidnightScheme to DarkMidnightExtended
        ThemeMode.DARK_NORD -> DarkNordScheme to DarkNordExtended
        ThemeMode.DARK_FOREST -> DarkForestScheme to DarkForestExtended
        ThemeMode.DARK_PLUM -> DarkPlumScheme to DarkPlumExtended
        ThemeMode.DARK_EMBER -> DarkEmberScheme to DarkEmberExtended
        ThemeMode.DARK_CRIMSON -> DarkCrimsonScheme to DarkCrimsonExtended
        ThemeMode.SYSTEM -> if (systemDark) {
            DarkColorScheme to DarkExtendedColors
        } else {
            LightColorScheme to LightExtendedColors
        }
    }
    val spacing = when (displayDensity) {
        DisplayDensity.COMFORTABLE -> ComfortableSpacing
        DisplayDensity.COMPACT -> CompactSpacing
    }

    CompositionLocalProvider(
        LocalStrideColors provides extendedColors,
        LocalStrideSpacing provides spacing,
    ) {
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

    val spacing: StrideSpacing
        @Composable get() = LocalStrideSpacing.current
}
