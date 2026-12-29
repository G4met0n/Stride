package com.meatproxy.habittracker.features.focus.domain

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.engine.StreakEngine
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.FocusMode
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.features.planner.domain.TimeBlockItem
import com.meatproxy.habittracker.features.planner.domain.TimeBlockLayout
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import org.junit.Test
import java.time.LocalDate

class MilestoneBEnginesTest {

    @Test
    fun `FocusTimerEngine tracks elapsed time across pause, resume, backgrounding, and Pomodoro transitions`() {
        val t0 = 1_000_000L
        var state = FocusTimerEngine.start(
            mode = FocusMode.POMODORO,
            plannedSeconds = 25 * 60,
            workSeconds = 25 * 60,
            breakSeconds = 5 * 60,
            nowEpochMs = t0,
            logicalStartEpochDay = 20_500L,
        )

        // 10 minutes later
        assertThat(state.currentElapsedSeconds(t0 + 600_000L)).isEqualTo(600)
        assertThat(state.remainingSeconds(t0 + 600_000L)).isEqualTo(900)
        assertThat(state.isPhaseFinished(t0 + 600_000L)).isFalse()

        // Pause for 5 minutes -> elapsed stays 600s
        state = FocusTimerEngine.pause(state, t0 + 600_000L)
        assertThat(state.currentElapsedSeconds(t0 + 900_000L)).isEqualTo(600)

        // Resume and advance 15 more minutes -> phase finishes
        state = FocusTimerEngine.resume(state, t0 + 900_000L)
        val finishTime = t0 + 900_000L + 900_000L
        assertThat(state.isPhaseFinished(finishTime)).isTrue()

        // Transition to BREAK
        state = FocusTimerEngine.advancePomodoroPhase(state, finishTime)
        assertThat(state.phase).isEqualTo(PomodoroPhase.BREAK)
        assertThat(state.completedCycles).isEqualTo(1)
        assertThat(state.plannedSeconds).isEqualTo(5 * 60)
        assertThat(FocusTimerEngine.formatDuration(3661)).isEqualTo("1:01:01")
    }

    @Test
    fun `Quit habit dailyCap keeps streak when under cap and resets when exceeded`() {
        val start = LocalDate.of(2026, 4, 1)
        val habit = Habit(
            id = "q_cap",
            name = "Caffeine",
            type = HabitType.QUIT,
            dailyCap = 2.0,
            unit = "cups",
            startEpochDay = start.toEpochDay(),
        )
        val logs = listOf(
            HabitCompletion("c1", "q_cap", start.toEpochDay(), 2.0, CompletionStatus.COMPLETED), // <= cap -> clean
            HabitCompletion("c2", "q_cap", start.plusDays(1).toEpochDay(), 3.0, CompletionStatus.PARTIAL), // > cap -> breaks!
            HabitCompletion("c3", "q_cap", start.plusDays(2).toEpochDay(), 1.0, CompletionStatus.COMPLETED), // clean
        )
        val summary = StreakEngine.calculate(habit, logs, start.plusDays(2))
        assertThat(summary.bestStreak).isEqualTo(1)
        assertThat(summary.currentStreak).isEqualTo(1)
        assertThat(summary.totalCompletions).isEqualTo(2)
    }

    @Test
    fun `DURATION habit and stretch targets evaluate accurately`() {
        val today = LocalDate.of(2026, 4, 5)
        val habit = Habit(
            id = "d1",
            name = "Deep Work",
            type = HabitType.DURATION,
            targetValue = 30.0,
            stretchValue = 60.0,
            unit = "min",
            startEpochDay = today.toEpochDay(),
        )
        val baseDone = HabitCompletion("c1", "d1", today.toEpochDay(), 35.0, CompletionStatus.COMPLETED)
        assertThat(ScheduleEngine.isDayFulfilled(habit, today, baseDone)).isTrue()
        assertThat(ScheduleEngine.isStretchMet(habit, 35.0)).isFalse()
        assertThat(ScheduleEngine.isStretchMet(habit, 60.0)).isTrue()
    }

    @Test
    fun `TimeBlockLayout orders hours from rollover and places overlapping blocks into distinct columns`() {
        val hours = TimeBlockLayout.orderedHours(rolloverHour = 4)
        assertThat(hours).hasSize(24)
        assertThat(hours.first()).isEqualTo(4)
        assertThat(hours.last()).isEqualTo(3)

        val blocks = listOf(
            TimeBlockItem("a", EntityOwnerType.TASK, "A", 9 * 60, 60, "sky", false),
            TimeBlockItem("b", EntityOwnerType.HABIT, "B", 9 * 60 + 30, 45, "emerald", false),
            TimeBlockItem("c", EntityOwnerType.TASK, "C", 11 * 60, 30, "amber", false),
        )
        val laid = TimeBlockLayout.layoutBlocks(blocks).associateBy { it.item.id }
        assertThat(laid.getValue("a").columnCount).isEqualTo(2)
        assertThat(laid.getValue("b").columnCount).isEqualTo(2)
        assertThat(laid.getValue("a").columnIndex).isNotEqualTo(laid.getValue("b").columnIndex)
        assertThat(laid.getValue("c").columnCount).isEqualTo(1)
    }

    @Test
    fun `HabitTimerUnits validates time units and converts elapsed seconds accurately`() {
        val units = com.meatproxy.habittracker.core.domain.model.HabitTimerUnits
        assertThat(units.isTimeUnit("min")).isTrue()
        assertThat(units.isTimeUnit("h")).isTrue()
        assertThat(units.isTimeUnit("sec")).isTrue()
        assertThat(units.isTimeUnit("pages")).isFalse()
        assertThat(units.isTimeUnit("")).isFalse()

        assertThat(units.convertSecondsToUnit(1800, "min")).isEqualTo(30.0)
        assertThat(units.convertSecondsToUnit(1800, "h")).isEqualTo(0.5)
        assertThat(units.convertSecondsToUnit(90, "sec")).isEqualTo(90.0)
        assertThat(units.convertSecondsToUnit(1800, "pages")).isNull()

        val hourHabit = Habit(id = "h1", name = "Study", type = HabitType.MEASURABLE, targetValue = 1.5, unit = "h")
        assertThat(units.defaultTimerMinutesFor(hourHabit)).isEqualTo(90)
    }
}
