package com.example.data

import android.app.Activity
import android.content.Context
import com.example.ui.components.AdMobConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardItem
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Manages real Google Mobile Ads SDK initialization, preloading, and display
 * for Interstitial and Rewarded ads without ever blocking app flow if ads fail to load.
 */
object AdMobManager {

    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val initialized = AtomicBoolean(false)
    private val sdkReady = AtomicBoolean(false)
    private val isLoadingInterstitial = AtomicBoolean(false)
    private val isLoadingRewarded = AtomicBoolean(false)
    private val isShowingRewarded = AtomicBoolean(false)

    @Volatile
    private var interstitialAd: InterstitialAd? = null

    @Volatile
    private var rewardedAd: RewardedAd? = null

    @Volatile
    private var lastInterstitialUnitId: String = AdMobConfig.DEFAULT_INTERSTITIAL_AD_ID

    @Volatile
    private var lastRewardedUnitId: String = AdMobConfig.DEFAULT_REWARDED_AD_ID

    private val _isSdkInitialized = MutableStateFlow(false)
    val isSdkInitialized: StateFlow<Boolean> = _isSdkInitialized.asStateFlow()

    private val _isRewardedReady = MutableStateFlow(false)
    val isRewardedReady: StateFlow<Boolean> = _isRewardedReady.asStateFlow()

    fun initialize(
        context: Context,
        interstitialAdUnitId: String = AdMobConfig.DEFAULT_INTERSTITIAL_AD_ID,
        rewardedAdUnitId: String = AdMobConfig.DEFAULT_REWARDED_AD_ID,
    ) {
        val appContext = context.applicationContext
        lastInterstitialUnitId = interstitialAdUnitId.trim().ifBlank { AdMobConfig.DEFAULT_INTERSTITIAL_AD_ID }
        lastRewardedUnitId = rewardedAdUnitId.trim().ifBlank { AdMobConfig.DEFAULT_REWARDED_AD_ID }

        if (!initialized.compareAndSet(false, true)) {
            if (sdkReady.get()) {
                preloadAll(appContext, lastInterstitialUnitId, lastRewardedUnitId)
            }
            return
        }

        mainScope.launch {
            runCatching {
                MobileAds.initialize(appContext) {
                    sdkReady.set(true)
                    _isSdkInitialized.value = true
                    preloadAll(appContext, lastInterstitialUnitId, lastRewardedUnitId)
                }
            }.onFailure {
                // Allow retry if initialization failed unexpectedly
                initialized.set(false)
                sdkReady.set(false)
                _isSdkInitialized.value = false
            }
        }
    }

    fun updateAdUnitIds(
        context: Context,
        interstitialAdUnitId: String,
        rewardedAdUnitId: String,
    ) {
        val cleanInterstitial = interstitialAdUnitId.trim().ifBlank { AdMobConfig.DEFAULT_INTERSTITIAL_AD_ID }
        val cleanRewarded = rewardedAdUnitId.trim().ifBlank { AdMobConfig.DEFAULT_REWARDED_AD_ID }
        if (cleanInterstitial != lastInterstitialUnitId) {
            lastInterstitialUnitId = cleanInterstitial
            interstitialAd = null
            if (sdkReady.get()) {
                loadInterstitialAd(context.applicationContext, cleanInterstitial)
            }
        }
        if (cleanRewarded != lastRewardedUnitId) {
            lastRewardedUnitId = cleanRewarded
            rewardedAd = null
            _isRewardedReady.value = false
            if (sdkReady.get()) {
                loadRewardedAd(context.applicationContext, cleanRewarded)
            }
        }
    }

    fun preloadAll(
        context: Context,
        interstitialAdUnitId: String = lastInterstitialUnitId,
        rewardedAdUnitId: String = lastRewardedUnitId,
    ) {
        if (!sdkReady.get()) return
        val appContext = context.applicationContext
        loadInterstitialAd(appContext, interstitialAdUnitId)
        loadRewardedAd(appContext, rewardedAdUnitId)
    }

    fun loadInterstitialAd(
        context: Context,
        adUnitId: String = lastInterstitialUnitId,
    ) {
        val resolvedId = adUnitId.trim().ifBlank { AdMobConfig.DEFAULT_INTERSTITIAL_AD_ID }
        lastInterstitialUnitId = resolvedId
        if (!sdkReady.get() || interstitialAd != null) return
        if (!isLoadingInterstitial.compareAndSet(false, true)) return

        val appContext = context.applicationContext
        mainScope.launch {
            runCatching {
                val request = AdRequest.Builder().build()
                InterstitialAd.load(
                    appContext,
                    resolvedId,
                    request,
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            interstitialAd = ad
                            isLoadingInterstitial.set(false)
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            interstitialAd = null
                            isLoadingInterstitial.set(false)
                        }
                    },
                )
            }.onFailure {
                interstitialAd = null
                isLoadingInterstitial.set(false)
            }
        }
    }

    /**
     * Shows a preloaded InterstitialAd if ready, preloads the next one upon close/failure,
     * and ALWAYS invokes [onFinished] so user navigation/video playback never gets stuck.
     */
    fun showInterstitialAd(
        activity: Activity?,
        adUnitId: String = lastInterstitialUnitId,
        onFinished: () -> Unit,
    ) {
        val resolvedId = adUnitId.trim().ifBlank { AdMobConfig.DEFAULT_INTERSTITIAL_AD_ID }
        lastInterstitialUnitId = resolvedId

        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            onFinished()
            return
        }

        val ad = interstitialAd
        if (ad == null) {
            loadInterstitialAd(activity.applicationContext, resolvedId)
            onFinished()
            return
        }

        interstitialAd = null
        val appContext = activity.applicationContext
        var finished = false
        fun finishOnce() {
            if (!finished) {
                finished = true
                onFinished()
            }
        }

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                loadInterstitialAd(appContext, resolvedId)
                finishOnce()
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                loadInterstitialAd(appContext, resolvedId)
                finishOnce()
            }
        }

        runCatching {
            ad.show(activity)
        }.onFailure {
            loadInterstitialAd(appContext, resolvedId)
            finishOnce()
        }
    }

    fun loadRewardedAd(
        context: Context,
        adUnitId: String = lastRewardedUnitId,
    ) {
        val resolvedId = adUnitId.trim().ifBlank { AdMobConfig.DEFAULT_REWARDED_AD_ID }
        lastRewardedUnitId = resolvedId
        if (!sdkReady.get()) {
            _isRewardedReady.value = false
            return
        }
        if (rewardedAd != null) {
            _isRewardedReady.value = true
            return
        }
        if (!isLoadingRewarded.compareAndSet(false, true)) return

        val appContext = context.applicationContext
        mainScope.launch {
            runCatching {
                val request = AdRequest.Builder().build()
                RewardedAd.load(
                    appContext,
                    resolvedId,
                    request,
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            rewardedAd = ad
                            _isRewardedReady.value = true
                            isLoadingRewarded.set(false)
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            rewardedAd = null
                            _isRewardedReady.value = false
                            isLoadingRewarded.set(false)
                        }
                    },
                )
            }.onFailure {
                rewardedAd = null
                _isRewardedReady.value = false
                isLoadingRewarded.set(false)
            }
        }
    }

    /**
     * Shows a preloaded RewardedAd with strict single-impression & single-reward guards.
     * [onUserEarnedReward] is invoked at most once per ad and ONLY when the user finishes watching the ad completely.
     * If dismissed early, [onClosedWithoutReward] is invoked instead.
     * Always preloads the next RewardedAd after close/failure and never crashes if unavailable.
     */
    fun showRewardedAd(
        activity: Activity?,
        adUnitId: String = lastRewardedUnitId,
        onUserEarnedReward: (RewardItem?) -> Unit,
        onClosedWithoutReward: () -> Unit,
        onAdUnavailable: () -> Unit,
    ) {
        val resolvedId = adUnitId.trim().ifBlank { AdMobConfig.DEFAULT_REWARDED_AD_ID }
        lastRewardedUnitId = resolvedId

        if (!isShowingRewarded.compareAndSet(false, true)) {
            return
        }

        if (activity == null || activity.isFinishing || activity.isDestroyed) {
            isShowingRewarded.set(false)
            onAdUnavailable()
            return
        }

        val ad = rewardedAd
        if (ad == null) {
            _isRewardedReady.value = false
            loadRewardedAd(activity.applicationContext, resolvedId)
            isShowingRewarded.set(false)
            onAdUnavailable()
            return
        }

        rewardedAd = null
        _isRewardedReady.value = false
        val appContext = activity.applicationContext
        val rewardGranted = AtomicBoolean(false)

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isShowingRewarded.set(false)
                loadRewardedAd(appContext, resolvedId)
                if (!rewardGranted.get()) {
                    onClosedWithoutReward()
                }
            }

            override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                isShowingRewarded.set(false)
                loadRewardedAd(appContext, resolvedId)
                if (!rewardGranted.get()) {
                    onAdUnavailable()
                }
            }
        }

        runCatching {
            ad.show(activity) { rewardItem ->
                if (rewardGranted.compareAndSet(false, true)) {
                    onUserEarnedReward(rewardItem)
                }
            }
        }.onFailure {
            isShowingRewarded.set(false)
            loadRewardedAd(appContext, resolvedId)
            if (!rewardGranted.get()) {
                onAdUnavailable()
            }
        }
    }
}
