package com.laxmikantsah.arrowescape.util

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.libraries.ads.mobile.sdk.MobileAds
import com.google.android.libraries.ads.mobile.sdk.common.AdLoadCallback
import com.google.android.libraries.ads.mobile.sdk.common.AdRequest
import com.google.android.libraries.ads.mobile.sdk.common.FullScreenContentError
import com.google.android.libraries.ads.mobile.sdk.common.LoadAdError
import com.google.android.libraries.ads.mobile.sdk.initialization.InitializationConfig
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAd
import com.google.android.libraries.ads.mobile.sdk.interstitial.InterstitialAdEventCallback
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAd
import com.google.android.libraries.ads.mobile.sdk.rewarded.RewardedAdEventCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicLong

/**
 * Pure frequency gate enforcing "at most once every 3 completed levels,
 * never on first launch, never after a failed level".
 */
class InterstitialFrequencyGate(
    private val minLevelsBetweenShows: Int = AdUnits.INTERSTITIAL_MIN_LEVEL_INTERVAL
) {
    private val completedSinceLastShow = AtomicInteger(0)

    fun recordLevelCompleted() {
        completedSinceLastShow.incrementAndGet()
    }

    fun canShow(): Boolean = completedSinceLastShow.get() >= minLevelsBetweenShows

    fun markShown() {
        completedSinceLastShow.set(0)
    }

    fun currentCount(): Int = completedSinceLastShow.get()
}

/**
 * Pure cooldown gate enforcing "at most one rewarded free hint ad per 10 minutes".
 */
class RewardedHintCooldown(
    private val cooldownMs: Long = AdUnits.REWARDED_HINT_COOLDOWN_MS,
    private val nowMs: () -> Long = { System.currentTimeMillis() }
) {
    private val lastRewardedAtMs = AtomicLong(Long.MIN_VALUE)

    fun canOffer(): Boolean {
        val last = lastRewardedAtMs.get()
        if (last == Long.MIN_VALUE) return true
        return (nowMs() - last) >= cooldownMs
    }

    fun markRewarded() {
        lastRewardedAtMs.set(nowMs())
    }
}

/**
 * Coordinates one-time background initialization of the Google Mobile Ads Next-Gen SDK
 * and manages interstitial preloading/capping and on-demand rewarded free hint ads.
 */
object AdMobManager {
    private const val TAG = "AdMobManager"

    private val initStarted = AtomicBoolean(false)
    private val interstitialLoading = AtomicBoolean(false)
    private val rewardedLoading = AtomicBoolean(false)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val frequencyGate = InterstitialFrequencyGate()
    private val rewardedCooldown = RewardedHintCooldown()

    @Volatile
    private var loadedInterstitial: InterstitialAd? = null

    private val _isInitialized = MutableStateFlow(false)
    val isInitialized: StateFlow<Boolean> = _isInitialized.asStateFlow()

    fun initialize(context: Context) {
        if (runCatching { MobileAds.isInitialized }.getOrDefault(false)) {
            _isInitialized.value = true
            return
        }
        if (!initStarted.compareAndSet(false, true)) return

        val appContext = context.applicationContext
        scope.launch {
            runCatching {
                MobileAds.initialize(
                    appContext,
                    InitializationConfig.Builder(AdUnits.APP_ID).build()
                ) {
                    _isInitialized.value = true
                }
                if (MobileAds.isInitialized) {
                    _isInitialized.value = true
                }
            }.onFailure { error ->
                Log.w(TAG, "MobileAds initialization skipped or failed", error)
                initStarted.set(false)
            }
        }
    }

    /** Records a completed level win for interstitial frequency capping. */
    fun onLevelCompleted() {
        frequencyGate.recordLevelCompleted()
    }

    /**
     * Preloads the level-complete interstitial after a level ends.
     * Fails silently on no-fill or no-network so gameplay continues unaffected.
     */
    fun preloadInterstitial(context: Context) {
        if (!_isInitialized.value && !runCatching { MobileAds.isInitialized }.getOrDefault(false)) {
            initialize(context)
            return
        }
        if (loadedInterstitial != null || !interstitialLoading.compareAndSet(false, true)) {
            return
        }

        val adRequest = AdRequest.Builder(AdUnits.interstitialAdUnitId).build()
        runCatching {
            InterstitialAd.load(
                adRequest,
                object : AdLoadCallback<InterstitialAd> {
                    override fun onAdLoaded(ad: InterstitialAd) {
                        loadedInterstitial = ad
                        interstitialLoading.set(false)
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        loadedInterstitial = null
                        interstitialLoading.set(false)
                        Log.w(TAG, "Interstitial failed to load: $adError")
                    }
                }
            )
        }.onFailure { error ->
            loadedInterstitial = null
            interstitialLoading.set(false)
            Log.w(TAG, "Interstitial load threw", error)
        }
    }

    /**
     * Shows the preloaded interstitial only when eligible (>= 3 completed levels since last show)
     * and ready, then runs [onContinue] exactly once. Otherwise calls [onContinue] immediately.
     */
    fun maybeShowInterstitialAfterWin(activity: Activity?, onContinue: () -> Unit) {
        val ad = loadedInterstitial
        val canShowNow = frequencyGate.canShow() &&
            ad != null &&
            activity != null &&
            !activity.isFinishing &&
            !activity.isDestroyed

        if (!canShowNow) {
            onContinue()
            return
        }

        val finished = AtomicBoolean(false)
        fun completeOnce() {
            if (finished.compareAndSet(false, true)) {
                mainHandler.post(onContinue)
            }
        }

        loadedInterstitial = null
        frequencyGate.markShown()

        ad.adEventCallback = object : InterstitialAdEventCallback {
            override fun onAdDismissedFullScreenContent() {
                completeOnce()
            }

            override fun onAdFailedToShowFullScreenContent(
                fullScreenContentError: FullScreenContentError
            ) {
                Log.w(TAG, "Interstitial failed to show: $fullScreenContentError")
                completeOnce()
            }
        }

        runCatching {
            ad.show(activity)
        }.onFailure { error ->
            Log.w(TAG, "Interstitial show threw", error)
            completeOnce()
        }
    }

    /** Returns true if a rewarded free hint offer is allowed under the 10-minute cooldown. */
    fun canOfferRewardedHint(): Boolean = rewardedCooldown.canOffer()

    /**
     * Loads a rewarded ad on demand and displays it to the user.
     * Grants a reward via [onRewardEarned] ONLY when the user finishes earning the reward.
     * Fails silently on no-fill, no-network, or early dismissal without granting any hint.
     */
    fun loadAndShowRewardedHint(
        activity: Activity?,
        onRewardEarned: () -> Unit,
        onFinished: () -> Unit
    ) {
        val finished = AtomicBoolean(false)
        fun finishOnce() {
            if (finished.compareAndSet(false, true)) {
                mainHandler.post(onFinished)
            }
        }

        if (!canOfferRewardedHint() ||
            activity == null ||
            activity.isFinishing ||
            activity.isDestroyed ||
            !rewardedLoading.compareAndSet(false, true)
        ) {
            finishOnce()
            return
        }

        if (!_isInitialized.value && !runCatching { MobileAds.isInitialized }.getOrDefault(false)) {
            rewardedLoading.set(false)
            initialize(activity)
            finishOnce()
            return
        }

        val rewardGranted = AtomicBoolean(false)
        val adRequest = AdRequest.Builder(AdUnits.rewardedAdUnitId).build()
        runCatching {
            RewardedAd.load(
                adRequest,
                object : AdLoadCallback<RewardedAd> {
                    override fun onAdLoaded(ad: RewardedAd) {
                        rewardedLoading.set(false)
                        if (activity.isFinishing || activity.isDestroyed) {
                            finishOnce()
                            return
                        }
                        ad.adEventCallback = object : RewardedAdEventCallback {
                            override fun onAdDismissedFullScreenContent() {
                                finishOnce()
                            }

                            override fun onAdFailedToShowFullScreenContent(
                                fullScreenContentError: FullScreenContentError
                            ) {
                                Log.w(TAG, "Rewarded ad failed to show: $fullScreenContentError")
                                finishOnce()
                            }
                        }
                        runCatching {
                            ad.show(activity) { _ ->
                                if (rewardGranted.compareAndSet(false, true)) {
                                    rewardedCooldown.markRewarded()
                                    mainHandler.post(onRewardEarned)
                                }
                            }
                        }.onFailure { error ->
                            Log.w(TAG, "Rewarded ad show threw", error)
                            finishOnce()
                        }
                    }

                    override fun onAdFailedToLoad(adError: LoadAdError) {
                        rewardedLoading.set(false)
                        Log.w(TAG, "Rewarded ad failed to load: $adError")
                        finishOnce()
                    }
                }
            )
        }.onFailure { error ->
            rewardedLoading.set(false)
            Log.w(TAG, "Rewarded ad load threw", error)
            finishOnce()
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
