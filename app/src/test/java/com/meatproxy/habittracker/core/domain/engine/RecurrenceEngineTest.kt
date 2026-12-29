package com.meatproxy.habittracker.core.domain.engine

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import com.meatproxy.habittracker.core.domain.model.TaskItem
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate

class RecurrenceEngineTest {

    @Test
    fun `non-recurring task returns null`() {
        val task = TaskItem(id = "t1", title = "One-off", dueEpochDay = LocalDate.of(2026, 4, 1).toEpochDay())
        assertThat(RecurrenceEngine.nextDueDate(task, LocalDate.of(2026, 4, 1))).isNull()
    }

    @Test
    fun `relative AFTER_COMPLETION advances from completion date even when completed late or early`() {
        val due = LocalDate.of(2026, 4, 1)
        val task = TaskItem(
            id = "t2",
            title = "Change filter",
            dueEpochDay = due.toEpochDay(),
            recurrenceType = ScheduleType.EVERY_N_DAYS,
            recurrenceInterval = 14,
            recurrenceAnchor = RecurrenceAnchor.AFTER_COMPLETION,
        )

        // Completed 5 days late on Apr 6 -> next due is Apr 20 (Apr 6 + 14)
        assertThat(RecurrenceEngine.nextDueDate(task, LocalDate.of(2026, 4, 6)))
            .isEqualTo(LocalDate.of(2026, 4, 20))

        // Completed 2 days early on Mar 30 -> next due is Apr 13 (Mar 30 + 14)
        assertThat(RecurrenceEngine.nextDueDate(task, LocalDate.of(2026, 3, 30)))
            .isEqualTo(LocalDate.of(2026, 4, 13))
    }

    @Test
    fun `FIXED every-N-days skips missed occurrences without backlog pile-up`() {
        val due = LocalDate.of(2026, 4, 1)
        val task = TaskItem(
            id = "t3",
            title = "Water plants",
            dueEpochDay = due.toEpochDay(),
            recurrenceType = ScheduleType.EVERY_N_DAYS,
            recurrenceInterval = 3,
            recurrenceAnchor = RecurrenceAnchor.FIXED,
        )

        // Missed Apr 1, 4, 7; completed on Apr 8 -> next fixed slot is Apr 10 (1 + 3*3)
        assertThat(RecurrenceEngine.nextDueDate(task, LocalDate.of(2026, 4, 8)))
            .isEqualTo(LocalDate.of(2026, 4, 10))
    }

    @Test
    fun `SPECIFIC_WEEKDAYS picks next matching weekday strictly after anchor`() {
        val mon = LocalDate.of(2026, 3, 2) // Mon
        val task = TaskItem(
            id = "t4",
            title = "Standup",
            dueEpochDay = mon.toEpochDay(),
            recurrenceType = ScheduleType.SPECIFIC_WEEKDAYS,
            recurrenceDaysMask = Habit.maskFromDays(setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY)),
            recurrenceAnchor = RecurrenceAnchor.FIXED,
        )

        assertThat(RecurrenceEngine.nextDueDate(task, mon)).isEqualTo(LocalDate.of(2026, 3, 4)) // Wed
        assertThat(RecurrenceEngine.nextDueDate(task, LocalDate.of(2026, 3, 6))).isEqualTo(LocalDate.of(2026, 3, 9)) // Next Mon
    }

    @Test
    fun `monthly recurrence clamps Jan 31 safely to Feb 28 or Feb 29 in leap year`() {
        val jan31 = LocalDate.of(2026, 1, 31)
        val task = TaskItem(
            id = "t5",
            title = "Pay rent",
            dueEpochDay = jan31.toEpochDay(),
            recurrenceType = ScheduleType.TIMES_PER_MONTH,
            recurrenceInterval = 1,
            recurrenceAnchor = RecurrenceAnchor.FIXED,
        )

        assertThat(RecurrenceEngine.nextDueDate(task, jan31)).isEqualTo(LocalDate.of(2026, 2, 28))

        val leapJan31 = LocalDate.of(2024, 1, 31)
        val leapTask = task.copy(dueEpochDay = leapJan31.toEpochDay())
        assertThat(RecurrenceEngine.nextDueDate(leapTask, leapJan31)).isEqualTo(LocalDate.of(2024, 2, 29))
    }
}
