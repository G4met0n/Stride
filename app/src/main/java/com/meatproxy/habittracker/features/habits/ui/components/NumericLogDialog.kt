package com.meatproxy.habittracker.features.habits.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.domain.model.Habit

@Composable
fun NumericLogDialog(
    habit: Habit,
    currentValue: Double,
    isFreeDay: Boolean,
    onConfirmValue: (Double) -> Unit,
    onToggleFreeDay: () -> Unit,
    onDismiss: () -> Unit,
) {
    var inputText by remember(currentValue) {
        mutableStateOf(
            if (currentValue <= 0.0) ""
            else if (currentValue % 1.0 == 0.0) currentValue.toInt().toString()
            else currentValue.toString(),
        )
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(habit.name) },
        text = {
            Column {
                Text(
                    text = "Target: ${formatNumber(habit.targetValue)} ${habit.unit}".trim(),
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
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        onClick = {
                            onToggleFreeDay()
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (isFreeDay) "Clear Rest Day" else "Mark Rest Day")
                    }
                    if (currentValue > 0.0) {
                        OutlinedButton(
                            onClick = {
                                onConfirmValue(0.0)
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
                    val parsed = inputText.toDoubleOrNull() ?: 0.0
                    onConfirmValue(parsed)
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
