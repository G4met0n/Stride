package com.meatproxy.habittracker.core.domain.engine

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class ScheduleEngineTest {

    private fun completion(
        habitId: String,
        date: LocalDate,
        value: Double = 1.0,
        status: CompletionStatus = CompletionStatus.COMPLETED,
    ) = HabitCompletion(
        id = "$habitId-${date.toEpochDay()}",
        habitId = habitId,
        epochDay = date.toEpochDay(),
        value = value,
        status = status,
    )

    @Test
    fun `weekStartFor respects arbitrary firstDayOfWeek`() {
        val wednesday = LocalDate.of(2026, 3, 11) // Wednesday
        assertThat(ScheduleEngine.weekStartFor(wednesday, DayOfWeek.MONDAY))
            .isEqualTo(LocalDate.of(2026, 3, 9))
        assertThat(ScheduleEngine.weekStartFor(wednesday, DayOfWeek.SUNDAY))
            .isEqualTo(LocalDate.of(2026, 3, 8))
        assertThat(ScheduleEngine.weekStartFor(wednesday, DayOfWeek.WEDNESDAY))
            .isEqualTo(LocalDate.of(2026, 3, 11))
        assertThat(ScheduleEngine.weekStartFor(wednesday, DayOfWeek.THURSDAY))
            .isEqualTo(LocalDate.of(2026, 3, 5))
    }

    @Test
    fun `specific weekdays marks unselected days as free rest days`() {
        val start = LocalDate.of(2026, 3, 2) // Monday
        val habit = Habit(
            id = "h1",
            name = "Gym",
            scheduleType = ScheduleType.SPECIFIC_WEEKDAYS,
            scheduleDaysMask = Habit.maskFromDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)),
            startEpochDay = start.toEpochDay(),
        )

        assertThat(ScheduleEngine.dayState(habit, LocalDate.of(2026, 3, 1), emptyMap()))
            .isEqualTo(DayScheduleState.BEFORE_START)
        assertThat(ScheduleEngine.dayState(habit, LocalDate.of(2026, 3, 2), emptyMap()))
            .isEqualTo(DayScheduleState.SCHEDULED)
        assertThat(ScheduleEngine.dayState(habit, LocalDate.of(2026, 3, 3), emptyMap()))
            .isEqualTo(DayScheduleState.FREE_REST_DAY)
        assertThat(ScheduleEngine.dayState(habit, LocalDate.of(2026, 3, 4), emptyMap()))
            .isEqualTo(DayScheduleState.SCHEDULED)
    }

    @Test
    fun `every N days alternates scheduled and free rest days accurately`() {
        val start = LocalDate.of(2026, 1, 1)
        val habit = Habit(
            id = "h2",
            name = "Water Plants",
            scheduleType = ScheduleType.EVERY_N_DAYS,
            scheduleTargetCount = 3,
            startEpochDay = start.toEpochDay(),
        )

        assertThat(ScheduleEngine.dayState(habit, start, emptyMap())).isEqualTo(DayScheduleState.SCHEDULED)
        assertThat(ScheduleEngine.dayState(habit, start.plusDays(1), emptyMap())).isEqualTo(DayScheduleState.FREE_REST_DAY)
        assertThat(ScheduleEngine.dayState(habit, start.plusDays(2), emptyMap())).isEqualTo(DayScheduleState.FREE_REST_DAY)
        assertThat(ScheduleEngine.dayState(habit, start.plusDays(3), emptyMap())).isEqualTo(DayScheduleState.SCHEDULED)
    }

    @Test
    fun `times per week turns remaining days into free rest days once target is met`() {
        val monday = LocalDate.of(2026, 3, 2)
        val habit = Habit(
            id = "h3",
            name = "Run",
            scheduleType = ScheduleType.TIMES_PER_WEEK,
            scheduleTargetCount = 2,
            startEpochDay = monday.toEpochDay(),
        )

        val logs = mapOf(
            monday.toEpochDay() to completion("h3", monday),
            monday.plusDays(2).toEpochDay() to completion("h3", monday.plusDays(2)),
        )

        // Thursday has target already met -> FREE_REST_DAY & reminder suppressed
        val thursday = monday.plusDays(3)
        assertThat(ScheduleEngine.dayState(habit, thursday, logs, DayOfWeek.MONDAY))
            .isEqualTo(DayScheduleState.FREE_REST_DAY)
        assertThat(ScheduleEngine.shouldSuppressReminder(habit, thursday, logs, DayOfWeek.MONDAY))
            .isTrue()
    }

    @Test
    fun `legacy skipped free day is treated as scheduled and uncompleted under strict streaks`() {
        val today = LocalDate.of(2026, 3, 10)
        val habit = Habit(id = "h4", name = "Read", startEpochDay = today.minusDays(5).toEpochDay())
        val logs = mapOf(
            today.toEpochDay() to completion("h4", today, value = 0.0, status = CompletionStatus.SKIPPED_FREE_DAY),
        )

        assertThat(ScheduleEngine.dayState(habit, today, logs)).isEqualTo(DayScheduleState.SCHEDULED)
        assertThat(ScheduleEngine.shouldSuppressReminder(habit, today, logs)).isFalse()
    }

    @Test
    fun `counted and measurable habits calculate partial ratios accurately`() {
        val today = LocalDate.of(2026, 3, 10)
        val habit = Habit(
            id = "h5",
            name = "Water",
            type = HabitType.COUNTED,
            targetValue = 8.0,
            unit = "glasses",
            startEpochDay = today.toEpochDay(),
        )

        val partial = completion("h5", today, value = 4.0, status = CompletionStatus.PARTIAL)
        assertThat(ScheduleEngine.completionRatio(habit, today, partial)).isWithin(0.001f).of(0.5f)
        assertThat(ScheduleEngine.isDayFulfilled(habit, today, partial)).isFalse()

        val full = completion("h5", today, value = 10.0, status = CompletionStatus.COMPLETED)
        assertThat(ScheduleEngine.completionRatio(habit, today, full)).isWithin(0.001f).of(1.0f)
        assertThat(ScheduleEngine.isDayFulfilled(habit, today, full)).isTrue()
    }
}
