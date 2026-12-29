package com.meatproxy.habittracker.core.designsystem.palette

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

@Immutable
data class HabitAccentColor(
    val key: String,
    val name: String,
    val primaryHex: Long,
) {
    val primary: Color get() = Color(primaryHex)

    /**
     * Computes a tile color for a given completion ratio in [0f..1f] (0f = empty, 1f = full target).
     * Automatically adapts blending against emptyTile for crisp legibility in Light, Dark, and Pure Black OLED modes.
     */
    fun tileColor(
        ratio: Float,
        emptyTile: Color,
        isDark: Boolean,
    ): Color {
        val clamped = ratio.coerceIn(0f, 1f)
        if (clamped <= 0f) return emptyTile

        // 4 distinct visual intensity buckets matching HabitKit's crisp heatmap shading
        val weight = when {
            clamped < 0.25f -> if (isDark) 0.32f else 0.28f
            clamped < 0.50f -> if (isDark) 0.52f else 0.48f
            clamped < 0.75f -> if (isDark) 0.72f else 0.70f
            clamped < 1.00f -> if (isDark) 0.86f else 0.85f
            else -> 1.0f
        }
        return lerp(emptyTile, primary, weight)
    }
}

/**
 * 32 curated accent colors designed for crisp contrast in Light, Dark, and Pure Black OLED themes.
 */
object HabitColorPalette {
    val all: List<HabitAccentColor> = listOf(
        HabitAccentColor("emerald", "Emerald", 0xFF10B981),
        HabitAccentColor("mint", "Mint", 0xFF2DD4BF),
        HabitAccentColor("teal", "Teal", 0xFF14B8A6),
        HabitAccentColor("cyan", "Cyan", 0xFF06B6D4),
        HabitAccentColor("sky", "Sky", 0xFF0EA5E9),
        HabitAccentColor("azure", "Azure", 0xFF3B82F6),
        HabitAccentColor("cobalt", "Cobalt", 0xFF2563EB),
        HabitAccentColor("indigo", "Indigo", 0xFF6366F1),
        HabitAccentColor("violet", "Violet", 0xFF8B5CF6),
        HabitAccentColor("purple", "Purple", 0xFFA855F7),
        HabitAccentColor("orchid", "Orchid", 0xFFC084FC),
        HabitAccentColor("fuchsia", "Fuchsia", 0xFFD946EF),
        HabitAccentColor("magenta", "Magenta", 0xFFEC4899),
        HabitAccentColor("rose", "Rose", 0xFFF43F5E),
        HabitAccentColor("crimson", "Crimson", 0xFFEF4444),
        HabitAccentColor("ruby", "Ruby", 0xFFDC2626),
        HabitAccentColor("coral", "Coral", 0xFFFF6B6B),
        HabitAccentColor("tangerine", "Tangerine", 0xFFF97316),
        HabitAccentColor("amber", "Amber", 0xFFF59E0B),
        HabitAccentColor("sunflower", "Sunflower", 0xFFEAB308),
        HabitAccentColor("gold", "Gold", 0xFFD97706),
        HabitAccentColor("lime", "Lime", 0xFF84CC16),
        HabitAccentColor("leaf", "Leaf", 0xFF22C55E),
        HabitAccentColor("forest", "Forest", 0xFF16A34A),
        HabitAccentColor("sage", "Sage", 0xFF65A30D),
        HabitAccentColor("lagoon", "Lagoon", 0xFF0891B2),
        HabitAccentColor("ocean", "Ocean", 0xFF0284C7),
        HabitAccentColor("plum", "Plum", 0xFF9333EA),
        HabitAccentColor("berry", "Berry", 0xFFBE185D),
        HabitAccentColor("terracotta", "Terracotta", 0xFFEA580C),
        HabitAccentColor("copper", "Copper", 0xFFB45309),
        HabitAccentColor("slate", "Slate", 0xFF64748B),
    )

    private val byKey: Map<String, HabitAccentColor> = all.associateBy { it.key }

    fun fromKey(key: String): HabitAccentColor = byKey[key] ?: all.first()
}
