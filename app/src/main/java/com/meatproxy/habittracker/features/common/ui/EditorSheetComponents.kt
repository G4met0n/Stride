package com.meatproxy.habittracker.features.common.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val SaveGreenContainer = Color(0xFF10B981)
private val SaveIdleDarkGrey = Color(0xFF3F3F46)
private val SaveIdleText = Color(0xFFD4D4D8)
private val SavePopupBg = Color(0xFF27272A)

/**
 * Standardized header bar used across HabitEditorSheet, TaskEditorSheet, and JournalEntrySheet:
 * - Close (X) on left, title in middle, Save button on top-right.
 * - Save button is Dark Grey when nothing has changed (tapping shows a 3s "Nothing has changed" popup),
 *   and switches to vivid Green with white text as soon as there are unsaved changes.
 */
@Composable
fun EditorSheetHeader(
    title: String,
    hasUnsavedChanges: Boolean,
    canSave: Boolean,
    onClose: () -> Unit,
    onSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var noticeText by remember { mutableStateOf<String?>(null) }
    var noticeSeq by remember { mutableIntStateOf(0) }

    LaunchedEffect(noticeSeq) {
        if (noticeText != null) {
            delay(3_000L)
            noticeText = null
        }
    }

    // Clear notice automatically as soon as the user edits something
    LaunchedEffect(hasUnsavedChanges) {
        if (hasUnsavedChanges) noticeText = null
    }

    val isActiveSave = hasUnsavedChanges && canSave
    val containerColor = if (isActiveSave) SaveGreenContainer else SaveIdleDarkGrey
    val contentColor = if (isActiveSave) Color.White else SaveIdleText

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close")
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f),
            )
            Button(
                onClick = {
                    when {
                        !hasUnsavedChanges -> {
                            noticeText = "Nothing has changed"
                            noticeSeq++
                        }
                        !canSave -> {
                            noticeText = "Enter a name before saving"
                            noticeSeq++
                        }
                        else -> onSave()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = containerColor,
                    contentColor = contentColor,
                ),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(
                    text = "Save",
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        AnimatedVisibility(
            visible = noticeText != null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            noticeText?.let { msg ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(10.dp),
                    color = SavePopupBg,
                ) {
                    Text(
                        text = msg,
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
    }
}

/**
 * Prompts the user when trying to close an editor with unsaved changes.
 */
@Composable
fun UnsavedChangesDialog(
    canSave: Boolean,
    onSave: () -> Unit,
    onDiscard: () -> Unit,
    onKeepEditing: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onKeepEditing,
        title = { Text("Unsaved changes") },
        text = { Text("You have unsaved changes. Save them before closing?") },
        confirmButton = {
            if (canSave) {
                Button(
                    onClick = onSave,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = SaveGreenContainer,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(10.dp),
                ) {
                    Text("Save", color = Color.White)
                }
            } else {
                Button(onClick = onKeepEditing, shape = RoundedCornerShape(10.dp)) {
                    Text("Keep editing")
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (canSave) {
                    TextButton(onClick = onKeepEditing) {
                        Text("Cancel")
                    }
                }
                TextButton(onClick = onDiscard) {
                    Text("Discard", color = MaterialTheme.colorScheme.error)
                }
            }
        },
    )
}
