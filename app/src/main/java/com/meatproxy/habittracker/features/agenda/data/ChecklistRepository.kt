package com.meatproxy.habittracker.features.agenda.data

import com.meatproxy.habittracker.core.database.dao.ChecklistDao
import com.meatproxy.habittracker.core.database.entity.ChecklistCompletionEntity
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.database.toEntity
import com.meatproxy.habittracker.core.domain.model.ChecklistItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChecklistRepository @Inject constructor(
    private val checklistDao: ChecklistDao,
) {
    fun observeAllItems(): Flow<List<ChecklistItem>> =
        checklistDao.observeAllItems().map { list -> list.map { it.toDomain() } }

    fun observeItemsForHabit(habitId: String): Flow<List<ChecklistItem>> =
        checklistDao.observeItemsForHabit(habitId).map { list -> list.map { it.toDomain() } }

    fun observeCompletionsForDay(epochDay: Long): Flow<Map<String, Boolean>> =
        checklistDao.observeCompletionsForDay(epochDay).map { list ->
            list.associate { it.checklistItemId to it.isCompleted }
        }

    suspend fun replaceItemsForHabit(habitId: String, newItems: List<ChecklistItem>) {
        val existing = checklistDao.observeItemsForHabit(habitId).first()
        val keepIds = newItems.map { it.id }.toSet()
        existing.filter { it.id !in keepIds }.forEach { checklistDao.deleteItem(it.id) }
        if (newItems.isNotEmpty()) {
            checklistDao.upsertItems(
                newItems.mapIndexed { idx, item ->
                    item.copy(habitId = habitId, sortOrder = idx).toEntity()
                },
            )
        }
    }

    suspend fun toggleItemCompletion(checklistItemId: String, epochDay: Long, currentlyCompleted: Boolean) {
        checklistDao.upsertCompletion(
            ChecklistCompletionEntity(
                checklistItemId = checklistItemId,
                epochDay = epochDay,
                isCompleted = !currentlyCompleted,
            ),
        )
    }
}
