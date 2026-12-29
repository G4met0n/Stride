package com.meatproxy.habittracker.core.database.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.FocusMode
import com.meatproxy.habittracker.core.domain.model.IconType
import com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import com.meatproxy.habittracker.core.domain.model.TaskStatus

@Entity(
    tableName = "projects",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["parent_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["parent_id"]),
        Index(value = ["is_archived", "sort_order"]),
    ],
)
data class ProjectEntity(
    @PrimaryKey
    val id: String,
    val name: String,
    @ColumnInfo(name = "color_key", defaultValue = "emerald")
    val colorKey: String = "emerald",
    @ColumnInfo(name = "icon_type", defaultValue = "VECTOR")
    val iconType: IconType = IconType.VECTOR,
    @ColumnInfo(name = "icon_value", defaultValue = "folder")
    val iconValue: String = "folder",
    @ColumnInfo(name = "parent_id")
    val parentId: String? = null,
    @ColumnInfo(name = "is_archived", defaultValue = "0")
    val isArchived: Boolean = false,
    @ColumnInfo(name = "sort_order", defaultValue = "0")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["project_id"]),
        Index(value = ["due_epoch_day"]),
        Index(value = ["status", "is_archived", "sort_order"]),
    ],
)
data class TaskEntity(
    @PrimaryKey
    val id: String,
    val title: String,
    @ColumnInfo(defaultValue = "")
    val notes: String = "",
    @ColumnInfo(name = "project_id")
    val projectId: String? = null,
    @ColumnInfo(defaultValue = "4")
    val priority: Int = 4,
    @ColumnInfo(name = "due_epoch_day")
    val dueEpochDay: Long? = null,
    @ColumnInfo(name = "due_minutes_of_day")
    val dueMinutesOfDay: Int? = null,
    @ColumnInfo(name = "duration_minutes")
    val durationMinutes: Int? = null,
    @ColumnInfo(defaultValue = "OPEN")
    val status: TaskStatus = TaskStatus.OPEN,
    @ColumnInfo(name = "completed_at_epoch_ms")
    val completedAtEpochMs: Long? = null,
    @ColumnInfo(name = "completed_epoch_day")
    val completedEpochDay: Long? = null,
    @ColumnInfo(name = "recurrence_type")
    val recurrenceType: ScheduleType? = null,
    @ColumnInfo(name = "recurrence_days_mask", defaultValue = "127")
    val recurrenceDaysMask: Int = 0b1111111,
    @ColumnInfo(name = "recurrence_interval", defaultValue = "1")
    val recurrenceInterval: Int = 1,
    @ColumnInfo(name = "recurrence_anchor", defaultValue = "FIXED")
    val recurrenceAnchor: RecurrenceAnchor = RecurrenceAnchor.FIXED,
    @ColumnInfo(name = "reminder_urgency", defaultValue = "1")
    val reminderUrgency: Int = 1,
    @ColumnInfo(name = "sort_order", defaultValue = "0")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "is_archived", defaultValue = "0")
    val isArchived: Boolean = false,
    @ColumnInfo(name = "created_at_epoch_ms")
    val createdAtEpochMs: Long,
    @ColumnInfo(name = "updated_at_epoch_ms")
    val updatedAtEpochMs: Long,
)

@Entity(
    tableName = "entity_tag_cross_ref",
    primaryKeys = ["entity_type", "entity_id", "tag_id"],
    foreignKeys = [
        ForeignKey(
            entity = CategoryEntity::class,
            parentColumns = ["id"],
            childColumns = ["tag_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["tag_id"]),
        Index(value = ["entity_type", "entity_id"]),
    ],
)
data class EntityTagCrossRef(
    @ColumnInfo(name = "entity_type")
    val entityType: EntityOwnerType,
    @ColumnInfo(name = "entity_id")
    val entityId: String,
    @ColumnInfo(name = "tag_id")
    val tagId: String,
)

@Entity(
    tableName = "sub_items",
    foreignKeys = [
        ForeignKey(
            entity = SubItemEntity::class,
            parentColumns = ["id"],
            childColumns = ["parent_sub_item_id"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["owner_type", "owner_id", "sort_order"]),
        Index(value = ["parent_sub_item_id"]),
    ],
)
data class SubItemEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "owner_type")
    val ownerType: EntityOwnerType,
    @ColumnInfo(name = "owner_id")
    val ownerId: String,
    @ColumnInfo(name = "parent_sub_item_id")
    val parentSubItemId: String? = null,
    val title: String,
    @ColumnInfo(name = "sort_order", defaultValue = "0")
    val sortOrder: Int = 0,
    @ColumnInfo(name = "due_minutes_of_day")
    val dueMinutesOfDay: Int? = null,
    @ColumnInfo(name = "is_completed", defaultValue = "0")
    val isCompleted: Boolean = false,
)

@Entity(
    tableName = "focus_sessions",
    foreignKeys = [
        ForeignKey(
            entity = ProjectEntity::class,
            parentColumns = ["id"],
            childColumns = ["project_id"],
            onDelete = ForeignKey.SET_NULL,
        ),
    ],
    indices = [
        Index(value = ["logical_epoch_day"]),
        Index(value = ["project_id"]),
        Index(value = ["owner_type", "owner_id"]),
    ],
)
data class FocusSessionEntity(
    @PrimaryKey
    val id: String,
    @ColumnInfo(name = "owner_type")
    val ownerType: EntityOwnerType? = null,
    @ColumnInfo(name = "owner_id")
    val ownerId: String? = null,
    @ColumnInfo(name = "project_id")
    val projectId: String? = null,
    val mode: FocusMode,
    @ColumnInfo(name = "started_at_epoch_ms")
    val startedAtEpochMs: Long,
    @ColumnInfo(name = "ended_at_epoch_ms")
    val endedAtEpochMs: Long,
    @ColumnInfo(name = "planned_seconds", defaultValue = "0")
    val plannedSeconds: Int = 0,
    @ColumnInfo(name = "elapsed_seconds", defaultValue = "0")
    val elapsedSeconds: Int = 0,
    @ColumnInfo(name = "logical_epoch_day")
    val logicalEpochDay: Long,
)
