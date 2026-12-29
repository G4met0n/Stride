package com.meatproxy.habittracker.features.widgets.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.database.dao.HabitCompletionDao
import com.meatproxy.habittracker.core.datastore.UserPreferences
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.designsystem.components.HabitIconBadge
import com.meatproxy.habittracker.core.designsystem.palette.HabitColorPalette
import com.meatproxy.habittracker.core.designsystem.theme.StrideTheme
import com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine
import com.meatproxy.habittracker.core.domain.model.CompletionStatus
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.TargetMode
import com.meatproxy.habittracker.core.domain.time.DateProvider
import com.meatproxy.habittracker.features.habits.data.HabitRepository
import com.meatproxy.habittracker.features.habits.ui.components.formatNumber
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import javax.inject.Inject

/**
 * Lightweight translucent dialog Activity launched directly from Home Screen Widgets
 * when tapping the complete button on a Counted, Measurable, or Quit habit.
 * Prompts for the exact value (with live Ideal-Range color preview) without opening the full app.
 */
@AndroidEntryPoint
class WidgetQuickLogActivity : ComponentActivity() {

    @Inject lateinit var habitRepository: HabitRepository
    @Inject lateinit var completionDao: HabitCompletionDao
    @Inject lateinit var userPreferencesRepository: UserPreferencesRepository
    @Inject lateinit var dateProvider: DateProvider

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val habitId = intent?.getStringExtra(EXTRA_HABIT_ID)
        if (habitId.isNullOrBlank()) {
            finish()
            return
        }

        setContent {
            val prefs by userPreferencesRepository.preferences.collectAsState(initial = UserPreferences())
            val scope = rememberCoroutineScope()

            var habit by remember { mutableStateOf<Habit?>(null) }
            var currentValue by remember { mutableStateOf(0.0) }
            var currentStatus by remember { mutableStateOf<CompletionStatus?>(null) }
            var loaded by remember { mutableStateOf(false) }

            val todayEpoch = remember { dateProvider.today().toEpochDay() }

            LaunchedEffect(habitId) {
                val h = habitRepository.getHabitById(habitId)
                if (h == null) {
                    finish()
                    return@LaunchedEffect
                }
                val comp = completionDao.getCompletion(habitId, todayEpoch)
                habit = h
                currentValue = comp?.value ?: 0.0
                currentStatus = comp?.status
                loaded = true
            }

            if (!loaded || habit == null) return@setContent
            val h = habit!!
            val accent = HabitColorPalette.fromKey(h.colorKey)

            StrideTheme(themeMode = prefs.themeMode) {
                var inputText by remember(currentValue) {
                    mutableStateOf(
                        if (currentValue <= 0.0) ""
                        else if (currentValue % 1.0 == 0.0) currentValue.toInt().toString()
                        else currentValue.toString(),
                    )
                }

                AlertDialog(
                    onDismissRequest = { finish() },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            HabitIconBadge(
                                iconType = h.iconType,
                                iconValue = h.iconValue,
                                accentColor = accent.primary,
                                size = 34.dp,
                                cornerRadius = 10.dp,
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(h.name, style = MaterialTheme.typography.titleLarge)
                        }
                    },
                    text = {
                        if (h.type == HabitType.QUIT && h.dailyCap == null) {
                            val isRelapsed = currentStatus == CompletionStatus.RELAPSE
                            Text(
                                text = if (isRelapsed) {
                                    "You logged a relapse today. Tap below to clear it and mark today clean."
                                } else {
                                    "Today is currently clean. Log a relapse for today?"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        } else {
                            val parsedPreview = inputText.toDoubleOrNull()
                            val allowZero = h.type.isNumeric && h.targetMode == TargetMode.AT_MOST
                            val phaseHex = if (parsedPreview != null && h.type.isNumeric && (allowZero || parsedPreview > 0.0)) {
                                ColorPhaseEngine.resolveColorHex(h, parsedPreview)
                            } else {
                                null
                            }
                            val feedback = if (parsedPreview != null && h.type.isNumeric && (allowZero || parsedPreview > 0.0)) {
                                ColorPhaseEngine.evaluateFeedback(h, parsedPreview)
                            } else {
                                null
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val targetLabel = when {
                                        h.type == HabitType.QUIT && h.dailyCap != null ->
                                            "Daily Cap: ${formatNumber(h.dailyCap)} ${h.unit}".trim()
                                        h.targetMode == TargetMode.AT_MOST ->
                                            "Limit: ≤ ${formatNumber(h.targetValue)} ${h.unit}".trim()
                                        h.targetMode == TargetMode.IDEAL_RANGE ->
                                            "Ideal: ${formatNumber(h.targetValue)} ± ${formatNumber(h.idealTolerance)} ${h.unit}".trim()
                                        else ->
                                            "Target: ${formatNumber(h.targetValue)} ${h.unit}".trim()
                                    }
                                    Text(
                                        text = if (feedback != null && h.targetMode != TargetMode.AT_LEAST) {
                                            "$targetLabel · ${feedback.label}"
                                        } else {
                                            targetLabel
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    if (phaseHex != null) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color(phaseHex)),
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    if (!h.requireExactInput) {
                                        OutlinedButton(
                                            onClick = {
                                                val next = ((inputText.toDoubleOrNull() ?: 0.0) - 1.0).coerceAtLeast(0.0)
                                                inputText = if (next == 0.0) "" else formatNumber(next)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                        ) { Text("-1") }
                                    }

                                    OutlinedTextField(
                                        value = inputText,
                                        onValueChange = { txt ->
                                            if (txt.isEmpty() || txt.matches(Regex("^\\d*\\.?\\d*$"))) {
                                                inputText = txt
                                            }
                                        },
                                        label = { Text(h.unit.ifBlank { "Value" }) },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                                        shape = RoundedCornerShape(12.dp),
                                        modifier = Modifier.weight(1f),
                                    )

                                    if (!h.requireExactInput) {
                                        OutlinedButton(
                                            onClick = {
                                                val next = (inputText.toDoubleOrNull() ?: 0.0) + 1.0
                                                inputText = formatNumber(next)
                                            },
                                            shape = RoundedCornerShape(10.dp),
                                        ) { Text("+1") }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    val quickValue = if (h.type == HabitType.QUIT && h.dailyCap != null) h.dailyCap else h.targetValue
                                    OutlinedButton(
                                        onClick = {
                                            scope.launch {
                                                habitRepository.setNumericValue(h, todayEpoch, quickValue)
                                                finish()
                                            }
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(10.dp),
                                    ) {
                                        Text("Set ${formatNumber(quickValue)}")
                                    }
                                }
                            }
                        }
                    },
                    confirmButton = {
                        if (h.type == HabitType.QUIT && h.dailyCap == null) {
                            val isRelapsed = currentStatus == CompletionStatus.RELAPSE
                            Button(
                                onClick = {
                                    scope.launch {
                                        habitRepository.toggleOrIncrement(h, todayEpoch)
                                        finish()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (isRelapsed) accent.primary else MaterialTheme.colorScheme.error,
                                ),
                            ) {
                                Text(if (isRelapsed) "Mark Clean" else "Log Relapse", color = Color.White)
                            }
                        } else {
                            Button(
                                onClick = {
                                    val parsed = inputText.toDoubleOrNull() ?: 0.0
                                    scope.launch {
                                        habitRepository.setNumericValue(h, todayEpoch, parsed)
                                        finish()
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = accent.primary),
                            ) {
                                Text("Save", color = Color.White)
                            }
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { finish() }) { Text("Cancel") }
                    },
                )
            }
        }
    }

    companion object {
        const val EXTRA_HABIT_ID = "extra_widget_habit_id"
    }
}
