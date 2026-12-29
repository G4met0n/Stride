package com.meatproxy.habittracker.features.habits.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.domain.engine.ColorPhaseContext
import com.meatproxy.habittracker.core.domain.engine.ColorPhaseEngine
import com.meatproxy.habittracker.core.domain.model.Habit
import com.meatproxy.habittracker.core.domain.model.HabitType
import com.meatproxy.habittracker.core.domain.model.TargetMode

@Composable
fun NumericLogDialog(
    habit: Habit,
    currentValue: Double,
    hasExistingLog: Boolean = currentValue > 0.0,
    colorPhaseContext: ColorPhaseContext = ColorPhaseContext(),
    onConfirmValue: (Double) -> Unit,
    onClearValue: (() -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    val allowZero = habit.type.isNumeric && habit.targetMode == TargetMode.AT_MOST
    var inputText by remember(currentValue, hasExistingLog) {
        mutableStateOf(
            when {
                !hasExistingLog -> ""
                currentValue % 1.0 == 0.0 -> currentValue.toInt().toString()
                else -> currentValue.toString()
            },
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(habit.name) },
        text = {
            Column {
                val headerText = when {
                    habit.type == HabitType.QUIT && habit.dailyCap != null ->
                        "Daily Cap: ${formatNumber(habit.dailyCap)} ${habit.unit}".trim()
                    habit.targetMode == TargetMode.AT_MOST ->
                        "Limit: ≤ ${formatNumber(habit.targetValue)} ${habit.unit} (less is better)".trim()
                    habit.targetMode == TargetMode.IDEAL_RANGE ->
                        "Ideal: ${formatNumber(habit.targetValue)} ± ${formatNumber(habit.idealTolerance)} ${habit.unit}".trim()
                    else -> {
                        val base = "Target: ≥ ${formatNumber(habit.targetValue)} ${habit.unit}".trim()
                        val stretch = habit.stretchValue
                        if (stretch != null && stretch > habit.targetValue) {
                            "$base · Stretch: ${formatNumber(stretch)} ${habit.unit}".trim()
                        } else {
                            base
                        }
                    }
                }
                Text(
                    text = headerText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Spacer(Modifier.height(12.dp))
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { text ->
                        if (text.isEmpty() || text.matches(Regex("^\\d*\\.?\\d*$"))) {
                            inputText = text
                        }
                    },
                    label = { Text("Logged ${habit.unit.ifBlank { "value" }}") },
                    placeholder = {
                        if (allowZero) Text("Enter 0 for none")
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                val previewValue = inputText.toDoubleOrNull()
                if (previewValue != null && habit.type.isNumeric && (allowZero || previewValue > 0.0)) {
                    val feedback = ColorPhaseEngine.evaluateFeedback(habit, previewValue)
                    val previewColorHex = ColorPhaseEngine.resolveColorHex(habit, previewValue, colorPhaseContext)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        if (previewColorHex != null) {
                            Box(
                                modifier = Modifier
                                    .size(12.dp)
                                    .clip(CircleShape)
                                    .background(Color(previewColorHex)),
                            )
                        }
                        Text(
                            text = feedback.label,
                            style = MaterialTheme.typography.labelMedium,
                            color = previewColorHex?.let { Color(it) } ?: MaterialTheme.colorScheme.primary,
                        )
                    }
                }

                if (hasExistingLog || currentValue > 0.0) {
                    Spacer(Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (onClearValue != null) {
                                    onClearValue()
                                } else {
                                    onConfirmValue(-1.0)
                                }
                                onDismiss()
                            },
                        ) {
                            Text("Clear")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsed = inputText.toDoubleOrNull()
                    if (parsed == null) {
                        if (onClearValue != null) onClearValue() else onConfirmValue(-1.0)
                    } else {
                        onConfirmValue(parsed)
                    }
                    onDismiss()
                },
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        },
    )
}

internal fun formatNumber(value: Double): String =
    if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)
