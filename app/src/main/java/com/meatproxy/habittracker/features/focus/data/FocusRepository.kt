package com.meatproxy.habittracker.features.focus.data

import com.meatproxy.habittracker.core.database.dao.FocusSessionDao
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.database.toEntity
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.FocusMode
import com.meatproxy.habittracker.core.domain.model.FocusSession
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.round

@Singleton
class FocusRepository @Inject constructor(
    private val focusSessionDao: FocusSessionDao,
    private val habitRepository: HabitRepository,
) {
    fun observeSessionsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<FocusSession>> =
        focusSessionDao.observeSessionsInRange(startEpochDay, endEpochDay).map { list ->
            list.map { it.toDomain() }
        }

    suspend fun getAllSessions(): List<FocusSession> =
        focusSessionDao.getAllSessions().map { it.toDomain() }

    /**
     * Records a finished focus session and auto-logs elapsed minutes into the linked habit (if any).
     */
    suspend fun recordSession(
        ownerType: EntityOwnerType?,
        ownerId: String?,
        projectId: String?,
        mode: FocusMode,
        startedAtEpochMs: Long,
        endedAtEpochMs: Long,
        plannedSeconds: Int,
        elapsedSeconds: Int,
        logicalEpochDay: Long,
    ): FocusSession? {
        if (elapsedSeconds < 5) return null
        val session = FocusSession(
            id = UUID.randomUUID().toString(),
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
        focusSessionDao.upsertSession(session.toEntity())

        // Auto-log elapsed time into linked habit only when the habit opts in via timerAutoLog
        if (ownerType == EntityOwnerType.HABIT && !ownerId.isNullOrBlank()) {
            habitRepository.autoLogFocusSession(ownerId, logicalEpochDay, elapsedSeconds)
        }
        return session
    }

    suspend fun deleteSession(sessionId: String) {
        focusSessionDao.deleteSession(sessionId)
    }
}
