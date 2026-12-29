package com.meatproxy.habittracker.core.domain.engine

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import org.junit.Test
import java.time.LocalDate

class HabitScoreEngineTest {

    private fun log(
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
    fun `smart ramp-in prevents a newly created habit from dragging down overall score`() {
        val start = LocalDate.of(2026, 1, 1)
        val today = LocalDate.of(2026, 1, 31) // 30 days of history

        val established = Habit(id = "h1", name = "Read", startEpochDay = start.toEpochDay())
        val establishedLogs = (0L..30L).map { log("h1", start.plusDays(it)) }

        val beforeAdding = HabitScoreEngine.calculateOverallScore(
            habits = listOf(established),
            completionsByHabit = mapOf("h1" to establishedLogs),
            today = today,
        )
        assertThat(beforeAdding.score).isWithin(0.01).of(100.0)
        assertThat(beforeAdding.level.title).isEqualTo("Grandmaster")

        // User adds a brand-new habit today (not yet completed)
        val brandNew = Habit(id = "h2", name = "Spanish", startEpochDay = today.toEpochDay())
        val afterAddingToday = HabitScoreEngine.calculateOverallScore(
            habits = listOf(established, brandNew),
            completionsByHabit = mapOf("h1" to establishedLogs),
            today = today,
        )
        assertThat(afterAddingToday.score).isWithin(0.01).of(100.0)

        // Even if the user misses Day 1 of the new habit, its ramp-in weight is only 1/21 (~4.5%)
        val tomorrow = today.plusDays(1)
        val afterOneMissedDay = HabitScoreEngine.calculateOverallScore(
            habits = listOf(established, brandNew),
            completionsByHabit = mapOf("h1" to establishedLogs + log("h1", tomorrow)),
            today = tomorrow,
        )
        assertThat(afterOneMissedDay.score).isGreaterThan(95.0)
    }

    @Test
    fun `partial completions on counted habits receive proportional credit`() {
        val start = LocalDate.of(2026, 2, 1)
        val today = LocalDate.of(2026, 2, 10)
        val water = Habit(
            id = "w",
            name = "Water",
            type = HabitType.COUNTED,
            targetValue = 8.0,
            unit = "glasses",
            startEpochDay = start.toEpochDay(),
        )

        // 4/8 glasses every day = 50% consistent
        val logs = (0L..9L).map { log("w", start.plusDays(it), value = 4.0, status = CompletionStatus.PARTIAL) }
        val result = HabitScoreEngine.calculateHabitScore(water, logs, today)

        assertThat(result.score).isWithin(0.1).of(50.0)
        assertThat(HabitScoreEngine.levelForScore(result.score).title).isEqualTo("Consistent")
    }

    @Test
    fun `archived habits are excluded from overall score`() {
        val start = LocalDate.of(2026, 1, 1)
        val today = LocalDate.of(2026, 1, 25)
        val active = Habit(id = "a", name = "Active", startEpochDay = start.toEpochDay())
        val archived = Habit(id = "b", name = "Old", startEpochDay = start.toEpochDay(), isArchived = true)

        val activeLogs = (0L..24L).map { log("a", start.plusDays(it)) }
        val overall = HabitScoreEngine.calculateOverallScore(
            habits = listOf(active, archived),
            completionsByHabit = mapOf("a" to activeLogs),
            today = today,
        )

        assertThat(overall.score).isWithin(0.01).of(100.0)
        assertThat(overall.perHabitScores).hasSize(1)
    }

    @Test
    fun `score trend generates daily points across requested range`() {
        val start = LocalDate.of(2026, 3, 1)
        val end = LocalDate.of(2026, 3, 7)
        val habit = Habit(id = "t1", name = "Code", startEpochDay = start.toEpochDay())
        val logs = (0L..6L).map { log("t1", start.plusDays(it)) }

        val trend = HabitScoreEngine.calculateScoreTrend(
            habits = listOf(habit),
            completionsByHabit = mapOf("t1" to logs),
            startDate = start,
            endDate = end,
        )

        assertThat(trend).hasSize(7)
        assertThat(trend.last().score).isWithin(0.01).of(100.0)
    }
}
