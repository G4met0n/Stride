package com.meatproxy.habittracker.features.planner.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.engine.ScheduleEngine
import com.meatproxy.habittracker.core.domain.model.DayScheduleState
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.planner.domain.PositionedTimeBlock
import com.meatproxy.habittracker.features.planner.domain.TimeBlockItem
import com.meatproxy.habittracker.features.planner.domain.TimeBlockLayout
import com.meatproxy.habittracker.features.tasks.data.ProjectRepository
import com.meatproxy.habittracker.features.tasks.data.TaskRepository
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

data class PlannerUiState(
    val selectedDate: LocalDate = LocalDate.ofEpochDay(0),
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val orderedHours: List<Int> = (0 until 24).toList(),
    val blocksByHour: Map<Int, List<PositionedTimeBlock>> = emptyMap(),
    val unscheduledTasks: List<TaskItem> = emptyList(),
    val unscheduledHabits: List<Habit> = emptyList(),
)

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class PlannerViewModel @Inject constructor(
    private val habitRepository: HabitRepository,
    private val taskRepository: TaskRepository,
    private val projectRepository: ProjectRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val selectedDate = MutableStateFlow(dateProvider.today())

    val uiState: StateFlow<PlannerUiState> = selectedDate.flatMapLatest { date ->
        val epoch = date.toEpochDay()
        combine(
            habitRepository.observeActiveHabits(),
            habitRepository.observeCompletionsInRange(epoch - 31, epoch + 1),
            taskRepository.observeActiveTasks(),
            projectRepository.observeActiveProjects(),
            preferencesRepository.preferences,
        ) { habits, completions, tasks, projects, prefs ->
            val currentToday = dateProvider.today()
            val projectColorMap = projects.associate { it.id to it.colorKey }
            val completionsByHabit = completions.groupBy { it.habitId }

            val blocks = mutableListOf<TimeBlockItem>()
            val unscheduledHabits = mutableListOf<Habit>()

            for (habit in habits) {
                val byDay = completionsByHabit[habit.id].orEmpty().associateBy { it.epochDay }
                val state = ScheduleEngine.dayState(habit, date, byDay, prefs.firstDayOfWeek)
                if (state != DayScheduleState.SCHEDULED) continue

                val isDone = ScheduleEngine.isDayFulfilled(habit, date, byDay[epoch])
                val dueMins = habit.dueMinutesOfDay
                if (dueMins != null) {
                    val dur = if (habit.type == HabitType.DURATION) habit.targetValue.toInt().coerceIn(15, 180) else 30
                    blocks += TimeBlockItem(
                        id = habit.id,
                        ownerType = EntityOwnerType.HABIT,
                        title = habit.name,
                        startMinutes = dueMins,
                        durationMinutes = dur,
                        colorKey = habit.colorKey,
                        isCompleted = isDone,
                    )
                } else {
                    unscheduledHabits += habit
                }
            }

            val dayTasks = tasks.filter { !it.isArchived && (it.dueEpochDay == epoch || (it.dueEpochDay == null && !it.isDone)) }
            val unscheduledTasks = mutableListOf<TaskItem>()

            for (task in dayTasks) {
                val dueMins = task.dueMinutesOfDay
                if (task.dueEpochDay == epoch && dueMins != null) {
                    blocks += TimeBlockItem(
                        id = task.id,
                        ownerType = EntityOwnerType.TASK,
                        title = task.title,
                        startMinutes = dueMins,
                        durationMinutes = (task.durationMinutes ?: 30).coerceIn(15, 240),
                        colorKey = task.projectId?.let { projectColorMap[it] } ?: "sky",
                        isCompleted = task.isDone,
                    )
                } else if (!task.isDone) {
                    unscheduledTasks += task
                }
            }

            val positioned = TimeBlockLayout.layoutBlocks(blocks)
            val byHour = positioned.groupBy { it.item.startMinutes / 60 }

            PlannerUiState(
                selectedDate = date,
                today = currentToday,
                orderedHours = TimeBlockLayout.orderedHours(prefs.dayRolloverHour),
                blocksByHour = byHour,
                unscheduledTasks = unscheduledTasks,
                unscheduledHabits = unscheduledHabits,
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = PlannerUiState(selectedDate = dateProvider.today(), today = dateProvider.today()),
    )

    fun previousDay() {
        selectedDate.value = selectedDate.value.minusDays(1)
    }

    fun nextDay() {
        selectedDate.value = selectedDate.value.plusDays(1)
    }

    fun jumpToToday() {
        selectedDate.value = dateProvider.today()
    }

    fun scheduleTaskIntoSlot(task: TaskItem, hour: Int, durationMinutes: Int) {
        viewModelScope.launch {
            taskRepository.saveTask(
                task.copy(
                    dueEpochDay = selectedDate.value.toEpochDay(),
                    dueMinutesOfDay = hour * 60,
                    durationMinutes = durationMinutes,
                ),
            )
        }
    }

    fun unscheduleTaskSlot(taskId: String) {
        viewModelScope.launch {
            val all = uiState.value.blocksByHour.values.flatten()
            if (all.none { it.item.id == taskId && it.item.ownerType == EntityOwnerType.TASK }) return@launch
            // Clear time slot while keeping due day
            taskRepository.observeActiveTasks().collect { list ->
                val target = list.firstOrNull { it.id == taskId }
                if (target != null) {
                    taskRepository.saveTask(target.copy(dueMinutesOfDay = null, durationMinutes = null))
                }
                throw kotlin.coroutines.cancellation.CancellationException()
            }
        }
    }

    fun scheduleHabitIntoSlot(habit: Habit, hour: Int) {
        viewModelScope.launch {
            habitRepository.updateDueMinutesOfDay(habit.id, hour * 60)
        }
    }

    fun clearHabitSlot(habitId: String) {
        viewModelScope.launch {
            habitRepository.updateDueMinutesOfDay(habitId, null)
        }
    }
}
