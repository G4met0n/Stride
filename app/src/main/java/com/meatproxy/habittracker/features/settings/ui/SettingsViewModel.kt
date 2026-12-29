package com.meatproxy.habittracker.features.settings.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.features.backup.data.BackupManager
import com.meatproxy.habittracker.features.backup.domain.RollingBackupInfo
import com.meatproxy.habittracker.features.reminders.data.ReminderScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class BackupSettingsUiState(
    val rollingBackups: List<RollingBackupInfo> = emptyList(),
    val statusMessage: String? = null,
    val isBusy: Boolean = false,
)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val backupManager: BackupManager,
    private val reminderScheduler: ReminderScheduler,
    private val preferencesRepository: UserPreferencesRepository,
) : ViewModel() {

    private val _backupState = MutableStateFlow(BackupSettingsUiState())
    val backupState: StateFlow<BackupSettingsUiState> = _backupState.asStateFlow()

    init {
        refreshBackups()
    }

    fun refreshBackups() {
        viewModelScope.launch {
            val list = backupManager.listRollingBackups()
            _backupState.update { it.copy(rollingBackups = list) }
        }
    }

    fun clearStatus() {
        _backupState.update { it.copy(statusMessage = null) }
    }

    fun createRollingBackupNow() {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            runCatching { backupManager.createRollingAutoBackup() }
                .onSuccess {
                    val list = backupManager.listRollingBackups()
                    _backupState.update { it.copy(isBusy = false, rollingBackups = list, statusMessage = "Local backup saved.") }
                }
                .onFailure { err ->
                    _backupState.update { it.copy(isBusy = false, statusMessage = "Backup failed: ${err.message}") }
                }
        }
    }

    fun restoreRollingBackup(fileName: String) {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            backupManager.restoreRollingBackup(fileName)
                .onSuccess { stats ->
                    _backupState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Restored ${stats.habitsRestored} habits & ${stats.completionsRestored} logs.",
                        )
                    }
                }
                .onFailure { err ->
                    _backupState.update {
                        it.copy(isBusy = false, statusMessage = "Restore failed (existing data intact): ${err.message}")
                    }
                }
        }
    }

    fun exportJson(uri: Uri) {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            backupManager.exportJsonToUri(uri)
                .onSuccess { _backupState.update { it.copy(isBusy = false, statusMessage = "Exported JSON backup.") } }
                .onFailure { err -> _backupState.update { it.copy(isBusy = false, statusMessage = "Export failed: ${err.message}") } }
        }
    }

    fun importJson(uri: Uri) {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            backupManager.importJsonFromUri(uri)
                .onSuccess { stats ->
                    _backupState.update {
                        it.copy(isBusy = false, statusMessage = "Imported ${stats.habitsRestored} habits & ${stats.completionsRestored} logs.")
                    }
                }
                .onFailure { err ->
                    _backupState.update {
                        it.copy(isBusy = false, statusMessage = "Import rejected (existing data intact): ${err.message}")
                    }
                }
        }
    }

    fun exportZip(uri: Uri) {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            backupManager.exportZipToUri(uri)
                .onSuccess { _backupState.update { it.copy(isBusy = false, statusMessage = "Exported ZIP backup with photos.") } }
                .onFailure { err -> _backupState.update { it.copy(isBusy = false, statusMessage = "ZIP export failed: ${err.message}") } }
        }
    }

    fun importZip(uri: Uri) {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            backupManager.importZipFromUri(uri)
                .onSuccess { stats ->
                    _backupState.update {
                        it.copy(
                            isBusy = false,
                            statusMessage = "Imported ${stats.habitsRestored} habits & ${stats.photosRestored} photos.",
                        )
                    }
                }
                .onFailure { err ->
                    _backupState.update {
                        it.copy(isBusy = false, statusMessage = "ZIP import rejected (existing data intact): ${err.message}")
                    }
                }
        }
    }

    fun updateDailyCheckIn(enabled: Boolean, minutesOfDay: Int) {
        viewModelScope.launch {
            preferencesRepository.setDailyCheckInReminder(enabled, minutesOfDay)
            reminderScheduler.scheduleDailyCheckIn(enabled, minutesOfDay)
        }
    }

    fun updateAutoBackup(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoBackupEnabled(enabled)
        }
    }
}
