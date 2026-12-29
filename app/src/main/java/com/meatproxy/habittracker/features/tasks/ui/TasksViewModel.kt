package com.meatproxy.habittracker.features.tasks.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.domain.model.Category
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.Project
import com.meatproxy.habittracker.core.domain.model.SubItem
import com.meatproxy.habittracker.core.domain.model.TaskItem
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.common.data.SubItemRepository
import com.meatproxy.habittracker.features.common.domain.SubItemOrganizer
import com.meatproxy.habittracker.features.common.domain.SubItemProgress
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.tasks.data.ProjectRepository
import com.meatproxy.habittracker.features.tasks.data.TaskRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import javax.inject.Inject

sealed interface TaskFilter {
    data object All : TaskFilter
    data object Inbox : TaskFilter
    data class ByTag(val tagId: String) : TaskFilter
}

data class TaskRowUiModel(
    val task: TaskItem,
    val tagIds: Set<String>,
    val tags: List<Category> = emptyList(),
    val subItems: List<SubItem> = emptyList(),
    val subItemProgress: SubItemProgress = SubItemProgress(0, 0),
)

data class TasksUiState(
    val overdueTasks: List<TaskRowUiModel> = emptyList(),
    val openSections: List<com.meatproxy.habittracker.features.tasks.domain.TaskGroupSection<TaskRowUiModel>> = emptyList(),
    val completedTasks: List<TaskRowUiModel> = emptyList(),
    val tasks: List<TaskRowUiModel> = emptyList(),
    val archivedTasks: List<TaskItem> = emptyList(),
    val tags: List<Category> = emptyList(),
    val selectedFilter: TaskFilter = TaskFilter.All,
    val groupBy: com.meatproxy.habittracker.features.tasks.domain.TaskGroupBy = com.meatproxy.habittracker.features.tasks.domain.TaskGroupBy.NONE,
    val sortBy: com.meatproxy.habittracker.features.tasks.domain.TaskSortBy = com.meatproxy.habittracker.features.tasks.domain.TaskSortBy.PRIORITY,
    val autoCollapseCompleted: Boolean = false,
    val inboxCount: Int = 0,
    val today: LocalDate = LocalDate.ofEpochDay(0),
    val hapticsEnabled: Boolean = true,
)

@HiltViewModel
class TasksViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val subItemRepository: SubItemRepository,
    private val habitRepository: HabitRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val dateProvider: DateProvider,
) : ViewModel() {

    private val selectedFilter = MutableStateFlow<TaskFilter>(TaskFilter.All)
    private val groupByFlow = MutableStateFlow(com.meatproxy.habittracker.features.tasks.domain.TaskGroupBy.NONE)
    private val sortByFlow = MutableStateFlow(com.meatproxy.habittracker.features.tasks.domain.TaskSortBy.PRIORITY)

    private val taskBundleFlow = combine(
        taskRepository.observeActiveTasks(),
        taskRepository.observeArchivedTasks(),
        taskRepository.observeTaskTagMap(),
    ) { active, archived, tagMap ->
        TaskDataBundle(active, archived, tagMap)
    }

    private val viewOptionsFlow = combine(selectedFilter, groupByFlow, sortByFlow) { f, g, s ->
        Triple(f, g, s)
    }

    val uiState: StateFlow<TasksUiState> = combine(
        taskBundleFlow,
        subItemRepository.observeAllByOwnerType(EntityOwnerType.TASK),
        habitRepository.observeCategories(),
        preferencesRepository.preferences,
        viewOptionsFlow,
    ) { bundle, subItemsByTask, tags, prefs, (filter, groupBy, sortBy) ->
        val currentToday = dateProvider.today()
        val tagMapById = tags.associateBy { it.id }
        val visibleTasks = bundle.activeTasks
        val filtered = when (filter) {
            TaskFilter.All -> visibleTasks
            TaskFilter.Inbox -> visibleTasks.filter { it.isInbox }
            is TaskFilter.ByTag -> visibleTasks.filter { filter.tagId in bundle.tagMap[it.id].orEmpty() }
        }
        val rows = filtered.map { task ->
            val subs = subItemsByTask[task.id].orEmpty()
            val tIds = bundle.tagMap[task.id].orEmpty()
            val resolvedTags = tIds.mapNotNull { tagMapById[it] }.sortedBy { it.sortOrder }
            TaskRowUiModel(
                task = task,
                tagIds = tIds,
                tags = resolvedTags,
                subItems = subs,
                subItemProgress = SubItemOrganizer.progress(subs),
            )
        }
        val buckets = com.meatproxy.habittracker.features.tasks.domain.OverdueClassifier.classify(
            items = rows,
            today = currentToday,
            taskOf = { it.task },
        )
        val openNonOverdue = buckets.today + buckets.upcoming + buckets.unscheduled
        val sections = com.meatproxy.habittracker.features.tasks.domain.TaskGrouper.groupAndSort(
            items = openNonOverdue,
            groupBy = groupBy,
            sortBy = sortBy,
            taskOf = { it.task },
            tagsOf = { it.tags },
            agendaPresets = prefs.agendaTimePresets,
        )

        TasksUiState(
            overdueTasks = buckets.overdue,
            openSections = sections,
            completedTasks = buckets.completed,
            tasks = openNonOverdue + buckets.completed,
            archivedTasks = bundle.archivedTasks,
            tags = tags,
            selectedFilter = filter,
            groupBy = groupBy,
            sortBy = sortBy,
            autoCollapseCompleted = prefs.autoCollapseCompleted,
            inboxCount = visibleTasks.count { it.isInbox },
            today = currentToday,
            hapticsEnabled = prefs.hapticsEnabled,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = TasksUiState(today = dateProvider.today()),
    )

    fun selectFilter(filter: TaskFilter) {
        selectedFilter.value = filter
    }

    fun setGroupBy(groupBy: com.meatproxy.habittracker.features.tasks.domain.TaskGroupBy) {
        groupByFlow.value = groupBy
    }

    fun setSortBy(sortBy: com.meatproxy.habittracker.features.tasks.domain.TaskSortBy) {
        sortByFlow.value = sortBy
    }

    fun createFromQuickAdd(parsed: com.meatproxy.habittracker.features.tasks.domain.ParsedQuickAdd) {
        if (parsed.title.isBlank()) return
        viewModelScope.launch {
            val currentState = uiState.value
            val allTagNames = (listOfNotNull(parsed.projectName) + parsed.tagNames).distinctBy { it.lowercase() }
            val tagIds = allTagNames.map { tagName ->
                currentState.tags.firstOrNull { it.name.equals(tagName, ignoreCase = true) }?.id
                    ?: habitRepository.saveCategory(tagName).id
            }
            taskRepository.saveTask(
                TaskItem(
                    id = "",
                    title = parsed.title,
                    projectId = null,
                    priority = parsed.priority,
                    dueEpochDay = parsed.dueDate?.toEpochDay(),
                    dueMinutesOfDay = parsed.dueMinutesOfDay,
                ),
                tagIds = tagIds,
            )
        }
    }

    fun saveTask(task: TaskItem, tagIds: List<String>, subItems: List<SubItem>) {
        if (task.title.isBlank()) return
        viewModelScope.launch {
            val saved = taskRepository.saveTask(task, tagIds)
            subItemRepository.replaceSubItemsForOwner(EntityOwnerType.TASK, saved.id, subItems)
        }
    }

    fun quickCaptureInbox(title: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            taskRepository.quickCaptureInbox(title)
        }
    }

    fun triageToToday(task: TaskItem) {
        viewModelScope.launch {
            taskRepository.triageTask(task, dueEpochDay = dateProvider.today().toEpochDay())
        }
    }

    fun triageToTomorrow(task: TaskItem) {
        viewModelScope.launch {
            taskRepository.triageTask(task, dueEpochDay = dateProvider.today().plusDays(1).toEpochDay())
        }
    }

    fun moveAllOverdueToToday() {
        viewModelScope.launch {
            taskRepository.moveAllOverdueToToday()
        }
    }

    fun deferAllOverdueToTomorrow() {
        viewModelScope.launch {
            taskRepository.deferAllOverdueToDay(dateProvider.today().plusDays(1).toEpochDay())
        }
    }

    fun toggleSubItem(subItemId: String, currentlyCompleted: Boolean) {
        viewModelScope.launch {
            subItemRepository.toggleCompleted(subItemId, currentlyCompleted)
        }
    }

    fun toggleTask(task: TaskItem) {
        viewModelScope.launch {
            taskRepository.toggleCompleted(task)
        }
    }

    fun setTaskArchived(taskId: String, archived: Boolean) {
        viewModelScope.launch {
            taskRepository.setArchived(taskId, archived)
        }
    }

    fun deleteTask(task: TaskItem) {
        viewModelScope.launch {
            taskRepository.deleteTask(task)
        }
    }

    fun createTag(name: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            habitRepository.saveCategory(name)
        }
    }
}

private data class TaskDataBundle(
    val activeTasks: List<TaskItem>,
    val archivedTasks: List<TaskItem>,
    val tagMap: Map<String, Set<String>>,
)
