package com.meatproxy.habittracker.core.domain.model

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TaskModelsTest {

    @Test
    fun `isInbox is true only for open unarchived tasks without project or due date`() {
        val inboxTask = TaskItem(id = "t1", title = "Buy groceries")
        assertThat(inboxTask.isInbox).isTrue()

        assertThat(inboxTask.copy(projectId = "p1").isInbox).isFalse()
        assertThat(inboxTask.copy(dueEpochDay = 20_000L).isInbox).isFalse()
        assertThat(inboxTask.copy(status = TaskStatus.DONE).isInbox).isFalse()
        assertThat(inboxTask.copy(isArchived = true).isInbox).isFalse()
    }

    @Test
    fun `TaskPriority and ReminderUrgency fall back safely on unknown levels`() {
        assertThat(TaskPriority.fromLevel(1)).isEqualTo(TaskPriority.P1)
        assertThat(TaskPriority.fromLevel(2)).isEqualTo(TaskPriority.P2)
        assertThat(TaskPriority.fromLevel(99)).isEqualTo(TaskPriority.P4)

        assertThat(ReminderUrgency.fromLevel(0)).isEqualTo(ReminderUrgency.SILENT)
        assertThat(ReminderUrgency.fromLevel(2)).isEqualTo(ReminderUrgency.ALARM)
        assertThat(ReminderUrgency.fromLevel(-1)).isEqualTo(ReminderUrgency.STANDARD)
    }
}
