package com.emd.crossworddaily

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.emd.crossworddaily.core.data.settings.ThemeMode
import com.emd.crossworddaily.core.ui.theme.CrosswordDailyTheme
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
            val dark = when (settings.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            CrosswordDailyTheme(darkTheme = dark) {
                CrosswordNavHost()
            }
        }
    }
}
