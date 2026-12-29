package com.meatproxy.habittracker.core.domain.engine

import com.meatproxy.habittracker.core.domain.model.ColorPhaseMode
import com.meatproxy.habittracker.core.domain.model.ColorPhaseStop
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.TargetMode
import kotlin.math.abs

data class ColorLegendItem(
    val label: String,
    val colorHex: Long,
)

/**
 * Pure-Kotlin color phase resolver for [TargetMode.IDEAL_RANGE] habits (such as Sleep duration),
 * where values both below AND above the ideal target are worse.
 *
 * Supports:
 * 1. [ColorPhaseMode.AUTOMATIC]: 5-phase color spectrum inspired by sleep-dot heatmaps
 *    (Alert Red -> Muted Sage -> Medium Green -> Bright Ideal Mint -> Warm Amber/Orange for over-target).
 * 2. [ColorPhaseMode.CUSTOM_STOPS]: User-specified exact numeric thresholds and colors.
 */
object ColorPhaseEngine {

    const val COLOR_UNDER_SEVERE: Long = 0xFFEF4444 // Alert Red (< ~75% of ideal)
    const val COLOR_UNDER_MODERATE: Long = 0xFF3B6653 // Muted Sage
    const val COLOR_UNDER_SLIGHT: Long = 0xFF5DB87B // Medium Green
    const val COLOR_IDEAL: Long = 0xFF8FFFC1 // Bright Ideal Mint
    const val COLOR_OVER_MODERATE: Long = 0xFFF5A642 // Warm Amber/Orange (over ideal)
    const val COLOR_OVER_SEVERE: Long = 0xFFEA580C // Deep Burnt Orange (far over ideal)

    /**
     * Resolves the ARGB hex color for a logged [value] on an [TargetMode.IDEAL_RANGE] habit.
     * Returns `null` if the habit uses standard [TargetMode.AT_LEAST] single-accent shading.
     */
    fun resolveColorHex(habit: Habit, value: Double): Long? {
        if (habit.targetMode != TargetMode.IDEAL_RANGE) return null
        if (value <= 0.0) return null

        return when (habit.colorPhaseMode) {
            ColorPhaseMode.AUTOMATIC -> resolveAutomaticColor(
                value = value,
                target = habit.targetValue.coerceAtLeast(0.1),
                tolerance = habit.idealTolerance.coerceAtLeast(0.0),
            )

            ColorPhaseMode.CUSTOM_STOPS -> resolveCustomStopColor(
                value = value,
                stops = habit.customColorStops,
                fallbackTarget = habit.targetValue.coerceAtLeast(0.1),
                fallbackTolerance = habit.idealTolerance.coerceAtLeast(0.0),
            )
        }
    }

    private fun resolveAutomaticColor(
        value: Double,
        target: Double,
        tolerance: Double,
    ): Long {
        val diff = value - target
        val absDiff = abs(diff)

        // Within ideal band -> Bright Ideal Mint
        if (absDiff <= tolerance) return COLOR_IDEAL

        // Step size scales naturally with target (e.g., for target=8h, step=1.0h)
        val step = (target * 0.125).coerceAtLeast(0.5)

        return if (diff < 0.0) {
            // Under-target: worse as value drops further below target
            when {
                absDiff <= tolerance + step -> COLOR_UNDER_SLIGHT
                absDiff <= tolerance + step * 2.0 -> COLOR_UNDER_MODERATE
                else -> COLOR_UNDER_SEVERE
            }
        } else {
            // Over-target: also worse than ideal!
            when {
                absDiff <= tolerance + step * 2.0 -> COLOR_OVER_MODERATE
                else -> COLOR_OVER_SEVERE
            }
        }
    }

    private fun resolveCustomStopColor(
        value: Double,
        stops: List<ColorPhaseStop>,
        fallbackTarget: Double,
        fallbackTolerance: Double,
    ): Long {
        if (stops.isEmpty()) {
            return resolveAutomaticColor(value, fallbackTarget, fallbackTolerance)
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
     * Generates a compact legend for rendering below an [TargetMode.IDEAL_RANGE] heatmap.
     */
    fun buildLegend(habit: Habit): List<ColorLegendItem> {
        if (habit.targetMode != TargetMode.IDEAL_RANGE) return emptyList()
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

        // Automatic 5-phase legend matching the sleep tracker screenshot (e.g., <6h, 6h, 7h, 8h, 9h+)
        val target = habit.targetValue.coerceAtLeast(0.1)
        val step = (target * 0.125).coerceAtLeast(0.5)
        val lowSevere = (target - step * 2.0).coerceAtLeast(0.0)
        val lowMod = (target - step * 2.0).coerceAtLeast(0.0)
        val lowSlight = (target - step).coerceAtLeast(0.0)
        val highStart = target + step

        return listOf(
            ColorLegendItem("<${fmt(lowSevere)}$unitSuffix", COLOR_UNDER_SEVERE),
            ColorLegendItem("${fmt(lowMod)}$unitSuffix", COLOR_UNDER_MODERATE),
            ColorLegendItem("${fmt(lowSlight)}$unitSuffix", COLOR_UNDER_SLIGHT),
            ColorLegendItem("${fmt(target)}$unitSuffix", COLOR_IDEAL),
            ColorLegendItem("${fmt(highStart)}$unitSuffix+", COLOR_OVER_MODERATE),
        )
    }

    /**
     * Produces sensible default custom stops when the user switches to Advanced Custom Stops mode.
     */
    fun defaultCustomStopsFor(targetValue: Double, unit: String): List<ColorPhaseStop> {
        val target = targetValue.coerceAtLeast(1.0)
        val step = (target * 0.125).coerceAtLeast(0.5)
        val u = unit.trim()
        val s1 = (target - step * 2.0).coerceAtLeast(0.5)
        val s2 = (target - step).coerceAtLeast(s1 + 0.5)
        val s3 = target - 0.1
        val s4 = target + 0.5
        return listOf(
            ColorPhaseStop(maxValue = s1 - 0.1, colorHex = COLOR_UNDER_SEVERE, label = "<${fmt(s1)}$u"),
            ColorPhaseStop(maxValue = s2 - 0.1, colorHex = COLOR_UNDER_MODERATE, label = "${fmt(s1)}$u"),
            ColorPhaseStop(maxValue = s3, colorHex = COLOR_UNDER_SLIGHT, label = "${fmt(s2)}$u"),
            ColorPhaseStop(maxValue = s4, colorHex = COLOR_IDEAL, label = "${fmt(target)}$u"),
            ColorPhaseStop(maxValue = null, colorHex = COLOR_OVER_MODERATE, label = "${fmt(target + step)}$u+"),
        )
    }

    private fun fmt(v: Double): String =
        if (v % 1.0 == 0.0) v.toInt().toString() else "%.1f".format(v)
}
