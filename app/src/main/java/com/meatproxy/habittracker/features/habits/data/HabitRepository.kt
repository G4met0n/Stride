package com.meatproxy.habittracker.features.habits.data

import com.meatproxy.habittracker.core.database.dao.CategoryDao
import com.meatproxy.habittracker.core.database.dao.HabitCompletionDao
import com.meatproxy.habittracker.core.database.dao.HabitDao
import com.meatproxy.habittracker.core.database.entity.HabitCompletionEntity
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.database.toEntity
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.time.DateProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepository @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
    private val habitDao: HabitDao,
    private val completionDao: HabitCompletionDao,
    private val categoryDao: CategoryDao,
    private val dateProvider: DateProvider,
) {
    fun observeActiveHabits(): Flow<List<Habit>> =
        habitDao.observeActiveHabits().map { list -> list.map { it.toDomain() } }

    fun observeArchivedHabits(): Flow<List<Habit>> =
        habitDao.observeArchivedHabits().map { list -> list.map { it.toDomain() } }

    fun observeHabitById(habitId: String): Flow<Habit?> =
        habitDao.observeHabitById(habitId).map { it?.toDomain() }

    suspend fun getHabitById(habitId: String): Habit? =
        habitDao.getHabitById(habitId)?.toDomain()

    fun observeCompletionsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<HabitCompletion>> =
        completionDao.observeCompletionsInRange(startEpochDay, endEpochDay)
            .map { list -> list.map { it.toDomain() } }

    fun observeCompletionsForHabit(habitId: String): Flow<List<HabitCompletion>> =
        completionDao.observeCompletionsForHabit(habitId)
            .map { list -> list.map { it.toDomain() } }

    fun observeCategories(): Flow<List<Category>> =
        categoryDao.observeAllCategories().map { list -> list.map { it.toDomain() } }

    fun observeHabitCategoryMap(): Flow<Map<String, Set<String>>> =
        categoryDao.observeAllCrossRefs().map { refs ->
            refs.groupBy({ it.habitId }, { it.categoryId })
                .mapValues { it.value.toSet() }
        }

    suspend fun saveHabit(habit: Habit, categoryIds: List<String>) {
        val now = dateProvider.nowEpochMs()
        val existing = habitDao.getHabitById(habit.id)
        val sortOrder = existing?.sortOrder ?: habitDao.getAllHabits().size
        val toSave = habit.copy(
            sortOrder = sortOrder,
            createdAtEpochMs = existing?.createdAtEpochMs ?: now,
            updatedAtEpochMs = now,
        )
        habitDao.upsertHabit(toSave.toEntity())
        categoryDao.replaceCategoriesForHabit(toSave.id, categoryIds)
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun deleteHabit(habit: Habit) {
        habitDao.deleteHabit(habit.toEntity())
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun setArchived(habitId: String, archived: Boolean) {
        habitDao.setArchived(habitId, archived, dateProvider.nowEpochMs())
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun reorderHabits(orderedHabitIds: List<String>) {
        val now = dateProvider.nowEpochMs()
        orderedHabitIds.forEachIndexed { index, id ->
            habitDao.updateSortOrder(id, index, now)
        }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun saveCategory(name: String, colorKey: String = "slate"): Category {
        val trimmed = name.trim()
        val existing = categoryDao.getAllCategories()
        val category = Category(
            id = UUID.randomUUID().toString(),
            name = trimmed,
            colorKey = colorKey,
            sortOrder = existing.size,
        )
        categoryDao.upsertCategory(category.toEntity())
        return category
    }

    suspend fun deleteCategory(categoryId: String) {
        categoryDao.deleteCategory(categoryId)
    }

    /**
     * Primary tap action for Boolean, Counted, or Quit habits on a given calendar day.
     */
    suspend fun toggleOrIncrement(habit: Habit, epochDay: Long) {
        val now = dateProvider.nowEpochMs()
        val existing = completionDao.getCompletion(habit.id, epochDay)

        when (habit.type) {
            HabitType.BOOLEAN -> {
                if (existing != null && existing.status == CompletionStatus.COMPLETED) {
                    completionDao.deleteCompletion(habit.id, epochDay)
                } else {
                    completionDao.upsertCompletion(
                        HabitCompletionEntity(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            habitId = habit.id,
                            epochDay = epochDay,
                            value = habit.targetValue,
                            status = CompletionStatus.COMPLETED,
                            updatedAtEpochMs = now,
                        ),
                    )
                }
            }

            HabitType.COUNTED -> {
                val current = if (existing == null ||
                    existing.status == CompletionStatus.SKIPPED_FREE_DAY ||
                    existing.status == CompletionStatus.RELAPSE
                ) 0.0 else existing.value
                val next = current + 1.0
                val status = if (next >= habit.targetValue) CompletionStatus.COMPLETED else CompletionStatus.PARTIAL
                completionDao.upsertCompletion(
                    HabitCompletionEntity(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        habitId = habit.id,
                        epochDay = epochDay,
                        value = next,
                        status = status,
                        updatedAtEpochMs = now,
                    ),
                )
            }

            HabitType.MEASURABLE -> {
                // Direct toggle marks targetValue if empty, or clears if already >= targetValue
                if (existing != null && existing.value >= habit.targetValue && existing.status == CompletionStatus.COMPLETED) {
                    completionDao.deleteCompletion(habit.id, epochDay)
                } else {
                    completionDao.upsertCompletion(
                        HabitCompletionEntity(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            habitId = habit.id,
                            epochDay = epochDay,
                            value = habit.targetValue,
                            status = CompletionStatus.COMPLETED,
                            updatedAtEpochMs = now,
                        ),
                    )
                }
            }

            HabitType.QUIT -> {
                // Toggle relapse marker on/off without erasing any other days
                if (existing != null && existing.status == CompletionStatus.RELAPSE) {
                    completionDao.deleteCompletion(habit.id, epochDay)
                } else {
                    completionDao.upsertCompletion(
                        HabitCompletionEntity(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            habitId = habit.id,
                            epochDay = epochDay,
                            value = 0.0,
                            status = CompletionStatus.RELAPSE,
                            updatedAtEpochMs = now,
                        ),
                    )
                }
            }
        }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun setNumericValue(habit: Habit, epochDay: Long, value: Double) {
        if (value <= 0.0) {
            completionDao.deleteCompletion(habit.id, epochDay)
            com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
            return
        }
        val now = dateProvider.nowEpochMs()
        val existing = completionDao.getCompletion(habit.id, epochDay)
        val isFulfilled = when (habit.targetMode) {
            com.meatproxy.habittracker.core.domain.model.TargetMode.AT_LEAST -> value >= habit.targetValue
            com.meatproxy.habittracker.core.domain.model.TargetMode.IDEAL_RANGE ->
                kotlin.math.abs(value - habit.targetValue) <= habit.idealTolerance.coerceAtLeast(0.0)
        }
        val status = if (isFulfilled) CompletionStatus.COMPLETED else CompletionStatus.PARTIAL
        completionDao.upsertCompletion(
            HabitCompletionEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                habitId = habit.id,
                epochDay = epochDay,
                value = value,
                status = status,
                updatedAtEpochMs = now,
            ),
        )
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun toggleFreeDay(habit: Habit, epochDay: Long) {
        val existing = completionDao.getCompletion(habit.id, epochDay)
        if (existing != null && existing.status == CompletionStatus.SKIPPED_FREE_DAY) {
            completionDao.deleteCompletion(habit.id, epochDay)
        } else {
            completionDao.upsertCompletion(
                HabitCompletionEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    habitId = habit.id,
                    epochDay = epochDay,
                    value = 0.0,
                    status = CompletionStatus.SKIPPED_FREE_DAY,
                    updatedAtEpochMs = dateProvider.nowEpochMs(),
                ),
            )
        }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }
}
