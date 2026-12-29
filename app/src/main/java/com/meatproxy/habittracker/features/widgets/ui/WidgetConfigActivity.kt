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

        val initialConfig = WidgetConfigStore.load(this, appWidgetId)

        setContent {
            var habits by remember { mutableStateOf<List<Habit>>(emptyList()) }
            var selectedHabitId by remember { mutableStateOf(initialConfig.habitId) }
            var themeMode by remember { mutableStateOf(initialConfig.themeMode) }
            var showDescription by remember { mutableStateOf(initialConfig.showDescription) }
            var showIndicator by remember { mutableStateOf(initialConfig.showCompletionIndicator) }
            val scope = rememberCoroutineScope()

            LaunchedEffect(Unit) {
                habits = habitRepository.observeActiveHabits().first()
                if (selectedHabitId == null) {
                    selectedHabitId = habits.firstOrNull()?.id
                }
            }

            StrideTheme(themeMode = themeMode) {
                WidgetConfigContent(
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
                                habitId = selectedHabitId,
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
    Scaffold(
        topBar = { TopAppBar(title = { Text("Configure Widget") }) },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(18.dp),
        ) {
            if (habits.isNotEmpty()) {
                Text("Select Habit (Single-Habit Widgets)", style = MaterialTheme.typography.titleMedium)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    habits.forEach { habit ->
                        FilterChip(
                            selected = selectedHabitId == habit.id,
                            onClick = { onSelectHabit(habit.id) },
                            label = { Text(habit.name) },
                        )
                    }
                }
            }

            Text("Widget Theme", style = MaterialTheme.typography.titleMedium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(
                    ThemeMode.SYSTEM to "System",
                    ThemeMode.LIGHT to "Light",
                    ThemeMode.DARK to "Dark",
                    ThemeMode.OLED_BLACK to "Pure Black OLED",
                ).forEach { (mode, label) ->
                    FilterChip(
                        selected = themeMode == mode,
                        onClick = { onThemeModeChange(mode) },
                        label = { Text(label) },
                    )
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

            Button(
                onClick = onSave,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
            ) {
                Text("Save Widget")
            }
        }
    }
}
