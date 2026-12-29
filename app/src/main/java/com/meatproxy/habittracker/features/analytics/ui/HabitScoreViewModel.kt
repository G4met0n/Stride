package com.meatproxy.habittracker.features.analytics.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferences
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.engine.HabitScoreEngine
import com.meatproxy.habittracker.core.domain.model.DailyScorePoint
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitScoreSummary
import com.meatproxy.habittracker.core.domain.model.OverallHabitScore
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.analytics.domain.AnalyticsCalculator
import com.meatproxy.habittracker.features.analytics.domain.YearWrappedSummary
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import javax.inject.Inject

data class HabitScoreRowUi(
    val habit: Habit,
    val summary: HabitScoreSummary,
)

data class HabitScoreUiState(
    val overall: OverallHabitScore = OverallHabitScore(
        score = 0.0,
        level = HabitScoreEngine.LEVELS.first(),
        perHabitScores = emptyList(),
    ),
    val habitRows: List<HabitScoreRowUi> = emptyList(),
    val trend30Days: List<DailyScorePoint> = emptyList(),
    val yearWrapped: YearWrappedSummary? = null,
    val preferences: UserPreferences = UserPreferences(),
)

@HiltViewModel
class HabitScoreViewModel @Inject constructor(
    habitRepository: HabitRepository,
    preferencesRepository: UserPreferencesRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val today: LocalDate = dateProvider.today()

    val uiState: StateFlow<HabitScoreUiState> = combine(
        habitRepository.observeActiveHabits(),
        habitRepository.observeCompletionsInRange(today.minusDays(400).toEpochDay(), today.toEpochDay()),
        preferencesRepository.preferences,
    ) { habits, completions, prefs ->
        val currentToday = dateProvider.today()
        val completionsByHabit = completions.groupBy { it.habitId }
        val overall = HabitScoreEngine.calculateOverallScore(
            habits = habits,
            completionsByHabit = completionsByHabit,
            today = currentToday,
            firstDayOfWeek = prefs.firstDayOfWeek,
        )
        val habitById = habits.associateBy { it.id }
        val rows = overall.perHabitScores.mapNotNull { summary ->
            val h = habitById[summary.habitId] ?: return@mapNotNull null
            HabitScoreRowUi(habit = h, summary = summary)
        }.sortedByDescending { it.summary.score }

        val trend = HabitScoreEngine.calculateScoreTrend(
            habits = habits,
            completionsByHabit = completionsByHabit,
            startDate = currentToday.minusDays(29),
            endDate = currentToday,
            firstDayOfWeek = prefs.firstDayOfWeek,
        )

        val wrapped = AnalyticsCalculator.buildYearWrapped(
            year = currentToday.year,
            habits = habits,
            completionsByHabit = completionsByHabit,
            today = currentToday,
            firstDayOfWeek = prefs.firstDayOfWeek,
        )

        HabitScoreUiState(
            overall = overall,
            habitRows = rows,
            trend30Days = trend,
            yearWrapped = wrapped,
            preferences = prefs,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = HabitScoreUiState(),
    )
}
