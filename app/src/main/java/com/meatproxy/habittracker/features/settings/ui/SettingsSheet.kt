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

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import com.meatproxy.habittracker.core.domain.model.AgendaTimePresets
import com.meatproxy.habittracker.core.domain.model.ColorPhasePreset

private enum class AgendaPresetSlot(val label: String) {
    MORNING("Morning"),
    AFTERNOON("Afternoon"),
    EVENING("Evening"),
    NIGHT("Night"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    preferences: UserPreferences,
    today: LocalDate,
    archivedHabits: List<Habit>,
    onThemeModeChange: (ThemeMode) -> Unit,
    onDisplayDensityChange: (com.meatproxy.habittracker.core.designsystem.theme.DisplayDensity) -> Unit = {},
    onFirstDayOfWeekChange: (DayOfWeek) -> Unit,
    onDayRolloverHourChange: (Int) -> Unit,
    onAgendaTimePresetsChange: (AgendaTimePresets) -> Unit = {},
    onColorPhasePresetChange: (ColorPhasePreset) -> Unit = {},
    onApplyColorPhaseToAtLeastChange: (Boolean) -> Unit = {},
    onYesterdayToggleChange: (Boolean) -> Unit,
    onAutoCollapseCompletedChange: (Boolean) -> Unit = {},
    onHapticsChange: (Boolean) -> Unit,
    onUnarchiveHabit: (String) -> Unit,
    onDismiss: () -> Unit,
    settingsViewModel: SettingsViewModel = hiltViewModel(),
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val strideColors = StrideThemeTokens.colors
    val backupState by settingsViewModel.backupState.collectAsStateWithLifecycle()
    val lockConfig by settingsViewModel.lockConfig.collectAsStateWithLifecycle()
    var pendingRestoreFile by remember { mutableStateOf<String?>(null) }
    var showSetPinDialog by remember { mutableStateOf(false) }
    var editingAgendaSlot by remember { mutableStateOf<AgendaPresetSlot?>(null) }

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

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv"),
    ) { uri -> if (uri != null) settingsViewModel.exportCsv(uri) }

    val exportMarkdownLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/markdown"),
    ) { uri -> if (uri != null) settingsViewModel.exportMarkdown(uri) }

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

            // Color Themes (Collapsible card with horizontal scrollable Light & Dark theme strips)
            var themesExpanded by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { themesExpanded = !themesExpanded },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Color Theme", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = "${preferences.themeMode.displayName} · ${ThemeMode.entries.size} themes",
                                style = MaterialTheme.typography.bodySmall,
                                color = strideColors.mutedText,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ThemeSwatchPreviewBox(mode = preferences.themeMode)
                            Text(
                                text = if (themesExpanded) "Hide" else "Change",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                if (themesExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemeSwatchChip(
                            mode = ThemeMode.SYSTEM,
                            selected = preferences.themeMode == ThemeMode.SYSTEM,
                            onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                        )

                        Text("Light Themes (${ThemeMode.lightThemes.size})", style = MaterialTheme.typography.labelSmall, color = strideColors.mutedText)
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(ThemeMode.lightThemes.size, key = { ThemeMode.lightThemes[it].name }) { idx ->
                                val mode = ThemeMode.lightThemes[idx]
                                ThemeSwatchChip(
                                    mode = mode,
                                    selected = preferences.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                )
                            }
                        }

                        Text("Dark Themes (${ThemeMode.darkThemes.size})", style = MaterialTheme.typography.labelSmall, color = strideColors.mutedText)
                        androidx.compose.foundation.lazy.LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            items(ThemeMode.darkThemes.size, key = { ThemeMode.darkThemes[it].name }) { idx ->
                                val mode = ThemeMode.darkThemes[idx]
                                ThemeSwatchChip(
                                    mode = mode,
                                    selected = preferences.themeMode == mode,
                                    onClick = { onThemeModeChange(mode) },
                                )
                            }
                        }
                    }
                }
            }

            // Habit Evaluation Color Phase Presets (Collapsible card with horizontal scrollable presets)
            var presetsExpanded by remember { mutableStateOf(false) }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                val activePresetDots = if (preferences.colorPhasePreset == ColorPhasePreset.THEME_COLOR) {
                    listOf(
                        strideColors.themeAccent.copy(alpha = 0.28f),
                        strideColors.themeAccent.copy(alpha = 0.52f),
                        strideColors.themeAccent.copy(alpha = 0.76f),
                        strideColors.themeAccent,
                    )
                } else {
                    preferences.colorPhasePreset.previewColors.map { Color(it) }
                }

                Surface(
                    onClick = { presetsExpanded = !presetsExpanded },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Habit Evaluation Colors", style = MaterialTheme.typography.titleSmall)
                            Text(
                                text = preferences.colorPhasePreset.displayName,
                                style = MaterialTheme.typography.bodySmall,
                                color = strideColors.mutedText,
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                                activePresetDots.forEach { c ->
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(c),
                                    )
                                }
                            }
                            Text(
                                text = if (presetsExpanded) "Hide" else "Change",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                if (presetsExpanded) {
                    androidx.compose.foundation.lazy.LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(ColorPhasePreset.entries.size, key = { ColorPhasePreset.entries[it].name }) { idx ->
                            val preset = ColorPhasePreset.entries[idx]
                            val dots = if (preset == ColorPhasePreset.THEME_COLOR) {
                                listOf(
                                    strideColors.themeAccent.copy(alpha = 0.28f),
                                    strideColors.themeAccent.copy(alpha = 0.52f),
                                    strideColors.themeAccent.copy(alpha = 0.76f),
                                    strideColors.themeAccent,
                                )
                            } else {
                                preset.previewColors.map { Color(it) }
                            }
                            ColorPhasePresetChip(
                                label = preset.displayName,
                                dots = dots,
                                selected = preferences.colorPhasePreset == preset,
                                onClick = { onColorPhasePresetChange(preset) },
                            )
                        }
                    }
                    ToggleRow(
                        title = "Apply preset to 'At Least' habits",
                        subtitle = "Use this color-phase ramp on standard numeric habits too (otherwise each keeps its own accent color)",
                        checked = preferences.applyColorPhaseToAtLeast,
                        onCheckedChange = onApplyColorPhaseToAtLeastChange,
                    )
                }
            }

            HorizontalDivider()

            // Display Density
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Display Density", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        com.meatproxy.habittracker.core.designsystem.theme.DisplayDensity.COMFORTABLE to "Comfortable",
                        com.meatproxy.habittracker.core.designsystem.theme.DisplayDensity.COMPACT to "Compact",
                    ).forEach { (density, label) ->
                        FilterChip(
                            selected = preferences.displayDensity == density,
                            onClick = { onDisplayDensityChange(density) },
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

            // Default Agenda Times
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Default Agenda Times", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                    if (preferences.agendaTimePresets != AgendaTimePresets()) {
                        TextButton(onClick = { onAgendaTimePresetsChange(AgendaTimePresets()) }) {
                            Text("Reset", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
                Text(
                    text = "Customize preset times for Morning, Afternoon, Evening, and Night across habits, tasks, and Today grouping",
                    style = MaterialTheme.typography.bodySmall,
                    color = strideColors.mutedText,
                )
                val presets = preferences.agendaTimePresets
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = strideColors.cardSurface,
                    border = BorderStroke(1.dp, strideColors.cardBorder),
                ) {
                    Column {
                        listOf(
                            AgendaPresetSlot.MORNING to presets.morningMinutes,
                            AgendaPresetSlot.AFTERNOON to presets.afternoonMinutes,
                            AgendaPresetSlot.EVENING to presets.eveningMinutes,
                            AgendaPresetSlot.NIGHT to presets.nightMinutes,
                        ).forEachIndexed { idx, (slot, mins) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { editingAgendaSlot = slot }
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(slot.label, style = MaterialTheme.typography.bodyLarge)
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f),
                                ) {
                                    Text(
                                        text = presets.formatMinutes(mins),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    )
                                }
                            }
                            if (idx < 3) {
                                HorizontalDivider(color = strideColors.cardBorder.copy(alpha = 0.6f))
                            }
                        }
                    }
                }
            }

            // Day Rollover Hour
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Day Rollover Hour", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                Text(
                    text = "Logs before this hour count toward the previous day",
                    style = MaterialTheme.typography.bodySmall,
                    color = strideColors.mutedText,
                )
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    (0..6).forEach { hour ->
                        val label = if (hour == 0) "00:00" else "%02d:00".format(hour)
                        FilterChip(
                            selected = preferences.dayRolloverHour == hour,
                            onClick = { onDayRolloverHourChange(hour) },
                            label = { Text(label) },
                        )
                    }
                }
            }

            HorizontalDivider()

            // Behavior Toggles
            ToggleRow(
                title = "Auto-Collapse Completed",
                subtitle = "Collapse finished habits & tasks automatically in Today and Tasks",
                checked = preferences.autoCollapseCompleted,
                onCheckedChange = onAutoCollapseCompletedChange,
            )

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
                        onClick = { exportJsonLauncher.launch("stride_backup_${today}.json") },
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
                        onClick = { exportZipLauncher.launch("stride_full_${today}.zip") },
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

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedButton(
                        enabled = !backupState.isBusy,
                        onClick = { exportCsvLauncher.launch("stride_data_${today}.csv") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Export CSV") }
                    OutlinedButton(
                        enabled = !backupState.isBusy,
                        onClick = { exportMarkdownLauncher.launch("stride_report_${today}.md") },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                    ) { Text("Export Markdown") }
                }

                Button(
                    enabled = !backupState.isBusy,
                    onClick = settingsViewModel::createRollingBackupNow,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                ) { Text("Save Local Snapshot Now") }

                HorizontalDivider()

                // Privacy & Security
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Privacy & App Lock", style = MaterialTheme.typography.labelLarge, color = strideColors.mutedText)
                    ToggleRow(
                        title = "App Lock (PIN / Biometrics)",
                        subtitle = if (lockConfig.lockEnabled) "Locked whenever Stride leaves foreground" else "Protect Stride with a local PIN and biometrics",
                        checked = lockConfig.lockEnabled,
                        onCheckedChange = { enable ->
                            if (enable) showSetPinDialog = true else settingsViewModel.disablePinLock()
                        },
                    )
                    if (lockConfig.lockEnabled) {
                        ToggleRow(
                            title = "Biometric Unlock",
                            subtitle = "Allow fingerprint / face unlock alongside your PIN",
                            checked = lockConfig.biometricEnabled,
                            onCheckedChange = settingsViewModel::setBiometricEnabled,
                        )
                    }
                    ToggleRow(
                        title = "Discreet Lock-Screen Notifications",
                        subtitle = "Hide habit and task titles on the lock screen",
                        checked = preferences.discreetNotifications,
                        onCheckedChange = settingsViewModel::updateDiscreetNotifications,
                    )
                    ToggleRow(
                        title = "Hide Screen in Recents",
                        subtitle = "Prevent screenshots and blank out app switcher preview",
                        checked = lockConfig.secureRecentsEnabled,
                        onCheckedChange = settingsViewModel::setSecureRecentsEnabled,
                    )
                }

                if (backupState.rollingBackups.isNotEmpty()) {
                    var snapshotsExpanded by remember { mutableStateOf(false) }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { snapshotsExpanded = !snapshotsExpanded }
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "Rolling 7-Day Snapshots (${backupState.rollingBackups.size})",
                            style = MaterialTheme.typography.labelLarge,
                            color = strideColors.mutedText,
                        )
                        Text(
                            text = if (snapshotsExpanded) "Hide" else "Show",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                    if (snapshotsExpanded) {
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
            }

            // Archived Habits (Collapsible so large archives stay tidy)
            if (archivedHabits.isNotEmpty()) {
                var archivedExpanded by remember { mutableStateOf(false) }
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { archivedExpanded = !archivedExpanded }
                        .padding(vertical = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        "Archived Habits (${archivedHabits.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = strideColors.mutedText,
                    )
                    Text(
                        text = if (archivedExpanded) "Hide" else "Show",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
                if (archivedExpanded) {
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
                                    Text(habit.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                    TextButton(onClick = { onUnarchiveHabit(habit.id) }) {
                                        Text("Restore")
                                    }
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

    if (showSetPinDialog) {
        var draftPin by remember { mutableStateOf("") }
        var pinError by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showSetPinDialog = false },
            title = { Text("Set App Lock PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Enter a 4–8 digit PIN. Stored locally as a salted SHA-256 hash and never included in backups.",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    androidx.compose.material3.OutlinedTextField(
                        value = draftPin,
                        onValueChange = { txt ->
                            if (txt.length <= 8 && txt.all { it.isDigit() }) {
                                draftPin = txt
                                pinError = null
                            }
                        },
                        label = { Text("PIN (4–8 digits)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    pinError?.let { err ->
                        Text(err, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = draftPin.length in 4..8,
                    onClick = {
                        if (settingsViewModel.enablePinLock(draftPin)) {
                            showSetPinDialog = false
                        } else {
                            pinError = "PIN must be 4–8 digits."
                        }
                    },
                ) { Text("Enable Lock") }
            },
            dismissButton = {
                TextButton(onClick = { showSetPinDialog = false }) { Text("Cancel") }
            },
        )
    }

    editingAgendaSlot?.let { slot ->
        val presets = preferences.agendaTimePresets
        val currentMins = when (slot) {
            AgendaPresetSlot.MORNING -> presets.morningMinutes
            AgendaPresetSlot.AFTERNOON -> presets.afternoonMinutes
            AgendaPresetSlot.EVENING -> presets.eveningMinutes
            AgendaPresetSlot.NIGHT -> presets.nightMinutes
        }
        val pickerState = rememberTimePickerState(
            initialHour = (currentMins / 60).coerceIn(0, 23),
            initialMinute = (currentMins % 60).coerceIn(0, 59),
            is24Hour = true,
        )
        AlertDialog(
            onDismissRequest = { editingAgendaSlot = null },
            title = { Text("${slot.label} Preset Time") },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    TimePicker(state = pickerState)
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedMins = pickerState.hour * 60 + pickerState.minute
                        val next = when (slot) {
                            AgendaPresetSlot.MORNING -> presets.copy(morningMinutes = updatedMins)
                            AgendaPresetSlot.AFTERNOON -> presets.copy(afternoonMinutes = updatedMins)
                            AgendaPresetSlot.EVENING -> presets.copy(eveningMinutes = updatedMins)
                            AgendaPresetSlot.NIGHT -> presets.copy(nightMinutes = updatedMins)
                        }
                        onAgendaTimePresetsChange(next)
                        editingAgendaSlot = null
                    },
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingAgendaSlot = null }) { Text("Cancel") }
            },
        )
    }
}

@Composable
private fun ThemeSwatchPreviewBox(mode: ThemeMode) {
    Box(
        modifier = Modifier
            .size(width = 28.dp, height = 20.dp)
            .clip(RoundedCornerShape(6.dp))
            .background(Color(mode.previewBackgroundHex))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.18f),
                shape = RoundedCornerShape(6.dp),
            ),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(width = 10.dp, height = 10.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color(mode.previewCardHex)),
            )
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(Color(mode.previewAccentHex)),
            )
        }
    }
}

@Composable
private fun ThemeSwatchChip(
    mode: ThemeMode,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val strideColors = StrideThemeTokens.colors
    val borderColor = if (selected) MaterialTheme.colorScheme.secondary else strideColors.cardBorder
    val borderWidth = if (selected) 2.dp else 1.dp

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
        } else {
            strideColors.cardSurface
        },
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ThemeSwatchPreviewBox(mode = mode)
            Text(
                text = mode.displayName,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ColorPhasePresetChip(
    label: String,
    dots: List<Color>,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val strideColors = StrideThemeTokens.colors
    val borderColor = if (selected) MaterialTheme.colorScheme.secondary else strideColors.cardBorder
    val borderWidth = if (selected) 2.dp else 1.dp

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) {
            MaterialTheme.colorScheme.secondary.copy(alpha = 0.12f)
        } else {
            strideColors.cardSurface
        },
        border = BorderStroke(borderWidth, borderColor),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                dots.forEach { dotColor ->
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                }
            }
            Spacer(Modifier.width(2.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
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
