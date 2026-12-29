package com.meatproxy.habittracker.features.habits.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferences
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.engine.StreakEngine
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.StreakSummary
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.habits.domain.HabitGridLayout
import com.meatproxy.habittracker.features.habits.domain.HeatmapCell
import com.meatproxy.habittracker.features.habits.domain.MonthCalendarCell
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class HabitCardUiModel(
    val habit: Habit,
    val categoryIds: Set<String>,
    val streak: StreakSummary,
    val todayValue: Double,
    val todayRatio: Float,
    val isTodayFreeDay: Boolean,
    val isTodayRelapse: Boolean,
    val isYesterdayCompleted: Boolean,
    val heatmapWeeks: List<List<HeatmapCell>>,
    val monthCells: List<MonthCalendarCell>,
)

data class HabitsUiState(
    val habits: List<HabitCardUiModel> = emptyList(),
    val archivedHabits: List<Habit> = emptyList(),
    val categories: List<Category> = emptyList(),
    val checklistByHabit: Map<String, List<com.meatproxy.habittracker.core.domain.model.ChecklistItem>> = emptyMap(),
    val selectedCategoryId: String? = null,
    val selectedMonth: YearMonth = YearMonth.now(),
    val today: LocalDate = LocalDate.now(),
    val preferences: UserPreferences = UserPreferences(),
    val isLoading: Boolean = true,
)

@HiltViewModel
class HabitsViewModel @Inject constructor(
    private val repository: HabitRepository,
    private val checklistRepository: com.meatproxy.habittracker.features.agenda.data.ChecklistRepository,
    private val reminderScheduler: com.meatproxy.habittracker.features.reminders.data.ReminderScheduler,
    private val preferencesRepository: UserPreferencesRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val selectedCategoryId = MutableStateFlow<String?>(null)
    private val selectedMonth = MutableStateFlow(YearMonth.from(dateProvider.today()))

    private val today: LocalDate get() = dateProvider.today()
    private val rangeStartEpochDay: Long = today.minusDays(370).toEpochDay()
    private val rangeEndEpochDay: Long = today.plusDays(1).toEpochDay()

    private val baseDataFlow = combine(
        repository.observeActiveHabits(),
        repository.observeArchivedHabits(),
        repository.observeCompletionsInRange(rangeStartEpochDay, rangeEndEpochDay),
        repository.observeCategories(),
        repository.observeHabitCategoryMap(),
    ) { active, archived, completions, categories, catMap ->
        HabitBaseBundle(active, archived, completions, categories, catMap)
    }

    val uiState: StateFlow<HabitsUiState> = combine(
        baseDataFlow,
        checklistRepository.observeAllItems(),
        preferencesRepository.preferences,
        selectedCategoryId,
        selectedMonth,
    ) { bundle, allChecklistItems, prefs, filterCatId, month ->
        val currentToday = dateProvider.today()
        val todayEpoch = currentToday.toEpochDay()
        val yesterday = currentToday.minusDays(1)
        val yesterdayEpoch = yesterday.toEpochDay()

        val completionsByHabit = bundle.completions.groupBy { it.habitId }
        val filteredHabits = if (filterCatId == null) {
            bundle.active
        } else {
            bundle.active.filter { bundle.categoryMap[it.id]?.contains(filterCatId) == true }
        }

        val cards = filteredHabits.map { habit ->
            val habitCompletions = completionsByHabit[habit.id].orEmpty()
            val byDay = habitCompletions.associateBy { it.epochDay }
            val todayCompletion = byDay[todayEpoch]
            val yesterdayCompletion = byDay[yesterdayEpoch]

            HabitCardUiModel(
                habit = habit,
                categoryIds = bundle.categoryMap[habit.id].orEmpty(),
                streak = StreakEngine.calculate(habit, habitCompletions, currentToday, prefs.firstDayOfWeek),
                todayValue = todayCompletion?.value ?: 0.0,
                todayRatio = ScheduleEngine.completionRatio(habit, currentToday, todayCompletion),
                isTodayFreeDay = ScheduleEngine.dayState(habit, currentToday, byDay, prefs.firstDayOfWeek) == DayScheduleState.FREE_REST_DAY,
                isTodayRelapse = todayCompletion?.status == CompletionStatus.RELAPSE,
                isYesterdayCompleted = ScheduleEngine.isDayFulfilled(habit, yesterday, yesterdayCompletion),
                heatmapWeeks = HabitGridLayout.buildHeatmapWeeks(
                    habit = habit,
                    completionsByDay = byDay,
                    today = currentToday,
                    firstDayOfWeek = prefs.firstDayOfWeek,
                    weekCount = 52, // Full year-long GitHub-style tile grid (today at right edge)
                ),
                monthCells = HabitGridLayout.buildMonthCalendar(
                    habit = habit,
                    completionsByDay = byDay,
                    yearMonth = month,
                    today = currentToday,
                    firstDayOfWeek = prefs.firstDayOfWeek,
                ),
            )
        }

        HabitsUiState(
            habits = cards,
            archivedHabits = bundle.archived,
            categories = bundle.categories,
            checklistByHabit = allChecklistItems.groupBy { it.habitId },
            selectedCategoryId = filterCatId,
            selectedMonth = month,
            today = currentToday,
            preferences = prefs,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitsUiState(
            selectedMonth = YearMonth.from(dateProvider.today()),
            today = dateProvider.today(),
        ),
    )

    fun selectCategory(categoryId: String?) {
        selectedCategoryId.value = categoryId
    }

    fun previousMonth() {
        selectedMonth.value = selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        val currentMonth = YearMonth.from(dateProvider.today())
        if (selectedMonth.value.isBefore(currentMonth)) {
            selectedMonth.value = selectedMonth.value.plusMonths(1)
        }
    }

    fun onToggleToday(habit: Habit) {
        viewModelScope.launch {
            repository.toggleOrIncrement(habit, dateProvider.today().toEpochDay())
        }
    }

    fun onToggleYesterday(habit: Habit) {
        viewModelScope.launch {
            repository.toggleOrIncrement(habit, dateProvider.today().minusDays(1).toEpochDay())
        }
    }

    fun onSetNumericValue(habit: Habit, value: Double, epochDay: Long = dateProvider.today().toEpochDay()) {
        viewModelScope.launch {
            repository.setNumericValue(habit, epochDay, value)
        }
    }

    fun onToggleFreeDay(habit: Habit, epochDay: Long = dateProvider.today().toEpochDay()) {
        viewModelScope.launch {
            repository.toggleFreeDay(habit, epochDay)
        }
    }

    fun onSaveHabit(
        habit: Habit,
        categoryIds: List<String>,
        checklistItems: List<com.meatproxy.habittracker.core.domain.model.ChecklistItem> = emptyList(),
        reminders: List<com.meatproxy.habittracker.core.domain.model.HabitReminder> = emptyList(),
    ) {
        viewModelScope.launch {
            repository.saveHabit(habit, categoryIds)
            checklistRepository.replaceItemsForHabit(habit.id, checklistItems)
            reminderScheduler.replaceRemindersForHabit(habit.id, reminders)
        }
    }

    fun onDeleteHabit(habit: Habit) {
        viewModelScope.launch {
            repository.deleteHabit(habit)
        }
    }

    fun onSetArchived(habitId: String, archived: Boolean) {
        viewModelScope.launch {
            repository.setArchived(habitId, archived)
        }
    }

    fun onReorderHabits(orderedIds: List<String>) {
        viewModelScope.launch {
            repository.reorderHabits(orderedIds)
        }
    }

    fun onCreateCategory(name: String, colorKey: String = "slate") {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.saveCategory(name, colorKey)
        }
    }

    fun onDeleteCategory(categoryId: String) {
        viewModelScope.launch {
            if (selectedCategoryId.value == categoryId) {
                selectedCategoryId.value = null
            }
            repository.deleteCategory(categoryId)
        }
    }

    fun onUpdateThemeMode(mode: com.meatproxy.habittracker.core.designsystem.theme.ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun onUpdateFirstDayOfWeek(day: DayOfWeek) {
        viewModelScope.launch { preferencesRepository.setFirstDayOfWeek(day) }
    }

    fun onUpdateYesterdayToggle(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowYesterdayQuickToggle(enabled) }
    }

    fun onUpdateHaptics(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(enabled) }
    }
}

private data class HabitBaseBundle(
    val active: List<Habit>,
    val archived: List<Habit>,
    val completions: List<HabitCompletion>,
    val categories: List<Category>,
    val categoryMap: Map<String, Set<String>>,
)
