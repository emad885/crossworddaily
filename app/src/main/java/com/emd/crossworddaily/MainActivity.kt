package com.emd.crossworddaily

import android.content.Intent
import android.os.Bundle
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.core.net.toUri
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.emd.crossworddaily.core.ads.AdsManager
import com.emd.crossworddaily.core.ads.BannerAd
import com.emd.crossworddaily.core.ads.ConsentManager
import com.emd.crossworddaily.core.billing.BillingManager
import com.emd.crossworddaily.core.data.settings.ThemeMode
import com.emd.crossworddaily.core.ui.theme.CrosswordDailyTheme
import com.emd.crossworddaily.feature.puzzle.PuzzleHooks
import com.emd.crossworddaily.feature.settings.SettingsExternalActions
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.launch

/**
 * The app's only Activity. Every screen is a Compose destination inside it
 * (see CrosswordNavHost). It also connects the screens to things that need an Activity:
 * the consent form, ads and the Play purchase flow.
 */
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    @Inject lateinit var ads: AdsManager
    @Inject lateinit var consent: ConsentManager
    @Inject lateinit var billing: BillingManager

    override fun onCreate(savedInstanceState: Bundle?) {
        // Keep the splash screen up until settings have loaded (theme, onboarding state),
        // so the first frame is already the right screen in the right colours. On a fresh
        // launch it also stays for a short minimum so the "from EmdByteForge" mark can be
        // read, then fades out rather than cutting.
        val splashShownAt = SystemClock.uptimeMillis()
        val minSplashMillis = if (savedInstanceState == null) MIN_SPLASH_MILLIS else 0L
        installSplashScreen().apply {
            setKeepOnScreenCondition {
                viewModel.settings.value == null || SystemClock.uptimeMillis() - splashShownAt < minSplashMillis
            }
            setOnExitAnimationListener { splash ->
                splash.view.animate()
                    .alpha(0f)
                    .setDuration(SPLASH_FADE_MILLIS)
                    .withEndAction { splash.remove() }
                    .start()
            }
        }
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        billing.refresh()
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                billing.messages.collect { Toast.makeText(this@MainActivity, it, Toast.LENGTH_LONG).show() }
            }
        }

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val loaded = settings ?: return@setContent
            val dark = when (loaded.themeMode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }
            // Status and navigation bar icons follow the in-app theme (dark icons on cream).
            DisposableEffect(dark) {
                val style = if (dark) {
                    SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT)
                }
                enableEdgeToEdge(statusBarStyle = style, navigationBarStyle = style)
                onDispose {}
            }
            // Decided once per launch, so finishing onboarding doesn't rebuild the navigation.
            val showOnboarding = rememberSaveable { !loaded.onboardingComplete }
            // First launch: onboarding, then the ad-consent form (where required). Returning
            // players see the consent form (only if needed) straight away.
            LaunchedEffect(Unit) { if (!showOnboarding) consent.gatherConsent(this@MainActivity) }
            // Asked once, after the first solve; turning reminders on in Settings asks again.
            val requestNotificationsOnce = rememberNotificationPermissionRequest(onlyOnce = true)
            val requestNotifications = rememberNotificationPermissionRequest(onlyOnce = false)

            val services = AppServices(
                bannerAd = { BannerAd(ads) },
                settingsActions = {
                    val price by billing.price.collectAsStateWithLifecycle()
                    val privacyOptions by consent.privacyOptionsRequired.collectAsStateWithLifecycle()
                    SettingsExternalActions(
                        premiumPrice = price,
                        onBuyPremium = { billing.buy(this) },
                        onRestorePurchases = { billing.restore() },
                        privacyOptionsRequired = privacyOptions,
                        onPrivacyOptions = { consent.showPrivacyOptions(this) },
                        onPrivacyPolicy = ::openPrivacyPolicy.takeIf { BuildConfig.PRIVACY_POLICY_URL.isNotBlank() },
                        versionName = BuildConfig.VERSION_NAME,
                        onReminderChanged = { enabled ->
                            viewModel.onReminderChanged(enabled)
                            if (enabled) requestNotifications()
                        },
                    )
                },
                puzzleHooks = {
                    val rewardedReady by ads.rewardedReady.collectAsStateWithLifecycle()
                    PuzzleHooks(
                        rewardedAdReady = rewardedReady,
                        showRewardedAd = { onReward -> ads.showRewarded(this, onReward) },
                        onLeftSolvedPuzzle = { ads.onLeftSolvedPuzzle(this) },
                        onSolved = { if (loaded.dailyReminder) requestNotificationsOnce() },
                    )
                },
                onOnboardingFinished = { consent.gatherConsent(this) },
            )
            CrosswordDailyTheme(darkTheme = dark) {
                CrosswordNavHost(showOnboarding = showOnboarding, services = services)
            }
        }
    }

    private fun openPrivacyPolicy() {
        startActivity(Intent(Intent.ACTION_VIEW, BuildConfig.PRIVACY_POLICY_URL.toUri()))
    }

    private companion object {
        /** Long enough to read the studio name on the splash; short enough not to feel slow. */
        const val MIN_SPLASH_MILLIS = 800L
        const val SPLASH_FADE_MILLIS = 250L
    }
}
