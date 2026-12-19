package com.emd.crossworddaily

import androidx.core.splashscreen.SplashScreenViewProvider
import android.os.Build
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.flow.first
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.foundation.layout.Box
import android.animation.ValueAnimator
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

    /** Set when the system splash hands over to the bigger launch intro; null once it's done. */
    private var intro by mutableStateOf<SplashIcon?>(null)
    /** True on a fresh launch until the intro has played (or been skipped); holds back the consent form. */
    private var introPending by mutableStateOf(false)
    /** The system splash, kept on screen until the intro underneath it has drawn. */
    private var splashToRemove: SplashScreenViewProvider? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        introPending = savedInstanceState == null
        // Keep the splash screen up until settings have loaded (theme, onboarding state),
        // so the first frame is already the right screen in the right colours. On a fresh
        // launch it also stays for a short minimum so the PixelJunkyard studio mark can be
        // read, then fades out rather than cutting.
        val splashShownAt = SystemClock.uptimeMillis()
        val minSplashMillis = if (savedInstanceState == null) MIN_SPLASH_MILLIS else 0L
        installSplashScreen().apply {
            setKeepOnScreenCondition {
                viewModel.settings.value == null || SystemClock.uptimeMillis() - splashShownAt < minSplashMillis
            }
            setOnExitAnimationListener { splash ->
                // On a fresh launch, hand over to the bigger in-app intro (LaunchIntro): it draws
                // the logo exactly where the splash had it, so the swap can't be seen. The splash
                // fades only once the intro has drawn its first frame (see onIntroShown).
                if (savedInstanceState == null && ValueAnimator.areAnimatorsEnabled()) {
                    intro = runCatching {
                        val icon = splash.iconView
                        val at = IntArray(2).also(icon::getLocationInWindow)
                        // Android 12+ shows the 288 dp logo canvas through a 192 dp icon window;
                        // the compat splash on older versions draws it at the view's own size.
                        val canvas = if (Build.VERSION.SDK_INT >= 31) icon.width * 288f / 192f else icon.width.toFloat()
                        SplashIcon(at[0] + icon.width / 2f, at[1] + icon.height / 2f, canvas)
                    }.getOrNull()
                }
                if (intro != null) {
                    splashToRemove = splash
                } else {
                    introPending = false
                    fadeOut(splash, SPLASH_FADE_MILLIS)
                }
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
            LaunchedEffect(Unit) {
                if (showOnboarding) return@LaunchedEffect
                // Let the launch intro finish first (with a cap, in case it never starts).
                withTimeoutOrNull(INTRO_MAX_MILLIS) { snapshotFlow { introPending }.first { !it } }
                consent.gatherConsent(this@MainActivity)
            }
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
                Box {
                    CrosswordNavHost(showOnboarding = showOnboarding, services = services)
                    intro?.let { from ->
                        LaunchIntro(from = from, onShown = ::onIntroShown, onFinished = {
                            onIntroShown() // never leave the system splash behind
                            intro = null
                            introPending = false
                        })
                    }
                }
            }
        }
    }

    /** The intro is on screen underneath the system splash: fade the splash away to reveal it. */
    private fun onIntroShown() {
        splashToRemove?.let { fadeOut(it, INTRO_HANDOFF_MILLIS) }
        splashToRemove = null
    }

    private fun fadeOut(splash: SplashScreenViewProvider, millis: Long) {
        splash.view.animate()
            .alpha(0f)
            .setDuration(millis)
            .withEndAction { splash.remove() }
            .start()
    }

    private fun openPrivacyPolicy() {
        startActivity(Intent(Intent.ACTION_VIEW, BuildConfig.PRIVACY_POLICY_URL.toUri()))
    }

    private companion object {
        /** Long enough to read the studio name on the splash; short enough not to feel slow. */
        const val MIN_SPLASH_MILLIS = 700L
        const val SPLASH_FADE_MILLIS = 250L
        /** Matches LaunchIntro's hand-off: the splash fades out over the intro's first frames. */
        const val INTRO_HANDOFF_MILLIS = 120L
        const val INTRO_MAX_MILLIS = 3_000L
    }
}
