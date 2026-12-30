package com.meatproxy.habittracker.features.backup.data

import android.content.Context
import android.net.Uri
import androidx.room.withTransaction
import com.meatproxy.habittracker.core.database.StrideDatabase
import com.meatproxy.habittracker.core.database.entity.CategoryEntity
import com.meatproxy.habittracker.core.database.entity.ChecklistCompletionEntity
import com.meatproxy.habittracker.core.database.entity.ChecklistItemEntity
import com.meatproxy.habittracker.core.database.entity.HabitCategoryCrossRef
import com.meatproxy.habittracker.core.database.entity.HabitCompletionEntity
import com.meatproxy.habittracker.core.database.entity.HabitEntity
import com.meatproxy.habittracker.core.database.entity.HabitReminderEntity
import com.meatproxy.habittracker.core.database.entity.JournalEntryEntity
import com.meatproxy.habittracker.core.database.entity.JournalPhotoEntity
import com.meatproxy.habittracker.core.domain.model.ColorPhaseMode
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.IconType
import com.meatproxy.habittracker.core.domain.model.ScheduleType
import com.meatproxy.habittracker.core.domain.model.TargetMode
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.core.media.LocalMediaStorage
import com.meatproxy.habittracker.features.backup.domain.BackupCategory
import com.meatproxy.habittracker.features.backup.domain.BackupChecklistCompletion
import com.meatproxy.habittracker.features.backup.domain.BackupChecklistItem
import com.meatproxy.habittracker.features.backup.domain.BackupCompletion
import com.meatproxy.habittracker.features.backup.domain.BackupHabit
import com.meatproxy.habittracker.features.backup.domain.BackupHabitCategory
import com.meatproxy.habittracker.features.backup.domain.BackupJournalEntry
import com.meatproxy.habittracker.features.backup.domain.BackupJournalPhoto
import com.meatproxy.habittracker.features.backup.domain.BackupReminder
import com.meatproxy.habittracker.features.backup.domain.BackupRestoreStats
import com.meatproxy.habittracker.features.backup.domain.BackupSerializer
import com.meatproxy.habittracker.features.backup.domain.RollingBackupInfo
import com.meatproxy.habittracker.features.backup.domain.StrideBackupPayload
import com.meatproxy.habittracker.features.reminders.data.ReminderScheduler
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Offline-first BackupManager supporting:
 * - Automatic rolling 7-day local JSON snapshots with 1-tap atomic restore
 * - Manual JSON export/import via Android Storage Access Framework (SAF)
 * - Manual ZIP export/import (backup.json + Journey Journal photos & thumbnails)
 *
 * All restores validate the payload completely in memory BEFORE opening a single Room
 * transaction so a failed or corrupted import never corrupts existing user data.
 */
@Singleton
class BackupManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: StrideDatabase,
    private val mediaStorage: LocalMediaStorage,
    private val reminderScheduler: ReminderScheduler,
    private val dateProvider: DateProvider,
) {
    private val autoBackupDir: File
        get() = File(context.filesDir, "auto_backups").apply { mkdirs() }

    suspend fun buildPayload(): StrideBackupPayload = withContext(Dispatchers.IO) {
        StrideBackupPayload(
            schemaVersion = StrideBackupPayload.CURRENT_SCHEMA_VERSION,
            exportedAtEpochMs = dateProvider.nowEpochMs(),
            habits = database.habitDao().getAllHabits().map {
                BackupHabit(
                    id = it.id,
                    name = it.name,
                    description = it.description,
                    type = it.type.name,
                    colorKey = it.colorKey,
                    iconType = it.iconType.name,
                    iconValue = it.iconValue,
                    targetValue = it.targetValue,
                    unit = it.unit,
                    targetMode = it.targetMode.name,
                    idealTolerance = it.idealTolerance,
                    colorPhaseMode = it.colorPhaseMode.name,
                    customColorStopsJson = it.customColorStopsJson,
                    scheduleType = it.scheduleType.name,
                    scheduleDaysMask = it.scheduleDaysMask,
                    scheduleTargetCount = it.scheduleTargetCount,
                    startEpochDay = it.startEpochDay,
                    dueMinutesOfDay = it.dueMinutesOfDay,
                    streakGoal = it.streakGoal,
                    projectId = it.projectId,
                    stretchValue = it.stretchValue,
                    dailyCap = it.dailyCap,
                    reminderUrgency = it.reminderUrgency,
                    timerEnabled = it.timerEnabled,
                    timerAutoLog = it.timerAutoLog,
                    requireExactInput = it.requireExactInput,
                    completeWhenValueLogged = it.completeWhenValueLogged,
                    syncChecklistWithCompletion = it.syncChecklistWithCompletion,
                    sortOrder = it.sortOrder,
                    isArchived = it.isArchived,
                    createdAtEpochMs = it.createdAtEpochMs,
                    updatedAtEpochMs = it.updatedAtEpochMs,
                )
            },
            completions = database.habitCompletionDao().getAllCompletions().map {
                BackupCompletion(it.id, it.habitId, it.epochDay, it.value, it.status.name, it.updatedAtEpochMs)
            },
            checklistItems = database.checklistDao().getAllItems().map {
                BackupChecklistItem(it.id, it.habitId, it.title, it.sortOrder, it.dueMinutesOfDay, it.reminderEnabled)
            },
            checklistCompletions = database.checklistDao().getAllChecklistCompletions().map {
                BackupChecklistCompletion(it.checklistItemId, it.epochDay, it.isCompleted)
            },
            journalEntries = database.journalDao().getAllEntries().map {
                BackupJournalEntry(it.id, it.habitId, it.epochDay, it.noteMarkdown, it.moodTag, it.createdAtEpochMs, it.updatedAtEpochMs)
            },
            journalPhotos = database.journalDao().getAllPhotos().map {
                BackupJournalPhoto(it.id, it.journalEntryId, it.fileName, it.thumbnailFileName, it.sortOrder, it.createdAtEpochMs)
            },
            categories = database.categoryDao().getAllCategories().map {
                BackupCategory(it.id, it.name, it.colorKey, it.sortOrder)
            },
            habitCategories = database.categoryDao().getAllCrossRefs().map {
                BackupHabitCategory(it.habitId, it.categoryId)
            },
            reminders = database.reminderDao().getAllReminders().map {
                BackupReminder(it.id, it.habitId, it.minutesOfDay, it.daysMask, it.isEnabled, it.customMessage)
            },
            projects = database.projectDao().getAllProjects().map {
                com.meatproxy.habittracker.features.backup.domain.BackupProject(
                    id = it.id,
                    name = it.name,
                    colorKey = it.colorKey,
                    iconType = it.iconType.name,
                    iconValue = it.iconValue,
                    parentId = it.parentId,
                    isArchived = it.isArchived,
                    sortOrder = it.sortOrder,
                    createdAtEpochMs = it.createdAtEpochMs,
                    updatedAtEpochMs = it.updatedAtEpochMs,
                )
            },
            tasks = database.taskDao().getAllTasks().map {
                com.meatproxy.habittracker.features.backup.domain.BackupTask(
                    id = it.id,
                    title = it.title,
                    notes = it.notes,
                    projectId = it.projectId,
                    priority = it.priority,
                    dueEpochDay = it.dueEpochDay,
                    dueMinutesOfDay = it.dueMinutesOfDay,
                    durationMinutes = it.durationMinutes,
                    status = it.status.name,
                    completedAtEpochMs = it.completedAtEpochMs,
                    completedEpochDay = it.completedEpochDay,
                    recurrenceType = it.recurrenceType?.name,
                    recurrenceDaysMask = it.recurrenceDaysMask,
                    recurrenceInterval = it.recurrenceInterval,
                    recurrenceAnchor = it.recurrenceAnchor.name,
                    reminderUrgency = it.reminderUrgency,
                    sortOrder = it.sortOrder,
                    isArchived = it.isArchived,
                    createdAtEpochMs = it.createdAtEpochMs,
                    updatedAtEpochMs = it.updatedAtEpochMs,
                )
            },
            entityTags = database.entityTagDao().getAllCrossRefs().map {
                com.meatproxy.habittracker.features.backup.domain.BackupEntityTag(it.entityType.name, it.entityId, it.tagId)
            },
            subItems = database.subItemDao().getAllSubItems().map {
                com.meatproxy.habittracker.features.backup.domain.BackupSubItem(
                    id = it.id,
                    ownerType = it.ownerType.name,
                    ownerId = it.ownerId,
                    parentSubItemId = it.parentSubItemId,
                    title = it.title,
                    sortOrder = it.sortOrder,
                    dueMinutesOfDay = it.dueMinutesOfDay,
                    isCompleted = it.isCompleted,
                )
            },
            focusSessions = database.focusSessionDao().getAllSessions().map {
                com.meatproxy.habittracker.features.backup.domain.BackupFocusSession(
                    id = it.id,
                    ownerType = it.ownerType?.name,
                    ownerId = it.ownerId,
                    projectId = it.projectId,
                    mode = it.mode.name,
                    startedAtEpochMs = it.startedAtEpochMs,
                    endedAtEpochMs = it.endedAtEpochMs,
                    plannedSeconds = it.plannedSeconds,
                    elapsedSeconds = it.elapsedSeconds,
                    logicalEpochDay = it.logicalEpochDay,
                )
            },
        )
    }

    suspend fun exportJsonToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val json = BackupSerializer.encode(buildPayload())
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(json.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open output stream for JSON export.")
        }
    }

    suspend fun exportCsvToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val csv = com.meatproxy.habittracker.features.backup.domain.OpenDataExporter.toCsv(buildPayload())
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(csv.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open output stream for CSV export.")
        }
    }

    suspend fun exportMarkdownToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val md = com.meatproxy.habittracker.features.backup.domain.OpenDataExporter.toMarkdown(buildPayload())
            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(md.toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open output stream for Markdown export.")
        }
    }

    suspend fun importJsonFromUri(uri: Uri): Result<BackupRestoreStats> = withContext(Dispatchers.IO) {
        runCatching {
            val raw = context.contentResolver.openInputStream(uri)?.use { input ->
                input.readBytes().toString(Charsets.UTF_8)
            } ?: error("Unable to read backup file.")
            val payload = BackupSerializer.decodeAndValidate(raw).getOrThrow()
            restorePayloadAtomically(payload, photosRestored = 0)
        }
    }

    suspend fun exportZipToUri(uri: Uri): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            val payload = buildPayload()
            val jsonBytes = BackupSerializer.encode(payload).toByteArray(Charsets.UTF_8)
            context.contentResolver.openOutputStream(uri)?.use { out ->
                ZipOutputStream(out).use { zip ->
                    zip.putNextEntry(ZipEntry("backup.json"))
                    zip.write(jsonBytes)
                    zip.closeEntry()

                    payload.journalPhotos.forEach { photo ->
                        val full = mediaStorage.fullFile(photo.fileName)
                        if (full.exists()) {
                            zip.putNextEntry(ZipEntry("media/full/${photo.fileName}"))
                            full.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                        val thumb = mediaStorage.thumbnailFile(photo.thumbnailFileName)
                        if (thumb.exists()) {
                            zip.putNextEntry(ZipEntry("media/thumbs/${photo.thumbnailFileName}"))
                            thumb.inputStream().use { it.copyTo(zip) }
                            zip.closeEntry()
                        }
                    }
                }
            } ?: error("Unable to open output stream for ZIP export.")
        }
    }

    suspend fun importZipFromUri(uri: Uri): Result<BackupRestoreStats> = withContext(Dispatchers.IO) {
        runCatching {
            var jsonContent: String? = null
            val stagedFull = mutableMapOf<String, ByteArray>()
            val stagedThumbs = mutableMapOf<String, ByteArray>()

            context.contentResolver.openInputStream(uri)?.use { input ->
                ZipInputStream(input).use { zip ->
                    var entry = zip.nextEntry
                    while (entry != null) {
                        val name = entry.name
                        if (!entry.isDirectory && !name.contains("..")) {
                            val bytes = readZipEntryBytes(zip)
                            when {
                                name == "backup.json" -> jsonContent = bytes.toString(Charsets.UTF_8)
                                name.startsWith("media/full/") -> stagedFull[name.removePrefix("media/full/")] = bytes
                                name.startsWith("media/thumbs/") -> stagedThumbs[name.removePrefix("media/thumbs/")] = bytes
                            }
                        }
                        zip.closeEntry()
                        entry = zip.nextEntry
                    }
                }
            } ?: error("Unable to open ZIP archive.")

            val payload = BackupSerializer.decodeAndValidate(
                jsonContent ?: error("ZIP archive is missing backup.json."),
            ).getOrThrow()

            // Restore DB atomically first; only write media files if DB transaction succeeds
            val stats = restorePayloadAtomically(payload, photosRestored = stagedFull.size)

            stagedFull.forEach { (fileName, bytes) ->
                FileOutputStream(mediaStorage.fullFile(fileName)).use { it.write(bytes) }
            }
            stagedThumbs.forEach { (fileName, bytes) ->
                FileOutputStream(mediaStorage.thumbnailFile(fileName)).use { it.write(bytes) }
            }

            stats
        }
    }

    suspend fun createRollingAutoBackup(): File = withContext(Dispatchers.IO) {
        val dateStr = dateProvider.today().toString()
        val file = File(autoBackupDir, "stride_auto_$dateStr.json")
        val json = BackupSerializer.encode(buildPayload())
        val tempFile = File(autoBackupDir, "stride_auto_$dateStr.tmp")
        tempFile.writeText(json, Charsets.UTF_8)
        tempFile.renameTo(file)

        // Retain at most 7 most recent rolling daily backups
        val allBackups = autoBackupDir.listFiles { f -> f.name.startsWith("stride_auto_") && f.name.endsWith(".json") }
            ?.sortedByDescending { it.name }
            .orEmpty()
        allBackups.drop(MAX_ROLLING_BACKUPS).forEach { it.delete() }
        file
    }

    suspend fun listRollingBackups(): List<RollingBackupInfo> = withContext(Dispatchers.IO) {
        autoBackupDir.listFiles { f -> f.name.startsWith("stride_auto_") && f.name.endsWith(".json") }
            ?.sortedByDescending { it.name }
            ?.map { file ->
                val datePart = file.name.removePrefix("stride_auto_").removeSuffix(".json")
                RollingBackupInfo(
                    fileName = file.name,
                    dateLabel = datePart,
                    sizeBytes = file.length(),
                    lastModifiedMs = file.lastModified(),
                )
            }
            .orEmpty()
    }

    suspend fun restoreRollingBackup(fileName: String): Result<BackupRestoreStats> = withContext(Dispatchers.IO) {
        runCatching {
            val file = File(autoBackupDir, fileName)
            require(file.exists() && file.parentFile == autoBackupDir) { "Rolling backup not found." }
            val payload = BackupSerializer.decodeAndValidate(file.readText(Charsets.UTF_8)).getOrThrow()
            restorePayloadAtomically(payload, photosRestored = 0)
        }
    }

    private suspend fun restorePayloadAtomically(
        payload: StrideBackupPayload,
        photosRestored: Int,
    ): BackupRestoreStats {
        database.withTransaction {
            // Clear top-level tables (cascade deletes children cleanly)
            database.focusSessionDao().deleteAllSessions()
            database.subItemDao().deleteAllSubItems()
            database.entityTagDao().deleteAllCrossRefs()
            database.taskDao().deleteAllTasks()
            database.projectDao().deleteAllProjects()
            database.habitDao().deleteAllHabits()
            database.categoryDao().getAllCategories().forEach { database.categoryDao().deleteCategory(it.id) }

            // Restore projects first (referenced by tasks, focus_sessions, and parent_id)
            // Insert root projects before children to satisfy self-referential FK
            val orderedProjects = payload.projects.sortedBy { if (it.parentId == null) 0 else 1 }
            database.projectDao().upsertProjects(
                orderedProjects.map {
                    com.meatproxy.habittracker.core.database.entity.ProjectEntity(
                        id = it.id,
                        name = it.name,
                        colorKey = it.colorKey,
                        iconType = runCatching { IconType.valueOf(it.iconType) }.getOrDefault(IconType.VECTOR),
                        iconValue = it.iconValue,
                        parentId = it.parentId,
                        isArchived = it.isArchived,
                        sortOrder = it.sortOrder,
                        createdAtEpochMs = it.createdAtEpochMs,
                        updatedAtEpochMs = it.updatedAtEpochMs,
                    )
                },
            )

            database.habitDao().upsertHabits(
                payload.habits.map {
                    HabitEntity(
                        id = it.id,
                        name = it.name,
                        description = it.description,
                        type = runCatching { HabitType.valueOf(it.type) }.getOrDefault(HabitType.BOOLEAN),
                        colorKey = it.colorKey,
                        iconType = runCatching { IconType.valueOf(it.iconType) }.getOrDefault(IconType.VECTOR),
                        iconValue = it.iconValue,
                        targetValue = it.targetValue,
                        unit = it.unit,
                        targetMode = runCatching { TargetMode.valueOf(it.targetMode) }.getOrDefault(TargetMode.AT_LEAST),
                        idealTolerance = it.idealTolerance,
                        colorPhaseMode = runCatching { ColorPhaseMode.valueOf(it.colorPhaseMode) }.getOrDefault(ColorPhaseMode.AUTOMATIC),
                        customColorStopsJson = it.customColorStopsJson,
                        scheduleType = runCatching { ScheduleType.valueOf(it.scheduleType) }.getOrDefault(ScheduleType.DAILY),
                        scheduleDaysMask = it.scheduleDaysMask,
                        scheduleTargetCount = it.scheduleTargetCount,
                        startEpochDay = it.startEpochDay,
                        dueMinutesOfDay = it.dueMinutesOfDay,
                        streakGoal = it.streakGoal,
                        projectId = it.projectId,
                        stretchValue = it.stretchValue,
                        dailyCap = it.dailyCap,
                        reminderUrgency = it.reminderUrgency,
                        timerEnabled = it.timerEnabled,
                        timerAutoLog = it.timerAutoLog,
                        requireExactInput = it.requireExactInput,
                        completeWhenValueLogged = it.completeWhenValueLogged,
                        syncChecklistWithCompletion = it.syncChecklistWithCompletion,
                        sortOrder = it.sortOrder,
                        isArchived = it.isArchived,
                        createdAtEpochMs = it.createdAtEpochMs,
                        updatedAtEpochMs = it.updatedAtEpochMs,
                    )
                },
            )

            database.habitCompletionDao().upsertCompletions(
                payload.completions.map {
                    HabitCompletionEntity(
                        id = it.id,
                        habitId = it.habitId,
                        epochDay = it.epochDay,
                        value = it.value,
                        status = runCatching { CompletionStatus.valueOf(it.status) }.getOrDefault(CompletionStatus.COMPLETED),
                        updatedAtEpochMs = it.updatedAtEpochMs,
                    )
                },
            )

            database.checklistDao().upsertItems(
                payload.checklistItems.map {
                    ChecklistItemEntity(it.id, it.habitId, it.title, it.sortOrder, it.dueMinutesOfDay, it.reminderEnabled)
                },
            )
            database.checklistDao().upsertCompletions(
                payload.checklistCompletions.map {
                    ChecklistCompletionEntity(it.checklistItemId, it.epochDay, it.isCompleted)
                },
            )

            database.journalDao().upsertEntries(
                payload.journalEntries.map {
                    JournalEntryEntity(it.id, it.habitId, it.epochDay, it.noteMarkdown, it.moodTag, it.createdAtEpochMs, it.updatedAtEpochMs)
                },
            )
            database.journalDao().upsertPhotos(
                payload.journalPhotos.map {
                    JournalPhotoEntity(it.id, it.journalEntryId, it.fileName, it.thumbnailFileName, it.sortOrder, it.createdAtEpochMs)
                },
            )

            database.categoryDao().upsertCategories(
                payload.categories.map { CategoryEntity(it.id, it.name, it.colorKey, it.sortOrder) },
            )
            database.categoryDao().upsertCrossRefs(
                payload.habitCategories.map { HabitCategoryCrossRef(it.habitId, it.categoryId) },
            )

            database.reminderDao().upsertReminders(
                payload.reminders.map {
                    HabitReminderEntity(it.id, it.habitId, it.minutesOfDay, it.daysMask, it.isEnabled, it.customMessage)
                },
            )

            database.taskDao().upsertTasks(
                payload.tasks.map {
                    com.meatproxy.habittracker.core.database.entity.TaskEntity(
                        id = it.id,
                        title = it.title,
                        notes = it.notes,
                        projectId = it.projectId,
                        priority = it.priority,
                        dueEpochDay = it.dueEpochDay,
                        dueMinutesOfDay = it.dueMinutesOfDay,
                        durationMinutes = it.durationMinutes,
                        status = runCatching { com.meatproxy.habittracker.core.domain.model.TaskStatus.valueOf(it.status) }
                            .getOrDefault(com.meatproxy.habittracker.core.domain.model.TaskStatus.OPEN),
                        completedAtEpochMs = it.completedAtEpochMs,
                        completedEpochDay = it.completedEpochDay,
                        recurrenceType = it.recurrenceType?.let { r -> runCatching { ScheduleType.valueOf(r) }.getOrNull() },
                        recurrenceDaysMask = it.recurrenceDaysMask,
                        recurrenceInterval = it.recurrenceInterval,
                        recurrenceAnchor = runCatching { com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor.valueOf(it.recurrenceAnchor) }
                            .getOrDefault(com.meatproxy.habittracker.core.domain.model.RecurrenceAnchor.FIXED),
                        reminderUrgency = it.reminderUrgency,
                        sortOrder = it.sortOrder,
                        isArchived = it.isArchived,
                        createdAtEpochMs = it.createdAtEpochMs,
                        updatedAtEpochMs = it.updatedAtEpochMs,
                    )
                },
            )

            database.entityTagDao().upsertCrossRefs(
                payload.entityTags.mapNotNull {
                    val ownerType = runCatching { com.meatproxy.habittracker.core.domain.model.EntityOwnerType.valueOf(it.entityType) }.getOrNull()
                        ?: return@mapNotNull null
                    com.meatproxy.habittracker.core.database.entity.EntityTagCrossRef(ownerType, it.entityId, it.tagId)
                },
            )

            val orderedSubItems = payload.subItems.sortedBy { if (it.parentSubItemId == null) 0 else 1 }
            database.subItemDao().upsertSubItems(
                orderedSubItems.mapNotNull {
                    val ownerType = runCatching { com.meatproxy.habittracker.core.domain.model.EntityOwnerType.valueOf(it.ownerType) }.getOrNull()
                        ?: return@mapNotNull null
                    com.meatproxy.habittracker.core.database.entity.SubItemEntity(
                        id = it.id,
                        ownerType = ownerType,
                        ownerId = it.ownerId,
                        parentSubItemId = it.parentSubItemId,
                        title = it.title,
                        sortOrder = it.sortOrder,
                        dueMinutesOfDay = it.dueMinutesOfDay,
                        isCompleted = it.isCompleted,
                    )
                },
            )

            database.focusSessionDao().upsertSessions(
                payload.focusSessions.map {
                    com.meatproxy.habittracker.core.database.entity.FocusSessionEntity(
                        id = it.id,
                        ownerType = it.ownerType?.let { o ->
                            runCatching { com.meatproxy.habittracker.core.domain.model.EntityOwnerType.valueOf(o) }.getOrNull()
                        },
                        ownerId = it.ownerId,
                        projectId = it.projectId,
                        mode = runCatching { com.meatproxy.habittracker.core.domain.model.FocusMode.valueOf(it.mode) }
                            .getOrDefault(com.meatproxy.habittracker.core.domain.model.FocusMode.POMODORO),
                        startedAtEpochMs = it.startedAtEpochMs,
                        endedAtEpochMs = it.endedAtEpochMs,
                        plannedSeconds = it.plannedSeconds,
                        elapsedSeconds = it.elapsedSeconds,
                        logicalEpochDay = it.logicalEpochDay,
                    )
                },
            )
        }

        reminderScheduler.rescheduleAll()
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(context)

        return BackupRestoreStats(
            habitsRestored = payload.habits.size,
            completionsRestored = payload.completions.size,
            journalEntriesRestored = payload.journalEntries.size,
            photosRestored = photosRestored,
            tasksRestored = payload.tasks.size,
            projectsRestored = payload.projects.size,
        )
    }

    private fun readZipEntryBytes(zip: ZipInputStream): ByteArray {
        val out = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var read = zip.read(buffer)
        while (read != -1) {
            out.write(buffer, 0, read)
            read = zip.read(buffer)
        }
        return out.toByteArray()
    }

    companion object {
        const val MAX_ROLLING_BACKUPS = 7
    }
}
