package com.meatproxy.habittracker.features.widgets.ui

import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.designsystem.theme.StrideTheme
import com.meatproxy.habittracker.core.designsystem.theme.ThemeMode
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.widgets.action.WidgetUpdateHelper
import com.meatproxy.habittracker.features.widgets.data.WidgetConfig
import com.meatproxy.habittracker.features.widgets.data.WidgetConfigStore
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Reconfigurable widget settings activity allowing independent per-widget Theme override
 * (System / Light / Dark / Pure Black OLED), habit selection, and description/indicator toggles.
 */
@AndroidEntryPoint
class WidgetConfigActivity : ComponentActivity() {

    @Inject lateinit var habitRepository: HabitRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val appWidgetId = intent?.extras?.getInt(
            AppWidgetManager.EXTRA_APPWIDGET_ID,
            AppWidgetManager.INVALID_APPWIDGET_ID,
        ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

        setResult(RESULT_CANCELED)
        if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
            finish()
            return
        }

        val providerClassName = AppWidgetManager.getInstance(this)
            .getAppWidgetInfo(appWidgetId)
            ?.provider
            ?.className
        val isSingleHabitWidget = providerClassName == SmallHabitWidgetReceiver::class.java.name ||
            providerClassName == MediumHabitWidgetReceiver::class.java.name
        val screenTitle = when (providerClassName) {
            SmallHabitWidgetReceiver::class.java.name,
            MediumHabitWidgetReceiver::class.java.name,
            -> "Configure Habit Widget"
            MultiHabitWidgetReceiver::class.java.name -> "Configure Today's Habits"
            TodayTasksWidgetReceiver::class.java.name -> "Configure Today's Tasks"
            CombinedAgendaWidgetReceiver::class.java.name -> "Configure Combined Agenda"
            else -> "Configure Widget"
        }

        val initialConfig = WidgetConfigStore.load(this, appWidgetId)

        setContent {
            var habits by remember { mutableStateOf<List<Habit>>(emptyList()) }
            var selectedHabitId by remember {
                mutableStateOf(if (isSingleHabitWidget) initialConfig.habitId else null)
            }
            var themeMode by remember { mutableStateOf(initialConfig.themeMode) }
            var showDescription by remember { mutableStateOf(initialConfig.showDescription) }
            var showIndicator by remember { mutableStateOf(initialConfig.showCompletionIndicator) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(isSingleHabitWidget) {
                if (isSingleHabitWidget) {
                    habits = habitRepository.observeActiveHabits().first()
                    if (selectedHabitId == null) {
                        selectedHabitId = habits.firstOrNull()?.id
                    }
                }
            }

            StrideTheme(themeMode = themeMode) {
                WidgetConfigContent(
                    title = screenTitle,
                    showHabitPicker = isSingleHabitWidget,
                    habits = habits,
                    selectedHabitId = selectedHabitId,
                    themeMode = themeMode,
                    showDescription = showDescription,
                    showIndicator = showIndicator,
                    onSelectHabit = { selectedHabitId = it },
                    onThemeModeChange = { themeMode = it },
                    onShowDescriptionChange = { showDescription = it },
                    onShowIndicatorChange = { showIndicator = it },
                    onSave = {
                        WidgetConfigStore.save(
                            context = this@WidgetConfigActivity,
                            appWidgetId = appWidgetId,
                            config = WidgetConfig(
                                habitId = if (isSingleHabitWidget) selectedHabitId else null,
                                themeMode = themeMode,
                                showDescription = showDescription,
                                showCompletionIndicator = showIndicator,
                            ),
                        )
                        scope.launch {
                            WidgetUpdateHelper.refreshAllWidgets(this@WidgetConfigActivity)
                            val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
                            setResult(RESULT_OK, result)
                            finish()
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun WidgetConfigContent(
    title: String,
    showHabitPicker: Boolean,
    habits: List<Habit>,
    selectedHabitId: String?,
    themeMode: ThemeMode,
    showDescription: Boolean,
    showIndicator: Boolean,
    onSelectHabit: (String) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onShowDescriptionChange: (Boolean) -> Unit,
    onShowIndicatorChange: (Boolean) -> Unit,
    onSave: () -> Unit,
) {
    var expandAllHabits by remember { mutableStateOf(false) }
    var expandThemes by remember { mutableStateOf(false) }

    Scaffold(
        topBar = { TopAppBar(title = { Text(title) }) },
        bottomBar = {
            androidx.compose.material3.Surface(
                tonalElevation = 3.dp,
                shadowElevation = 4.dp,
            ) {
                Button(
                    onClick = onSave,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text("Save Widget")
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (showHabitPicker && habits.isNotEmpty()) {
                val orderedHabits = remember(habits, selectedHabitId) {
                    habits.sortedByDescending { it.id == selectedHabitId }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Select Habit (${habits.size})", style = MaterialTheme.typography.titleMedium)
                    if (habits.size > 6) {
                        androidx.compose.material3.TextButton(onClick = { expandAllHabits = !expandAllHabits }) {
                            Text(if (expandAllHabits) "Compact" else "Show all")
                        }
                    }
                }
                if (expandAllHabits) {
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        orderedHabits.forEach { habit ->
                            FilterChip(
                                selected = selectedHabitId == habit.id,
                                onClick = { onSelectHabit(habit.id) },
                                label = { Text(habit.name, maxLines = 1) },
                            )
                        }
                    }
                } else {
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(orderedHabits.size, key = { orderedHabits[it].id }) { idx ->
                            val habit = orderedHabits[idx]
                            FilterChip(
                                selected = selectedHabitId == habit.id,
                                onClick = { onSelectHabit(habit.id) },
                                label = { Text(habit.name, maxLines = 1) },
                            )
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val activeThemeLabel = if (themeMode == ThemeMode.SYSTEM) "Follow App Theme" else themeMode.displayName
                    Text("Widget Theme · $activeThemeLabel", style = MaterialTheme.typography.titleMedium)
                    androidx.compose.material3.TextButton(onClick = { expandThemes = !expandThemes }) {
                        Text(if (expandThemes) "Collapse" else "All (${ThemeMode.entries.size})")
                    }
                }
                if (expandThemes) {
                    FilterChip(
                        selected = themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                        label = { Text("Follow App Theme") },
                    )
                    Text("Light", style = MaterialTheme.typography.labelSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ThemeMode.lightThemes.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.displayName) },
                            )
                        }
                    }
                    Text("Dark", style = MaterialTheme.typography.labelSmall)
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        ThemeMode.darkThemes.forEach { mode ->
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(mode.displayName) },
                            )
                        }
                    }
                } else {
                    val orderedThemes = remember(themeMode) {
                        listOf(ThemeMode.SYSTEM) + ThemeMode.lightThemes + ThemeMode.darkThemes
                    }
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(orderedThemes.size, key = { orderedThemes[it].name }) { idx ->
                            val mode = orderedThemes[idx]
                            val label = if (mode == ThemeMode.SYSTEM) "Follow App Theme" else mode.displayName
                            FilterChip(
                                selected = themeMode == mode,
                                onClick = { onThemeModeChange(mode) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Show Description / Details", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = showDescription, onCheckedChange = onShowDescriptionChange)
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Show Tap-to-Complete Button", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = showIndicator, onCheckedChange = onShowIndicatorChange)
            }

            Spacer(Modifier.height(12.dp))
        }
    }
}
