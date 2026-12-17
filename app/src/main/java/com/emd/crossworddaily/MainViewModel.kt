package com.emd.crossworddaily

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.emd.crossworddaily.core.data.settings.Settings
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import com.emd.crossworddaily.core.sync.WorkScheduler
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn

/** App-wide state the Activity needs, such as the theme setting. */
@HiltViewModel
class MainViewModel @Inject constructor(
    settingsRepository: SettingsRepository,
    private val workScheduler: WorkScheduler,
) : ViewModel() {
    /** Null until the stored settings have loaded (the splash screen stays up until then). */
    val settings: StateFlow<Settings?> = settingsRepository.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    fun onReminderChanged(enabled: Boolean) = workScheduler.setReminders(enabled)
}
