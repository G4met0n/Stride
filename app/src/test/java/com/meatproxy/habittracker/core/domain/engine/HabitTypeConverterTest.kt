package com.meatproxy.habittracker.core.domain.engine

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import org.junit.Test
import java.time.LocalDate

class HabitTypeConverterTest {

    private val today = LocalDate.of(2026, 5, 10)

    @Test
    fun `Boolean to Numeric scales completed days to new targetValue`() {
        val oldHabit = Habit(id = "h1", name = "Read", type = HabitType.BOOLEAN, targetValue = 1.0, startEpochDay = today.minusDays(2).toEpochDay())
        val newHabit = oldHabit.copy(type = HabitType.MEASURABLE, targetValue = 20.0, unit = "pages")
        val logs = listOf(
            HabitCompletion("c1", "h1", today.minusDays(2).toEpochDay(), 1.0, CompletionStatus.COMPLETED),
            HabitCompletion("c2", "h1", today.toEpochDay(), 1.0, CompletionStatus.COMPLETED),
        )

        val converted = HabitTypeConverter.convertCompletions(oldHabit, newHabit, logs, today, 1000L)
        assertThat(converted).hasSize(2)
        assertThat(converted.map { it.value }).containsExactly(20.0, 20.0)
        assertThat(converted.all { it.status == CompletionStatus.COMPLETED }).isTrue()
    }

    @Test
    fun `Numeric to Boolean keeps met days and drops partial days`() {
        val oldHabit = Habit(id = "h1", name = "Water", type = HabitType.MEASURABLE, targetValue = 8.0, startEpochDay = today.minusDays(2).toEpochDay())
        val newHabit = oldHabit.copy(type = HabitType.BOOLEAN, targetValue = 1.0, unit = "")
        val logs = listOf(
            HabitCompletion("c1", "h1", today.minusDays(2).toEpochDay(), 8.0, CompletionStatus.COMPLETED),
            HabitCompletion("c2", "h1", today.minusDays(1).toEpochDay(), 3.0, CompletionStatus.PARTIAL),
            HabitCompletion("c3", "h1", today.toEpochDay(), 10.0, CompletionStatus.COMPLETED),
        )

        val converted = HabitTypeConverter.convertCompletions(oldHabit, newHabit, logs, today, 1000L)
        assertThat(converted.map { it.epochDay }).containsExactly(
            today.minusDays(2).toEpochDay(),
            today.toEpochDay(),
        )
        assertThat(converted.all { it.value == 1.0 && it.status == CompletionStatus.COMPLETED }).isTrue()
    }

    @Test
    fun `Boolean to Quit marks missed past days as RELAPSE and preserves fulfilled days and today as Clean`() {
        val start = today.minusDays(3)
        val oldHabit = Habit(id = "h1", name = "No Sugar", type = HabitType.BOOLEAN, targetValue = 1.0, startEpochDay = start.toEpochDay())
        val newHabit = oldHabit.copy(type = HabitType.QUIT)
        val logs = listOf(
            HabitCompletion("c1", "h1", start.toEpochDay(), 1.0, CompletionStatus.COMPLETED),
            // start + 1 (2 days ago) was missed
            HabitCompletion("c2", "h1", today.minusDays(1).toEpochDay(), 1.0, CompletionStatus.COMPLETED),
        )

        val converted = HabitTypeConverter.convertCompletions(oldHabit, newHabit, logs, today, 1000L)
        assertThat(converted).hasSize(1)
        assertThat(converted.first().epochDay).isEqualTo(today.minusDays(2).toEpochDay())
        assertThat(converted.first().status).isEqualTo(CompletionStatus.RELAPSE)
    }

    @Test
    fun `Quit to Numeric turns Clean days into targetValue COMPLETED and omits RELAPSE days`() {
        val start = today.minusDays(2)
        val oldHabit = Habit(id = "h1", name = "Quit Coffee", type = HabitType.QUIT, startEpochDay = start.toEpochDay())
        val newHabit = oldHabit.copy(type = HabitType.MEASURABLE, targetValue = 30.0, unit = "min")
        val logs = listOf(
            HabitCompletion("c1", "h1", today.minusDays(1).toEpochDay(), 0.0, CompletionStatus.RELAPSE),
        )

        val converted = HabitTypeConverter.convertCompletions(oldHabit, newHabit, logs, today, 1000L)
        assertThat(converted.map { it.epochDay }).containsExactly(
            today.minusDays(2).toEpochDay(),
            today.toEpochDay(),
        )
        assertThat(converted.all { it.value == 30.0 && it.status == CompletionStatus.COMPLETED }).isTrue()
    }
}
