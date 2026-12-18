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
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import com.emd.crossworddaily.core.ui.R
import com.emd.crossworddaily.core.ui.component.AppCard
import com.emd.crossworddaily.core.ui.component.CenteredContent
import com.emd.crossworddaily.core.ui.component.Eyebrow
import com.emd.crossworddaily.core.ui.component.IconTile
import com.emd.crossworddaily.core.ui.component.PrimaryButton
import com.emd.crossworddaily.core.ui.component.ScreenHeader
import com.emd.crossworddaily.core.ui.component.ScreenPadding
import com.emd.crossworddaily.core.ui.component.entrance
import com.emd.crossworddaily.core.ui.theme.CrosswordTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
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
    CenteredContent {
        LazyColumn(
            Modifier.fillMaxSize().testTag("settings"),
            contentPadding = PaddingValues(start = ScreenPadding, end = ScreenPadding, bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                ScreenHeader("Settings", eyebrow = "Make it yours", modifier = Modifier.statusBarsPadding().padding(top = 20.dp).entrance(0))
            }
            item { PremiumCard(state.premium, external, Modifier.entrance(1)) }

            item { GroupLabel("Appearance") }
            item {
                Group {
                    ThemeSelector(settings.themeMode, onThemeMode, Modifier.padding(12.dp))
                }
            }

            item { GroupLabel("Playing") }
            item {
                Group {
                    SwitchRow("Skip filled squares", "When typing, jump over squares you've already filled", settings.skipFilledSquares, onSkipFilled)
                    Divider()
                    SwitchRow("Show timer", "Hide it if you prefer to solve without the clock", settings.showTimer, onShowTimer)
                }
            }

            item { GroupLabel("Notifications") }
            item {
                Group {
                    SwitchRow("Daily reminder", "A nudge in the evening if you haven't played today", settings.dailyReminder, onReminder)
                }
            }

            item { GroupLabel("About") }
            item {
                Group {
                    LinkRow("How to play", onReplayOnboarding)
                    external.onPrivacyPolicy?.let { open ->
                        Divider()
                        LinkRow("Privacy policy", open)
                    }
                    if (external.privacyOptionsRequired) {
                        Divider()
                        LinkRow("Ad privacy choices", external.onPrivacyOptions)
                    }
                    Divider()
                    Row(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 16.dp)) {
                        Text("Version", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        Text(external.versionName, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** The ink Premium card: what you get, and the purchase (or a thank-you once bought). */
@Composable
private fun PremiumCard(premium: Boolean, external: SettingsExternalActions, modifier: Modifier = Modifier) {
    val colors = CrosswordTheme.colors
    AppCard(modifier.fillMaxWidth().testTag("premium-card"), color = colors.hero, border = false, elevation = 16.dp, contentPadding = PaddingValues(22.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            IconTile(color = colors.accent, size = 48.dp, shape = CircleShape) {
                Icon(painterResource(R.drawable.ic_star), contentDescription = null, tint = colors.hero)
            }
            Column(Modifier.weight(1f)) {
                Eyebrow(if (premium) "Thank you" else "One-time purchase", color = colors.accent)
                Text(if (premium) "⭐ Premium" else "Go Premium", style = MaterialTheme.typography.headlineMedium, color = colors.onHero)
            }
        }
        Spacer(Modifier.height(16.dp))
        if (premium) {
            Text("No ads and unlimited hints. Thank you for supporting Crossword Daily!", style = MaterialTheme.typography.bodyMedium, color = colors.onHeroMuted)
        } else {
            listOf("No ads, ever", "Unlimited hints", "Support new puzzles every day").forEach { perk ->
                Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Icon(painterResource(R.drawable.ic_check), contentDescription = null, tint = colors.accent, modifier = Modifier.size(18.dp))
                    Text(perk, style = MaterialTheme.typography.bodyMedium, color = colors.onHero)
                }
            }
            Spacer(Modifier.height(18.dp))
            PrimaryButton(
                text = external.premiumPrice?.let { "Remove ads · $it" } ?: "Remove ads",
                onClick = external.onBuyPremium,
                enabled = external.premiumPrice != null,
                color = colors.accent,
                contentColor = colors.hero,
                modifier = Modifier.fillMaxWidth(),
            )
            if (external.premiumPrice == null) {
                Text(
                    "The Play Store isn't reachable right now. Check your connection and try again later.",
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.onHeroMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp),
                )
            }
            Text(
                "Restore purchase",
                style = MaterialTheme.typography.labelLarge,
                color = colors.onHeroMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp)
                    .clip(CircleShape)
                    .clickable(onClick = external.onRestorePurchases)
                    .padding(vertical = 10.dp),
            )
        }
    }
}

/** Light / Dark / System as a pill selector; the ink highlight slides to the choice. */
@Composable
private fun ThemeSelector(selected: ThemeMode, onSelect: (ThemeMode) -> Unit, modifier: Modifier = Modifier) {
    val modes = ThemeMode.entries
    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            .height(48.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .selectableGroup(),
    ) {
        val itemWidth = maxWidth / modes.size
        val offset by animateDpAsState(itemWidth * modes.indexOf(selected), spring(dampingRatio = 0.8f, stiffness = 500f), label = "theme")
        Box(
            Modifier
                .offset(x = offset)
                .width(itemWidth)
                .fillMaxHeight()
                .padding(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.primary),
        )
        Row(Modifier.fillMaxSize()) {
            modes.forEach { mode ->
                val isSelected = mode == selected
                val color by animateColorAsState(
                    if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant,
                    label = "themeText",
                )
                Box(
                    Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .selectable(selected = isSelected, role = Role.RadioButton, onClick = { onSelect(mode) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        when (mode) {
                            ThemeMode.SYSTEM -> "System"
                            ThemeMode.LIGHT -> "Light"
                            ThemeMode.DARK -> "Dark"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = color,
                    )
                }
            }
        }
    }
}

@Composable
private fun GroupLabel(title: String) {
    Eyebrow(title, Modifier.padding(start = 6.dp, top = 10.dp))
}

/** A rounded card grouping related settings rows. */
@Composable
private fun Group(content: @Composable () -> Unit) {
    AppCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.medium, elevation = 4.dp, contentPadding = PaddingValues(0.dp)) {
        content()
    }
}

@Composable
private fun Divider() {
    Box(Modifier.fillMaxWidth().padding(horizontal = 18.dp).height(1.dp).background(CrosswordTheme.colors.hairline))
}

@Composable
private fun SwitchRow(title: String, description: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .testTag("switch-$title")
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = null,
            colors = SwitchDefaults.colors(
                checkedTrackColor = MaterialTheme.colorScheme.primary,
                checkedThumbColor = CrosswordTheme.colors.accent,
                uncheckedTrackColor = MaterialTheme.colorScheme.surfaceContainer,
                uncheckedBorderColor = MaterialTheme.colorScheme.outlineVariant,
                uncheckedThumbColor = MaterialTheme.colorScheme.outline,
            ),
        )
    }
}

@Composable
private fun LinkRow(title: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 18.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
        Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
