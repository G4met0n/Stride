package com.meatproxy.habittracker.features.tasks.domain

import com.google.common.truth.Truth.assertThat
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.model.TaskPriority
import org.junit.Test
import java.time.LocalDate

class QuickAddAndGrouperTest {

    private val today = LocalDate.of(2026, 3, 2) // Monday

    @Test
    fun `QuickAddParser extracts unified tags, priority, relative dates, and 12h or 24h time`() {
        val r1 = QuickAddParser.parse("Pay rent #home @bills #urgent !1 tomorrow 5pm", today)
        assertThat(r1.title).isEqualTo("Pay rent")
        assertThat(r1.projectName).isNull()
        assertThat(r1.tagNames).containsExactly("home", "bills", "urgent").inOrder()
        assertThat(r1.priority).isEqualTo(TaskPriority.P1)
        assertThat(r1.dueDate).isEqualTo(today.plusDays(1))
        assertThat(r1.dueMinutesOfDay).isEqualTo(17 * 60)

        val r2 = QuickAddParser.parse("Dentist appointment p2 fri 09:30", today)
        assertThat(r2.title).isEqualTo("Dentist appointment")
        assertThat(r2.priority).isEqualTo(TaskPriority.P2)
        assertThat(r2.dueDate).isEqualTo(LocalDate.of(2026, 3, 6)) // Friday
        assertThat(r2.dueMinutesOfDay).isEqualTo(9 * 60 + 30)

        val r3 = QuickAddParser.parse("Water plants in 3 days", today)
        assertThat(r3.title).isEqualTo("Water plants")
        assertThat(r3.dueDate).isEqualTo(today.plusDays(3))

        val r4 = QuickAddParser.parse("Ship release +5d 12am", today)
        assertThat(r4.title).isEqualTo("Ship release")
        assertThat(r4.dueDate).isEqualTo(today.plusDays(5))
        assertThat(r4.dueMinutesOfDay).isEqualTo(0)

        val r5 = QuickAddParser.parse("Call mom 12:15pm", today)
        assertThat(r5.title).isEqualTo("Call mom")
        assertThat(r5.dueDate).isEqualTo(today)
        assertThat(r5.dueMinutesOfDay).isEqualTo(12 * 60 + 15)

        val r6 = QuickAddParser.parse("Plain inbox task", today)
        assertThat(r6.title).isEqualTo("Plain inbox task")
        assertThat(r6.dueDate).isNull()
        assertThat(r6.tagNames).isEmpty()
        assertThat(r6.priority).isEqualTo(TaskPriority.P4)

        // Monday on a Monday schedules next Monday (+7d)
        val r7 = QuickAddParser.parse("Weekly review mon", today)
        assertThat(r7.dueDate).isEqualTo(today.plusDays(7))
    }

    @Test
    fun `TaskGrouper groups by Priority, Tag, and Time of Day cleanly`() {
        val work = Category(id = "t1", name = "Work")
        val tasks = listOf(
            TaskItem(id = "a", title = "Evening low", priority = TaskPriority.P3, dueMinutesOfDay = 19 * 60),
            TaskItem(id = "b", title = "Morning urgent", priority = TaskPriority.P1, dueMinutesOfDay = 8 * 60),
            TaskItem(id = "c", title = "Anytime mid", priority = TaskPriority.P2),
        )
        val tagsByTask = mapOf("a" to listOf(work), "c" to listOf(work))

        val byPriority = TaskGrouper.groupAndSort(tasks, TaskGroupBy.PRIORITY, TaskSortBy.PRIORITY, { it }, { tagsByTask[it.id].orEmpty() })
        assertThat(byPriority.map { it.title }).containsExactly("P1 Priority", "P2 Priority", "P3 Priority").inOrder()

        val byTag = TaskGrouper.groupAndSort(tasks, TaskGroupBy.TAG, TaskSortBy.TITLE, { it }, { tagsByTask[it.id].orEmpty() })
        assertThat(byTag.map { it.title }).containsExactly("#Work", "Untagged").inOrder()

        val byTod = TaskGrouper.groupAndSort(tasks, TaskGroupBy.TIME_OF_DAY, TaskSortBy.PRIORITY, { it }, { tagsByTask[it.id].orEmpty() })
        assertThat(byTod.map { it.title }).containsExactly("Morning", "Evening", "Anytime").inOrder()
    }
}
