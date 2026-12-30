package com.meatproxy.habittracker.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.IconType
import com.meatproxy.habittracker.core.domain.model.ScheduleType

@Entity(
    tableName = "habits",
    indices = [
        Index(value = ["is_archived", "sort_order"]),
    ],
)
data class HabitEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    val description: String = "",
    val type: HabitType = HabitType.BOOLEAN,
    @ColumnInfo(name = "color_key")
    val colorKey: String = "emerald",
    @ColumnInfo(name = "icon_type")
    val iconType: IconType = IconType.VECTOR,
    @ColumnInfo(name = "icon_value")
    val iconValue: String = "check_circle",
    @ColumnInfo(name = "target_value")
    val targetValue: Double = 1.0,
    val unit: String = "",
    @ColumnInfo(name = "target_mode", defaultValue = "AT_LEAST")
    val targetMode: com.meatproxy.habittracker.core.domain.model.TargetMode = com.meatproxy.habittracker.core.domain.model.TargetMode.AT_LEAST,
    @ColumnInfo(name = "ideal_tolerance", defaultValue = "0.5")
    val idealTolerance: Double = 0.5,
    @ColumnInfo(name = "color_phase_mode", defaultValue = "AUTOMATIC")
    val colorPhaseMode: com.meatproxy.habittracker.core.domain.model.ColorPhaseMode = com.meatproxy.habittracker.core.domain.model.ColorPhaseMode.AUTOMATIC,
    @ColumnInfo(name = "custom_color_stops_json", defaultValue = "[]")
    val customColorStopsJson: String = "[]",
    @ColumnInfo(name = "schedule_type")
    val scheduleType: ScheduleType = ScheduleType.DAILY,
    @ColumnInfo(name = "schedule_days_mask")
    val scheduleDaysMask: Int = 0b1111111,
    @ColumnInfo(name = "schedule_target_count")
    val scheduleTargetCount: Int = 1,
    @ColumnInfo(name = "start_epoch_day")
    val startEpochDay: Long,
    @ColumnInfo(name = "due_minutes_of_day")
    val dueMinutesOfDay: Int? = null,
    @ColumnInfo(name = "streak_goal")
    val streakGoal: Int? = null,
    @ColumnInfo(name = "project_id")
    val projectId: String? = null,
    @ColumnInfo(name = "stretch_value")
    val stretchValue: Double? = null,
    @ColumnInfo(name = "daily_cap")
    val dailyCap: Double? = null,
    @ColumnInfo(name = "reminder_urgency", defaultValue = "1")
    val reminderUrgency: Int = 1,
    @ColumnInfo(name = "timer_enabled", defaultValue = "0")
    val timerEnabled: Boolean = false,
    @ColumnInfo(name = "timer_auto_log", defaultValue = "0")
    val timerAutoLog: Boolean = false,
    @ColumnInfo(name = "require_exact_input", defaultValue = "0")
    val requireExactInput: Boolean = false,
    @ColumnInfo(name = "complete_when_value_logged", defaultValue = "0")
    val completeWhenValueLogged: Boolean = false,
    @ColumnInfo(name = "sync_checklist_with_completion", defaultValue = "0")
    val syncChecklistWithCompletion: Boolean = false,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "is_archived")
    val isArchived: Boolean = false,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "habit_completions",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["habit_id", "epoch_day"], unique = true),
        Index(value = ["epoch_day"]),
    ],
)
data class HabitCompletionEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    val value: Double,
    val status: CompletionStatus,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "habit_checklist_items",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["habit_id", "sort_order"]),
    ],
)
data class ChecklistItemEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    val title: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "due_minutes_of_day")
    val dueMinutesOfDay: Int? = null,
    @ColumnInfo(name = "reminder_enabled")
    val reminderEnabled: Boolean = false,
)

@Entity(
    tableName = "habit_checklist_completions",
    primaryKeys = ["checklist_item_id", "epoch_day"],
    foreignKeys = [
        ForeignKey(
            entity = ChecklistItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["checklist_item_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["epoch_day"]),
    ],
)
data class ChecklistCompletionEntity(
    @ColumnInfo(name = "checklist_item_id")
    val checklistItemId: String,
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    @ColumnInfo(name = "is_completed")
    val isCompleted: Boolean,
)

@Entity(
    tableName = "journal_entries",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["habit_id", "epoch_day"]),
        Index(value = ["epoch_day"]),
    ],
)
data class JournalEntryEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    @ColumnInfo(name = "epoch_day")
    val epochDay: Long,
    @ColumnInfo(name = "note_markdown")
    val noteMarkdown: String,
    @ColumnInfo(name = "mood_tag")
    val moodTag: String? = null,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "journal_photos",
    foreignKeys = [
        ForeignKey(
            entity = JournalEntryEntity::class,
            parentColumns = ["id"],
            childColumns = ["journal_entry_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["journal_entry_id", "sort_order"]),
    ],
)
data class JournalPhotoEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "journal_entry_id")
    val journalEntryId: String,
    @ColumnInfo(name = "file_name")
    val fileName: String,
    @ColumnInfo(name = "thumbnail_file_name")
    val thumbnailFileName: String,
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
)

@Entity(
    tableName = "categories",
    indices = [
        Index(value = ["sort_order"]),
    ],
)
data class CategoryEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    @ColumnInfo(name = "color_key")
    val colorKey: String = "slate",
    @ColumnInfo(name = "sort_order")
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "habit_category_cross_ref",
    primaryKeys = ["habit_id", "category_id"],
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["category_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["category_id"]),
    ],
)
data class HabitCategoryCrossRef(
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    @ColumnInfo(name = "category_id")
    val categoryId: String,
)

@Entity(
    tableName = "habit_reminders",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habit_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["habit_id"]),
    ],
)
data class HabitReminderEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "habit_id")
    val habitId: String,
    @ColumnInfo(name = "minutes_of_day")
    val minutesOfDay: Int,
    @ColumnInfo(name = "days_mask")
    val daysMask: Int = 0b1111111,
    @ColumnInfo(name = "is_enabled")
    val isEnabled: Boolean = true,
    @ColumnInfo(name = "custom_message")
    val customMessage: String? = null,
)
