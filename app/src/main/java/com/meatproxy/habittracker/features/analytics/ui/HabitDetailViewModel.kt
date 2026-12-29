package com.meatproxy.habittracker.features.analytics.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferences
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.engine.StreakEngine
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.JournalEntry
import com.meatproxy.habittracker.core.domain.model.StreakSummary
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.analytics.domain.AnalyticsCalculator
import com.meatproxy.habittracker.features.analytics.domain.MonthlyBarPoint
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.habits.domain.HabitGridLayout
import com.meatproxy.habittracker.features.habits.domain.HeatmapCell
import com.meatproxy.habittracker.features.habits.domain.MonthCalendarCell
import com.meatproxy.habittracker.features.journal.data.JournalRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import javax.inject.Inject

data class HabitDetailUiState(
    val habit: Habit? = null,
    val streak: StreakSummary = StreakSummary(0, 0, 0, false, 0.0),
    val averageValue: Double? = null,
    val heatmapWeeks: List<List<HeatmapCell>> = emptyList(),
    val selectedMonth: YearMonth = YearMonth.of(1970, 1),
    val monthCells: List<MonthCalendarCell> = emptyList(),
    val completionsByDay: Map<Long, HabitCompletion> = emptyMap(),
    val monthlyBars: List<MonthlyBarPoint> = emptyList(),
    val journalEntries: List<JournalEntry> = emptyList(),
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val preferences: UserPreferences = UserPreferences(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class HabitDetailViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val journalRepository: JournalRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val habitIdFlow = MutableStateFlow<String?>(null)
    private val selectedMonth = MutableStateFlow(YearMonth.from(dateProvider.today()))

    val uiState: StateFlow<HabitDetailUiState> = habitIdFlow.flatMapLatest { id ->
        if (id == null) {
            flowOf(HabitDetailUiState(today = dateProvider.today(), selectedMonth = selectedMonth.value))
        } else {
            combine(
                habitRepository.observeHabitById(id),
                habitRepository.observeCompletionsForHabit(id),
                journalRepository.observeEntriesForHabit(id),
                preferencesRepository.preferences,
                selectedMonth,
            ) { habit, completions, entries, prefs, month ->
                val today = dateProvider.today()
                if (habit == null) {
                    HabitDetailUiState(today = today, selectedMonth = month, preferences = prefs)
                } else {
                    val byDay = completions.associateBy { it.epochDay }
                    val colorPhaseContext = com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext(
                        defaultPreset = prefs.colorPhasePreset,
                        themeAccentHex = prefs.themeMode.resolvedThemeAccentHex(systemDark = true),
                        applyToAtLeast = prefs.applyColorPhaseToAtLeast,
                        isDark = prefs.themeMode.resolvedIsDark(systemDark = true),
                    )
                    HabitDetailUiState(
                        habit = habit,
                        streak = StreakEngine.calculate(habit, completions, today, prefs.firstDayOfWeek),
                        averageValue = AnalyticsCalculator.averageLoggedValue(habit, completions),
                        heatmapWeeks = HabitGridLayout.buildHeatmapWeeks(
                            habit = habit,
                            completionsByDay = byDay,
                            today = today,
                            firstDayOfWeek = prefs.firstDayOfWeek,
                            weekCount = 52,
                            colorPhaseContext = colorPhaseContext,
                        ),
                        selectedMonth = month,
                        monthCells = HabitGridLayout.buildMonthCalendar(
                            habit = habit,
                            completionsByDay = byDay,
                            yearMonth = month,
                            today = today,
                            firstDayOfWeek = prefs.firstDayOfWeek,
                            colorPhaseContext = colorPhaseContext,
                        ),
                        completionsByDay = byDay,
                        monthlyBars = AnalyticsCalculator.monthlyCompletionBars(habit, completions, today, monthCount = 6),
                        journalEntries = entries,
                        today = today,
                        preferences = prefs,
                    )
                }
            }
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitDetailUiState(
            today = dateProvider.today(),
            selectedMonth = YearMonth.from(dateProvider.today()),
        ),
    )

    fun loadHabit(habitId: String) {
        if (habitIdFlow.value != habitId) {
            habitIdFlow.value = habitId
            selectedMonth.value = YearMonth.from(dateProvider.today())
        }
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

    fun toggleDate(habit: Habit, epochDay: Long) {
        viewModelScope.launch {
            habitRepository.toggleOrIncrement(habit, epochDay)
        }
    }

    fun setNumericValueForDate(habit: Habit, epochDay: Long, value: Double) {
        viewModelScope.launch {
            habitRepository.setNumericValue(habit, epochDay, value)
        }
    }

    fun deleteJournalEntry(entry: JournalEntry) {
        viewModelScope.launch {
            journalRepository.deleteEntry(entry)
        }
    }

    fun thumbnailFile(fileName: String): File = journalRepository.thumbnailFile(fileName)
}
