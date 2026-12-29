package com.meatproxy.habittracker

import android.os.Bundle
import android.view.WindowManager
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.fragment.app.FragmentActivity
import com.meatproxy.habittracker.core.datastore.UserPreferences
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.designsystem.theme.StrideTheme
import com.meatproxy.habittracker.features.security.AppLockManager
import com.meatproxy.habittracker.features.security.LockScreen
import com.meatproxy.habittracker.navigation.MainShellScreen
import com.meatproxy.habittracker.navigation.StrideTab
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : FragmentActivity() {

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var appLockManager: AppLockManager

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialTab = when (intent?.action) {
            ACTION_OPEN_AGENDA, ACTION_OPEN_TODAY -> StrideTab.TODAY
            ACTION_OPEN_TASKS -> StrideTab.TASKS
            else -> StrideTab.TODAY
        }
        val openCreateInitially = intent?.action == ACTION_ADD_HABIT
        val openQuickAddInitially = intent?.action == ACTION_QUICK_ADD

        setContent {
            val prefs by userPreferencesRepository.preferences.collectAsState(
                initial = UserPreferences(),
            )
            val lockConfig by appLockManager.config.collectAsState()
            val isLocked by appLockManager.isLocked.collectAsState()

            val systemDark = androidx.compose.foundation.isSystemInDarkTheme()
            val resolvedDark = prefs.themeMode.resolvedIsDark(systemDark)
            LaunchedEffect(resolvedDark) {
                enableEdgeToEdge(
                    statusBarStyle = if (resolvedDark) {
                        androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        androidx.activity.SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                    navigationBarStyle = if (resolvedDark) {
                        androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                    } else {
                        androidx.activity.SystemBarStyle.light(
                            android.graphics.Color.TRANSPARENT,
                            android.graphics.Color.TRANSPARENT,
                        )
                    },
                )
            }

            LaunchedEffect(lockConfig.secureRecentsEnabled) {
                if (lockConfig.secureRecentsEnabled) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
                }
            }

            StrideTheme(
                themeMode = prefs.themeMode,
                displayDensity = prefs.displayDensity,
            ) {
                if (isLocked) {
                    LockScreen(
                        activity = this@MainActivity,
                        biometricEnabled = lockConfig.biometricEnabled,
                        onVerifyPin = appLockManager::verifyPinAndUnlock,
                        onBiometricSuccess = appLockManager::unlockWithBiometric,
                    )
                } else {
                    MainShellScreen(
                        initialTab = initialTab,
                        openCreateInitially = openCreateInitially,
                        openQuickAddInitially = openQuickAddInitially,
                    )
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            appLockManager.lockIfEnabled()
        }
    }

    companion object {
        const val ACTION_ADD_HABIT = "com.meatproxy.habittracker.ACTION_ADD_HABIT"
        const val ACTION_OPEN_AGENDA = "com.meatproxy.habittracker.ACTION_OPEN_AGENDA"
        const val ACTION_OPEN_TODAY = "com.meatproxy.habittracker.ACTION_OPEN_TODAY"
        const val ACTION_OPEN_TASKS = "com.meatproxy.habittracker.ACTION_OPEN_TASKS"
        const val ACTION_QUICK_ADD = "com.meatproxy.habittracker.ACTION_QUICK_ADD"
    }
}
