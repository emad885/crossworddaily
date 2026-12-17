package com.emd.crossworddaily.feature.settings

import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.emd.crossworddaily.core.data.settings.ThemeMode
import com.emd.crossworddaily.core.data.testing.FakePremiumRepository
import com.emd.crossworddaily.core.data.testing.FakeSettingsRepository
import com.emd.crossworddaily.core.data.testing.MainDispatcherRule
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class SettingsTest {
    @get:Rule val main = MainDispatcherRule()
    @get:Rule val compose = createComposeRule()

    private val settings = FakeSettingsRepository()
    private val premium = FakePremiumRepository()

    @Test
    fun `changes are saved`() {
        val vm = SettingsViewModel(settings, premium)
        compose.setContent { SettingsRoute(SettingsExternalActions(), vm) }

        compose.onNodeWithTag("settings").performScrollToNode(hasText("Dark"))
        compose.onNodeWithText("Dark").performClick()
        for (tag in listOf("switch-Show timer", "switch-Skip filled squares")) {
            compose.onNodeWithTag("settings").performScrollToNode(hasTestTag(tag))
            compose.onNodeWithTag(tag).performClick()
        }

        compose.waitForIdle()
        assertThat(settings.state.value.themeMode).isEqualTo(ThemeMode.DARK)
        assertThat(settings.state.value.showTimer).isFalse()
        assertThat(settings.state.value.skipFilledSquares).isTrue()
    }

    @Test
    fun `premium card offers the purchase, then thanks the player`() {
        var bought = false
        val vm = SettingsViewModel(settings, premium)
        compose.setContent {
            SettingsRoute(SettingsExternalActions(premiumPrice = "£2.99", onBuyPremium = { bought = true }), vm)
        }
        compose.onNodeWithText("Remove ads · £2.99").performClick()
        assertThat(bought).isTrue()

        premium.state.value = true
        compose.onNodeWithText("⭐ Premium").assertExists()
    }
}
