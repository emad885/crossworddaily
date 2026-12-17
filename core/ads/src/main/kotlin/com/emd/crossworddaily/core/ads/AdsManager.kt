package com.emd.crossworddaily.core.ads

import android.app.Activity
import android.content.Context
import android.util.Log
import com.emd.crossworddaily.core.data.PremiumRepository
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TimeSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Owns every ad in the app. Ads show only when: the player isn't Premium, consent allows
 * ads, and the SDK has started. Placement rules (kept deliberately light):
 *
 * - Banners on the Today, Archive and Stats tabs only; never on the puzzle screen.
 * - An interstitial at most after every [InterstitialPolicy.EVERY_N_SOLVES]th solved puzzle,
 *   when leaving it, and never twice within [InterstitialPolicy.MIN_GAP].
 * - Rewarded ads only when the player chooses one (for extra hints).
 */
@Singleton
class AdsManager @Inject constructor(
    @ApplicationContext private val context: Context,
    consent: ConsentManager,
    premium: PremiumRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val started = MutableStateFlow(false)
    private val starting = AtomicBoolean(false)
    private val policy = InterstitialPolicy(TimeSource.Monotonic)

    /** Whether ads may be shown right now. */
    val adsEnabled: StateFlow<Boolean> =
        combine(premium.isPremium, consent.canRequestAds, started) { isPremium, canRequest, isStarted ->
            !isPremium && canRequest && isStarted
        }.stateIn(scope, SharingStarted.Eagerly, false)

    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady

    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null

    init {
        // Start the SDK as soon as consent allows it, unless the player is Premium.
        scope.launch {
            combine(premium.isPremium, consent.canRequestAds) { p, c -> !p && c }.collect { allowed ->
                if (allowed) start()
            }
        }
        scope.launch {
            adsEnabled.collect { enabled ->
                if (enabled) {
                    loadInterstitial()
                    loadRewarded()
                } else {
                    interstitial = null
                    rewarded = null
                    _rewardedReady.value = false
                }
            }
        }
    }

    private suspend fun start() {
        if (!starting.compareAndSet(false, true)) return
        withContext(Dispatchers.IO) { MobileAds.initialize(context) {} } // initialise off the main thread
        started.value = true
    }

    /** Call when the player leaves a puzzle they solved in this session. */
    fun onLeftSolvedPuzzle(activity: Activity) {
        val ad = interstitial ?: return
        if (!adsEnabled.value || !policy.shouldShow()) return
        interstitial = null
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = loadInterstitial()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = loadInterstitial()
        }
        ad.show(activity)
        policy.onShown()
    }

    /** Shows a rewarded ad; [onReward] runs only if the player watched it to the end. */
    fun showRewarded(activity: Activity, onReward: () -> Unit) {
        val ad = rewarded ?: return
        rewarded = null
        _rewardedReady.value = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() = loadRewarded()
            override fun onAdFailedToShowFullScreenContent(error: AdError) = loadRewarded()
        }
        ad.show(activity) { onReward() }
    }

    private fun loadInterstitial() {
        if (!adsEnabled.value || interstitial != null) return
        InterstitialAd.load(
            context,
            BuildConfig.INTERSTITIAL_AD_UNIT,
            AdRequest.Builder().build(),
            object : InterstitialAdLoadCallback() {
                override fun onAdLoaded(ad: InterstitialAd) {
                    interstitial = ad
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.i(TAG, "Interstitial not loaded: ${error.message}")
                }
            },
        )
    }

    private fun loadRewarded() {
        if (!adsEnabled.value || rewarded != null) return
        RewardedAd.load(
            context,
            BuildConfig.REWARDED_AD_UNIT,
            AdRequest.Builder().build(),
            object : RewardedAdLoadCallback() {
                override fun onAdLoaded(ad: RewardedAd) {
                    rewarded = ad
                    _rewardedReady.value = true
                }

                override fun onAdFailedToLoad(error: LoadAdError) {
                    Log.i(TAG, "Rewarded not loaded: ${error.message}")
                }
            },
        )
    }

    private companion object {
        const val TAG = "AdsManager"
    }
}

/** Frequency cap for interstitials. Pure logic, unit-tested. */
class InterstitialPolicy(private val time: TimeSource) {
    private var solvesSinceLast = 0
    private var lastShownMark: kotlin.time.TimeMark? = null

    /** Counts a solve; true when an interstitial may be shown for it. */
    fun shouldShow(): Boolean {
        solvesSinceLast++
        val gapOk = lastShownMark?.let { it.elapsedNow() >= MIN_GAP } ?: true
        return solvesSinceLast >= EVERY_N_SOLVES && gapOk
    }

    fun onShown() {
        solvesSinceLast = 0
        lastShownMark = time.markNow()
    }

    companion object {
        const val EVERY_N_SOLVES = 2
        val MIN_GAP = 3.minutes
    }
}
