package com.meatproxy.habittracker

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import com.meatproxy.habittracker.core.datastore.UserPreferences
import com.meatproxy.habittracker.core.datastore.UserPreferencesRepository
import com.meatproxy.habittracker.core.designsystem.theme.StrideTheme
import com.meatproxy.habittracker.navigation.MainShellScreen
import com.meatproxy.habittracker.navigation.StrideTab
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val initialTab = if (intent?.action == ACTION_OPEN_AGENDA) StrideTab.AGENDA else StrideTab.HEATMAP
        val openCreateInitially = intent?.action == ACTION_ADD_HABIT

        setContent {
            val prefs by userPreferencesRepository.preferences.collectAsState(
                initial = UserPreferences(),
            )
            StrideTheme(themeMode = prefs.themeMode) {
                MainShellScreen(
                    initialTab = initialTab,
                    openCreateInitially = openCreateInitially,
                )
            }
        }
    }

    companion object {
        const val ACTION_ADD_HABIT = "com.meatproxy.habittracker.ACTION_ADD_HABIT"
        const val ACTION_OPEN_AGENDA = "com.meatproxy.habittracker.ACTION_OPEN_AGENDA"
    }
}
