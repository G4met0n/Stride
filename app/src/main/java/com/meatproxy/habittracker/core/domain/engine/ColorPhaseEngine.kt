package com.meatproxy.habittracker.core.domain.engine

import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.domain.model.ColorPhaseMode
import com.meatproxy.habittracker.core.domain.model.ColorPhasePreset
import com.meatproxy.habittracker.core.domain.model.ColorPhaseStop
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.TargetMode
import kotlin.math.abs
import kotlin.math.roundToInt

data class ColorLegendItem(
    val label: String,
    val colorHex: Long,
)

data class ColorPhaseContext(
    val defaultPreset: ColorPhasePreset = ColorPhasePreset.CLASSIC_RED_GREEN,
    val themeAccentHex: Long = 0xFF10B981,
    val applyToAtLeast: Boolean = false,
    val isDark: Boolean = true,
)

enum class NumericEvaluationGrade {
    IDEAL,
    GOOD,
    WARNING,
    BAD,
}

data class NumericEvaluationFeedback(
    val label: String,
    val grade: NumericEvaluationGrade,
)

/**
 * Pure-Kotlin color-phase and numeric evaluation engine supporting:
 * - [TargetMode.AT_LEAST]: More is better (`value >= target`).
 * - [TargetMode.AT_MOST]: Less is better (`value <= target`, including `0.0` as best).
 * - [TargetMode.IDEAL_RANGE]: Sweet-spot target where BOTH significantly lower (`< target`) AND
 *   significantly higher (`> target`) values are flagged as bad (e.g., 8h sleep: 5h bad, 11h bad).
 *
 * Supports 6 built-in [ColorPhasePreset]s (Classic Red->Green, Habit Accent, Main Theme Color,
 * Under/Over Spectrum, Ocean Depth, Sunset Warm) plus [ColorPhaseMode.CUSTOM_STOPS].
 */
object ColorPhaseEngine {

    // Shared high-contrast semantic colors
    const val COLOR_UNDER_SEVERE: Long = 0xFFDC2626 // Alert Red (Bad)
    const val COLOR_UNDER_MODERATE: Long = 0xFF264D3E // Deep Muted Sage
    const val COLOR_UNDER_SLIGHT: Long = 0xFF1F7A52 // Medium Pine Green
    const val COLOR_IDEAL: Long = 0xFF10B981 // High-Contrast Vibrant Emerald (Perfect)
    const val COLOR_OVER_MODERATE: Long = 0xFFD97706 // Rich Amber (over ideal)
    const val COLOR_OVER_SEVERE: Long = 0xFFDC2626 // Alert Red (far over ideal — symmetric Bad)

    // Classic Red -> Green ramp
    const val CLASSIC_BAD: Long = 0xFFDC2626 // Red
    const val CLASSIC_MODERATE: Long = 0xFFF59E0B // Amber
    const val CLASSIC_SLIGHT: Long = 0xFF84CC16 // Fresh Lime
    const val CLASSIC_IDEAL: Long = 0xFF10B981 // Vibrant Emerald

    // Ocean Depth ramp
    private const val OCEAN_BAD: Long = 0xFF475569
    private const val OCEAN_MODERATE: Long = 0xFF0284C7
    private const val OCEAN_SLIGHT: Long = 0xFF06B6D4
    private const val OCEAN_IDEAL: Long = 0xFF14B8A6

    // Sunset Warm ramp
    private const val SUNSET_BAD: Long = 0xFFBE123C
    private const val SUNSET_MODERATE: Long = 0xFFEA580C
    private const val SUNSET_SLIGHT: Long = 0xFFF59E0B
    private const val SUNSET_IDEAL: Long = 0xFFFACC15

    private enum class PhaseTier {
        SEVERE_LOW,
        MODERATE_LOW,
        SLIGHT_LOW,
        IDEAL,
        SLIGHT_HIGH,
        MODERATE_HIGH,
        SEVERE_HIGH,
    }

    /**
     * Resolves the effective [ColorPhasePreset] for a habit, or `null` when it should use
     * standard single-accent GitHub intensity shading (e.g., `AT_LEAST` with default Habit Accent)
     * or when custom stops apply.
     */
    fun effectivePresetFor(
        habit: Habit,
        context: ColorPhaseContext = ColorPhaseContext(),
    ): ColorPhasePreset? {
        if (!habit.type.isNumeric) return null
        if (habit.colorPhaseMode == ColorPhaseMode.CUSTOM_STOPS) return null

        val explicit = habit.colorPhaseMode.toPresetOrNull()
        if (explicit != null) return explicit

        // AUTOMATIC: inherit Settings preset
        return when (habit.targetMode) {
            TargetMode.AT_LEAST -> if (context.applyToAtLeast) context.defaultPreset else null
            TargetMode.AT_MOST, TargetMode.IDEAL_RANGE -> context.defaultPreset
        }
    }

    /**
     * Returns true when a compact color-phase legend should be rendered below a habit's heatmap.
     */
    fun shouldShowLegend(
        habit: Habit,
        context: ColorPhaseContext = ColorPhaseContext(),
    ): Boolean {
        if (!habit.type.isNumeric) return false
        if (habit.colorPhaseMode == ColorPhaseMode.CUSTOM_STOPS && habit.customColorStops.isNotEmpty()) return true
        return when (habit.targetMode) {
            TargetMode.IDEAL_RANGE, TargetMode.AT_MOST -> true
            TargetMode.AT_LEAST -> {
                val preset = effectivePresetFor(habit, context)
                preset != null && preset != ColorPhasePreset.HABIT_ACCENT
            }
        }
    }

    /**
     * Resolves the ARGB hex color for a logged [value] on a numeric habit, or `null` if the
     * standard single-accent tile ramp should be used.
     */
    fun resolveColorHex(
        habit: Habit,
        value: Double,
        context: ColorPhaseContext = ColorPhaseContext(),
    ): Long? {
        if (!habit.type.isNumeric) return null
        if (habit.targetMode != TargetMode.AT_MOST && value <= 0.0) return null
        if (habit.targetMode == TargetMode.AT_MOST && value < 0.0) return null

        if (habit.colorPhaseMode == ColorPhaseMode.CUSTOM_STOPS) {
            return resolveCustomStopColor(
                value = value,
                stops = habit.customColorStops,
                habit = habit,
                context = context,
            )
        }

        val preset = effectivePresetFor(habit, context) ?: return null
        if (habit.targetMode == TargetMode.AT_LEAST && preset == ColorPhasePreset.HABIT_ACCENT) {
            return null
        }

        val tier = evaluateTier(habit, value)
        return colorForTier(
            tier = tier,
            preset = preset,
            habitAccentHex = HabitColorPalette.fromKey(habit.colorKey).primaryHex,
            themeAccentHex = context.themeAccentHex,
            isDark = context.isDark,
        )
    }

    /**
     * Produces human-readable feedback for a logged value (e.g., "Ideal", "Too low (bad)", "Too high (bad)", "Within limit", "Over limit").
     */
    fun evaluateFeedback(habit: Habit, value: Double): NumericEvaluationFeedback {
        val tier = evaluateTier(habit, value)
        return when (habit.targetMode) {
            TargetMode.AT_LEAST -> when (tier) {
                PhaseTier.IDEAL -> NumericEvaluationFeedback("Target met", NumericEvaluationGrade.IDEAL)
                PhaseTier.SLIGHT_LOW -> NumericEvaluationFeedback("Almost there", NumericEvaluationGrade.GOOD)
                PhaseTier.MODERATE_LOW -> NumericEvaluationFeedback("In progress", NumericEvaluationGrade.WARNING)
                else -> NumericEvaluationFeedback("Low", NumericEvaluationGrade.BAD)
            }
            TargetMode.AT_MOST -> when (tier) {
                PhaseTier.IDEAL -> NumericEvaluationFeedback("Great", NumericEvaluationGrade.IDEAL)
                PhaseTier.SLIGHT_HIGH -> NumericEvaluationFeedback("Within limit", NumericEvaluationGrade.GOOD)
                PhaseTier.MODERATE_HIGH -> NumericEvaluationFeedback("Over limit", NumericEvaluationGrade.WARNING)
                else -> NumericEvaluationFeedback("Far over limit", NumericEvaluationGrade.BAD)
            }
            TargetMode.IDEAL_RANGE -> when (tier) {
                PhaseTier.IDEAL -> NumericEvaluationFeedback("Ideal", NumericEvaluationGrade.IDEAL)
                PhaseTier.SLIGHT_LOW -> NumericEvaluationFeedback("Slightly low", NumericEvaluationGrade.GOOD)
                PhaseTier.MODERATE_LOW -> NumericEvaluationFeedback("Too low", NumericEvaluationGrade.WARNING)
                PhaseTier.SEVERE_LOW -> NumericEvaluationFeedback("Way too low", NumericEvaluationGrade.BAD)
                PhaseTier.SLIGHT_HIGH -> NumericEvaluationFeedback("Slightly high", NumericEvaluationGrade.GOOD)
                PhaseTier.MODERATE_HIGH -> NumericEvaluationFeedback("Too high", NumericEvaluationGrade.WARNING)
                PhaseTier.SEVERE_HIGH -> NumericEvaluationFeedback("Way too high", NumericEvaluationGrade.BAD)
            }
        }
    }

    private fun evaluateTier(habit: Habit, value: Double): PhaseTier {
        return when (habit.targetMode) {
            TargetMode.AT_LEAST -> {
                val target = habit.targetValue.coerceAtLeast(0.1)
                val ratio = value / target
                when {
                    ratio >= 1.0 -> PhaseTier.IDEAL
                    ratio >= 0.70 -> PhaseTier.SLIGHT_LOW
                    ratio >= 0.40 -> PhaseTier.MODERATE_LOW
                    else -> PhaseTier.SEVERE_LOW
                }
            }

            TargetMode.AT_MOST -> {
                val target = habit.targetValue.coerceAtLeast(0.0)
                if (target <= 0.0) {
                    if (value <= 0.0) PhaseTier.IDEAL else PhaseTier.SEVERE_HIGH
                } else {
                    val step = (target * 0.5).coerceAtLeast(0.5)
                    when {
                        value <= target * 0.5 -> PhaseTier.IDEAL
                        value <= target -> PhaseTier.SLIGHT_HIGH
                        value <= target + step -> PhaseTier.MODERATE_HIGH
                        else -> PhaseTier.SEVERE_HIGH
                    }
                }
            }

            TargetMode.IDEAL_RANGE -> {
                val target = habit.targetValue.coerceAtLeast(0.1)
                val tolerance = habit.idealTolerance.coerceAtLeast(0.0)
                val diff = value - target
                val absDiff = abs(diff)
                if (absDiff <= tolerance) return PhaseTier.IDEAL

                // Step scales naturally with target (e.g., for target=8h, step=1.0h -> 5h & 11h are both SEVERE/BAD)
                val step = (target * 0.125).coerceAtLeast(0.5)
                if (diff < 0.0) {
                    when {
                        absDiff <= tolerance + step -> PhaseTier.SLIGHT_LOW
                        absDiff <= tolerance + step * 2.0 -> PhaseTier.MODERATE_LOW
                        else -> PhaseTier.SEVERE_LOW
                    }
                } else {
                    when {
                        absDiff <= tolerance + step -> PhaseTier.SLIGHT_HIGH
                        absDiff <= tolerance + step * 2.0 -> PhaseTier.MODERATE_HIGH
                        else -> PhaseTier.SEVERE_HIGH
                    }
                }
            }
        }
    }

    private fun colorForTier(
        tier: PhaseTier,
        preset: ColorPhasePreset,
        habitAccentHex: Long,
        themeAccentHex: Long,
        isDark: Boolean,
    ): Long {
        val neutralBase = if (isDark) 0xFF24262E else 0xFFE5E7EB
        return when (preset) {
            ColorPhasePreset.CLASSIC_RED_GREEN -> when (tier) {
                PhaseTier.IDEAL -> CLASSIC_IDEAL
                PhaseTier.SLIGHT_LOW, PhaseTier.SLIGHT_HIGH -> CLASSIC_SLIGHT
                PhaseTier.MODERATE_LOW, PhaseTier.MODERATE_HIGH -> CLASSIC_MODERATE
                PhaseTier.SEVERE_LOW, PhaseTier.SEVERE_HIGH -> CLASSIC_BAD
            }

            ColorPhasePreset.SLEEP_SPECTRUM -> when (tier) {
                PhaseTier.IDEAL -> COLOR_IDEAL
                PhaseTier.SLIGHT_LOW -> COLOR_UNDER_SLIGHT
                PhaseTier.MODERATE_LOW -> COLOR_UNDER_MODERATE
                PhaseTier.SEVERE_LOW -> COLOR_UNDER_SEVERE
                PhaseTier.SLIGHT_HIGH -> COLOR_OVER_MODERATE
                PhaseTier.MODERATE_HIGH -> 0xFFEA580C
                PhaseTier.SEVERE_HIGH -> COLOR_OVER_SEVERE
            }

            ColorPhasePreset.HABIT_ACCENT -> shadeFromAccent(
                accentHex = habitAccentHex,
                baseHex = neutralBase,
                tier = tier,
            )

            ColorPhasePreset.THEME_COLOR -> shadeFromAccent(
                accentHex = themeAccentHex,
                baseHex = neutralBase,
                tier = tier,
            )

            ColorPhasePreset.OCEAN_DEPTH -> when (tier) {
                PhaseTier.IDEAL -> OCEAN_IDEAL
                PhaseTier.SLIGHT_LOW, PhaseTier.SLIGHT_HIGH -> OCEAN_SLIGHT
                PhaseTier.MODERATE_LOW, PhaseTier.MODERATE_HIGH -> OCEAN_MODERATE
                PhaseTier.SEVERE_LOW, PhaseTier.SEVERE_HIGH -> OCEAN_BAD
            }

            ColorPhasePreset.SUNSET_WARM -> when (tier) {
                PhaseTier.IDEAL -> SUNSET_IDEAL
                PhaseTier.SLIGHT_LOW, PhaseTier.SLIGHT_HIGH -> SUNSET_SLIGHT
                PhaseTier.MODERATE_LOW, PhaseTier.MODERATE_HIGH -> SUNSET_MODERATE
                PhaseTier.SEVERE_LOW, PhaseTier.SEVERE_HIGH -> SUNSET_BAD
            }
        }
    }

    private fun shadeFromAccent(accentHex: Long, baseHex: Long, tier: PhaseTier): Long {
        val weight = when (tier) {
            PhaseTier.IDEAL -> 1.0f
            PhaseTier.SLIGHT_LOW, PhaseTier.SLIGHT_HIGH -> 0.72f
            PhaseTier.MODERATE_LOW, PhaseTier.MODERATE_HIGH -> 0.44f
            PhaseTier.SEVERE_LOW, PhaseTier.SEVERE_HIGH -> 0.22f
        }
        return blendArgb(baseHex, accentHex, weight)
    }

    private fun blendArgb(fromHex: Long, toHex: Long, fraction: Float): Long {
        val t = fraction.coerceIn(0f, 1f)
        val r1 = ((fromHex shr 16) and 0xFF).toInt()
        val g1 = ((fromHex shr 8) and 0xFF).toInt()
        val b1 = (fromHex and 0xFF).toInt()

        val r2 = ((toHex shr 16) and 0xFF).toInt()
        val g2 = ((toHex shr 8) and 0xFF).toInt()
        val b2 = (toHex and 0xFF).toInt()

        val r = (r1 + (r2 - r1) * t).roundToInt().coerceIn(0, 255)
        val g = (g1 + (g2 - g1) * t).roundToInt().coerceIn(0, 255)
        val b = (b1 + (b2 - b1) * t).roundToInt().coerceIn(0, 255)

        return (0xFFL shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong()
    }

    private fun resolveCustomStopColor(
        value: Double,
        stops: List<ColorPhaseStop>,
        habit: Habit,
        context: ColorPhaseContext,
    ): Long {
        if (stops.isEmpty()) {
            val tier = evaluateTier(habit, value)
            return colorForTier(
                tier = tier,
                preset = context.defaultPreset,
                habitAccentHex = HabitColorPalette.fromKey(habit.colorKey).primaryHex,
                themeAccentHex = context.themeAccentHex,
                isDark = context.isDark,
            )
        }
        val sortedFinite = stops.filter { it.maxValue != null }.sortedBy { it.maxValue }
        val catchAll = stops.firstOrNull { it.maxValue == null }

        for (stop in sortedFinite) {
            if (value <= stop.maxValue!!) {
                return stop.colorHex
            }
        }
        return catchAll?.colorHex ?: sortedFinite.last().colorHex
    }

    /**
     * Generates a compact legend for rendering below a numeric habit's heatmap or inside the editor.
     */
    fun buildLegend(
        habit: Habit,
        context: ColorPhaseContext = ColorPhaseContext(),
    ): List<ColorLegendItem> {
        if (!habit.type.isNumeric) return emptyList()
        val unitSuffix = habit.unit.trim().let { if (it.isEmpty()) "" else it }

        if (habit.colorPhaseMode == ColorPhaseMode.CUSTOM_STOPS && habit.customColorStops.isNotEmpty()) {
            val sortedFinite = habit.customColorStops.filter { it.maxValue != null }.sortedBy { it.maxValue }
            val catchAll = habit.customColorStops.firstOrNull { it.maxValue == null }
            val ordered = sortedFinite + listOfNotNull(catchAll)
            return ordered.mapIndexed { index, stop ->
                val text = stop.label.ifBlank {
                    when {
                        stop.maxValue == null -> {
                            val prev = sortedFinite.lastOrNull()?.maxValue
                            if (prev != null) ">${fmt(prev)}$unitSuffix" else "High"
                        }
                        index == 0 -> "≤${fmt(stop.maxValue)}$unitSuffix"
                        else -> "≤${fmt(stop.maxValue)}$unitSuffix"
                    }
                }
                ColorLegendItem(label = text, colorHex = stop.colorHex)
            }
        }

        val preset = effectivePresetFor(habit, context)
            ?: if (habit.targetMode == TargetMode.AT_LEAST) ColorPhasePreset.HABIT_ACCENT else context.defaultPreset
        val habitAccent = HabitColorPalette.fromKey(habit.colorKey).primaryHex

        fun tierColor(tier: PhaseTier) = colorForTier(
            tier = tier,
            preset = preset,
            habitAccentHex = habitAccent,
            themeAccentHex = context.themeAccentHex,
            isDark = context.isDark,
        )

        return when (habit.targetMode) {
            TargetMode.IDEAL_RANGE -> {
                val target = habit.targetValue.coerceAtLeast(0.1)
                val tol = habit.idealTolerance.coerceAtLeast(0.0)
                val step = (target * 0.125).coerceAtLeast(0.5)
                val lowBad = (target - tol - step * 2.0).coerceAtLeast(0.0)
                val lowOff = (target - tol - step).coerceAtLeast(0.0)
                val highOff = target + tol + step
                val highBad = target + tol + step * 2.0

                listOf(
                    ColorLegendItem("<${fmt(lowBad)}$unitSuffix", tierColor(PhaseTier.SEVERE_LOW)),
                    ColorLegendItem("${fmt(lowOff)}$unitSuffix", tierColor(PhaseTier.MODERATE_LOW)),
                    ColorLegendItem("${fmt(target)}$unitSuffix", tierColor(PhaseTier.IDEAL)),
                    ColorLegendItem("${fmt(highOff)}$unitSuffix", tierColor(PhaseTier.MODERATE_HIGH)),
                    ColorLegendItem(">${fmt(highBad)}$unitSuffix", tierColor(PhaseTier.SEVERE_HIGH)),
                )
            }

            TargetMode.AT_MOST -> {
                val target = habit.targetValue.coerceAtLeast(0.0)
                if (target <= 0.0) {
                    listOf(
                        ColorLegendItem("0$unitSuffix", tierColor(PhaseTier.IDEAL)),
                        ColorLegendItem(">0$unitSuffix", tierColor(PhaseTier.SEVERE_HIGH)),
                    )
                } else {
                    val half = target * 0.5
                    val step = (target * 0.5).coerceAtLeast(0.5)
                    val warnMax = target + step
                    listOf(
                        ColorLegendItem("≤${fmt(half)}$unitSuffix", tierColor(PhaseTier.IDEAL)),
                        ColorLegendItem("≤${fmt(target)}$unitSuffix", tierColor(PhaseTier.SLIGHT_HIGH)),
                        ColorLegendItem("≤${fmt(warnMax)}$unitSuffix", tierColor(PhaseTier.MODERATE_HIGH)),
                        ColorLegendItem(">${fmt(warnMax)}$unitSuffix", tierColor(PhaseTier.SEVERE_HIGH)),
                    )
                }
            }

            TargetMode.AT_LEAST -> {
                val target = habit.targetValue.coerceAtLeast(0.1)
                val p40 = target * 0.4
                val p70 = target * 0.7
                listOf(
                    ColorLegendItem("<${fmt(p40)}$unitSuffix", tierColor(PhaseTier.SEVERE_LOW)),
                    ColorLegendItem("${fmt(p40)}$unitSuffix+", tierColor(PhaseTier.MODERATE_LOW)),
                    ColorLegendItem("${fmt(p70)}$unitSuffix+", tierColor(PhaseTier.SLIGHT_LOW)),
                    ColorLegendItem("${fmt(target)}$unitSuffix+", tierColor(PhaseTier.IDEAL)),
                )
            }
        }
    }

    /**
     * Produces sensible default custom stops when the user switches to Advanced Custom Stops mode.
     */
    fun defaultCustomStopsFor(
        targetValue: Double,
        unit: String,
        targetMode: TargetMode = TargetMode.IDEAL_RANGE,
    ): List<ColorPhaseStop> {
        val u = unit.trim()
        return when (targetMode) {
            TargetMode.AT_MOST -> {
                val target = targetValue.coerceAtLeast(1.0)
                val half = target * 0.5
                val warnMax = target + (target * 0.5).coerceAtLeast(0.5)
                listOf(
                    ColorPhaseStop(maxValue = half, colorHex = CLASSIC_IDEAL, label = "≤${fmt(half)}$u"),
                    ColorPhaseStop(maxValue = target, colorHex = CLASSIC_SLIGHT, label = "≤${fmt(target)}$u"),
                    ColorPhaseStop(maxValue = warnMax, colorHex = CLASSIC_MODERATE, label = "≤${fmt(warnMax)}$u"),
                    ColorPhaseStop(maxValue = null, colorHex = CLASSIC_BAD, label = ">${fmt(warnMax)}$u"),
                )
            }

            TargetMode.AT_LEAST -> {
                val target = targetValue.coerceAtLeast(1.0)
                val s1 = target * 0.4
                val s2 = target * 0.7
                val s3 = target - 0.1
                listOf(
                    ColorPhaseStop(maxValue = s1, colorHex = CLASSIC_BAD, label = "≤${fmt(s1)}$u"),
                    ColorPhaseStop(maxValue = s2, colorHex = CLASSIC_MODERATE, label = "≤${fmt(s2)}$u"),
                    ColorPhaseStop(maxValue = s3.coerceAtLeast(s2 + 0.1), colorHex = CLASSIC_SLIGHT, label = "<${fmt(target)}$u"),
                    ColorPhaseStop(maxValue = null, colorHex = CLASSIC_IDEAL, label = "${fmt(target)}$u+"),
                )
            }

            TargetMode.IDEAL_RANGE -> {
                val target = targetValue.coerceAtLeast(1.0)
                val step = (target * 0.125).coerceAtLeast(0.5)
                val sLowBad = (target - step * 2.5).coerceAtLeast(0.5)
                val sLowOff = (target - step).coerceAtLeast(sLowBad + 0.5)
                val sIdealMax = target + 0.5
                val sHighOff = target + step * 2.5
                listOf(
                    ColorPhaseStop(maxValue = sLowBad, colorHex = CLASSIC_BAD, label = "≤${fmt(sLowBad)}$u"),
                    ColorPhaseStop(maxValue = sLowOff, colorHex = CLASSIC_MODERATE, label = "≤${fmt(sLowOff)}$u"),
                    ColorPhaseStop(maxValue = sIdealMax, colorHex = CLASSIC_IDEAL, label = "${fmt(target)}$u"),
                    ColorPhaseStop(maxValue = sHighOff, colorHex = CLASSIC_MODERATE, label = "≤${fmt(sHighOff)}$u"),
                    ColorPhaseStop(maxValue = null, colorHex = CLASSIC_BAD, label = ">${fmt(sHighOff)}$u"),
                )
            }
        }
    }

    private fun fmt(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else "%.1f".format(v)
}
