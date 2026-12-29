package com.meatproxy.habittracker.features.stats

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.engine.StreakEngine
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.FocusMode
import com.meatproxy.habittracker.core.domain.model.FocusSession
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitCompletion
import com.meatproxy.habittracker.core.domain.model.StreakSummary
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.analytics.domain.AnalyticsCalculator
import com.meatproxy.habittracker.features.focus.data.FocusRepository
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.habits.domain.HeatmapCell
import com.meatproxy.habittracker.features.tasks.data.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale
import javax.inject.Inject

enum class HeatmapSpan(val label: String, val weeks: Int) {
    YEARLY("Year (52w)", 52),
    MONTHLY("Month (5w)", 5),
}

data class HabitStatRow(
    val habit: Habit,
    val streak: StreakSummary,
)

data class FocusSessionRowUi(
    val session: FocusSession,
    val title: String,
    val modeLabel: String,
    val durationLabel: String,
    val dateTimeLabel: String,
)

data class StatsUiState(
    val heatmapSpan: HeatmapSpan = HeatmapSpan.YEARLY,
    val combinedHeatmapWeeks: List<List<HeatmapCell>> = emptyList(),
    val topCurrentStreak: Int = 0,
    val allTimeBestStreak: Int = 0,
    val avgConsistencyPercent: Double = 0.0,
    val totalFocusHours: Double = 0.0,
    val focusByTag: List<Pair<String, Double>> = emptyList(),
    val recentFocusSessions: List<FocusSessionRowUi> = emptyList(),
    val hourlyDistribution: List<Int> = List(24) { 0 },
    val habitRows: List<HabitStatRow> = emptyList(),
    val completedTasksCount: Int = 0,
)

@HiltViewModel
class StatsViewModel @Inject constructor(
    habitRepository: HabitRepository,
    taskRepository: TaskRepository,
    private val focusRepository: FocusRepository,
    preferencesRepository: UserPreferencesRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val heatmapSpan = MutableStateFlow(HeatmapSpan.YEARLY)
    private val today = dateProvider.today()
    private val rangeStart = today.minusDays(370).toEpochDay()
    private val rangeEnd = today.plusDays(1).toEpochDay()
    private val dateTimeFormatter = DateTimeFormatter.ofPattern("MMM d · HH:mm", Locale.getDefault())

    private val habitBundle = combine(
        habitRepository.observeActiveHabits(),
        habitRepository.observeCompletionsInRange(rangeStart, rangeEnd),
        habitRepository.observeCategories(),
        habitRepository.observeHabitCategoryMap(),
    ) { habits, completions, tags, habitTags ->
        StatsHabitBundle(habits, completions, tags, habitTags)
    }

    private val taskFocusBundle = combine(
        taskRepository.observeActiveTasks(),
        taskRepository.observeTaskTagMap(),
        focusRepository.observeSessionsInRange(rangeStart, rangeEnd),
    ) { tasks, taskTags, sessions ->
        StatsTaskFocusBundle(tasks, taskTags, sessions)
    }

    val uiState: StateFlow<StatsUiState> = combine(
        habitBundle,
        taskFocusBundle,
        preferencesRepository.preferences,
        heatmapSpan,
    ) { hb, tf, prefs, span ->
        val currentToday = dateProvider.today()
        val zoneId = dateProvider.zoneId()
        val completionsByHabit = hb.completions.groupBy { it.habitId }
        val habitRows = hb.habits.map { h ->
            HabitStatRow(
                habit = h,
                streak = StreakEngine.calculate(h, completionsByHabit[h.id].orEmpty(), currentToday, prefs.firstDayOfWeek),
            )
        }.sortedByDescending { it.streak.currentStreak }

        val topCurrent = habitRows.maxOfOrNull { it.streak.currentStreak } ?: 0
        val bestEver = habitRows.maxOfOrNull { it.streak.bestStreak } ?: 0
        val avgConsistency = if (habitRows.isNotEmpty()) {
            habitRows.sumOf { it.streak.consistencyPercent } / habitRows.size
        } else 0.0

        val totalFocusHours = tf.sessions.sumOf { it.elapsedSeconds.coerceAtLeast(0) } / 3600.0
        val combinedWeeks = AnalyticsCalculator.buildCombinedActivityHeatmap(
            habits = hb.habits,
            completions = hb.completions,
            tasks = tf.tasks,
            focusSessions = tf.sessions,
            today = currentToday,
            firstDayOfWeek = prefs.firstDayOfWeek,
            weekCount = span.weeks,
        )
        val hourly = AnalyticsCalculator.timeOfDayDistribution(
            completions = hb.completions,
            tasks = tf.tasks,
            zoneId = zoneId,
        )

        val habitNames = hb.habits.associate { it.id to it.name }
        val taskNames = tf.tasks.associate { it.id to it.title }
        val sessionRows = tf.sessions.map { s ->
            val resolvedTitle = when (s.ownerType) {
                EntityOwnerType.HABIT -> s.ownerId?.let { habitNames[it] } ?: "Habit Focus"
                EntityOwnerType.TASK -> s.ownerId?.let { taskNames[it] } ?: "Task Focus"
                null -> "Deep Focus"
            }
            val modeLabel = when (s.mode) {
                FocusMode.POMODORO -> "Pomodoro"
                FocusMode.COUNTDOWN -> "Countdown"
                FocusMode.STOPWATCH -> "Stopwatch"
            }
            val durationLabel = formatDuration(s.elapsedSeconds)
            val dtLabel = Instant.ofEpochMilli(s.startedAtEpochMs).atZone(zoneId).format(dateTimeFormatter)
            FocusSessionRowUi(
                session = s,
                title = resolvedTitle,
                modeLabel = modeLabel,
                durationLabel = durationLabel,
                dateTimeLabel = dtLabel,
            )
        }

        StatsUiState(
            heatmapSpan = span,
            combinedHeatmapWeeks = combinedWeeks,
            topCurrentStreak = topCurrent,
            allTimeBestStreak = bestEver,
            avgConsistencyPercent = avgConsistency,
            totalFocusHours = totalFocusHours,
            focusByTag = AnalyticsCalculator.focusHoursByTag(tf.sessions, hb.tags, hb.habitTagMap, tf.taskTagMap),
            recentFocusSessions = sessionRows,
            hourlyDistribution = hourly,
            habitRows = habitRows,
            completedTasksCount = tf.tasks.count { it.isDone },
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = StatsUiState(),
    )

    fun setHeatmapSpan(span: HeatmapSpan) {
        heatmapSpan.value = span
    }

    fun deleteFocusSession(sessionId: String) {
        viewModelScope.launch {
            focusRepository.deleteSession(sessionId)
        }
    }

    private fun formatDuration(totalSeconds: Int): String {
        val secs = totalSeconds.coerceAtLeast(0)
        val hours = secs / 3600
        val mins = (secs % 3600) / 60
        val remSecs = secs % 60
        return when {
            hours > 0 && mins > 0 -> "${hours}h ${mins}m"
            hours > 0 -> "${hours}h"
            mins > 0 -> "${mins}m"
            else -> "${remSecs}s"
        }
    }
}

private data class StatsHabitBundle(
    val habits: List<Habit>,
    val completions: List<HabitCompletion>,
    val tags: List<Category>,
    val habitTagMap: Map<String, Set<String>>,
)

private data class StatsTaskFocusBundle(
    val tasks: List<TaskItem>,
    val taskTagMap: Map<String, Set<String>>,
    val sessions: List<FocusSession>,
)
