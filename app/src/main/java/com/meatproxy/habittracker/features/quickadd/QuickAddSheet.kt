package com.meatproxy.habittracker.features.quickadd

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.TaskPriority
import com.meatproxy.habittracker.features.tasks.domain.ParsedQuickAdd
import com.meatproxy.habittracker.features.tasks.domain.QuickAddParser
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/**
 * Global Quick-Add sheet with live inline parsing (#project, @tag, !1..4, tomorrow 5pm, in 3d)
 * plus a one-tap switch to open the full Habit editor.
 */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickAddSheet(
    today: LocalDate,
    onSubmitParsedTask: (ParsedQuickAdd) -> Unit,
    onOpenNewHabitEditor: () -> Unit,
    onOpenFullTaskEditor: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strideColors = StrideThemeTokens.colors
    val dateFormatter = remember { DateTimeFormatter.ofPattern("EEE, MMM d", Locale.getDefault()) }

    var input by remember { mutableStateOf("") }
    val parsed = remember(input, today) { QuickAddParser.parse(input, today) }

    fun submit() {
        if (parsed.title.isNotBlank()) {
            onSubmitParsedTask(parsed)
            onDismiss()
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text("Quick Add", style = MaterialTheme.typography.titleLarge)
            Text(
                text = "Type a task with #tag, !1–!4, today/tomorrow, or 5pm",
                style = MaterialTheme.typography.bodySmall,
                color = strideColors.mutedText,
            )

            OutlinedTextField(
                value = input,
                onValueChange = { input = it },
                placeholder = { Text("e.g. Pay rent #home !1 tomorrow 5pm") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { submit() }),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth(),
            )

            // Live parsed preview chips
            if (input.isNotBlank()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    if (parsed.priority != TaskPriority.P4) {
                        AssistChip(onClick = {}, label = { Text(parsed.priority.label) })
                    }
                    parsed.dueDate?.let { d ->
                        val label = when (d) {
                            today -> "Today"
                            today.plusDays(1) -> "Tomorrow"
                            else -> d.format(dateFormatter)
                        }
                        val timeSuffix = parsed.dueMinutesOfDay?.let { mins ->
                            " %02d:%02d".format(mins / 60, mins % 60)
                        }.orEmpty()
                        AssistChip(onClick = {}, label = { Text(label + timeSuffix) })
                    }
                    parsed.tagNames.forEach { tag ->
                        AssistChip(onClick = {}, label = { Text("#$tag") })
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenNewHabitEditor()
                    },
                    shape = RoundedCornerShape(12.dp),
                ) { Text("+ Habit") }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenFullTaskEditor()
                    },
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Full Task") }

                Spacer(Modifier.weight(1f))

                Button(
                    enabled = input.isNotBlank(),
                    onClick = { submit() },
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Add Task") }
            }
            Spacer(Modifier.height(4.dp))
        }
    }
}
