package com.meatproxy.habittracker.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircleOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Today
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.features.agenda.ui.AgendaScreen
import com.meatproxy.habittracker.features.analytics.ui.HabitDetailScreen
import com.meatproxy.habittracker.features.habits.ui.HabitCardUiModel
import com.meatproxy.habittracker.features.habits.ui.HabitsViewModel
import com.meatproxy.habittracker.features.habits.ui.components.NumericLogDialog
import com.meatproxy.habittracker.features.habits.ui.editor.HabitEditorSheet
import com.meatproxy.habittracker.features.habits.ui.views.ClassicHeatmapView
import com.meatproxy.habittracker.features.habits.ui.views.CompactListView
import com.meatproxy.habittracker.features.habits.ui.views.MonthComparisonView
import com.meatproxy.habittracker.features.habits.ui.views.SevenDayGridView
import com.meatproxy.habittracker.features.journal.ui.JournalEntrySheet
import com.meatproxy.habittracker.features.journal.ui.JournalViewModel
import com.meatproxy.habittracker.features.journal.ui.JourneyTimelineScreen
import com.meatproxy.habittracker.features.quickadd.QuickAddSheet
import com.meatproxy.habittracker.features.settings.ui.SettingsSheet
import com.meatproxy.habittracker.features.tasks.ui.TaskEditorSheet
import com.meatproxy.habittracker.features.tasks.ui.TaskRowUiModel
import com.meatproxy.habittracker.features.tasks.ui.TasksScreen
import com.meatproxy.habittracker.features.tasks.ui.TasksViewModel
import com.meatproxy.habittracker.features.today.TodayScreen
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class StrideTab(val label: String, val icon: ImageVector) {
    TODAY("Today", Icons.Rounded.Today),
    HABITS("Habits", Icons.Rounded.GridView),
    TASKS("Tasks", Icons.Rounded.CheckCircleOutline),
    PLAN("Plan", Icons.Rounded.CalendarMonth),
    STATS("Stats", Icons.Rounded.BarChart),
}

private enum class HabitSubView(val label: String) {
    GRID("Heatmap"),
    SEVEN_DAY("7-Day"),
    LIST("List"),
    COMPARE("Compare"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShellScreen(
    initialTab: StrideTab = StrideTab.TODAY,
    openCreateInitially: Boolean = false,
    openQuickAddInitially: Boolean = false,
    habitsViewModel: HabitsViewModel = hiltViewModel(),
    tasksViewModel: TasksViewModel = hiltViewModel(),
    journalViewModel: JournalViewModel = hiltViewModel(),
    focusViewModel: com.meatproxy.habittracker.features.focus.ui.FocusViewModel = hiltViewModel(),
) {
    val uiState by habitsViewModel.uiState.collectAsStateWithLifecycle()
    val tasksState by tasksViewModel.uiState.collectAsStateWithLifecycle()
    val focusState by focusViewModel.uiState.collectAsStateWithLifecycle()
    val strideColors = StrideThemeTokens.colors

    var currentTab by remember { mutableStateOf(initialTab) }
    var habitSubView by remember { mutableStateOf(HabitSubView.GRID) }
    var detailHabitId by remember { mutableStateOf<String?>(null) }
    var showJournal by remember { mutableStateOf(false) }

    var showQuickAdd by remember { mutableStateOf(openQuickAddInitially) }
    var showCreateHabitEditor by remember { mutableStateOf(openCreateInitially) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var showCreateTaskEditor by remember { mutableStateOf(false) }
    var editingTaskRow by remember { mutableStateOf<TaskRowUiModel?>(null) }
    var numericDialogTarget by remember { mutableStateOf<Pair<HabitCardUiModel, Long>?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var journalComposerRequest by remember { mutableStateOf<Pair<String?, Long>?>(null) }
    var focusSheetTarget by remember { mutableStateOf<com.meatproxy.habittracker.features.focus.ui.FocusTarget?>(null) }

    BackHandler(enabled = detailHabitId != null || showJournal) {
        if (detailHabitId != null) {
            detailHabitId = null
        } else if (showJournal) {
            showJournal = false
        }
    }

    val dateLabel = remember(uiState.today) {
        uiState.today.format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()))
    }

    when {
        detailHabitId != null -> {
            HabitDetailScreen(
                habitId = detailHabitId!!,
                onBack = { detailHabitId = null },
                onEditHabit = { editingHabit = it },
                onOpenJournalComposer = { habit, epochDay ->
                    journalComposerRequest = habit.id to epochDay
                },
            )
        }

        else -> {
            Scaffold(
                containerColor = MaterialTheme.colorScheme.background,
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "Stride",
                                    style = MaterialTheme.typography.titleLarge,
                                )
                                Text(
                                    text = dateLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = strideColors.mutedText,
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = {
                                    focusSheetTarget = com.meatproxy.habittracker.features.focus.ui.FocusTarget()
                                },
                            ) {
                                Icon(
                                    imageVector = androidx.compose.material.icons.Icons.Rounded.Timer,
                                    contentDescription = "Focus Timer",
                                )
                            }
                            IconButton(onClick = { showSettings = true }) {
                                val availableVer = uiState.preferences.availableUpdateVersion
                                val parsedAvail = availableVer?.let {
                                    com.meatproxy.habittracker.features.updater.domain.SemanticVersion.parse(it)
                                }
                                val allowedByChannel = parsedAvail != null &&
                                    (uiState.preferences.includePreReleases || parsedAvail.preRelease == null)
                                val showUpdateBadge = availableVer != null &&
                                    allowedByChannel &&
                                    availableVer != uiState.preferences.skippedUpdateVersion &&
                                    com.meatproxy.habittracker.features.updater.domain.SemanticVersion.isNewer(
                                        availableVer,
                                        com.meatproxy.habittracker.BuildConfig.VERSION_NAME,
                                    )
                                androidx.compose.material3.BadgedBox(
                                    badge = {
                                        if (showUpdateBadge) {
                                            androidx.compose.material3.Badge(
                                                containerColor = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    },
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = if (showUpdateBadge) "Settings (update available)" else "Settings",
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background,
                        ),
                    )
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = {
                            when (currentTab) {
                                StrideTab.HABITS -> showCreateHabitEditor = true
                                else -> showQuickAdd = true
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Quick Add")
                    }
                },
                bottomBar = {
                    Column {
                        com.meatproxy.habittracker.features.focus.ui.FocusMiniBar(
                            state = focusState,
                            onExpand = {
                                focusSheetTarget = com.meatproxy.habittracker.features.focus.ui.FocusTarget(
                                    ownerType = focusState.snapshot.ownerType,
                                    ownerId = focusState.snapshot.ownerId,
                                    title = focusState.snapshot.ownerTitle,
                                    projectId = focusState.snapshot.projectId,
                                )
                            },
                            onTogglePause = focusViewModel::togglePauseResume,
                            onStopAndSave = focusViewModel::stopAndSave,
                        )
                        NavigationBar(
                            containerColor = strideColors.cardSurface,
                            tonalElevation = 0.dp,
                        ) {
                            StrideTab.entries.forEach { tab ->
                                NavigationBarItem(
                                    selected = currentTab == tab,
                                    onClick = { currentTab = tab },
                                    icon = { Icon(tab.icon, contentDescription = tab.label) },
                                    label = { Text(tab.label, style = MaterialTheme.typography.labelSmall) },
                                )
                            }
                        }
                    }
                },
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    com.meatproxy.habittracker.features.reminders.ui.NotificationPermissionBanner()
                    Box(modifier = Modifier.weight(1f)) {
                        when (currentTab) {
                            StrideTab.TODAY -> TodayScreen(
                                onOpenHabitDetail = { detailHabitId = it.id },
                                onEditTask = { editingTaskRow = it },
                                onStartFocusForHabit = { habit ->
                                    focusSheetTarget = com.meatproxy.habittracker.features.focus.ui.FocusTarget(
                                        ownerType = com.meatproxy.habittracker.core.domain.model.EntityOwnerType.HABIT,
                                        ownerId = habit.id,
                                        title = habit.name,
                                        projectId = habit.projectId,
                                        defaultMinutes = com.meatproxy.habittracker.core.domain.model.HabitTimerUnits.defaultTimerMinutesFor(habit),
                                    )
                                },
                                onStartFocusForTask = { task ->
                                    focusSheetTarget = com.meatproxy.habittracker.features.focus.ui.FocusTarget(
                                        ownerType = com.meatproxy.habittracker.core.domain.model.EntityOwnerType.TASK,
                                        ownerId = task.id,
                                        title = task.title,
                                        projectId = task.projectId,
                                        defaultMinutes = (task.durationMinutes ?: 25).coerceIn(5, 180),
                                    )
                                },
                            )

                            StrideTab.HABITS -> Column(modifier = Modifier.fillMaxSize()) {
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    items(HabitSubView.entries.size) { idx ->
                                        val sub = HabitSubView.entries[idx]
                                        FilterChip(
                                            selected = habitSubView == sub,
                                            onClick = { habitSubView = sub },
                                            label = { Text(sub.label) },
                                        )
                                    }
                                }
                                Box(modifier = Modifier.weight(1f)) {
                                    when (habitSubView) {
                                        HabitSubView.GRID -> ClassicHeatmapView(
                                            habits = uiState.habits,
                                            categories = uiState.categories,
                                            selectedCategoryId = uiState.selectedCategoryId,
                                            showYesterdayToggle = uiState.preferences.showYesterdayQuickToggle,
                                            hapticsEnabled = uiState.preferences.hapticsEnabled,
                                            onSelectCategory = habitsViewModel::selectCategory,
                                            onToggleToday = habitsViewModel::onToggleToday,
                                            onToggleYesterday = habitsViewModel::onToggleYesterday,
                                            onOpenNumericDialog = { numericDialogTarget = it to uiState.today.toEpochDay() },
                                            onEditHabit = { detailHabitId = it.id },
                                            onReorderHabits = habitsViewModel::onReorderHabits,
                                        )

                                        HabitSubView.SEVEN_DAY -> SevenDayGridView(
                                            habits = uiState.habits,
                                            categories = uiState.categories,
                                            selectedCategoryId = uiState.selectedCategoryId,
                                            today = uiState.today,
                                            hapticsEnabled = uiState.preferences.hapticsEnabled,
                                            onSelectCategory = habitsViewModel::selectCategory,
                                            onToggleDay = habitsViewModel::onToggleDay,
                                            onOpenNumericForDay = { model, day -> numericDialogTarget = model to day },
                                            onEditHabit = { detailHabitId = it.id },
                                        )

                                        HabitSubView.LIST -> CompactListView(
                                            habits = uiState.habits,
                                            categories = uiState.categories,
                                            selectedCategoryId = uiState.selectedCategoryId,
                                            hapticsEnabled = uiState.preferences.hapticsEnabled,
                                            onSelectCategory = habitsViewModel::selectCategory,
                                            onToggleToday = habitsViewModel::onToggleToday,
                                            onStepNumeric = habitsViewModel::onStepNumericToday,
                                            onOpenNumericDialog = { numericDialogTarget = it to uiState.today.toEpochDay() },
                                            onEditHabit = { detailHabitId = it.id },
                                        )

                                        HabitSubView.COMPARE -> MonthComparisonView(
                                            habits = uiState.habits,
                                            categories = uiState.categories,
                                            selectedCategoryId = uiState.selectedCategoryId,
                                            selectedMonth = uiState.selectedMonth,
                                            canGoNextMonth = uiState.selectedMonth.isBefore(YearMonth.from(uiState.today)),
                                            onSelectCategory = habitsViewModel::selectCategory,
                                            onPreviousMonth = habitsViewModel::previousMonth,
                                            onNextMonth = habitsViewModel::nextMonth,
                                            onEditHabit = { detailHabitId = it.id },
                                        )
                                    }
                                }
                            }

                            StrideTab.TASKS -> TasksScreen(
                                onEditTaskRequest = { editingTaskRow = it },
                                onStartFocusForTask = { task ->
                                    focusSheetTarget = com.meatproxy.habittracker.features.focus.ui.FocusTarget(
                                        ownerType = com.meatproxy.habittracker.core.domain.model.EntityOwnerType.TASK,
                                        ownerId = task.id,
                                        title = task.title,
                                        projectId = task.projectId,
                                        defaultMinutes = (task.durationMinutes ?: 25).coerceIn(5, 180),
                                    )
                                },
                                viewModel = tasksViewModel,
                            )

                            StrideTab.PLAN -> com.meatproxy.habittracker.features.planner.ui.PlannerScreen(
                                onStartFocus = { target -> focusSheetTarget = target },
                            )

                            StrideTab.STATS -> if (showJournal) {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    androidx.compose.material3.TextButton(
                                        onClick = { showJournal = false },
                                        modifier = Modifier.padding(horizontal = 8.dp),
                                    ) {
                                        Text("← Back to Stats")
                                    }
                                    JourneyTimelineScreen(
                                        onOpenComposer = {
                                            journalComposerRequest = null to uiState.today.toEpochDay()
                                        },
                                        viewModel = journalViewModel,
                                    )
                                }
                            } else {
                                com.meatproxy.habittracker.features.stats.StatsScreen(
                                    onOpenHabitDetail = { detailHabitId = it },
                                    onOpenJournal = { showJournal = true },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    focusSheetTarget?.let { target ->
        com.meatproxy.habittracker.features.focus.ui.FocusTimerSheet(
            state = focusState,
            pendingTarget = target,
            onStart = focusViewModel::start,
            onTogglePause = focusViewModel::togglePauseResume,
            onStopAndSave = focusViewModel::stopAndSave,
            onDiscard = focusViewModel::discard,
            onDismiss = { focusSheetTarget = null },
        )
    }

    if (showQuickAdd) {
        QuickAddSheet(
            today = uiState.today,
            onSubmitParsedTask = tasksViewModel::createFromQuickAdd,
            onOpenNewHabitEditor = { showCreateHabitEditor = true },
            onOpenFullTaskEditor = { showCreateTaskEditor = true },
            onDismiss = { showQuickAdd = false },
        )
    }

    if (showCreateHabitEditor || editingHabit != null) {
        val target = editingHabit
        val existingCatIds = target?.let { habit ->
            uiState.habits.firstOrNull { it.habit.id == habit.id }?.categoryIds
        }.orEmpty()
        val existingChecklist = target?.let { uiState.checklistByHabit[it.id] }.orEmpty()

        val editorPhaseContext = com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext(
            defaultPreset = uiState.preferences.colorPhasePreset,
            themeAccentHex = uiState.preferences.themeMode.resolvedThemeAccentHex(
                systemDark = androidx.compose.foundation.isSystemInDarkTheme(),
            ),
            applyToAtLeast = uiState.preferences.applyColorPhaseToAtLeast,
            isDark = uiState.preferences.themeMode.resolvedIsDark(
                systemDark = androidx.compose.foundation.isSystemInDarkTheme(),
            ),
        )

        HabitEditorSheet(
            existingHabit = target,
            existingCategoryIds = existingCatIds,
            existingChecklistItems = existingChecklist,
            allCategories = uiState.categories,
            today = uiState.today,
            agendaTimePresets = uiState.preferences.agendaTimePresets,
            colorPhaseContext = editorPhaseContext,
            onSave = { habit, cats, checklist, conversionMode ->
                habitsViewModel.onSaveHabit(habit, cats, checklist, conversionMode)
                if (conversionMode == com.meatproxy.habittracker.core.domain.engine.TypeConversionMode.ARCHIVE_AND_CREATE_NEW &&
                    detailHabitId == habit.id
                ) {
                    detailHabitId = null
                }
            },
            onArchiveToggle = {
                habitsViewModel.onSetArchived(it.id, !it.isArchived)
                if (detailHabitId == it.id && !it.isArchived) detailHabitId = null
            },
            onDelete = {
                habitsViewModel.onDeleteHabit(it)
                if (detailHabitId == it.id) detailHabitId = null
            },
            onCreateCategory = { habitsViewModel.onCreateCategory(it) },
            onDismiss = {
                showCreateHabitEditor = false
                editingHabit = null
            },
        )
    }

    if (showCreateTaskEditor || editingTaskRow != null) {
        TaskEditorSheet(
            existingTask = editingTaskRow?.task,
            existingTagIds = editingTaskRow?.tagIds.orEmpty(),
            existingSubItems = editingTaskRow?.subItems.orEmpty(),
            tags = tasksState.tags,
            today = uiState.today,
            agendaTimePresets = uiState.preferences.agendaTimePresets,
            onSave = tasksViewModel::saveTask,
            onArchiveToggle = { tasksViewModel.setTaskArchived(it.id, !it.isArchived) },
            onDelete = tasksViewModel::deleteTask,
            onCreateTag = { tasksViewModel.createTag(it) },
            onDismiss = {
                showCreateTaskEditor = false
                editingTaskRow = null
            },
        )
    }

    numericDialogTarget?.let { (target, epochDay) ->
        val existingVal = target.valuesByEpochDay[epochDay]
        NumericLogDialog(
            habit = target.habit,
            currentValue = existingVal ?: if (epochDay == uiState.today.toEpochDay()) target.todayValue else 0.0,
            hasExistingLog = existingVal != null || (epochDay == uiState.today.toEpochDay() && target.isTodayLogged),
            colorPhaseContext = target.colorPhaseContext,
            onConfirmValue = { value -> habitsViewModel.onSetNumericValue(target.habit, value, epochDay) },
            onClearValue = { habitsViewModel.onClearNumericValue(target.habit, epochDay) },
            onDismiss = { numericDialogTarget = null },
        )
    }

    journalComposerRequest?.let { (preselectedHabitId, epochDay) ->
        JournalEntrySheet(
            habits = uiState.habits.map { it.habit },
            preselectedHabitId = preselectedHabitId,
            epochDay = epochDay,
            onSave = { habitId, day, note, mood, uris ->
                journalViewModel.createEntry(habitId, day, note, mood, uris)
            },
            onDismiss = { journalComposerRequest = null },
        )
    }

    if (showSettings) {
        SettingsSheet(
            preferences = uiState.preferences,
            today = uiState.today,
            archivedHabits = uiState.archivedHabits,
            onThemeModeChange = habitsViewModel::onUpdateThemeMode,
            onDisplayDensityChange = habitsViewModel::onUpdateDisplayDensity,
            onFirstDayOfWeekChange = habitsViewModel::onUpdateFirstDayOfWeek,
            onDayRolloverHourChange = habitsViewModel::onUpdateDayRolloverHour,
            onAgendaTimePresetsChange = habitsViewModel::onUpdateAgendaTimePresets,
            onColorPhasePresetChange = habitsViewModel::onUpdateColorPhasePreset,
            onApplyColorPhaseToAtLeastChange = habitsViewModel::onUpdateApplyColorPhaseToAtLeast,
            onYesterdayToggleChange = habitsViewModel::onUpdateYesterdayToggle,
            onAutoCollapseCompletedChange = habitsViewModel::onUpdateAutoCollapseCompleted,
            onHapticsChange = habitsViewModel::onUpdateHaptics,
            onUnarchiveHabit = { habitsViewModel.onSetArchived(it, false) },
            onDismiss = { showSettings = false },
        )
    }
}
