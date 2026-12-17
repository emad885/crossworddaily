package com.emd.crossworddaily

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emd.crossworddaily.core.data.settings.ThemeMode
import com.emd.crossworddaily.core.ui.theme.CrosswordDailyTheme
import com.emd.crossworddaily.feature.settings.SettingsExternalActions
import dagger.hilt.android.AndroidEntryPoint

/**
 * The app's only Activity. Every screen is a Compose destination inside it
 * (see CrosswordNavHost).
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val loaded = settings ?: return@setContent
            val dark = when (loaded.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Decided once per launch, so finishing onboarding doesn't rebuild the navigation.
            val showOnboarding = rememberSaveable { !loaded.onboardingComplete }
            val requestNotifications = rememberNotificationPermissionRequest()
            val services = AppServices(
                settingsActions = {
                    SettingsExternalActions(
                        versionName = BuildConfig.VERSION_NAME,
                        onReminderChanged = { enabled ->
                            viewModel.onReminderChanged(enabled)
                            if (enabled) requestNotifications()
                        },
                    )
                },
                onOnboardingFinished = { if (loaded.dailyReminder) requestNotifications() },
            )
            CrosswordDailyTheme(darkTheme = dark) {
                CrosswordNavHost(showOnboarding = showOnboarding, services = services)
            }
        }
    }
}
