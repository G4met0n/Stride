package com.meatproxy.habittracker.features.tasks.domain

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.model.TaskPriority
import com.meatproxy.habittracker.core.domain.model.TaskStatus
import org.junit.Test
import java.time.LocalDate

class OverdueClassifierTest {

    @Test
    fun `classify partitions overdue, today, upcoming, unscheduled, and completed cleanly`() {
        val today = LocalDate.of(2026, 5, 10)
        val tasks = listOf(
            TaskItem(id = "ov1", title = "Oldest", dueEpochDay = today.minusDays(3).toEpochDay(), priority = TaskPriority.P3),
            TaskItem(id = "ov2", title = "Yesterday", dueEpochDay = today.minusDays(1).toEpochDay(), priority = TaskPriority.P1),
            TaskItem(id = "tod", title = "Today", dueEpochDay = today.toEpochDay()),
            TaskItem(id = "up", title = "Tomorrow", dueEpochDay = today.plusDays(1).toEpochDay()),
            TaskItem(id = "inb", title = "Inbox"),
            TaskItem(id = "done", title = "Done yesterday", dueEpochDay = today.minusDays(1).toEpochDay(), status = TaskStatus.DONE),
        )

        val buckets = OverdueClassifier.classify(tasks, today) { it }
        assertThat(buckets.overdue.map { it.id }).containsExactly("ov1", "ov2").inOrder()
        assertThat(buckets.today.map { it.id }).containsExactly("tod")
        assertThat(buckets.upcoming.map { it.id }).containsExactly("up")
        assertThat(buckets.unscheduled.map { it.id }).containsExactly("inb")
        assertThat(buckets.completed.map { it.id }).containsExactly("done")
    }
}
