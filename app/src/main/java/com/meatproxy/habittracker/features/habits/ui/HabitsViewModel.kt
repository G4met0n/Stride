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
    val tags: List<Category> = emptyList(),
    val streak: StreakSummary,
    val todayValue: Double,
    val isTodayLogged: Boolean = false,
    val todayRatio: Float,
    val isTodayFreeDay: Boolean,
    val isTodayRelapse: Boolean,
    val isYesterdayCompleted: Boolean,
    val heatmapWeeks: List<List<HeatmapCell>>,
    val monthCells: List<MonthCalendarCell>,
    val last7Days: List<HeatmapCell> = emptyList(),
    val valuesByEpochDay: Map<Long, Double> = emptyMap(),
    val colorPhaseContext: com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext =
        com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext(),
)

data class HabitsUiState(
    val habits: List<HabitCardUiModel> = emptyList(),
    val archivedHabits: List<Habit> = emptyList(),
    val categories: List<Category> = emptyList(),
    val checklistByHabit: Map<String, List<com.meatproxy.habittracker.core.domain.model.ChecklistItem>> = emptyMap(),
    val selectedCategoryId: String? = null,
    val selectedMonth: YearMonth = YearMonth.of(1970, 1),
    val today: LocalDate = LocalDate.ofEpochDay(0),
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
        val categoryById = bundle.categories.associateBy { it.id }

        val completionsByHabit = bundle.completions.groupBy { it.habitId }
        val filteredHabits = if (filterCatId == null) {
            bundle.active
        } else {
            bundle.active.filter { bundle.categoryMap[it.id]?.contains(filterCatId) == true }
        }

        val colorPhaseContext = com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext(
            defaultPreset = prefs.colorPhasePreset,
            themeAccentHex = prefs.themeMode.resolvedThemeAccentHex(systemDark = true),
            applyToAtLeast = prefs.applyColorPhaseToAtLeast,
            isDark = prefs.themeMode.resolvedIsDark(systemDark = true),
        )

        val cards = filteredHabits.map { habit ->
            val habitCompletions = completionsByHabit[habit.id].orEmpty()
            val byDay = habitCompletions.associateBy { it.epochDay }
            val todayCompletion = byDay[todayEpoch]
            val yesterdayCompletion = byDay[yesterdayEpoch]
            val catIds = bundle.categoryMap[habit.id].orEmpty()
            val resolvedTags = catIds.mapNotNull { categoryById[it] }.sortedBy { it.sortOrder }

            HabitCardUiModel(
                habit = habit,
                categoryIds = catIds,
                tags = resolvedTags,
                streak = StreakEngine.calculate(habit, habitCompletions, currentToday, prefs.firstDayOfWeek),
                todayValue = todayCompletion?.value ?: 0.0,
                isTodayLogged = todayCompletion != null &&
                    todayCompletion.status != CompletionStatus.SKIPPED_FREE_DAY,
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
                    colorPhaseContext = colorPhaseContext,
                ),
                monthCells = HabitGridLayout.buildMonthCalendar(
                    habit = habit,
                    completionsByDay = byDay,
                    yearMonth = month,
                    today = currentToday,
                    firstDayOfWeek = prefs.firstDayOfWeek,
                    colorPhaseContext = colorPhaseContext,
                ),
                last7Days = HabitGridLayout.buildLast7Days(
                    habit = habit,
                    completionsByDay = byDay,
                    today = currentToday,
                    firstDayOfWeek = prefs.firstDayOfWeek,
                    colorPhaseContext = colorPhaseContext,
                ),
                valuesByEpochDay = byDay.mapValues { it.value.value },
                colorPhaseContext = colorPhaseContext,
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

    fun onToggleDay(habit: Habit, epochDay: Long) {
        viewModelScope.launch {
            repository.toggleOrIncrement(habit, epochDay)
        }
    }

    fun onStepNumericToday(habit: Habit, currentValue: Double, delta: Double) {
        val next = (currentValue + delta).coerceAtLeast(0.0)
        viewModelScope.launch {
            repository.setNumericValue(habit, dateProvider.today().toEpochDay(), next)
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

    fun onClearNumericValue(habit: Habit, epochDay: Long = dateProvider.today().toEpochDay()) {
        viewModelScope.launch {
            repository.clearNumericCompletion(habit, epochDay)
        }
    }

    fun onSaveHabit(
        habit: Habit,
        categoryIds: List<String>,
        checklistItems: List<com.meatproxy.habittracker.core.domain.model.ChecklistItem> = emptyList(),
        conversionMode: com.meatproxy.habittracker.core.domain.engine.TypeConversionMode =
            com.meatproxy.habittracker.core.domain.engine.TypeConversionMode.CONVERT_IN_PLACE,
        reminders: List<com.meatproxy.habittracker.core.domain.model.HabitReminder>? = null,
    ) {
        viewModelScope.launch {
            val savedId = repository.saveHabitWithConversion(habit, categoryIds, conversionMode)
            val boundChecklist = checklistItems.mapIndexed { idx, item ->
                item.copy(habitId = savedId, sortOrder = idx)
            }
            checklistRepository.replaceItemsForHabit(savedId, boundChecklist)
            if (reminders != null) {
                reminderScheduler.replaceRemindersForHabit(savedId, reminders)
            }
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

    fun onUpdateDisplayDensity(density: com.meatproxy.habittracker.core.designsystem.theme.DisplayDensity) {
        viewModelScope.launch { preferencesRepository.setDisplayDensity(density) }
    }

    fun onUpdateAutoCollapseCompleted(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setAutoCollapseCompleted(enabled) }
    }

    fun onUpdateFirstDayOfWeek(day: DayOfWeek) {
        viewModelScope.launch { preferencesRepository.setFirstDayOfWeek(day) }
    }

    fun onUpdateDayRolloverHour(hour: Int) {
        viewModelScope.launch { preferencesRepository.setDayRolloverHour(hour) }
    }

    fun onUpdateYesterdayToggle(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setShowYesterdayQuickToggle(enabled) }
    }

    fun onUpdateHaptics(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setHapticsEnabled(enabled) }
    }

    fun onUpdateAgendaTimePresets(presets: com.meatproxy.habittracker.core.domain.model.AgendaTimePresets) {
        viewModelScope.launch { preferencesRepository.setAgendaTimePresets(presets) }
    }

    fun onUpdateColorPhasePreset(preset: com.meatproxy.habittracker.core.domain.model.ColorPhasePreset) {
        viewModelScope.launch { preferencesRepository.setColorPhasePreset(preset) }
    }

    fun onUpdateApplyColorPhaseToAtLeast(enabled: Boolean) {
        viewModelScope.launch { preferencesRepository.setApplyColorPhaseToAtLeast(enabled) }
    }
}

private data class HabitBaseBundle(
    val active: List<Habit>,
    val archived: List<Habit>,
    val completions: List<HabitCompletion>,
    val categories: List<Category>,
    val categoryMap: Map<String, Set<String>>,
)
