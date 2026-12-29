package com.meatproxy.habittracker.features.tasks.data

import com.meatproxy.habittracker.core.database.dao.ProjectDao
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.database.toEntity
import com.meatproxy.habittracker.core.domain.model.IconType
import com.meatproxy.habittracker.core.domain.model.Project
import com.meatproxy.habittracker.core.domain.time.DateProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ProjectRepository @Inject constructor(
    private val projectDao: ProjectDao,
    private val dateProvider: DateProvider,
) {
    fun observeActiveProjects(): Flow<List<Project>> =
        projectDao.observeActiveProjects().map { list -> list.map { it.toDomain() } }

    fun observeArchivedProjects(): Flow<List<Project>> =
        projectDao.observeArchivedProjects().map { list -> list.map { it.toDomain() } }

    suspend fun createProject(
        name: String,
        colorKey: String = "emerald",
        iconType: IconType = IconType.VECTOR,
        iconValue: String = "folder",
        parentId: String? = null,
    ): Project {
        val now = dateProvider.nowEpochMs()
        val project = Project(
            id = UUID.randomUUID().toString(),
            name = name.trim(),
            colorKey = colorKey,
            iconType = iconType,
            iconValue = iconValue,
            parentId = parentId,
            createdAtEpochMs = now,
            updatedAtEpochMs = now,
        )
        projectDao.upsertProject(project.toEntity())
        return project
    }

    suspend fun saveProject(project: Project) {
        val now = dateProvider.nowEpochMs()
        val toSave = project.copy(
            name = project.name.trim(),
            createdAtEpochMs = if (project.createdAtEpochMs == 0L) now else project.createdAtEpochMs,
            updatedAtEpochMs = now,
        )
        projectDao.upsertProject(toSave.toEntity())
    }

    suspend fun setArchived(projectId: String, archived: Boolean) {
        projectDao.setArchived(projectId, archived, dateProvider.nowEpochMs())
    }

    suspend fun deleteProject(project: Project) {
        projectDao.deleteProject(project.toEntity())
    }
}
