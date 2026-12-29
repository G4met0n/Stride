package com.meatproxy.habittracker.features.focus.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.ViewModel
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.domain.model.EntityOwnerType
import com.meatproxy.habittracker.core.domain.model.FocusMode
import com.meatproxy.habittracker.features.focus.domain.PomodoroPhase
import com.meatproxy.habittracker.features.focus.service.FocusTimerController
import com.meatproxy.habittracker.features.focus.service.FocusTimerUiState
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

data class FocusTarget(
    val ownerType: EntityOwnerType? = null,
    val ownerId: String? = null,
    val title: String = "Deep Focus",
    val projectId: String? = null,
    val defaultMinutes: Int = 25,
)

@HiltViewModel
class FocusViewModel @Inject constructor(
    private val controller: FocusTimerController,
) : ViewModel() {
    val uiState: StateFlow<FocusTimerUiState> = controller.uiState

    fun start(mode: FocusMode, minutes: Int, target: FocusTarget) {
        val secs = (minutes.coerceAtLeast(1)) * 60
        controller.startSession(
            mode = mode,
            plannedSeconds = secs,
            workSeconds = secs,
            breakSeconds = 5 * 60,
            ownerType = target.ownerType,
            ownerId = target.ownerId,
            ownerTitle = target.title,
            projectId = target.projectId,
        )
    }

    fun togglePauseResume() = controller.togglePauseResume()
    fun stopAndSave() = controller.stopAndSave()
    fun discard() = controller.discard()
}

/**
 * Slim active timer bar displayed above the bottom NavigationBar whenever a focus session is running.
 */
@Composable
fun FocusMiniBar(
    state: FocusTimerUiState,
    onExpand: () -> Unit,
    onTogglePause: () -> Unit,
    onStopAndSave: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (!state.isActive) return
    val strideColors = StrideThemeTokens.colors

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onExpand),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, strideColors.cardBorder),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = "Focus timer",
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = state.snapshot.ownerTitle,
                    style = MaterialTheme.typography.labelLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val label = when {
                    state.snapshot.mode == FocusMode.POMODORO && state.snapshot.phase == PomodoroPhase.BREAK -> "Break"
                    state.snapshot.mode == FocusMode.POMODORO -> "Pomodoro"
                    state.snapshot.mode == FocusMode.COUNTDOWN -> "Countdown"
                    else -> "Stopwatch"
                }
                Text(
                    text = "$label${if (!state.isRunning) " · Paused" else ""}",
                    style = MaterialTheme.typography.labelSmall,
                    color = strideColors.mutedText,
                )
            }
            Text(
                text = state.formattedTime,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
            )
            IconButton(onClick = onTogglePause, modifier = Modifier.size(36.dp)) {
                Icon(
                    imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (state.isRunning) "Pause" else "Resume",
                )
            }
            IconButton(onClick = onStopAndSave, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Rounded.Stop, contentDescription = "Finish and log")
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FocusTimerSheet(
    state: FocusTimerUiState,
    pendingTarget: FocusTarget,
    onStart: (FocusMode, Int, FocusTarget) -> Unit,
    onTogglePause: () -> Unit,
    onStopAndSave: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strideColors = StrideThemeTokens.colors
    var selectedMode by remember { mutableStateOf(FocusMode.POMODORO) }
    var selectedMinutes by remember(pendingTarget) { mutableIntStateOf(pendingTarget.defaultMinutes.coerceIn(5, 180)) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = if (state.isActive) state.snapshot.ownerTitle else pendingTarget.title,
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            if (state.isActive) {
                val subtitle = when {
                    state.snapshot.mode == FocusMode.POMODORO && state.snapshot.phase == PomodoroPhase.BREAK ->
                        "Break · Cycle ${state.snapshot.completedCycles}"
                    state.snapshot.mode == FocusMode.POMODORO ->
                        "Focus · Cycle ${state.snapshot.completedCycles + 1}"
                    state.snapshot.mode == FocusMode.COUNTDOWN -> "Countdown"
                    else -> "Stopwatch"
                }
                Text(subtitle, style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)

                Text(
                    text = state.formattedTime,
                    fontSize = 52.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onTogglePause,
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(
                            imageVector = if (state.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            contentDescription = null,
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(if (state.isRunning) "Pause" else "Resume")
                    }
                    OutlinedButton(
                        onClick = {
                            onStopAndSave()
                            onDismiss()
                        },
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        Icon(Icons.Rounded.Stop, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Finish & Log")
                    }
                }
                TextButton(
                    onClick = {
                        onDiscard()
                        onDismiss()
                    },
                ) {
                    Text("Discard Session", color = MaterialTheme.colorScheme.error)
                }
            } else {
                // Mode selector
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        FocusMode.POMODORO to "Pomodoro",
                        FocusMode.COUNTDOWN to "Countdown",
                        FocusMode.STOPWATCH to "Stopwatch",
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = selectedMode == mode,
                            onClick = { selectedMode = mode },
                            label = { Text(label) },
                        )
                    }
                }

                if (selectedMode != FocusMode.STOPWATCH) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(10, 15, 25, 45, 60, 90).forEach { mins ->
                            FilterChip(
                                selected = selectedMinutes == mins,
                                onClick = { selectedMinutes = mins },
                                label = { Text("${mins}m") },
                            )
                        }
                    }
                } else {
                    Text(
                        text = "Counts up until you tap Finish & Log.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = strideColors.mutedText,
                    )
                }

                Spacer(Modifier.height(4.dp))
                Button(
                    onClick = { onStart(selectedMode, selectedMinutes, pendingTarget) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Start Focus")
                }
                Text(
                    text = "Finished sessions are saved in Stats → Focus Sessions",
                    style = MaterialTheme.typography.labelSmall,
                    color = strideColors.mutedText,
                )
            }
        }
    }
}
