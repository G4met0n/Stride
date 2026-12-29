package com.meatproxy.habittracker.features.settings.ui

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.meatproxy.habittracker.core.datastore.UserPreferences
import com.meatproxy.habittracker.core.designsystem.theme.StrideThemeTokens
import com.meatproxy.habittracker.core.designsystem.theme.ThemeMode
import com.meatproxy.habittracker.core.domain.model.Habit
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    preferences: UserPreferences,
    archivedHabits: List<Habit>,
    onThemeModeChange: (ThemeMode) -> Unit,
    onFirstDayOfWeekChange: (DayOfWeek) -> Unit,
    onYesterdayToggleChange: (Boolean) -> Unit,
    onHapticsChange: (Boolean) -> Unit,
    onUnarchiveHabit: (String) -> Unit,
    onDismiss: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strideColors = StrideThemeTokens.colors
    val backupState by settingsViewModel.backupState.collectAsStateWithLifecycle()
    var pendingRestoreFile by remember { mutableStateOf<String?>(null) }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
    ) { uri -> if (uri != null) settingsViewModel.exportJson(uri) }

    val importJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) settingsViewModel.importJson(uri) }

    val exportZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/zip"),
    ) { uri -> if (uri != null) settingsViewModel.exportZip(uri) }

    val importZipLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri -> if (uri != null) settingsViewModel.importZip(uri) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(text = "Settings", style = MaterialTheme.typography.titleLarge)

            // Theme Mode
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Theme", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        ThemeMode.SYSTEM to "System",
                        ThemeMode.LIGHT to "Light",
                        ThemeMode.DARK to "Dark",
                        ThemeMode.OLED_BLACK to "Pure Black OLED",
                    ).forEach { (mode, label) ->
                        FilterChip(
                            selected = preferences.themeMode == mode,
                            onClick = { onThemeModeChange(mode) },
                            label = { Text(label) },
                        )
                    }
                }
            }

            // First Day of Week
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("First Day of Week", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    DayOfWeek.entries.forEach { day ->
                        FilterChip(
                            selected = preferences.firstDayOfWeek == day,
                            onClick = { onFirstDayOfWeekChange(day) },
                            label = { Text(day.getDisplayName(TextStyle.SHORT, Locale.getDefault())) },
                        )
                    }
                }
            }

            HorizontalDivider()

            // Behavior Toggles
            ToggleRow(
                title = "Yesterday Quick-Toggle",
                subtitle = "Show a quick button on habit cards to check off yesterday",
                checked = preferences.showYesterdayQuickToggle,
                onCheckedChange = onYesterdayToggleChange,
            )

            ToggleRow(
                title = "Haptic Feedback",
                subtitle = "Tactile feedback on check-ins and drag reordering",
                checked = preferences.hapticsEnabled,
                onCheckedChange = onHapticsChange,
            )

            HorizontalDivider()

            // Global Daily Check-In Reminder
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ToggleRow(
                    title = "Daily Check-In Reminder",
                    subtitle = "Reminds you if any habits are still open for the day",
                    checked = preferences.dailyCheckInReminderEnabled,
                    onCheckedChange = { enabled ->
                        settingsViewModel.updateDailyCheckIn(enabled, preferences.dailyCheckInMinutesOfDay)
                    },
                )
                if (preferences.dailyCheckInReminderEnabled) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(
                            18 * 60 to "18:00",
                            20 * 60 to "20:00",
                            21 * 60 to "21:00",
                            22 * 60 to "22:00",
                        ).forEach { (minutes, label) ->
                            FilterChip(
                                selected = preferences.dailyCheckInMinutesOfDay == minutes,
                                onClick = { settingsViewModel.updateDailyCheckIn(true, minutes) },
                                label = { Text(label) },
                            )
                        }
                    }
                }
            }

            HorizontalDivider()

            // Backups & Privacy (100% Offline)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Local Backups & Export (100% Offline)", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)

                ToggleRow(
                    title = "Automatic 7-Day Rolling Backups",
                    subtitle = "Saves a daily local snapshot on-device (atomic restore)",
                    checked = preferences.autoBackupEnabled,
                    onCheckedChange = settingsViewModel::updateAutoBackup,
                )

                backupState.statusMessage?.let { msg ->
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                    ) {
                        Text(
                            text = msg,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }

                // Manual JSON & ZIP Export / Import
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = !backupState.isBusy,
                        onClick = { exportJsonLauncher.launch("stride_backup_${LocalDate.now()}.json") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Export JSON") }
                    OutlinedButton(
                        enabled = !backupState.isBusy,
                        onClick = { importJsonLauncher.launch(arrayOf("application/json", "*/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Import JSON") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = !backupState.isBusy,
                        onClick = { exportZipLauncher.launch("stride_full_${LocalDate.now()}.zip") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Export ZIP") }
                    OutlinedButton(
                        enabled = !backupState.isBusy,
                        onClick = { importZipLauncher.launch(arrayOf("application/zip", "*/*")) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Import ZIP") }
                }

                Button(
                    enabled = !backupState.isBusy,
                    onClick = settingsViewModel::createRollingBackupNow,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Save Local Snapshot Now") }

                if (backupState.rollingBackups.isNotEmpty()) {
                    Text(
                        text = "Rolling 7-Day Snapshots (${backupState.rollingBackups.size})",
                        style = MaterialTheme.typography.labelSmall,
                        color = strideColors.mutedText,
                    )
                    backupState.rollingBackups.forEach { info ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = strideColors.cardSurface,
                            border = BorderStroke(1.dp, strideColors.cardBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column {
                                    Text(info.dateLabel, style = MaterialTheme.typography.bodyMedium)
                                    Text(
                                        "${(info.sizeBytes / 1024).coerceAtLeast(1)} KB",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = strideColors.mutedText,
                                    )
                                }
                                TextButton(onClick = { pendingRestoreFile = info.fileName }) {
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            }

            // Archived Habits
            if (archivedHabits.isNotEmpty()) {
                HorizontalDivider()
                Text(
                    "Archived Habits (${archivedHabits.size})",
                    style = MaterialTheme.typography.labelLarge,
                    color = strideColors.mutedText,
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    archivedHabits.forEach { habit ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = strideColors.cardSurface,
                            border = BorderStroke(1.dp, strideColors.cardBorder),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(habit.name, style = MaterialTheme.typography.bodyLarge)
                                TextButton(onClick = { onUnarchiveHabit(habit.id) }) {
                                    Text("Restore")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }
    }

    pendingRestoreFile?.let { fileName ->
        AlertDialog(
            onDismissRequest = { pendingRestoreFile = null },
            title = { Text("Restore Snapshot?") },
            text = { Text("This will atomically replace your current database with snapshot $fileName. If the file is invalid, your current data remains untouched.") },
            confirmButton = {
                Button(
                    onClick = {
                        settingsViewModel.restoreRollingBackup(fileName)
                        pendingRestoreFile = null
                    },
                ) { Text("Restore") }
            },
            dismissButton = {
                TextButton(onClick = { pendingRestoreFile = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = StrideThemeTokens.colors.mutedText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
