package com.meatproxy.habittracker.features.tasks.data

import androidx.room.withTransaction
import com.meatproxy.habittracker.core.database.StrideDatabase
import com.meatproxy.habittracker.core.database.dao.EntityTagDao
import com.meatproxy.habittracker.core.database.dao.SubItemDao
import com.meatproxy.habittracker.core.database.dao.TaskDao
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.database.toEntity
import com.meatproxy.habittracker.core.domain.engine.RecurrenceEngine
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.model.TaskStatus
import com.meatproxy.habittracker.core.domain.time.DateProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepository @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
    private val database: StrideDatabase,
    private val taskDao: TaskDao,
    private val entityTagDao: EntityTagDao,
    private val subItemDao: SubItemDao,
    private val reminderScheduler: com.meatproxy.habittracker.features.reminders.data.ReminderScheduler,
    private val dateProvider: DateProvider,
) {
    fun observeActiveTasks(): Flow<List<TaskItem>> =
        taskDao.observeActiveTasks().map { list -> list.map { it.toDomain() } }

    fun observeArchivedTasks(): Flow<List<TaskItem>> =
        taskDao.observeArchivedTasks().map { list -> list.map { it.toDomain() } }

    fun observeInboxTasks(): Flow<List<TaskItem>> =
        taskDao.observeInboxTasks().map { list -> list.map { it.toDomain() } }

    fun observeTasksForDay(epochDay: Long): Flow<List<TaskItem>> =
        taskDao.observeTasksForDay(epochDay).map { list -> list.map { it.toDomain() } }

    fun observeOverdueTasks(todayEpochDay: Long): Flow<List<TaskItem>> =
        taskDao.observeOverdueTasks(todayEpochDay).map { list -> list.map { it.toDomain() } }

    fun observeTaskTagMap(): Flow<Map<String, Set<String>>> =
        entityTagDao.observeCrossRefsByType(EntityOwnerType.TASK).map { refs ->
            refs.groupBy({ it.entityId }, { it.tagId }).mapValues { it.value.toSet() }
        }

    suspend fun saveTask(task: TaskItem, tagIds: List<String> = emptyList()): TaskItem {
        val now = dateProvider.nowEpochMs()
        val id = task.id.ifBlank { UUID.randomUUID().toString() }
        val toSave = task.copy(
            id = id,
            title = task.title.trim(),
            notes = task.notes.trim(),
            createdAtEpochMs = if (task.createdAtEpochMs == 0L) now else task.createdAtEpochMs,
            updatedAtEpochMs = now,
        )
        taskDao.upsertTask(toSave.toEntity())
        entityTagDao.replaceTagsForEntity(EntityOwnerType.TASK, id, tagIds)
        reminderScheduler.scheduleTaskReminder(toSave)
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
        return toSave
    }

    suspend fun quickCaptureInbox(title: String): TaskItem? {
        val clean = title.trim()
        if (clean.isBlank()) return null
        return saveTask(TaskItem(id = "", title = clean))
    }

    suspend fun triageTask(
        task: TaskItem,
        dueEpochDay: Long? = task.dueEpochDay,
        projectId: String? = task.projectId,
    ) {
        val now = dateProvider.nowEpochMs()
        val updated = task.copy(
            dueEpochDay = dueEpochDay,
            projectId = projectId,
            updatedAtEpochMs = now,
        )
        taskDao.upsertTask(updated.toEntity())
        reminderScheduler.scheduleTaskReminder(updated)
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun toggleCompleted(task: TaskItem) {
        val now = dateProvider.nowEpochMs()
        val today = dateProvider.today()
        val nextStatus = if (task.isDone) TaskStatus.OPEN else TaskStatus.DONE
        val completedAt = if (nextStatus == TaskStatus.DONE) now else null
        val completedDay = if (nextStatus == TaskStatus.DONE) today.toEpochDay() else null
        var spawnedNext: TaskItem? = null

        database.withTransaction {
            if (nextStatus == TaskStatus.DONE && task.recurrenceType != null) {
                val nextDue = RecurrenceEngine.nextDueDate(task, completedOn = today)
                taskDao.upsertTask(
                    task.copy(
                        status = TaskStatus.DONE,
                        completedAtEpochMs = completedAt,
                        completedEpochDay = completedDay,
                        recurrenceType = null,
                        updatedAtEpochMs = now,
                    ).toEntity(),
                )
                if (nextDue != null) {
                    val nextId = UUID.randomUUID().toString()
                    val nextTask = task.copy(
                        id = nextId,
                        status = TaskStatus.OPEN,
                        dueEpochDay = nextDue.toEpochDay(),
                        completedAtEpochMs = null,
                        completedEpochDay = null,
                        createdAtEpochMs = now,
                        updatedAtEpochMs = now,
                    )
                    taskDao.upsertTask(nextTask.toEntity())
                    spawnedNext = nextTask
                    val tagIds = entityTagDao.getTagIdsForEntity(EntityOwnerType.TASK, task.id)
                    if (tagIds.isNotEmpty()) {
                        entityTagDao.replaceTagsForEntity(EntityOwnerType.TASK, nextId, tagIds)
                    }
                    val existingSubs = subItemDao.getSubItems(EntityOwnerType.TASK, task.id)
                    if (existingSubs.isNotEmpty()) {
                        val idMap = existingSubs.associate { it.id to UUID.randomUUID().toString() }
                        val cloned = existingSubs
                            .sortedBy { if (it.parentSubItemId == null) 0 else 1 }
                            .map { sub ->
                                sub.copy(
                                    id = idMap.getValue(sub.id),
                                    ownerId = nextId,
                                    parentSubItemId = sub.parentSubItemId?.let { idMap[it] },
                                    isCompleted = false,
                                )
                            }
                        subItemDao.upsertSubItems(cloned)
                    }
                }
            } else {
                taskDao.setTaskStatus(
                    taskId = task.id,
                    status = nextStatus,
                    completedAt = completedAt,
                    completedEpochDay = completedDay,
                    updatedAt = now,
                )
            }
        }
        if (nextStatus == TaskStatus.DONE) {
            reminderScheduler.cancelTaskReminder(task.id)
        } else {
            reminderScheduler.scheduleTaskReminder(task.copy(status = TaskStatus.OPEN))
        }
        spawnedNext?.let { reminderScheduler.scheduleTaskReminder(it) }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun moveAllOverdueToToday() {
        val todayEpoch = dateProvider.today().toEpochDay()
        deferAllOverdueToDay(todayEpoch)
    }

    suspend fun deferAllOverdueToDay(newEpochDay: Long) {
        val todayEpoch = dateProvider.today().toEpochDay()
        taskDao.moveAllOverdueToDay(
            todayEpochDay = todayEpoch,
            newEpochDay = newEpochDay,
            updatedAt = dateProvider.nowEpochMs(),
        )
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun setArchived(taskId: String, archived: Boolean) {
        taskDao.setArchived(taskId, archived, dateProvider.nowEpochMs())
        if (archived) reminderScheduler.cancelTaskReminder(taskId)
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun deleteTask(task: TaskItem) {
        reminderScheduler.cancelTaskReminder(task.id)
        subItemDao.deleteSubItemsForOwner(EntityOwnerType.TASK, task.id)
        entityTagDao.clearTagsForEntity(EntityOwnerType.TASK, task.id)
        taskDao.deleteTask(task.toEntity())
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }
}
