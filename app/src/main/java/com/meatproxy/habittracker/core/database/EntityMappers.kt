package com.meatproxy.habittracker.core.database

import com.meatproxy.habittracker.core.database.entity.CategoryEntity
import com.meatproxy.habittracker.core.database.entity.ChecklistCompletionEntity
import com.meatproxy.habittracker.core.database.entity.ChecklistItemEntity
import com.meatproxy.habittracker.core.database.entity.HabitCompletionEntity
import com.meatproxy.habittracker.core.database.entity.HabitEntity
import com.meatproxy.habittracker.core.database.entity.HabitReminderEntity
import com.meatproxy.habittracker.core.database.entity.JournalEntryEntity
import com.meatproxy.habittracker.core.database.entity.JournalPhotoEntity
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.ChecklistCompletion
import com.meatproxy.habittracker.core.domain.model.ChecklistItem
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitReminder
import com.meatproxy.habittracker.core.domain.model.JournalEntry
import com.meatproxy.habittracker.core.domain.model.JournalPhoto

private val stopsJson = kotlinx.serialization.json.Json { ignoreUnknownKeys = true }

fun HabitEntity.toDomain(): Habit = Habit(
    id = id,
    name = name,
    description = description,
    type = type,
    colorKey = colorKey,
    iconType = iconType,
    iconValue = iconValue,
    targetValue = targetValue,
    unit = unit,
    targetMode = targetMode,
    idealTolerance = idealTolerance,
    colorPhaseMode = colorPhaseMode,
    customColorStops = runCatching {
        stopsJson.decodeFromString<List<com.meatproxy.habittracker.core.domain.model.ColorPhaseStop>>(customColorStopsJson)
    }.getOrDefault(emptyList()),
    scheduleType = scheduleType,
    scheduleDaysMask = scheduleDaysMask,
    scheduleTargetCount = scheduleTargetCount,
    startEpochDay = startEpochDay,
    dueMinutesOfDay = dueMinutesOfDay,
    streakGoal = streakGoal,
    projectId = projectId,
    stretchValue = stretchValue,
    dailyCap = dailyCap,
    reminderUrgency = com.meatproxy.habittracker.core.domain.model.ReminderUrgency.fromLevel(reminderUrgency),
    timerEnabled = timerEnabled,
    timerAutoLog = timerAutoLog,
    requireExactInput = requireExactInput,
    completeWhenValueLogged = completeWhenValueLogged,
    syncChecklistWithCompletion = syncChecklistWithCompletion,
    sortOrder = sortOrder,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun Habit.toEntity(): HabitEntity = HabitEntity(
    id = id,
    name = name,
    description = description,
    type = type,
    colorKey = colorKey,
    iconType = iconType,
    iconValue = iconValue,
    targetValue = targetValue,
    unit = unit,
    targetMode = targetMode,
    idealTolerance = idealTolerance,
    colorPhaseMode = colorPhaseMode,
    customColorStopsJson = stopsJson.encodeToString(
        kotlinx.serialization.builtins.ListSerializer(
            com.meatproxy.habittracker.core.domain.model.ColorPhaseStop.serializer(),
        ),
        customColorStops,
    ),
    scheduleType = scheduleType,
    scheduleDaysMask = scheduleDaysMask,
    scheduleTargetCount = scheduleTargetCount,
    startEpochDay = startEpochDay,
    dueMinutesOfDay = dueMinutesOfDay,
    streakGoal = streakGoal,
    projectId = projectId,
    stretchValue = stretchValue,
    dailyCap = dailyCap,
    reminderUrgency = reminderUrgency.level,
    timerEnabled = timerEnabled,
    timerAutoLog = timerAutoLog,
    requireExactInput = requireExactInput,
    completeWhenValueLogged = completeWhenValueLogged,
    syncChecklistWithCompletion = syncChecklistWithCompletion,
    sortOrder = sortOrder,
    isArchived = isArchived,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun HabitCompletionEntity.toDomain(): HabitCompletion = HabitCompletion(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    value = value,
    status = status,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun HabitCompletion.toEntity(): HabitCompletionEntity = HabitCompletionEntity(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    value = value,
    status = status,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun ChecklistItemEntity.toDomain(): ChecklistItem = ChecklistItem(
    id = id,
    habitId = habitId,
    title = title,
    sortOrder = sortOrder,
    dueMinutesOfDay = dueMinutesOfDay,
    reminderEnabled = reminderEnabled,
)

fun ChecklistItem.toEntity(): ChecklistItemEntity = ChecklistItemEntity(
    id = id,
    habitId = habitId,
    title = title,
    sortOrder = sortOrder,
    dueMinutesOfDay = dueMinutesOfDay,
    reminderEnabled = reminderEnabled,
)

fun ChecklistCompletionEntity.toDomain(): ChecklistCompletion = ChecklistCompletion(
    checklistItemId = checklistItemId,
    epochDay = epochDay,
    isCompleted = isCompleted,
)

fun ChecklistCompletion.toEntity(): ChecklistCompletionEntity = ChecklistCompletionEntity(
    checklistItemId = checklistItemId,
    epochDay = epochDay,
    isCompleted = isCompleted,
)

fun JournalPhotoEntity.toDomain(): JournalPhoto = JournalPhoto(
    id = id,
    journalEntryId = journalEntryId,
    fileName = fileName,
    thumbnailFileName = thumbnailFileName,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)

fun JournalPhoto.toEntity(): JournalPhotoEntity = JournalPhotoEntity(
    id = id,
    journalEntryId = journalEntryId,
    fileName = fileName,
    thumbnailFileName = thumbnailFileName,
    sortOrder = sortOrder,
    createdAtEpochMs = createdAtEpochMs,
)

fun JournalEntryEntity.toDomain(photos: List<JournalPhoto> = emptyList()): JournalEntry =
    JournalEntry(
        id = id,
        habitId = habitId,
        epochDay = epochDay,
        noteMarkdown = noteMarkdown,
        moodTag = moodTag,
        photos = photos,
        createdAtEpochMs = createdAtEpochMs,
        updatedAtEpochMs = updatedAtEpochMs,
    )

fun JournalEntry.toEntity(): JournalEntryEntity = JournalEntryEntity(
    id = id,
    habitId = habitId,
    epochDay = epochDay,
    noteMarkdown = noteMarkdown,
    moodTag = moodTag,
    createdAtEpochMs = createdAtEpochMs,
    updatedAtEpochMs = updatedAtEpochMs,
)

fun CategoryEntity.toDomain(): Category = Category(
    id = id,
    name = name,
    colorKey = colorKey,
    sortOrder = sortOrder,
)

fun Category.toEntity(): CategoryEntity = CategoryEntity(
    id = id,
    name = name,
    colorKey = colorKey,
    sortOrder = sortOrder,
)

fun HabitReminderEntity.toDomain(): HabitReminder = HabitReminder(
    id = id,
    habitId = habitId,
    minutesOfDay = minutesOfDay,
    daysMask = daysMask,
    isEnabled = isEnabled,
    customMessage = customMessage,
)

fun HabitReminder.toEntity(): HabitReminderEntity = HabitReminderEntity(
    id = id,
    habitId = habitId,
    minutesOfDay = minutesOfDay,
    daysMask = daysMask,
    isEnabled = isEnabled,
    customMessage = customMessage,
)
