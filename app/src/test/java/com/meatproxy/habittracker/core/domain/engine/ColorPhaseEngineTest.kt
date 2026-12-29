package com.meatproxy.habittracker.core.domain.engine

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.ColorPhaseMode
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
        targetValue = 8.0,
        unit = "h",
        targetMode = TargetMode.IDEAL_RANGE,
        idealTolerance = 0.5,
        colorPhaseMode = ColorPhaseMode.AUTOMATIC,
        startEpochDay = LocalDate.of(2026, 1, 1).toEpochDay(),
    )

    @Test
    fun `ideal range penalizes both under-target and over-target symmetrically`() {
        val day = LocalDate.of(2026, 3, 10)
        fun log(v: Double) = HabitCompletion("c", "sleep", day.toEpochDay(), v, CompletionStatus.PARTIAL)

        val idealRatio = ScheduleEngine.completionRatio(sleepHabitAuto, day, log(8.0))
        val underRatio = ScheduleEngine.completionRatio(sleepHabitAuto, day, log(6.0))
        val overRatio = ScheduleEngine.completionRatio(sleepHabitAuto, day, log(10.0))

        assertThat(idealRatio).isWithin(0.001f).of(1.0f)
        assertThat(underRatio).isLessThan(idealRatio)
        assertThat(overRatio).isLessThan(idealRatio)
        assertThat(underRatio).isWithin(0.001f).of(overRatio)

        assertThat(ScheduleEngine.isDayFulfilled(sleepHabitAuto, day, log(8.0))).isTrue()
        assertThat(ScheduleEngine.isDayFulfilled(sleepHabitAuto, day, log(8.4))).isTrue()
        assertThat(ScheduleEngine.isDayFulfilled(sleepHabitAuto, day, log(6.0))).isFalse()
        assertThat(ScheduleEngine.isDayFulfilled(sleepHabitAuto, day, log(10.0))).isFalse()
    }

    @Test
    fun `automatic color phases match sleep spectrum for under, ideal, and over target`() {
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 5.0)).isEqualTo(ColorPhaseEngine.COLOR_UNDER_SEVERE)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 6.0)).isEqualTo(ColorPhaseEngine.COLOR_UNDER_MODERATE)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 7.0)).isEqualTo(ColorPhaseEngine.COLOR_UNDER_SLIGHT)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 8.0)).isEqualTo(ColorPhaseEngine.COLOR_IDEAL)
        assertThat(ColorPhaseEngine.resolveColorHex(sleepHabitAuto, 9.5)).isEqualTo(ColorPhaseEngine.COLOR_OVER_MODERATE)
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
