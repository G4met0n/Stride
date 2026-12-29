package com.meatproxy.habittracker.core.domain.engine

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.domain.model.ColorPhaseMode
import com.meatproxy.habittracker.core.domain.model.ColorPhasePreset
import com.meatproxy.habittracker.core.domain.model.ColorPhaseStop
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.TargetMode
import org.junit.Test
import java.time.LocalDate

class ColorPhaseEngineTest {

    private val sleepHabitAuto = Habit(
        id = "sleep",
        name = "Sleep",
        type = HabitType.MEASURABLE,
        colorKey = "indigo",
        targetValue = 8.0,
        unit = "h",
        targetMode = TargetMode.IDEAL_RANGE,
        idealTolerance = 0.5,
        colorPhaseMode = ColorPhaseMode.AUTOMATIC,
        startEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
    )

    private val caffeineLimitHabit = Habit(
        id = "coffee",
        name = "Coffee Limit",
        type = HabitType.MEASURABLE,
        colorKey = "amber",
        targetValue = 2.0,
        stretchValue = 1.0,
        unit = "cups",
        targetMode = TargetMode.AT_MOST,
        colorPhaseMode = ColorPhaseMode.AUTOMATIC,
        startEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
    )

    @Test
    fun `ideal range penalizes both under-target and over-target symmetrically and flags 5h and 11h as bad`() {
        val day = LocalDate.of(2026, 3, 10)
        fun log(v: Double) = HabitCompletion("c", "sleep", day.toEpochDay(), v, CompletionStatus.PARTIAL)

        val idealRatio = ScheduleEngine.completionRatio(sleepHabitAuto, day, log(8.0))
        val underRatio = ScheduleEngine.completionRatio(sleepHabitAuto, day, log(5.0))
        val overRatio = ScheduleEngine.completionRatio(sleepHabitAuto, day, log(11.0))

        assertThat(idealRatio).isWithin(0.001f).of(1.0f)
        assertThat(underRatio).isLessThan(idealRatio)
        assertThat(overRatio).isLessThan(idealRatio)
        assertThat(underRatio).isWithin(0.001f).of(overRatio)

        assertThat(ScheduleEngine.isDayFulfilled(sleepHabitAuto, day, log(8.0))).isTrue()
        assertThat(ScheduleEngine.isDayFulfilled(sleepHabitAuto, day, log(8.4))).isTrue()
        assertThat(ScheduleEngine.isDayFulfilled(sleepHabitAuto, day, log(5.0))).isFalse()
        assertThat(ScheduleEngine.isDayFulfilled(sleepHabitAuto, day, log(11.0))).isFalse()

        // Classic Red -> Green default flags BOTH 5h AND 11h as Alert Red / BAD
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 8.0)).isEqualTo(ColorPhaseEngine.CLASSIC_IDEAL)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 5.0)).isEqualTo(ColorPhaseEngine.CLASSIC_BAD)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 11.0)).isEqualTo(ColorPhaseEngine.CLASSIC_BAD)
        assertThat(ColorPhaseEngine.evaluateFeedback(sleepHabitAuto, 5.0).grade).isEqualTo(NumericEvaluationGrade.BAD)
        assertThat(ColorPhaseEngine.evaluateFeedback(sleepHabitAuto, 11.0).grade).isEqualTo(NumericEvaluationGrade.BAD)
        assertThat(ColorPhaseEngine.evaluateFeedback(sleepHabitAuto, 8.0).grade).isEqualTo(NumericEvaluationGrade.IDEAL)
    }

    @Test
    fun `sleep spectrum distinguishes under and over while flagging both severe extremes as red`() {
        val spectrumCtx = ColorPhaseContext(defaultPreset = ColorPhasePreset.SLEEP_SPECTRUM)

        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 5.0, spectrumCtx))
            .isEqualTo(ColorPhaseEngine.COLOR_UNDER_SEVERE)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 6.0, spectrumCtx))
            .isEqualTo(ColorPhaseEngine.COLOR_UNDER_MODERATE)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 7.0, spectrumCtx))
            .isEqualTo(ColorPhaseEngine.COLOR_UNDER_SLIGHT)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 8.0, spectrumCtx))
            .isEqualTo(ColorPhaseEngine.COLOR_IDEAL)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 9.0, spectrumCtx))
            .isEqualTo(ColorPhaseEngine.COLOR_OVER_MODERATE)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 11.0, spectrumCtx))
            .isEqualTo(ColorPhaseEngine.COLOR_OVER_SEVERE)
    }

    @Test
    fun `at most mode counts as good from 0 including unlogged days until limit is exceeded`() {
        val day = LocalDate.of(2026, 3, 10)
        val beforeStart = LocalDate.of(2025, 12, 31)
        fun log(v: Double) = HabitCompletion("c", "coffee", day.toEpochDay(), v, CompletionStatus.COMPLETED)

        // Before start date is NOT fulfilled
        assertThat(ScheduleEngine.isDayFulfilled(caffeineLimitHabit, beforeStart, null)).isFalse()
        assertThat(ScheduleEngine.completionRatio(caffeineLimitHabit, beforeStart, null)).isEqualTo(0f)

        // Unlogged active day implicitly has 0 cups -> counts as good/fulfilled until exceeded!
        assertThat(ScheduleEngine.isDayFulfilled(caffeineLimitHabit, day, null)).isTrue()
        assertThat(ScheduleEngine.completionRatio(caffeineLimitHabit, day, null)).isWithin(0.001f).of(1.0f)

        // 0, 1, 2 cups are all fulfilled (<= 2)
        assertThat(ScheduleEngine.isDayFulfilled(caffeineLimitHabit, day, log(0.0))).isTrue()
        assertThat(ScheduleEngine.isDayFulfilled(caffeineLimitHabit, day, log(1.0))).isTrue()
        assertThat(ScheduleEngine.isDayFulfilled(caffeineLimitHabit, day, log(2.0))).isTrue()
        // 3 and 5 cups exceed limit -> NOT fulfilled
        assertThat(ScheduleEngine.isDayFulfilled(caffeineLimitHabit, day, log(3.0))).isFalse()
        assertThat(ScheduleEngine.isDayFulfilled(caffeineLimitHabit, day, log(5.0))).isFalse()

        // Lower stretch goal (<= 1 cup) works for AT_MOST
        assertThat(ScheduleEngine.isStretchMet(caffeineLimitHabit, 0.0)).isTrue()
        assertThat(ScheduleEngine.isStretchMet(caffeineLimitHabit, 1.0)).isTrue()
        assertThat(ScheduleEngine.isStretchMet(caffeineLimitHabit, 2.0)).isFalse()

        // Color phases: 0 = Ideal Emerald, 2 = Slight Lime, 3 = Warning Amber, 5 = Bad Red
        assertThat(ColorPhaseEngine.resolveColorHex(caffeineLimitHabit, 0.0)).isEqualTo(ColorPhaseEngine.CLASSIC_IDEAL)
        assertThat(ColorPhaseEngine.resolveColorHex(caffeineLimitHabit, 2.0)).isEqualTo(ColorPhaseEngine.CLASSIC_SLIGHT)
        assertThat(ColorPhaseEngine.resolveColorHex(caffeineLimitHabit, 3.0)).isEqualTo(ColorPhaseEngine.CLASSIC_MODERATE)
        assertThat(ColorPhaseEngine.resolveColorHex(caffeineLimitHabit, 5.0)).isEqualTo(ColorPhaseEngine.CLASSIC_BAD)
    }

    @Test
    fun `habit accent and main theme color presets resolve dynamic colors`() {
        val indigoHex = HabitColorPalette.fromKey("indigo").primaryHex
        val habitAccentCtx = ColorPhaseContext(defaultPreset = ColorPhasePreset.HABIT_ACCENT)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 8.0, habitAccentCtx)).isEqualTo(indigoHex)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 5.0, habitAccentCtx)).isNotEqualTo(indigoHex)

        val customThemeAccent = 0xFF38BDF8L
        val themeColorCtx = ColorPhaseContext(
            defaultPreset = ColorPhasePreset.THEME_COLOR,
            themeAccentHex = customThemeAccent,
        )
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 8.0, themeColorCtx)).isEqualTo(customThemeAccent)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 11.0, themeColorCtx)).isNotEqualTo(customThemeAccent)
    }

    @Test
    fun `advanced custom stops resolve exact user-specified thresholds and colors`() {
        val customHabit = sleepHabitAuto.copy(
            colorPhaseMode = ColorPhaseMode.CUSTOM_STOPS,
            customColorStops = listOf(
                ColorPhaseStop(maxValue = 5.9, colorHex = 0xFFFF0000, label = "<6h"),
                ColorPhaseStop(maxValue = 7.4, colorHex = 0xFF336655, label = "6-7h"),
                ColorPhaseStop(maxValue = 8.5, colorHex = 0xFF00FF88, label = "8h"),
                ColorPhaseStop(maxValue = null, colorHex = 0xFFFFAA00, label = "9h+"),
            ),
        )

        assertThat(ColorPhaseEngine.resolveColorHex(customHabit, 5.5)).isEqualTo(0xFFFF0000)
        assertThat(ColorPhaseEngine.resolveColorHex(customHabit, 7.0)).isEqualTo(0xFF336655)
        assertThat(ColorPhaseEngine.resolveColorHex(customHabit, 8.0)).isEqualTo(0xFF00FF88)
        assertThat(ColorPhaseEngine.resolveColorHex(customHabit, 10.2)).isEqualTo(0xFFFFAA00)

        val legend = ColorPhaseEngine.buildLegend(customHabit)
        assertThat(legend.map { it.label }).containsExactly("<6h", "6-7h", "8h", "9h+").inOrder()
    }
}
