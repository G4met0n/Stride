package com.meatproxy.habittracker.core.database.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Upsert
import com.meatproxy.habittracker.core.database.entity.EntityTagCrossRef
import com.meatproxy.habittracker.core.database.entity.FocusSessionEntity
import com.meatproxy.habittracker.core.database.entity.ProjectEntity
import com.meatproxy.habittracker.core.database.entity.SubItemEntity
import com.meatproxy.habittracker.core.database.entity.TaskEntity
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.TaskStatus
import kotlinx.coroutines.flow.Flow

@Dao
interface ProjectDao {
    @Query("SELECT * FROM projects WHERE is_archived = 0 ORDER BY sort_order ASC, name ASC")
    fun observeActiveProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects WHERE is_archived = 1 ORDER BY updated_at_epoch_ms DESC")
    fun observeArchivedProjects(): Flow<List<ProjectEntity>>

    @Query("SELECT * FROM projects ORDER BY sort_order ASC, name ASC")
    suspend fun getAllProjects(): List<ProjectEntity>

    @Query("SELECT * FROM projects WHERE id = :projectId")
    suspend fun getProjectById(projectId: String): ProjectEntity?

    @Upsert
    suspend fun upsertProject(project: ProjectEntity)

    @Upsert
    suspend fun upsertProjects(projects: List<ProjectEntity>)

    @Query("UPDATE projects SET is_archived = :archived, updated_at_epoch_ms = :updatedAt WHERE id = :projectId")
    suspend fun setArchived(projectId: String, archived: Boolean, updatedAt: Long)

    @Delete
    suspend fun deleteProject(project: ProjectEntity)

    @Query("DELETE FROM projects")
    suspend fun deleteAllProjects()
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks WHERE is_archived = 0 ORDER BY status ASC, priority ASC, sort_order ASC, created_at_epoch_ms ASC")
    fun observeActiveTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE is_archived = 1 ORDER BY updated_at_epoch_ms DESC")
    fun observeArchivedTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE is_archived = 0 AND project_id IS NULL AND due_epoch_day IS NULL AND status = 'OPEN' ORDER BY priority ASC, sort_order ASC")
    fun observeInboxTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE is_archived = 0 AND due_epoch_day = :epochDay ORDER BY status ASC, priority ASC, due_minutes_of_day ASC, sort_order ASC")
    fun observeTasksForDay(epochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE is_archived = 0 AND status = 'OPEN' AND due_epoch_day IS NOT NULL AND due_epoch_day < :todayEpochDay ORDER BY due_epoch_day ASC, priority ASC")
    fun observeOverdueTasks(todayEpochDay: Long): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks ORDER BY sort_order ASC")
    suspend fun getAllTasks(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :taskId")
    suspend fun getTaskById(taskId: String): TaskEntity?

    @Upsert
    suspend fun upsertTask(task: TaskEntity)

    @Upsert
    suspend fun upsertTasks(tasks: List<TaskEntity>)

    @Query("UPDATE tasks SET status = :status, completed_at_epoch_ms = :completedAt, completed_epoch_day = :completedEpochDay, updated_at_epoch_ms = :updatedAt WHERE id = :taskId")
    suspend fun setTaskStatus(
        taskId: String,
        status: TaskStatus,
        completedAt: Long?,
        completedEpochDay: Long?,
        updatedAt: Long,
    )

    @Query("UPDATE tasks SET due_epoch_day = :newEpochDay, updated_at_epoch_ms = :updatedAt WHERE is_archived = 0 AND status = 'OPEN' AND due_epoch_day IS NOT NULL AND due_epoch_day < :todayEpochDay")
    suspend fun moveAllOverdueToDay(todayEpochDay: Long, newEpochDay: Long, updatedAt: Long)

    @Query("UPDATE tasks SET is_archived = :archived, updated_at_epoch_ms = :updatedAt WHERE id = :taskId")
    suspend fun setArchived(taskId: String, archived: Boolean, updatedAt: Long)

    @Delete
    suspend fun deleteTask(task: TaskEntity)

    @Query("DELETE FROM tasks")
    suspend fun deleteAllTasks()
}

@Dao
interface EntityTagDao {
    @Query("SELECT * FROM entity_tag_cross_ref WHERE entity_type = :ownerType")
    fun observeCrossRefsByType(ownerType: EntityOwnerType): Flow<List<EntityTagCrossRef>>

    @Query("SELECT * FROM entity_tag_cross_ref")
    suspend fun getAllCrossRefs(): List<EntityTagCrossRef>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCrossRefs(refs: List<EntityTagCrossRef>)

    @Query("DELETE FROM entity_tag_cross_ref WHERE entity_type = :ownerType AND entity_id = :entityId")
    suspend fun clearTagsForEntity(ownerType: EntityOwnerType, entityId: String)

    @Transaction
    suspend fun replaceTagsForEntity(ownerType: EntityOwnerType, entityId: String, tagIds: List<String>) {
        clearTagsForEntity(ownerType, entityId)
        if (tagIds.isNotEmpty()) {
            upsertCrossRefs(tagIds.map { EntityTagCrossRef(ownerType, entityId, it) })
        }
    }

    @Query("SELECT tag_id FROM entity_tag_cross_ref WHERE entity_type = :ownerType AND entity_id = :entityId")
    suspend fun getTagIdsForEntity(ownerType: EntityOwnerType, entityId: String): List<String>

    @Query("DELETE FROM entity_tag_cross_ref")
    suspend fun deleteAllCrossRefs()
}

@Dao
interface SubItemDao {
    @Query("SELECT * FROM sub_items WHERE owner_type = :ownerType AND owner_id = :ownerId ORDER BY sort_order ASC")
    fun observeSubItems(ownerType: EntityOwnerType, ownerId: String): Flow<List<SubItemEntity>>

    @Query("SELECT * FROM sub_items WHERE owner_type = :ownerType AND owner_id = :ownerId ORDER BY sort_order ASC")
    suspend fun getSubItems(ownerType: EntityOwnerType, ownerId: String): List<SubItemEntity>

    @Query("SELECT * FROM sub_items WHERE owner_type = :ownerType ORDER BY sort_order ASC")
    fun observeAllByOwnerType(ownerType: EntityOwnerType): Flow<List<SubItemEntity>>

    @Query("SELECT * FROM sub_items ORDER BY sort_order ASC")
    suspend fun getAllSubItems(): List<SubItemEntity>

    @Upsert
    suspend fun upsertSubItem(item: SubItemEntity)

    @Upsert
    suspend fun upsertSubItems(items: List<SubItemEntity>)

    @Query("UPDATE sub_items SET is_completed = :completed WHERE id = :subItemId")
    suspend fun setCompleted(subItemId: String, completed: Boolean)

    @Query("DELETE FROM sub_items WHERE id = :subItemId")
    suspend fun deleteSubItem(subItemId: String)

    @Query("DELETE FROM sub_items WHERE owner_type = :ownerType AND owner_id = :ownerId")
    suspend fun deleteSubItemsForOwner(ownerType: EntityOwnerType, ownerId: String)

    @Query("DELETE FROM sub_items")
    suspend fun deleteAllSubItems()
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions WHERE logical_epoch_day BETWEEN :startEpochDay AND :endEpochDay ORDER BY started_at_epoch_ms DESC")
    fun observeSessionsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<FocusSessionEntity>>

    @Query("SELECT * FROM focus_sessions ORDER BY started_at_epoch_ms DESC")
    suspend fun getAllSessions(): List<FocusSessionEntity>

    @Upsert
    suspend fun upsertSession(session: FocusSessionEntity)

    @Upsert
    suspend fun upsertSessions(sessions: List<FocusSessionEntity>)

    @Query("DELETE FROM focus_sessions WHERE id = :sessionId")
    suspend fun deleteSession(sessionId: String)

    @Query("DELETE FROM focus_sessions")
    suspend fun deleteAllSessions()
}
