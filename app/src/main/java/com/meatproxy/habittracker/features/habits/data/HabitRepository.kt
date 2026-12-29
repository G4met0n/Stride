package com.meatproxy.habittracker.features.habits.data

import com.meatproxy.habittracker.core.database.dao.CategoryDao
import com.meatproxy.habittracker.core.database.dao.ChecklistDao
import com.meatproxy.habittracker.core.database.dao.HabitCompletionDao
import com.meatproxy.habittracker.core.database.dao.HabitDao
import com.meatproxy.habittracker.core.database.entity.ChecklistCompletionEntity
import com.meatproxy.habittracker.core.database.entity.HabitCompletionEntity
import com.meatproxy.habittracker.core.database.toDomain
import com.meatproxy.habittracker.core.database.toEntity
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.engine.StreakEngine
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.TargetMode
import com.meatproxy.habittracker.core.domain.time.DateProvider
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class HabitRepository @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val appContext: android.content.Context,
    private val habitDao: HabitDao,
    private val completionDao: HabitCompletionDao,
    private val categoryDao: CategoryDao,
    private val checklistDao: ChecklistDao,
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

    fun observeAllCompletions(): Flow<List<HabitCompletion>> =
        completionDao.observeAllCompletions()
            .map { list -> list.map { it.toDomain() } }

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
        saveHabitWithConversion(
            habit = habit,
            categoryIds = categoryIds,
            conversionMode = com.meatproxy.habittracker.core.domain.engine.TypeConversionMode.CONVERT_IN_PLACE,
        )
    }

    suspend fun saveHabitWithConversion(
        habit: Habit,
        categoryIds: List<String>,
        conversionMode: com.meatproxy.habittracker.core.domain.engine.TypeConversionMode =
            com.meatproxy.habittracker.core.domain.engine.TypeConversionMode.CONVERT_IN_PLACE,
    ): String {
        val now = dateProvider.nowEpochMs()
        val existingEntity = habitDao.getHabitById(habit.id)
        val existing = existingEntity?.toDomain()

        if (existing != null &&
            com.meatproxy.habittracker.core.domain.engine.HabitTypeConverter.isCrossFamilyChange(existing.type, habit.type)
        ) {
            if (conversionMode == com.meatproxy.habittracker.core.domain.engine.TypeConversionMode.ARCHIVE_AND_CREATE_NEW) {
                habitDao.setArchived(existing.id, true, now)
                val newId = UUID.randomUUID().toString()
                val freshHabit = habit.copy(
                    id = newId,
                    startEpochDay = dateProvider.today().toEpochDay(),
                    sortOrder = existing.sortOrder,
                    isArchived = false,
                    createdAtEpochMs = now,
                    updatedAtEpochMs = now,
                )
                habitDao.upsertHabit(freshHabit.toEntity())
                categoryDao.replaceCategoriesForHabit(newId, categoryIds)
                com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
                return newId
            } else {
                val existingLogs = completionDao.getCompletionsForHabit(existing.id).map { it.toDomain() }
                val toSave = habit.copy(
                    sortOrder = existing.sortOrder,
                    createdAtEpochMs = existing.createdAtEpochMs,
                    updatedAtEpochMs = now,
                )
                val converted = com.meatproxy.habittracker.core.domain.engine.HabitTypeConverter.convertCompletions(
                    oldHabit = existing,
                    newHabit = toSave,
                    existingLogs = existingLogs,
                    today = dateProvider.today(),
                    nowEpochMs = now,
                )
                habitDao.upsertHabit(toSave.toEntity())
                completionDao.deleteCompletionsForHabit(toSave.id)
                if (converted.isNotEmpty()) {
                    completionDao.upsertCompletions(converted.map { it.toEntity() })
                }
                categoryDao.replaceCategoriesForHabit(toSave.id, categoryIds)
                com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
                return toSave.id
            }
        }

        val sortOrder = existingEntity?.sortOrder ?: habitDao.getAllHabits().size
        val toSave = habit.copy(
            sortOrder = sortOrder,
            createdAtEpochMs = existingEntity?.createdAtEpochMs ?: now,
            updatedAtEpochMs = now,
        )
        habitDao.upsertHabit(toSave.toEntity())
        categoryDao.replaceCategoriesForHabit(toSave.id, categoryIds)
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
        return toSave.id
    }

    suspend fun deleteHabit(habit: Habit) {
        habitDao.deleteHabit(habit.toEntity())
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun setArchived(habitId: String, archived: Boolean) {
        habitDao.setArchived(habitId, archived, dateProvider.nowEpochMs())
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun updateDueMinutesOfDay(habitId: String, dueMinutesOfDay: Int?) {
        val existing = habitDao.getHabitById(habitId) ?: return
        habitDao.upsertHabit(existing.copy(dueMinutesOfDay = dueMinutesOfDay, updatedAtEpochMs = dateProvider.nowEpochMs()))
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
     * Automatically moves a habit's startEpochDay backward whenever a user backfills an earlier date,
     * ensuring the schedule engine, calendar, heatmap, and streaks immediately reflect backfilled logs.
     */
    private suspend fun expandStartDateIfNeeded(habitId: String, epochDay: Long, nowMs: Long): Habit? {
        val current = habitDao.getHabitById(habitId) ?: return null
        if (epochDay < current.startEpochDay) {
            val updated = current.copy(startEpochDay = epochDay, updatedAtEpochMs = nowMs)
            habitDao.upsertHabit(updated)
            return updated.toDomain()
        }
        return current.toDomain()
    }

    /**
     * Reconciles a habit's startEpochDay forward toward its creation day (or earliest remaining log)
     * whenever backfilled completions prior to creation are deleted, preventing consistency drift.
     */
    suspend fun reconcileStartDateIfNeeded(habitId: String) {
        val current = habitDao.getHabitById(habitId) ?: return
        if (current.type == HabitType.QUIT && current.dailyCap == null) return
        val createdEpochDay = if (current.createdAtEpochMs > 0L) {
            dateProvider.dayOf(current.createdAtEpochMs).toEpochDay()
        } else {
            null
        }
        val earliestLog = completionDao.getEarliestCompletionEpochDay(habitId)
        val reconciled = StreakEngine.reconcileStartEpochDay(
            currentStartEpochDay = current.startEpochDay,
            createdEpochDay = createdEpochDay,
            earliestCompletionEpochDay = earliestLog,
        )
        if (reconciled != current.startEpochDay) {
            habitDao.upsertHabit(current.copy(startEpochDay = reconciled, updatedAtEpochMs = dateProvider.nowEpochMs()))
        }
    }

    /**
     * When [Habit.syncChecklistWithCompletion] is enabled, completing the whole habit checks all
     * of its sub-checklist steps for [epochDay], and uncompleting it unchecks them.
     */
    private suspend fun syncChecklistIfEnabled(
        habit: Habit,
        epochDay: Long,
        wasFulfilled: Boolean,
        isNowFulfilled: Boolean,
    ) {
        if (!habit.syncChecklistWithCompletion || habit.type == HabitType.QUIT) return
        if (wasFulfilled == isNowFulfilled) return
        val items = checklistDao.getItemsForHabit(habit.id)
        if (items.isEmpty()) return
        checklistDao.upsertCompletions(
            items.map { item ->
                ChecklistCompletionEntity(
                    checklistItemId = item.id,
                    epochDay = epochDay,
                    isCompleted = isNowFulfilled,
                )
            },
        )
    }

    /**
     * Called by [com.meatproxy.habittracker.features.agenda.data.ChecklistRepository] when a linked
     * sub-checklist reaches 100% completion (marks parent habit done) or drops below 100% (unmarks parent).
     * Intentionally does NOT re-sync checklist items so partially checked items remain intact.
     */
    suspend fun setCompletedFromChecklistSync(habit: Habit, epochDay: Long, completed: Boolean) {
        val now = dateProvider.nowEpochMs()
        val latest = habitDao.getHabitById(habit.id)?.toDomain() ?: habit
        if (!latest.syncChecklistWithCompletion || latest.type == HabitType.QUIT) return
        val date = LocalDate.ofEpochDay(epochDay)
        val existing = completionDao.getCompletion(latest.id, epochDay)
        val alreadyFulfilled = ScheduleEngine.isDayFulfilled(latest, date, existing?.toDomain())

        if (completed) {
            if (alreadyFulfilled) return
            expandStartDateIfNeeded(latest.id, epochDay, now)
            completionDao.upsertCompletion(
                HabitCompletionEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    habitId = latest.id,
                    epochDay = epochDay,
                    value = latest.targetValue,
                    status = CompletionStatus.COMPLETED,
                    updatedAtEpochMs = now,
                ),
            )
            com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
        } else {
            // For AT_MOST habits, an unlogged day is implicitly 0 (fulfilled), so do not wipe usage logs.
            if (latest.type.isNumeric && latest.targetMode == TargetMode.AT_MOST) return
            if (existing != null) {
                completionDao.deleteCompletion(latest.id, epochDay)
                reconcileStartDateIfNeeded(latest.id)
                com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
            }
        }
    }

    /**
     * Primary tap action for Yes/No, Numeric, or Quit/Abstain habits on a given calendar day.
     */
    suspend fun toggleOrIncrement(habit: Habit, epochDay: Long) {
        val now = dateProvider.nowEpochMs()
        val latest = habitDao.getHabitById(habit.id)?.toDomain() ?: habit
        val date = LocalDate.ofEpochDay(epochDay)
        val existing = completionDao.getCompletion(latest.id, epochDay)
        val wasFulfilled = ScheduleEngine.isDayFulfilled(latest, date, existing?.toDomain())

        when {
            latest.type == HabitType.BOOLEAN -> {
                if (existing != null && existing.status == CompletionStatus.COMPLETED) {
                    completionDao.deleteCompletion(latest.id, epochDay)
                    reconcileStartDateIfNeeded(latest.id)
                    syncChecklistIfEnabled(latest, epochDay, wasFulfilled = true, isNowFulfilled = false)
                } else {
                    val expanded = expandStartDateIfNeeded(latest.id, epochDay, now) ?: latest
                    completionDao.upsertCompletion(
                        HabitCompletionEntity(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            habitId = expanded.id,
                            epochDay = epochDay,
                            value = expanded.targetValue,
                            status = CompletionStatus.COMPLETED,
                            updatedAtEpochMs = now,
                        ),
                    )
                    syncChecklistIfEnabled(expanded, epochDay, wasFulfilled = wasFulfilled, isNowFulfilled = true)
                }
            }

            latest.type.isNumeric -> {
                if (latest.targetMode == TargetMode.AT_MOST) {
                    // For At Most habits, tapping increments by +1 so users can log usage during the day
                    val expanded = expandStartDateIfNeeded(latest.id, epochDay, now) ?: latest
                    val current = if (existing == null || existing.status == CompletionStatus.SKIPPED_FREE_DAY) 0.0 else existing.value
                    val next = current + 1.0
                    val isFulfilledNow = next <= expanded.targetValue.coerceAtLeast(0.0)
                    val status = if (isFulfilledNow) CompletionStatus.COMPLETED else CompletionStatus.PARTIAL
                    completionDao.upsertCompletion(
                        HabitCompletionEntity(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            habitId = expanded.id,
                            epochDay = epochDay,
                            value = next,
                            status = status,
                            updatedAtEpochMs = now,
                        ),
                    )
                    syncChecklistIfEnabled(expanded, epochDay, wasFulfilled = wasFulfilled, isNowFulfilled = isFulfilledNow)
                } else if (existing != null && wasFulfilled) {
                    completionDao.deleteCompletion(latest.id, epochDay)
                    reconcileStartDateIfNeeded(latest.id)
                    syncChecklistIfEnabled(latest, epochDay, wasFulfilled = true, isNowFulfilled = false)
                } else {
                    val expanded = expandStartDateIfNeeded(latest.id, epochDay, now) ?: latest
                    completionDao.upsertCompletion(
                        HabitCompletionEntity(
                            id = existing?.id ?: UUID.randomUUID().toString(),
                            habitId = expanded.id,
                            epochDay = epochDay,
                            value = expanded.targetValue,
                            status = CompletionStatus.COMPLETED,
                            updatedAtEpochMs = now,
                        ),
                    )
                    syncChecklistIfEnabled(expanded, epochDay, wasFulfilled = wasFulfilled, isNowFulfilled = true)
                }
            }

            latest.type == HabitType.QUIT -> {
                val cap = latest.dailyCap
                if (epochDay < latest.startEpochDay) {
                    // Backfilling a date earlier than startEpochDay extends the abstinence start date
                    // so the day becomes Clean (not an automatic failure/relapse).
                    expandStartDateIfNeeded(latest.id, epochDay, now)
                    if (existing?.status == CompletionStatus.RELAPSE) {
                        completionDao.deleteCompletion(latest.id, epochDay)
                    }
                } else if (cap != null) {
                    if (existing != null && existing.status == CompletionStatus.RELAPSE) {
                        completionDao.deleteCompletion(latest.id, epochDay)
                        reconcileStartDateIfNeeded(latest.id)
                    } else {
                        val current = if (existing == null || existing.status == CompletionStatus.SKIPPED_FREE_DAY) 0.0 else existing.value
                        val next = current + 1.0
                        val status = if (next > cap) CompletionStatus.RELAPSE else CompletionStatus.COMPLETED
                        completionDao.upsertCompletion(
                            HabitCompletionEntity(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                habitId = latest.id,
                                epochDay = epochDay,
                                value = next,
                                status = status,
                                updatedAtEpochMs = now,
                            ),
                        )
                    }
                } else {
                    // On active days (>= startEpochDay), toggle cleanly between Clean <-> Relapse
                    if (existing != null && existing.status == CompletionStatus.RELAPSE) {
                        completionDao.deleteCompletion(latest.id, epochDay)
                    } else {
                        completionDao.upsertCompletion(
                            HabitCompletionEntity(
                                id = existing?.id ?: UUID.randomUUID().toString(),
                                habitId = latest.id,
                                epochDay = epochDay,
                                value = 0.0,
                                status = CompletionStatus.RELAPSE,
                                updatedAtEpochMs = now,
                            ),
                        )
                    }
                }
            }
        }
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun autoLogFocusSession(habitId: String, epochDay: Long, elapsedSeconds: Int) {
        if (elapsedSeconds <= 0) return
        val habit = habitDao.getHabitById(habitId)?.toDomain() ?: return
        if (!habit.timerAutoLog) return
        val now = dateProvider.nowEpochMs()
        when {
            habit.type == HabitType.BOOLEAN -> {
                val existing = completionDao.getCompletion(habit.id, epochDay)
                val wasFulfilled = ScheduleEngine.isDayFulfilled(habit, LocalDate.ofEpochDay(epochDay), existing?.toDomain())
                val expanded = expandStartDateIfNeeded(habit.id, epochDay, now) ?: habit
                completionDao.upsertCompletion(
                    HabitCompletionEntity(
                        id = existing?.id ?: UUID.randomUUID().toString(),
                        habitId = expanded.id,
                        epochDay = epochDay,
                        value = expanded.targetValue,
                        status = CompletionStatus.COMPLETED,
                        updatedAtEpochMs = now,
                    ),
                )
                syncChecklistIfEnabled(expanded, epochDay, wasFulfilled = wasFulfilled, isNowFulfilled = true)
                com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
            }
            habit.type.isNumeric -> {
                val delta = com.meatproxy.habittracker.core.domain.model.HabitTimerUnits
                    .convertSecondsToUnit(elapsedSeconds, habit.unit) ?: return
                val existing = completionDao.getCompletion(habitId, epochDay)
                val current = if (existing == null || existing.status == CompletionStatus.SKIPPED_FREE_DAY) 0.0 else existing.value
                setNumericValue(habit, epochDay, current + delta)
            }
            else -> Unit
        }
    }

    suspend fun addNumericDelta(habitId: String, epochDay: Long, deltaMinutes: Double) {
        if (deltaMinutes <= 0.0) return
        val habit = habitDao.getHabitById(habitId)?.toDomain() ?: return
        val now = dateProvider.nowEpochMs()
        if (habit.type == HabitType.BOOLEAN) {
            val existing = completionDao.getCompletion(habit.id, epochDay)
            val wasFulfilled = ScheduleEngine.isDayFulfilled(habit, LocalDate.ofEpochDay(epochDay), existing?.toDomain())
            val expanded = expandStartDateIfNeeded(habit.id, epochDay, now) ?: habit
            completionDao.upsertCompletion(
                HabitCompletionEntity(
                    id = existing?.id ?: UUID.randomUUID().toString(),
                    habitId = expanded.id,
                    epochDay = epochDay,
                    value = expanded.targetValue,
                    status = CompletionStatus.COMPLETED,
                    updatedAtEpochMs = now,
                ),
            )
            syncChecklistIfEnabled(expanded, epochDay, wasFulfilled = wasFulfilled, isNowFulfilled = true)
            com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
            return
        }
        val unitLower = habit.unit.trim().lowercase()
        val delta = if (unitLower in setOf("h", "hr", "hrs", "hour", "hours")) {
            kotlin.math.round((deltaMinutes / 60.0) * 100.0) / 100.0
        } else {
            deltaMinutes
        }
        val existing = completionDao.getCompletion(habitId, epochDay)
        val current = if (existing == null || existing.status == CompletionStatus.SKIPPED_FREE_DAY) 0.0 else existing.value
        setNumericValue(habit, epochDay, current + delta)
    }

    suspend fun clearNumericCompletion(habit: Habit, epochDay: Long) {
        val latest = habitDao.getHabitById(habit.id)?.toDomain() ?: habit
        val date = LocalDate.ofEpochDay(epochDay)
        val existing = completionDao.getCompletion(latest.id, epochDay)
        val wasFulfilled = ScheduleEngine.isDayFulfilled(latest, date, existing?.toDomain())

        completionDao.deleteCompletion(latest.id, epochDay)
        reconcileStartDateIfNeeded(latest.id)

        val updated = habitDao.getHabitById(latest.id)?.toDomain() ?: latest
        val isNowFulfilled = ScheduleEngine.isDayFulfilled(updated, date, null)
        syncChecklistIfEnabled(updated, epochDay, wasFulfilled = wasFulfilled, isNowFulfilled = isNowFulfilled)
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }

    suspend fun setNumericValue(habit: Habit, epochDay: Long, value: Double) {
        val now = dateProvider.nowEpochMs()
        val latest = habitDao.getHabitById(habit.id)?.toDomain() ?: habit
        val date = LocalDate.ofEpochDay(epochDay)
        val existing = completionDao.getCompletion(latest.id, epochDay)
        val wasFulfilled = ScheduleEngine.isDayFulfilled(latest, date, existing?.toDomain())

        val allowZero = latest.type.isNumeric && latest.targetMode == TargetMode.AT_MOST
        if (value < 0.0 || (value <= 0.0 && !allowZero)) {
            completionDao.deleteCompletion(latest.id, epochDay)
            reconcileStartDateIfNeeded(latest.id)
            val updated = habitDao.getHabitById(latest.id)?.toDomain() ?: latest
            val isNowFulfilled = ScheduleEngine.isDayFulfilled(updated, date, null)
            syncChecklistIfEnabled(updated, epochDay, wasFulfilled = wasFulfilled, isNowFulfilled = isNowFulfilled)
            com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
            return
        }
        val expanded = expandStartDateIfNeeded(latest.id, epochDay, now) ?: latest
        val isFulfilledNow: Boolean
        val status = if (expanded.type == HabitType.QUIT) {
            val cap = expanded.dailyCap
            isFulfilledNow = cap == null || value <= cap
            if (isFulfilledNow) CompletionStatus.COMPLETED else CompletionStatus.RELAPSE
        } else {
            isFulfilledNow = when (expanded.targetMode) {
                TargetMode.AT_LEAST -> value >= expanded.targetValue
                TargetMode.AT_MOST -> value <= expanded.targetValue.coerceAtLeast(0.0)
                TargetMode.IDEAL_RANGE ->
                    kotlin.math.abs(value - expanded.targetValue) <= expanded.idealTolerance.coerceAtLeast(0.0)
            }
            if (isFulfilledNow) CompletionStatus.COMPLETED else CompletionStatus.PARTIAL
        }
        completionDao.upsertCompletion(
            HabitCompletionEntity(
                id = existing?.id ?: UUID.randomUUID().toString(),
                habitId = expanded.id,
                epochDay = epochDay,
                value = value,
                status = status,
                updatedAtEpochMs = now,
            ),
        )
        syncChecklistIfEnabled(expanded, epochDay, wasFulfilled = wasFulfilled, isNowFulfilled = isFulfilledNow)
        com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper.refreshAllWidgets(appContext)
    }
}
