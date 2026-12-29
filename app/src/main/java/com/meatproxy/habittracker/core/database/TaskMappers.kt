package com.meatproxy.habittracker.core.database

import com.meatproxy.habittracker.core.database.entity.FocusSessionEntity
import com.meatproxy.habittracker.core.database.entity.ProjectEntity
import com.meatproxy.habittracker.core.database.entity.SubItemEntity
import com.meatproxy.habittracker.core.database.entity.TaskEntity
import com.meatproxy.habittracker.core.domain.model.FocusSession
import com.meatproxy.habittracker.core.domain.model.Project
import com.meatproxy.habittracker.core.domain.model.ReminderUrgency
import com.meatproxy.habittracker.core.domain.model.SubItem
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.model.TaskPriority

fun ProjectEntity.toDomain(): Project = Project(
    id = id,
    name = name,
    colorKey = colorKey,
    iconType = iconType,
    iconValue = iconValue,
    parentId = parentId,
    isArchived = isArchived,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun Project.toEntity(): ProjectEntity = ProjectEntity(
    id = id,
    name = name,
    colorKey = colorKey,
    iconType = iconType,
    iconValue = iconValue,
    parentId = parentId,
    isArchived = isArchived,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun TaskEntity.toDomain(): TaskItem = TaskItem(
    id = id,
    title = title,
    notes = notes,
    projectId = projectId,
    priority = TaskPriority.fromLevel(priority),
    dueEpochDay = dueEpochDay,
    dueMinutesOfDay = dueMinutesOfDay,
    durationMinutes = durationMinutes,
    status = status,
    completedAtEpochMs = completedAtEpochMs,
    completedEpochDay = completedEpochDay,
    recurrenceType = recurrenceType,
    recurrenceDaysMask = recurrenceDaysMask,
    recurrenceInterval = recurrenceInterval,
    recurrenceAnchor = recurrenceAnchor,
    reminderUrgency = ReminderUrgency.fromLevel(reminderUrgency),
    sortOrder = sortOrder,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun TaskItem.toEntity(): TaskEntity = TaskEntity(
    id = id,
    title = title,
    notes = notes,
    projectId = projectId,
    priority = priority.level,
    dueEpochDay = dueEpochDay,
    dueMinutesOfDay = dueMinutesOfDay,
    durationMinutes = durationMinutes,
    status = status,
    completedAtEpochMs = completedAtEpochMs,
    completedEpochDay = completedEpochDay,
    recurrenceType = recurrenceType,
    recurrenceDaysMask = recurrenceDaysMask,
    recurrenceInterval = recurrenceInterval,
    recurrenceAnchor = recurrenceAnchor,
    reminderUrgency = reminderUrgency.level,
    sortOrder = sortOrder,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun SubItemEntity.toDomain(): SubItem = SubItem(
    id = id,
    ownerType = ownerType,
    ownerId = ownerId,
    parentSubItemId = parentSubItemId,
    title = title,
    sortOrder = sortOrder,
    dueMinutesOfDay = dueMinutesOfDay,
    isCompleted = isCompleted,
)

fun SubItem.toEntity(): SubItemEntity = SubItemEntity(
    id = id,
    ownerType = ownerType,
    ownerId = ownerId,
    parentSubItemId = parentSubItemId,
    title = title,
    sortOrder = sortOrder,
    dueMinutesOfDay = dueMinutesOfDay,
    isCompleted = isCompleted,
)

fun FocusSessionEntity.toDomain(): FocusSession = FocusSession(
    id = id,
    ownerType = ownerType,
    ownerId = ownerId,
    projectId = projectId,
    mode = mode,
    startedAtEpochMs = startedAtEpochMs,
    endedAtEpochMs = endedAtEpochMs,
    plannedSeconds = plannedSeconds,
    elapsedSeconds = elapsedSeconds,
    logicalEpochDay = logicalEpochDay,
)

fun FocusSession.toEntity(): FocusSessionEntity = FocusSessionEntity(
    id = id,
    ownerType = ownerType,
    ownerId = ownerId,
    projectId = projectId,
    mode = mode,
    startedAtEpochMs = startedAtEpochMs,
    endedAtEpochMs = endedAtEpochMs,
    plannedSeconds = plannedSeconds,
    elapsedSeconds = elapsedSeconds,
    logicalEpochDay = logicalEpochDay,
)
