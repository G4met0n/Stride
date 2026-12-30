package com.meatproxy.habittracker.features.backup.domain

import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class StrideBackupPayload(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val exportedAtEpochMs: Long,
    val habits: List<BackupHabit> = emptyList(),
    val completions: List<BackupCompletion> = emptyList(),
    val checklistItems: List<BackupChecklistItem> = emptyList(),
    val checklistCompletions: List<BackupChecklistCompletion> = emptyList(),
    val journalEntries: List<BackupJournalEntry> = emptyList(),
    val journalPhotos: List<BackupJournalPhoto> = emptyList(),
    val categories: List<BackupCategory> = emptyList(),
    val habitCategories: List<BackupHabitCategory> = emptyList(),
    val reminders: List<BackupReminder> = emptyList(),
    val projects: List<BackupProject> = emptyList(),
    val tasks: List<BackupTask> = emptyList(),
    val entityTags: List<BackupEntityTag> = emptyList(),
    val subItems: List<BackupSubItem> = emptyList(),
    val focusSessions: List<BackupFocusSession> = emptyList(),
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 3
    }
}

@Serializable
data class BackupHabit(
    val id: String,
    val name: String,
    val description: String = "",
    val type: String = "BOOLEAN",
    val colorKey: String = "emerald",
    val iconType: String = "VECTOR",
    val iconValue: String = "check_circle",
    val targetValue: Double = 1.0,
    val unit: String = "",
    val targetMode: String = "AT_LEAST",
    val idealTolerance: Double = 0.5,
    val colorPhaseMode: String = "AUTOMATIC",
    val customColorStopsJson: String = "[]",
    val scheduleType: String = "DAILY",
    val scheduleDaysMask: Int = 0b1111111,
    val scheduleTargetCount: Int = 1,
    val startEpochDay: Long,
    val dueMinutesOfDay: Int? = null,
    val streakGoal: Int? = null,
    val projectId: String? = null,
    val stretchValue: Double? = null,
    val dailyCap: Double? = null,
    val reminderUrgency: Int = 1,
    val timerEnabled: Boolean = false,
    val timerAutoLog: Boolean = false,
    val requireExactInput: Boolean = false,
    val completeWhenValueLogged: Boolean = false,
    val syncChecklistWithCompletion: Boolean = false,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class BackupCompletion(
    val id: String,
    val habitId: String,
    val epochDay: Long,
    val value: Double,
    val status: String,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class BackupChecklistItem(
    val id: String,
    val habitId: String,
    val title: String,
    val sortOrder: Int = 0,
    val dueMinutesOfDay: Int? = null,
    val reminderEnabled: Boolean = false,
)

@Serializable
data class BackupChecklistCompletion(
    val checklistItemId: String,
    val epochDay: Long,
    val isCompleted: Boolean,
)

@Serializable
data class BackupJournalEntry(
    val id: String,
    val habitId: String,
    val epochDay: Long,
    val noteMarkdown: String,
    val moodTag: String? = null,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class BackupJournalPhoto(
    val id: String,
    val journalEntryId: String,
    val fileName: String,
    val thumbnailFileName: String,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = 0L,
)

@Serializable
data class BackupCategory(
    val id: String,
    val name: String,
    val colorKey: String = "slate",
    val sortOrder: Int = 0,
)

@Serializable
data class BackupHabitCategory(
    val habitId: String,
    val categoryId: String,
)

@Serializable
data class BackupReminder(
    val id: String,
    val habitId: String,
    val minutesOfDay: Int,
    val daysMask: Int = 0b1111111,
    val isEnabled: Boolean = true,
    val customMessage: String? = null,
)

@Serializable
data class BackupProject(
    val id: String,
    val name: String,
    val colorKey: String = "emerald",
    val iconType: String = "VECTOR",
    val iconValue: String = "folder",
    val parentId: String? = null,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class BackupTask(
    val id: String,
    val title: String,
    val notes: String = "",
    val projectId: String? = null,
    val priority: Int = 4,
    val dueEpochDay: Long? = null,
    val dueMinutesOfDay: Int? = null,
    val durationMinutes: Int? = null,
    val status: String = "OPEN",
    val completedAtEpochMs: Long? = null,
    val completedEpochDay: Long? = null,
    val recurrenceType: String? = null,
    val recurrenceDaysMask: Int = 0b1111111,
    val recurrenceInterval: Int = 1,
    val recurrenceAnchor: String = "FIXED",
    val reminderUrgency: Int = 1,
    val sortOrder: Int = 0,
    val isArchived: Boolean = false,
    val createdAtEpochMs: Long = 0L,
    val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class BackupEntityTag(
    val entityType: String,
    val entityId: String,
    val tagId: String,
)

@Serializable
data class BackupSubItem(
    val id: String,
    val ownerType: String,
    val ownerId: String,
    val parentSubItemId: String? = null,
    val title: String,
    val sortOrder: Int = 0,
    val dueMinutesOfDay: Int? = null,
    val isCompleted: Boolean = false,
)

@Serializable
data class BackupFocusSession(
    val id: String,
    val ownerType: String? = null,
    val ownerId: String? = null,
    val projectId: String? = null,
    val mode: String = "POMODORO",
    val startedAtEpochMs: Long,
    val endedAtEpochMs: Long,
    val plannedSeconds: Int = 0,
    val elapsedSeconds: Int = 0,
    val logicalEpochDay: Long,
)

data class BackupRestoreStats(
    val habitsRestored: Int,
    val completionsRestored: Int,
    val journalEntriesRestored: Int,
    val photosRestored: Int,
    val tasksRestored: Int = 0,
    val projectsRestored: Int = 0,
)

data class RollingBackupInfo(
    val fileName: String,
    val dateLabel: String,
    val sizeBytes: Long,
    val lastModifiedMs: Long,
)

/**
 * Pure-Kotlin JSON serializer & strict validator for atomic backup imports.
 */
object BackupSerializer {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun encode(payload: StrideBackupPayload): String = json.encodeToString(payload)

    fun decodeAndValidate(rawJson: String): Result<StrideBackupPayload> = runCatching {
        require(rawJson.isNotBlank()) { "Backup file is empty." }
        val payload = json.decodeFromString<StrideBackupPayload>(rawJson)
        require(payload.schemaVersion in 1..StrideBackupPayload.CURRENT_SCHEMA_VERSION) {
            "Unsupported backup schema version: ${payload.schemaVersion}"
        }
        val habitIds = payload.habits.map { it.id }.toSet()
        require(payload.habits.all { it.id.isNotBlank() && it.name.isNotBlank() }) {
            "Backup contains an invalid habit record."
        }
        require(payload.completions.all { it.habitId in habitIds }) {
            "Backup contains completions referencing a missing habit."
        }
        require(payload.projects.all { it.id.isNotBlank() && it.name.isNotBlank() }) {
            "Backup contains an invalid project record."
        }
        require(payload.tasks.all { it.id.isNotBlank() && it.title.isNotBlank() }) {
            "Backup contains an invalid task record."
        }
        payload
    }
}
