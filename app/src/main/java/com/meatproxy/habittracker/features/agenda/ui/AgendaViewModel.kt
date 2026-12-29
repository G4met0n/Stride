package com.meatproxy.habittracker.features.agenda.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.agenda.data.ChecklistRepository
import com.meatproxy.habittracker.features.agenda.domain.AgendaChecklistRow
import com.meatproxy.habittracker.features.agenda.domain.AgendaGrouper
import com.meatproxy.habittracker.features.agenda.domain.AgendaItemUi
import com.meatproxy.habittracker.features.agenda.domain.AgendaSection
import com.meatproxy.habittracker.features.habits.data.HabitRepository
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

data class AgendaUiState(
    val selectedDate: LocalDate = LocalDate.ofEpochDay(0),
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val sections: List<AgendaSection> = emptyList(),
    val completedCount: Int = 0,
    val totalScheduledCount: Int = 0,
    val hapticsEnabled: Boolean = true,
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class AgendaViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val checklistRepository: ChecklistRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(dateProvider.today())

    private val dayDataFlow = selectedDate.flatMapLatest { date ->
        val epochDay = date.toEpochDay()
        combine(
            habitRepository.observeActiveHabits(),
            habitRepository.observeCompletionsInRange(epochDay - 31, epochDay + 1),
            checklistRepository.observeAllItems(),
            checklistRepository.observeCompletionsForDay(epochDay),
            preferencesRepository.preferences,
        ) { habits, completions, allChecklistItems, checklistDoneMap, prefs ->
            val currentToday = dateProvider.today()
            val effectiveDate = if (date.isAfter(currentToday)) currentToday else date
            val effectiveEpochDay = effectiveDate.toEpochDay()
            val completionsByHabit = completions.groupBy { it.habitId }
            val checklistByHabit = allChecklistItems.groupBy { it.habitId }

            val items = habits.mapNotNull { habit ->
                val byDay = completionsByHabit[habit.id].orEmpty().associateBy { it.epochDay }
                val state = ScheduleEngine.dayState(habit, effectiveDate, byDay, prefs.firstDayOfWeek)
                if (state == DayScheduleState.BEFORE_START) return@mapNotNull null

                val completion = byDay[effectiveEpochDay]
                val isCompleted = ScheduleEngine.isDayFulfilled(habit, effectiveDate, completion)
                val rows = checklistByHabit[habit.id].orEmpty().map { item ->
                    AgendaChecklistRow(
                        item = item,
                        isCompleted = checklistDoneMap[item.id] == true,
                    )
                }
                val effectiveMinutes = habit.dueMinutesOfDay
                    ?: rows.mapNotNull { it.item.dueMinutesOfDay }.minOrNull()

                AgendaItemUi(
                    habit = habit,
                    isCompleted = isCompleted,
                    isFreeDay = state == DayScheduleState.FREE_REST_DAY,
                    isRelapse = completion?.status == CompletionStatus.RELAPSE,
                    currentValue = completion?.value ?: 0.0,
                    checklistRows = rows,
                    effectiveMinutesOfDay = effectiveMinutes,
                )
            }

            val scheduledItems = items.filter { !it.isFreeDay }
            val completedCount = scheduledItems.count { it.isCompleted && !it.isRelapse }

            AgendaUiState(
                selectedDate = effectiveDate,
                today = currentToday,
                sections = AgendaGrouper.groupByPeriod(items, prefs.agendaTimePresets),
                completedCount = completedCount,
                totalScheduledCount = scheduledItems.size,
                hapticsEnabled = prefs.hapticsEnabled,
            )
        }
    }

    val uiState: StateFlow<AgendaUiState> = dayDataFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = AgendaUiState(
            selectedDate = dateProvider.today(),
            today = dateProvider.today(),
        ),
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

    fun setNumericValue(habit: Habit, value: Double) {
        viewModelScope.launch {
            habitRepository.setNumericValue(habit, selectedDate.value.toEpochDay(), value)
        }
    }

    fun toggleChecklistItem(checklistItemId: String, currentlyCompleted: Boolean) {
        viewModelScope.launch {
            checklistRepository.toggleItemCompletion(
                checklistItemId = checklistItemId,
                epochDay = selectedDate.value.toEpochDay(),
                currentlyCompleted = currentlyCompleted,
            )
        }
    }
}
