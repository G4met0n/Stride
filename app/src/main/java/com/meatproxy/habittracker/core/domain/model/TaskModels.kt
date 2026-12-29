package com.meatproxy.habittracker.core.domain.model

import java.time.LocalDate

enum class EntityOwnerType {
    HABIT,
    TASK,
}

enum class TaskStatus {
    OPEN,
    DONE,
}

enum class TaskPriority(val level: Int, val label: String) {
    P1(1, "P1"),
    P2(2, "P2"),
    P3(3, "P3"),
    P4(4, "P4");

    companion object {
        fun fromLevel(level: Int): TaskPriority =
            entries.firstOrNull { it.level == level } ?: P4
    }
}

enum class RecurrenceAnchor {
    FIXED,
    AFTER_COMPLETION,
}

enum class ReminderUrgency(val level: Int) {
    SILENT(0),
    STANDARD(1),
    ALARM(2);

    companion object {
        fun fromLevel(level: Int): ReminderUrgency =
            entries.firstOrNull { it.level == level } ?: STANDARD
    }
}

enum class FocusMode {
    POMODORO,
    COUNTDOWN,
    STOPWATCH,
}

data class Project(
    val id: String,
    val name: String,
    val colorKey: String = "emerald",
    val iconType: IconType = IconType.VECTOR,
    val iconValue: String = "folder",
    val parentId: String? = null,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

data class TaskItem(
    val id: String,
    val title: String,
    val notes: String = "",
    val projectId: String? = null,
    val priority: TaskPriority = TaskPriority.P4,
    val dueEpochDay: Long? = null,
    val dueMinutesOfDay: Int? = null,
    val durationMinutes: Int? = null,
    val status: TaskStatus = TaskStatus.OPEN,
    val completedAtEpochMs: Long? = null,
    val completedEpochDay: Long? = null,
    val recurrenceType: ScheduleType? = null,
    val recurrenceDaysMask: Int = Habit.ALL_DAYS_MASK,
    val recurrenceInterval: Int = 1,
    val recurrenceAnchor: RecurrenceAnchor = RecurrenceAnchor.FIXED,
    val reminderUrgency: ReminderUrgency = ReminderUrgency.STANDARD,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
) {
    val dueDate: LocalDate? get() = dueEpochDay?.let { LocalDate.ofEpochDay(it) }
    val isDone: Boolean get() = status == TaskStatus.DONE
    val isInbox: Boolean get() = projectId == null && dueEpochDay == null && status == TaskStatus.OPEN && !isArchived
}

data class SubItem(
    val id: String,
    val ownerType: EntityOwnerType,
    val ownerId: String,
    val parentSubItemId: String? = null,
    val title: String,
    val sortOrder: Int = 0,
    val dueMinutesOfDay: Int? = null,
    val isCompleted: Boolean = false,
)

data class FocusSession(
    val id: String,
    val ownerType: EntityOwnerType? = null,
    val ownerId: String? = null,
    val projectId: String? = null,
    val mode: FocusMode = FocusMode.POMODORO,
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val plannedSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val logicalEpochDay: Long,
)
