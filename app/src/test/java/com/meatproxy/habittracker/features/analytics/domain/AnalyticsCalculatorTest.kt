package com.meatproxy.habittracker.features.analytics.domain

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import org.junit.Test
import java.time.LocalDate

class AnalyticsCalculatorTest {

    @Test
    fun `monthlyCompletionBars aggregates completed days across recent months`() {
        val today = LocalDate.of(2026, 6, 15)
        val habit = Habit(id = "h1", name = "Read", startEpochDay = LocalDate.of(2026, 1, 1).toEpochDay())
        val logs = listOf(
            HabitCompletion("1", "h1", LocalDate.of(2026, 5, 1).toEpochDay(), 1.0, CompletionStatus.COMPLETED),
            HabitCompletion("2", "h1", LocalDate.of(2026, 5, 2).toEpochDay(), 1.0, CompletionStatus.COMPLETED),
            HabitCompletion("3", "h1", LocalDate.of(2026, 6, 10).toEpochDay(), 1.0, CompletionStatus.COMPLETED),
        )

        val bars = AnalyticsCalculator.monthlyCompletionBars(habit, logs, today, monthCount = 3)
        assertThat(bars).hasSize(3)
        assertThat(bars[0].completedDays).isEqualTo(0) // April
        assertThat(bars[1].completedDays).isEqualTo(2) // May
        assertThat(bars[2].completedDays).isEqualTo(1) // June
    }

    @Test
    fun `averageLoggedValue computes mean for measurable habits ignoring rest days`() {
        val sleep = Habit(id = "s", name = "Sleep", type = HabitType.MEASURABLE, targetValue = 8.0, unit = "h")
        val logs = listOf(
            HabitCompletion("1", "s", 100L, 7.0, CompletionStatus.PARTIAL),
            HabitCompletion("2", "s", 101L, 9.0, CompletionStatus.PARTIAL),
            HabitCompletion("3", "s", 102L, 0.0, CompletionStatus.SKIPPED_FREE_DAY),
        )

        assertThat(AnalyticsCalculator.averageLoggedValue(sleep, logs)).isWithin(0.01).of(8.0)
    }

    @Test
    fun `buildYearWrapped aggregates total check-ins, active days, best streak, and top habit`() {
        val start = LocalDate.of(2026, 1, 1)
        val today = LocalDate.of(2026, 1, 10)
        val h1 = Habit(id = "h1", name = "Meditate", startEpochDay = start.toEpochDay())
        val h2 = Habit(id = "h2", name = "Run", startEpochDay = start.toEpochDay())

        val h1Logs = (0L..9L).map { HabitCompletion("a$it", "h1", start.plusDays(it).toEpochDay(), 1.0, CompletionStatus.COMPLETED) }
        val h2Logs = (0L..2L).map { HabitCompletion("b$it", "h2", start.plusDays(it).toEpochDay(), 1.0, CompletionStatus.COMPLETED) }

        val wrapped = AnalyticsCalculator.buildYearWrapped(
            year = 2026,
            habits = listOf(h1, h2),
            completionsByHabit = mapOf("h1" to h1Logs, "h2" to h2Logs),
            today = today,
        )

        assertThat(wrapped.totalCheckIns).isEqualTo(13)
        assertThat(wrapped.activeDaysCount).isEqualTo(10)
        assertThat(wrapped.longestStreak).isEqualTo(10)
        assertThat(wrapped.longestStreakHabitName).isEqualTo("Meditate")
        assertThat(wrapped.topHabitName).isEqualTo("Meditate")
    }
}
