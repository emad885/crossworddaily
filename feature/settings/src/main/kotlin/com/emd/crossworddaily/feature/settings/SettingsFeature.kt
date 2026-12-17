package com.emd.crossworddaily.feature.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.emd.crossworddaily.core.data.PremiumRepository
import com.emd.crossworddaily.core.data.settings.Settings
import com.emd.crossworddaily.core.data.settings.SettingsRepository
import com.emd.crossworddaily.core.data.settings.ThemeMode
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable
object SettingsRoute

/**
 * Things the settings screen can trigger that live in other modules (billing, ads consent,
 * notifications, links). The app supplies them, so this module doesn't depend on those.
 */
data class SettingsExternalActions(
    val premiumPrice: String? = null,
    val onBuyPremium: () -> Unit = {},
    val onRestorePurchases: () -> Unit = {},
    val privacyOptionsRequired: Boolean = false,
    val onPrivacyOptions: () -> Unit = {},
    /** Null hides the link (no policy URL configured). */
    val onPrivacyPolicy: (() -> Unit)? = null,
    val onReminderChanged: (Boolean) -> Unit = {},
    val onReplayOnboarding: () -> Unit = {},
    val versionName: String = "",
)

fun NavGraphBuilder.settingsScreen(external: @Composable () -> SettingsExternalActions) {
    composable<SettingsRoute> { SettingsRoute(external()) }
}

data class SettingsUiState(val settings: Settings = Settings(), val premium: Boolean = false)

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val settingsRepository: SettingsRepository,
    premiumRepository: PremiumRepository,
) : ViewModel() {
    val uiState: StateFlow<SettingsUiState> =
        combine(settingsRepository.settings, premiumRepository.isPremium, ::SettingsUiState)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), SettingsUiState())

    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { settingsRepository.setThemeMode(mode) }
    fun setSkipFilled(enabled: Boolean) = viewModelScope.launch { settingsRepository.setSkipFilledSquares(enabled) }
    fun setShowTimer(enabled: Boolean) = viewModelScope.launch { settingsRepository.setShowTimer(enabled) }
    fun setReminder(enabled: Boolean) = viewModelScope.launch { settingsRepository.setDailyReminder(enabled) }
}

@Composable
internal fun SettingsRoute(external: SettingsExternalActions, viewModel: SettingsViewModel = hiltViewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    SettingsScreen(
        state = state,
        external = external,
        onThemeMode = { viewModel.setThemeMode(it) },
        onSkipFilled = { viewModel.setSkipFilled(it) },
        onShowTimer = { viewModel.setShowTimer(it) },
        onReminder = {
            viewModel.setReminder(it)
            external.onReminderChanged(it)
        },
        onReplayOnboarding = external.onReplayOnboarding,
    )
}

@Composable
fun SettingsScreen(
    state: SettingsUiState,
    external: SettingsExternalActions,
    onThemeMode: (ThemeMode) -> Unit,
    onSkipFilled: (Boolean) -> Unit,
    onShowTimer: (Boolean) -> Unit,
    onReminder: (Boolean) -> Unit,
    onReplayOnboarding: () -> Unit,
) {
    val settings = state.settings
    LazyColumn(Modifier.fillMaxSize().testTag("settings"), contentPadding = PaddingValues(vertical = 16.dp)) {
        item {
            Text(
                "Settings",
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 16.dp),
            )
        }
        item { PremiumCard(state.premium, external) }

        item { Section("Appearance") }
        item {
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().padding(horizontal = 16.dp).selectableGroup()) {
                val modes = ThemeMode.entries
                modes.forEachIndexed { index, mode ->
                    SegmentedButton(
                        selected = settings.themeMode == mode,
                        onClick = { onThemeMode(mode) },
                        shape = SegmentedButtonDefaults.itemShape(index, modes.size),
                    ) {
                        Text(
                            when (mode) {
                                ThemeMode.SYSTEM -> "System"
                                ThemeMode.LIGHT -> "Light"
                                ThemeMode.DARK -> "Dark"
                            },
                        )
                    }
                }
            }
        }

        item { Section("Playing") }
        item { SwitchRow("Skip filled squares", "When typing, jump over squares you've already filled", settings.skipFilledSquares, onSkipFilled) }
        item { SwitchRow("Show timer", "Hide it if you prefer to solve without the clock", settings.showTimer, onShowTimer) }

        item { Section("Notifications") }
        item { SwitchRow("Daily reminder", "A nudge in the evening if you haven't played today", settings.dailyReminder, onReminder) }

        item { Section("About") }
        item { LinkRow("How to play", onReplayOnboarding) }
        external.onPrivacyPolicy?.let { open -> item { LinkRow("Privacy policy", open) } }
        if (external.privacyOptionsRequired) {
            item { LinkRow("Ad privacy choices", external.onPrivacyOptions) }
        }
        item {
            ListItem(
                headlineContent = { Text("Version") },
                supportingContent = { Text(external.versionName) },
            )
        }
    }
}

@Composable
private fun PremiumCard(premium: Boolean, external: SettingsExternalActions) {
    Card(Modifier.fillMaxWidth().padding(16.dp).testTag("premium-card")) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (premium) {
                Text("⭐ Premium", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Thank you for your support! No ads and unlimited hints.")
            } else {
                Text("Go Premium", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                Text("Remove all ads and get unlimited hints with a one-time purchase.")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = external.onBuyPremium, enabled = external.premiumPrice != null) {
                        Text(external.premiumPrice?.let { "Remove ads · $it" } ?: "Remove ads")
                    }
                    OutlinedButton(onClick = external.onRestorePurchases) { Text("Restore") }
                }
            }
        }
    }
}

@Composable
private fun Section(title: String) {
    Column {
        HorizontalDivider(Modifier.padding(top = 8.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp),
        )
    }
}

@Composable
private fun SwitchRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    ListItem(
        headlineContent = { Text(title) },
        supportingContent = { Text(description) },
        trailingContent = { Switch(checked = checked, onCheckedChange = null) },
        modifier = Modifier
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .testTag("switch-$title"),
    )
}

@Composable
private fun LinkRow(title: String, onClick: () -> Unit) {
    ListItem(headlineContent = { Text(title) }, modifier = Modifier.clickable(onClick = onClick))
}
