package com.meatproxy.habittracker.features.agenda.data

import com.meatproxy.habittracker.core.database.dao.ChecklistDao
import com.meatproxy.habittracker.core.database.entity.ChecklistCompletionEntity
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.database.toEntity
import com.meatproxy.habittracker.core.domain.model.ChecklistItem
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ChecklistRepository @Inject constructor(
    private val checklistDao: ChecklistDao,
    private val habitRepository: HabitRepository,
) {
    fun observeAllItems(): Flow<List<ChecklistItem>> =
        checklistDao.observeAllItems().map { list -> list.map { it.toDomain() } }

    fun observeItemsForHabit(habitId: String): Flow<List<ChecklistItem>> =
        checklistDao.observeItemsForHabit(habitId).map { list -> list.map { it.toDomain() } }

    fun observeCompletionsForDay(epochDay: Long): Flow<Map<String, Boolean>> =
        checklistDao.observeCompletionsForDay(epochDay).map { list ->
            list.associate { it.checklistItemId to it.isCompleted }
        }

    /**
     * Observes all daily checklist completions for [habitId] grouped by `epochDay -> (checklistItemId -> isCompleted)`.
     */
    fun observeCompletionsForHabit(habitId: String): Flow<Map<Long, Map<String, Boolean>>> =
        checklistDao.observeCompletionsForHabit(habitId).map { list ->
            list.groupBy { it.epochDay }
                .mapValues { (_, entries) -> entries.associate { it.checklistItemId to it.isCompleted } }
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
        val nextCompleted = !currentlyCompleted
        checklistDao.upsertCompletion(
            ChecklistCompletionEntity(
                checklistItemId = checklistItemId,
                epochDay = epochDay,
                isCompleted = nextCompleted,
            ),
        )
        val item = checklistDao.getItemById(checklistItemId) ?: return
        val habit = habitRepository.getHabitById(item.habitId) ?: return
        if (!habit.syncChecklistWithCompletion || habit.type == HabitType.QUIT) return

        val allItems = checklistDao.getItemsForHabit(habit.id)
        if (allItems.isEmpty()) return
        val dayCompletions = checklistDao.getCompletionsForDay(epochDay)
            .associate { it.checklistItemId to it.isCompleted }
        val allDone = allItems.all { dayCompletions[it.id] == true }

        if (allDone) {
            habitRepository.setCompletedFromChecklistSync(habit, epochDay, completed = true)
        } else if (!nextCompleted) {
            habitRepository.setCompletedFromChecklistSync(habit, epochDay, completed = false)
        }
    }
}
