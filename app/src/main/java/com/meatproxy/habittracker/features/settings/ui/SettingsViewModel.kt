package com.meatproxy.habittracker.features.settings.ui

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.features.backup.data.BackupManager
import com.meatproxy.habittracker.features.backup.domain.RollingBackupInfo
import com.meatproxy.habittracker.features.reminders.data.ReminderScheduler
import com.meatproxy.habittracker.features.updater.data.AppUpdateManager
import com.meatproxy.habittracker.features.updater.data.UpdateCheckOutcome
import com.meatproxy.habittracker.features.updater.domain.AppUpdateInfo
import com.meatproxy.habittracker.features.updater.domain.UpdateUiState
import com.meatproxy.habittracker.features.updater.worker.UpdateCheckWorker
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
    @ApplicationContext private val appContext: Context,
    private val backupManager: BackupManager,
    private val reminderScheduler: ReminderScheduler,
    private val preferencesRepository: UserPreferencesRepository,
    private val appLockManager: com.meatproxy.habittracker.features.security.AppLockManager,
    private val appUpdateManager: AppUpdateManager,
) : ViewModel() {

    private val _backupState = MutableStateFlow(BackupSettingsUiState())
    val backupState: StateFlow<BackupSettingsUiState> = _backupState.asStateFlow()
    val lockConfig = appLockManager.config

    private val _updateState = MutableStateFlow<UpdateUiState>(UpdateUiState.Idle)
    val updateState: StateFlow<UpdateUiState> = _updateState.asStateFlow()
    val currentVersionName: String get() = appUpdateManager.currentVersionName()

    private var downloadJob: Job? = null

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
                            statusMessage = "Restored ${stats.habitsRestored} habits, ${stats.tasksRestored} tasks & ${stats.completionsRestored} logs.",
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

    fun exportCsv(uri: Uri) {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            backupManager.exportCsvToUri(uri)
                .onSuccess { _backupState.update { it.copy(isBusy = false, statusMessage = "Exported CSV spreadsheet.") } }
                .onFailure { err -> _backupState.update { it.copy(isBusy = false, statusMessage = "CSV export failed: ${err.message}") } }
        }
    }

    fun exportMarkdown(uri: Uri) {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            backupManager.exportMarkdownToUri(uri)
                .onSuccess { _backupState.update { it.copy(isBusy = false, statusMessage = "Exported Markdown report.") } }
                .onFailure { err -> _backupState.update { it.copy(isBusy = false, statusMessage = "Markdown export failed: ${err.message}") } }
        }
    }

    fun importJson(uri: Uri) {
        viewModelScope.launch {
            _backupState.update { it.copy(isBusy = true, statusMessage = null) }
            backupManager.importJsonFromUri(uri)
                .onSuccess { stats ->
                    _backupState.update {
                        it.copy(isBusy = false, statusMessage = "Imported ${stats.habitsRestored} habits, ${stats.tasksRestored} tasks & ${stats.completionsRestored} logs.")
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
                            statusMessage = "Imported ${stats.habitsRestored} habits, ${stats.tasksRestored} tasks & ${stats.photosRestored} photos.",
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

    fun updateDiscreetNotifications(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setDiscreetNotifications(enabled)
        }
    }

    fun enablePinLock(pin: String): Boolean = appLockManager.setPinAndEnableLock(pin)
    fun disablePinLock() = appLockManager.disableLock()
    fun setBiometricEnabled(enabled: Boolean) = appLockManager.setBiometricEnabled(enabled)
    fun setSecureRecentsEnabled(enabled: Boolean) = appLockManager.setSecureRecentsEnabled(enabled)

    fun setAutoUpdateCheckEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setAutoUpdateCheckEnabled(enabled)
            if (enabled) {
                UpdateCheckWorker.schedule(appContext)
            } else {
                UpdateCheckWorker.cancel(appContext)
            }
        }
    }

    fun setIncludePreReleases(enabled: Boolean) {
        viewModelScope.launch {
            preferencesRepository.setIncludePreReleases(enabled)
            if (!enabled) {
                val current = _updateState.value
                val showingPreRelease = (current is UpdateUiState.UpdateAvailable && current.info.isPreRelease) ||
                    (current is UpdateUiState.ReadyToInstall && current.info.isPreRelease)
                if (showingPreRelease) {
                    _updateState.value = UpdateUiState.Idle
                }
            }
        }
    }

    fun checkForUpdates() {
        if (_updateState.value is UpdateUiState.Checking ||
            _updateState.value is UpdateUiState.Downloading ||
            _updateState.value is UpdateUiState.Verifying
        ) {
            return
        }
        viewModelScope.launch {
            _updateState.value = UpdateUiState.Checking
            appUpdateManager.checkForUpdate()
                .onSuccess { outcome ->
                    when (outcome) {
                        UpdateCheckOutcome.UpToDate -> _updateState.value = UpdateUiState.UpToDate
                        is UpdateCheckOutcome.Available -> {
                            preferencesRepository.setSkippedUpdateVersion(null)
                            _updateState.value = UpdateUiState.UpdateAvailable(outcome.info)
                        }
                    }
                }
                .onFailure { err ->
                    _updateState.value = UpdateUiState.Error(
                        message = err.message ?: "Could not reach GitHub. Check your internet connection.",
                    )
                }
        }
    }

    fun downloadAndVerifyUpdate(info: AppUpdateInfo) {
        downloadJob?.cancel()
        downloadJob = viewModelScope.launch {
            _updateState.value = UpdateUiState.Downloading(
                info = info,
                progressPercent = 0,
                downloadedBytes = 0L,
                totalBytes = info.apkSizeBytes,
            )
            val result = appUpdateManager.downloadAndVerifyUpdate(
                info = info,
                onProgress = { pct, downloaded, total ->
                    _updateState.value = UpdateUiState.Downloading(
                        info = info,
                        progressPercent = pct,
                        downloadedBytes = downloaded,
                        totalBytes = total,
                    )
                },
                onVerifying = {
                    _updateState.value = UpdateUiState.Verifying(info)
                },
            )
            result
                .onSuccess { apkFile ->
                    _updateState.value = UpdateUiState.ReadyToInstall(info, apkFile)
                }
                .onFailure { err ->
                    if (err is CancellationException) {
                        _updateState.value = UpdateUiState.UpdateAvailable(info)
                    } else {
                        _updateState.value = UpdateUiState.Error(
                            message = err.message ?: "Download failed. Please try again.",
                            retryInfo = info,
                        )
                    }
                }
        }
    }

    fun cancelUpdateDownload() {
        downloadJob?.cancel()
        downloadJob = null
    }

    fun skipUpdateVersion(versionName: String) {
        viewModelScope.launch {
            preferencesRepository.setSkippedUpdateVersion(versionName)
            _updateState.value = UpdateUiState.Idle
        }
    }

    fun reportInstallError(message: String, info: AppUpdateInfo?) {
        _updateState.value = UpdateUiState.Error(message = message, retryInfo = info)
    }
}
