package com.meatproxy.habittracker.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.EventNote
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CalendarViewMonth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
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
import com.meatproxy.habittracker.features.analytics.ui.HabitScoreScreen
import com.meatproxy.habittracker.features.habits.ui.HabitCardUiModel
import com.meatproxy.habittracker.features.habits.ui.HabitsViewModel
import com.meatproxy.habittracker.features.habits.ui.components.NumericLogDialog
import com.meatproxy.habittracker.features.habits.ui.editor.HabitEditorSheet
import com.meatproxy.habittracker.features.habits.ui.views.ClassicHeatmapView
import com.meatproxy.habittracker.features.habits.ui.views.CompactListView
import com.meatproxy.habittracker.features.habits.ui.views.MonthComparisonView
import com.meatproxy.habittracker.features.journal.ui.JournalEntrySheet
import com.meatproxy.habittracker.features.journal.ui.JournalViewModel
import com.meatproxy.habittracker.features.journal.ui.JourneyTimelineScreen
import com.meatproxy.habittracker.features.settings.ui.SettingsSheet
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

enum class StrideTab(val label: String, val icon: ImageVector) {
    HEATMAP("Grid", Icons.Rounded.GridView),
    COMPACT("List", Icons.AutoMirrored.Rounded.ViewList),
    COMPARE("Compare", Icons.Rounded.CalendarViewMonth),
    AGENDA("Agenda", Icons.AutoMirrored.Rounded.EventNote),
    TIMELINE("Journey", Icons.Rounded.AutoStories),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainShellScreen(
    initialTab: StrideTab = StrideTab.HEATMAP,
    openCreateInitially: Boolean = false,
    habitsViewModel: HabitsViewModel = hiltViewModel(),
    journalViewModel: JournalViewModel = hiltViewModel(),
) {
    val uiState by habitsViewModel.uiState.collectAsStateWithLifecycle()
    val strideColors = StrideThemeTokens.colors

    var currentTab by remember { mutableStateOf(initialTab) }
    var detailHabitId by remember { mutableStateOf<String?>(null) }
    var showHabitScore by remember { mutableStateOf(false) }

    var showCreateEditor by remember { mutableStateOf(openCreateInitially) }
    var editingHabit by remember { mutableStateOf<Habit?>(null) }
    var numericDialogTarget by remember { mutableStateOf<HabitCardUiModel?>(null) }
    var showSettings by remember { mutableStateOf(false) }
    var journalComposerRequest by remember { mutableStateOf<Pair<String?, Long>?>(null) }

    BackHandler(enabled = detailHabitId != null || showHabitScore) {
        if (detailHabitId != null) {
            detailHabitId = null
        } else if (showHabitScore) {
            showHabitScore = false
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

        showHabitScore -> {
            HabitScoreScreen(
                onBack = { showHabitScore = false },
                onOpenHabitDetail = { id ->
                    detailHabitId = id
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
                            IconButton(onClick = { showHabitScore = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = "Habit Score & Insights",
                                )
                            }
                            IconButton(onClick = { showSettings = true }) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Settings",
                                )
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
                            if (currentTab == StrideTab.TIMELINE && uiState.habits.isNotEmpty()) {
                                journalComposerRequest = null to uiState.today.toEpochDay()
                            } else {
                                showCreateEditor = true
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add")
                    }
                },
                bottomBar = {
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
                        StrideTab.HEATMAP -> ClassicHeatmapView(
                            habits = uiState.habits,
                            categories = uiState.categories,
                            selectedCategoryId = uiState.selectedCategoryId,
                            showYesterdayToggle = uiState.preferences.showYesterdayQuickToggle,
                            hapticsEnabled = uiState.preferences.hapticsEnabled,
                            onSelectCategory = habitsViewModel::selectCategory,
                            onToggleToday = habitsViewModel::onToggleToday,
                            onToggleYesterday = habitsViewModel::onToggleYesterday,
                            onOpenNumericDialog = { numericDialogTarget = it },
                            onEditHabit = { detailHabitId = it.id },
                            onReorderHabits = habitsViewModel::onReorderHabits,
                        )

                        StrideTab.COMPACT -> CompactListView(
                            habits = uiState.habits,
                            categories = uiState.categories,
                            selectedCategoryId = uiState.selectedCategoryId,
                            hapticsEnabled = uiState.preferences.hapticsEnabled,
                            onSelectCategory = habitsViewModel::selectCategory,
                            onToggleToday = habitsViewModel::onToggleToday,
                            onOpenNumericDialog = { numericDialogTarget = it },
                            onEditHabit = { detailHabitId = it.id },
                        )

                        StrideTab.COMPARE -> MonthComparisonView(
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

                        StrideTab.AGENDA -> AgendaScreen(
                            onOpenJournalComposer = { habit, epochDay ->
                                journalComposerRequest = habit.id to epochDay
                            },
                            onEditHabit = { detailHabitId = it.id },
                        )

                        StrideTab.TIMELINE -> JourneyTimelineScreen(
                            onOpenComposer = {
                                journalComposerRequest = null to uiState.today.toEpochDay()
                            },
                            viewModel = journalViewModel,
                        )
                    }
                    }
                }
            }
        }
    }

    if (showCreateEditor || editingHabit != null) {
        val target = editingHabit
        val existingCatIds = target?.let { habit ->
            uiState.habits.firstOrNull { it.habit.id == habit.id }?.categoryIds
        }.orEmpty()
        val existingChecklist = target?.let { uiState.checklistByHabit[it.id] }.orEmpty()

        HabitEditorSheet(
            existingHabit = target,
            existingCategoryIds = existingCatIds,
            existingChecklistItems = existingChecklist,
            allCategories = uiState.categories,
            today = uiState.today,
            onSave = habitsViewModel::onSaveHabit,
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
                showCreateEditor = false
                editingHabit = null
            },
        )
    }

    numericDialogTarget?.let { target ->
        NumericLogDialog(
            habit = target.habit,
            currentValue = target.todayValue,
            isFreeDay = target.isTodayFreeDay,
            onConfirmValue = { value -> habitsViewModel.onSetNumericValue(target.habit, value) },
            onToggleFreeDay = { habitsViewModel.onToggleFreeDay(target.habit) },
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
            archivedHabits = uiState.archivedHabits,
            onThemeModeChange = habitsViewModel::onUpdateThemeMode,
            onFirstDayOfWeekChange = habitsViewModel::onUpdateFirstDayOfWeek,
            onYesterdayToggleChange = habitsViewModel::onUpdateYesterdayToggle,
            onHapticsChange = habitsViewModel::onUpdateHaptics,
            onUnarchiveHabit = { habitsViewModel.onSetArchived(it, false) },
            onDismiss = { showSettings = false },
        )
    }
}
