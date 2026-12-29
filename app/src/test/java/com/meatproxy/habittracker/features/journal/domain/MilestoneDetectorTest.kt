package com.meatproxy.habittracker.features.journal.domain

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import org.junit.Test
import java.time.LocalDate

class MilestoneDetectorTest {

    @Test
    fun `detectMilestones emits 7, 14, 21, and 30 day milestones for consistent habit`() {
        val start = LocalDate.of(2026, 1, 1)
        val today = start.plusDays(29) // 30 days inclusive
        val habit = Habit(id = "h1", name = "Read", startEpochDay = start.toEpochDay())
        val logs = (0L..29L).map { offset ->
            HabitCompletion("c$offset", "h1", start.plusDays(offset).toEpochDay(), 1.0, CompletionStatus.COMPLETED)
        }

        val events = MilestoneDetector.detectMilestones(habit, logs, today)
        assertThat(events.map { it.milestoneDays }).containsExactly(7, 14, 21, 30).inOrder()
    }

    @Test
    fun `detectMilestones handles quit habit clean streak milestones`() {
        val start = LocalDate.of(2026, 2, 1)
        val today = start.plusDays(13) // 14 clean days
        val quitHabit = Habit(id = "q1", name = "No Sugar", type = HabitType.QUIT, startEpochDay = start.toEpochDay())

        val events = MilestoneDetector.detectMilestones(quitHabit, emptyList(), today)
        assertThat(events.map { it.milestoneDays }).containsExactly(7, 14).inOrder()
    }
}
