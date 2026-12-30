package com.meatproxy.habittracker.features.today

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.engine.StreakEngine
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.Project
import com.meatproxy.habittracker.core.domain.model.SubItem
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.agenda.data.ChecklistRepository
import com.meatproxy.habittracker.features.agenda.domain.AgendaChecklistRow
import com.meatproxy.habittracker.features.agenda.domain.AgendaGrouper
import com.meatproxy.habittracker.features.agenda.domain.AgendaItemUi
import com.meatproxy.habittracker.features.agenda.domain.AgendaSection
import com.meatproxy.habittracker.features.common.data.SubItemRepository
import com.meatproxy.habittracker.features.common.domain.SubItemOrganizer
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.tasks.data.ProjectRepository
import com.meatproxy.habittracker.features.tasks.data.TaskRepository
import com.meatproxy.habittracker.features.tasks.domain.OverdueClassifier
import com.meatproxy.habittracker.features.tasks.ui.TaskRowUiModel
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

data class TodayUiState(
    val selectedDate: LocalDate = LocalDate.ofEpochDay(0),
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val habitSections: List<AgendaSection> = emptyList(),
    val completedHabitSections: List<AgendaSection> = emptyList(),
    val habitsCompletedCount: Int = 0,
    val habitsTotalCount: Int = 0,
    val overdueTasks: List<TaskRowUiModel> = emptyList(),
    val todayOpenTasks: List<TaskRowUiModel> = emptyList(),
    val todayCompletedTasks: List<TaskRowUiModel> = emptyList(),
    val autoCollapseCompleted: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val colorPhaseContext: com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext =
        com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class TodayViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val checklistRepository: ChecklistRepository,
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val subItemRepository: SubItemRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(dateProvider.today())

    private val taskSupportFlow = combine(
        taskRepository.observeActiveTasks(),
        taskRepository.observeTaskTagMap(),
        habitRepository.observeCategories(),
        habitRepository.observeHabitCategoryMap(),
        subItemRepository.observeAllByOwnerType(EntityOwnerType.TASK),
    ) { tasks, tagMap, tags, habitTagMap, subItems ->
        TodayTaskSupport(tasks, tagMap, tags, habitTagMap, subItems)
    }

    val uiState: StateFlow<TodayUiState> = selectedDate.flatMapLatest { date ->
        val epochDay = date.toEpochDay()
        combine(
            habitRepository.observeActiveHabits(),
            habitRepository.observeCompletionsInRange(epochDay - 31, epochDay + 1),
            checklistRepository.observeAllItems(),
            checklistRepository.observeCompletionsForDay(epochDay),
            taskSupportFlow,
            preferencesRepository.preferences,
        ) { arr ->
            @Suppress("UNCHECKED_CAST")
            val habits = arr[0] as List<Habit>
            @Suppress("UNCHECKED_CAST")
            val completions = arr[1] as List<com.meatproxy.habittracker.core.domain.model.HabitCompletion>
            @Suppress("UNCHECKED_CAST")
            val allChecklistItems = arr[2] as List<com.meatproxy.habittracker.core.domain.model.ChecklistItem>
            @Suppress("UNCHECKED_CAST")
            val checklistDoneMap = arr[3] as Map<String, Boolean>
            val taskSupport = arr[4] as TodayTaskSupport
            val prefs = arr[5] as com.meatproxy.habittracker.core.datastore.UserPreferences

            val currentToday = dateProvider.today()
            val effectiveDate = if (date.isAfter(currentToday)) currentToday else date
            val effectiveEpoch = effectiveDate.toEpochDay()
            val completionsByHabit = completions.groupBy { it.habitId }
            val checklistByHabit = allChecklistItems.groupBy { it.habitId }
            val tagMapById = taskSupport.tags.associateBy { it.id }

            val habitItems = habits.map { habit ->
                val byDay = completionsByHabit[habit.id].orEmpty().associateBy { it.epochDay }
                val state = ScheduleEngine.dayState(habit, effectiveDate, byDay, prefs.firstDayOfWeek)
                val completion = byDay[effectiveEpoch]
                val isCompleted = ScheduleEngine.isDayFulfilled(habit, effectiveDate, completion)
                val rows = checklistByHabit[habit.id].orEmpty().map { item ->
                    AgendaChecklistRow(item = item, isCompleted = checklistDoneMap[item.id] == true)
                }
                val effectiveMinutes = habit.dueMinutesOfDay ?: rows.mapNotNull { it.item.dueMinutesOfDay }.minOrNull()
                val hTags = taskSupport.habitTagMap[habit.id].orEmpty()
                    .mapNotNull { tagMapById[it] }
                    .sortedBy { it.sortOrder }
                AgendaItemUi(
                    habit = habit,
                    isCompleted = isCompleted,
                    isFreeDay = state == DayScheduleState.FREE_REST_DAY,
                    isRelapse = completion?.status == CompletionStatus.RELAPSE,
                    currentValue = completion?.value ?: 0.0,
                    hasLoggedCompletion = completion != null && completion.status != CompletionStatus.SKIPPED_FREE_DAY,
                    checklistRows = rows,
                    effectiveMinutesOfDay = effectiveMinutes,
                    tags = hTags,
                )
            }

            val scheduledHabits = habitItems.filter { !it.isFreeDay }
            val habitsDone = scheduledHabits.count { item ->
                val doneByExactValue = item.habit.type.isNumeric &&
                    item.habit.requireExactInput &&
                    item.habit.completeWhenValueLogged &&
                    item.hasLoggedCompletion
                (item.isCompleted || doneByExactValue) && !item.isRelapse
            }

            val shouldCollapse: (AgendaItemUi) -> Boolean = { item ->
                val isExactCompleteOnLog = item.habit.type.isNumeric &&
                    item.habit.requireExactInput &&
                    item.habit.completeWhenValueLogged
                if (isExactCompleteOnLog) {
                    item.hasLoggedCompletion && !item.isRelapse
                } else {
                    val isActiveAtMostToday = effectiveDate == currentToday &&
                        item.habit.type.isNumeric &&
                        item.habit.targetMode == com.meatproxy.habittracker.core.domain.model.TargetMode.AT_MOST
                    item.isCompleted && !item.isRelapse && !isActiveAtMostToday
                }
            }
            val openHabits = if (prefs.autoCollapseCompleted) habitItems.filterNot(shouldCollapse) else habitItems
            val doneHabits = if (prefs.autoCollapseCompleted) habitItems.filter(shouldCollapse) else emptyList()

            val taskRows = taskSupport.tasks.map { t ->
                val subs = taskSupport.subItems[t.id].orEmpty()
                val tIds = taskSupport.tagMap[t.id].orEmpty()
                TaskRowUiModel(
                    task = t,
                    tagIds = tIds,
                    tags = tIds.mapNotNull { tagMapById[it] }.sortedBy { it.sortOrder },
                    subItems = subs,
                    subItemProgress = SubItemOrganizer.progress(subs),
                )
            }
            val buckets = OverdueClassifier.classify(taskRows, currentToday) { it.task }
            val todayOpen = taskRows.filter { !it.task.isDone && it.task.dueEpochDay == effectiveEpoch }
            val todayDone = taskRows.filter {
                it.task.isDone && (it.task.dueEpochDay == effectiveEpoch || it.task.completedEpochDay == effectiveEpoch)
            }
            val colorPhaseContext = com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext(
                defaultPreset = prefs.colorPhasePreset,
                themeAccentHex = prefs.themeMode.resolvedThemeAccentHex(systemDark = true),
                applyToAtLeast = prefs.applyColorPhaseToAtLeast,
                isDark = prefs.themeMode.resolvedIsDark(systemDark = true),
            )

            TodayUiState(
                selectedDate = effectiveDate,
                today = currentToday,
                habitSections = AgendaGrouper.groupByPeriod(openHabits, prefs.agendaTimePresets),
                completedHabitSections = AgendaGrouper.groupByPeriod(doneHabits, prefs.agendaTimePresets),
                habitsCompletedCount = habitsDone,
                habitsTotalCount = scheduledHabits.size,
                overdueTasks = if (effectiveDate == currentToday) buckets.overdue else emptyList(),
                todayOpenTasks = todayOpen,
                todayCompletedTasks = todayDone,
                autoCollapseCompleted = prefs.autoCollapseCompleted,
                hapticsEnabled = prefs.hapticsEnabled,
                colorPhaseContext = colorPhaseContext,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TodayUiState(selectedDate = dateProvider.today(), today = dateProvider.today()),
    )

    fun previousDay() {
        selectedDate.value = selectedDate.value.minusDays(1)
    }

    fun nextDay() {
        val today = dateProvider.today()
        if (selectedDate.value.isBefore(today)) {
            selectedDate.value = selectedDate.value.plusDays(1)
        }
    }

    fun jumpToToday() {
        selectedDate.value = dateProvider.today()
    }

    fun toggleHabit(habit: Habit) {
        viewModelScope.launch {
            habitRepository.toggleOrIncrement(habit, selectedDate.value.toEpochDay())
        }
    }

    fun stepHabitNumeric(habit: Habit, currentValue: Double, delta: Double) {
        val next = (currentValue + delta).coerceAtLeast(0.0)
        viewModelScope.launch {
            habitRepository.setNumericValue(habit, selectedDate.value.toEpochDay(), next)
        }
    }

    fun setHabitNumeric(habit: Habit, value: Double) {
        viewModelScope.launch {
            habitRepository.setNumericValue(habit, selectedDate.value.toEpochDay(), value)
        }
    }

    fun clearHabitNumeric(habit: Habit) {
        viewModelScope.launch {
            habitRepository.clearNumericCompletion(habit, selectedDate.value.toEpochDay())
        }
    }

    fun toggleChecklistItem(itemId: String, currentlyCompleted: Boolean) {
        viewModelScope.launch {
            checklistRepository.toggleItemCompletion(itemId, selectedDate.value.toEpochDay(), currentlyCompleted)
        }
    }

    fun toggleTask(task: TaskItem) {
        viewModelScope.launch { taskRepository.toggleCompleted(task) }
    }

    fun deferTaskToTomorrow(task: TaskItem) {
        viewModelScope.launch {
            taskRepository.triageTask(task, dueEpochDay = dateProvider.today().plusDays(1).toEpochDay())
        }
    }

    fun moveAllOverdueToToday() {
        viewModelScope.launch { taskRepository.moveAllOverdueToToday() }
    }

    fun deferAllOverdueToTomorrow() {
        viewModelScope.launch {
            taskRepository.deferAllOverdueToDay(dateProvider.today().plusDays(1).toEpochDay())
        }
    }

    fun toggleSubItem(subItemId: String, currentlyCompleted: Boolean) {
        viewModelScope.launch { subItemRepository.toggleCompleted(subItemId, currentlyCompleted) }
    }
}

private data class TodayTaskSupport(
    val tasks: List<TaskItem>,
    val tagMap: Map<String, Set<String>>,
    val tags: List<com.meatproxy.habittracker.core.domain.model.Category>,
    val habitTagMap: Map<String, Set<String>>,
    val subItems: Map<String, List<SubItem>>,
)
