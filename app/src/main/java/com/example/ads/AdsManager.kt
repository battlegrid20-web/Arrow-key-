package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAd
import com.google.android.gms.ads.rewardedinterstitial.RewardedInterstitialAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * Google Mobile Ads (AdMob) configuration for Arrow Flow.
 */
data class AdsConfig(
    val appId: String = "ca-app-pub-9273232147125452~1938855780",
    val bannerUnitId: String = "ca-app-pub-9273232147125452/4784510973",
    val interstitialUnitId: String = "ca-app-pub-9273232147125452/1827175142",
    val rewardedInterstitialUnitId: String = "ca-app-pub-9273232147125452/4401367596",
    val testMode: Boolean = false,
    val minLevelForInterstitial: Int = 4,
    val interstitialEveryNLevels: Int = 3,
    val interstitialCooldownSeconds: Int = 90,
    val retryInterstitialEveryNFails: Int = 2
)

data class AdLogEntry(
    val timestampMs: Long,
    val event: String,
    val detail: String
)

data class AdsStatus(
    val initialized: Boolean = false,
    val isInterstitialReady: Boolean = false,
    val isRewardedReady: Boolean = false,
    val testModeEnabled: Boolean = false,
    val logs: List<AdLogEntry> = emptyList()
)

class AdsManager(
    initialConfig: AdsConfig = AdsConfig()
) {
    companion object {
        private const val TAG = "AdsManager"
        private const val TEST_BANNER_UNIT_ID = "ca-app-pub-3940256099942544/6300978111"
        private const val TEST_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/1033173712"
        private const val TEST_REWARDED_INTERSTITIAL_UNIT_ID = "ca-app-pub-3940256099942544/5354046379"
    }

    var config: AdsConfig = initialConfig
        private set

    var testModeEnabled: Boolean = initialConfig.testMode
        private set

    var initialized: Boolean = false
        private set
    var isInterstitialReady: Boolean = false
        private set
    var isRewardedReady: Boolean = false
        private set

    private val _status = MutableStateFlow(
        AdsStatus(testModeEnabled = initialConfig.testMode)
    )
    val status: StateFlow<AdsStatus> = _status.asStateFlow()

    private var activityRef: WeakReference<Activity>? = null
    private var appContext: Context? = null
    private val scope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }

    private var isInitializing = false
    private var interstitialAd: InterstitialAd? = null
    private var rewardedInterstitialAd: RewardedInterstitialAd? = null
    private var isLoadingInterstitial = false
    private var isLoadingRewarded = false
    private var interstitialLoadRetries = 0
    private var rewardedLoadRetries = 0

    private var lastInterstitialShownAtMs: Long = 0L
    private var completedLevelsSinceAd: Int = 0
    private var failRetriesCount: Int = 0

    val logs = mutableListOf<AdLogEntry>()

    fun activeBannerUnitId(): String =
        if (testModeEnabled) TEST_BANNER_UNIT_ID else config.bannerUnitId

    fun activeInterstitialUnitId(): String =
        if (testModeEnabled) TEST_INTERSTITIAL_UNIT_ID else config.interstitialUnitId

    fun activeRewardedInterstitialUnitId(): String =
        if (testModeEnabled) TEST_REWARDED_INTERSTITIAL_UNIT_ID else config.rewardedInterstitialUnitId

    private fun runOnMain(block: () -> Unit) {
        if (appContext == null) {
            block()
            return
        }
        val mainLooper = Looper.getMainLooper()
        if (Looper.myLooper() == mainLooper) {
            block()
        } else {
            Handler(mainLooper).post(block)
        }
    }

    private fun publishStatus() {
        _status.value = AdsStatus(
            initialized = initialized,
            isInterstitialReady = isInterstitialReady,
            isRewardedReady = isRewardedReady,
            testModeEnabled = testModeEnabled,
            logs = logs.toList()
        )
    }

    fun attachActivity(activity: Activity?) {
        activityRef = activity?.let { WeakReference(it) }
        if (activity != null && appContext == null) {
            appContext = activity.applicationContext
        }
    }

    fun currentActivity(): Activity? = activityRef?.get()

    fun setTestMode(enabled: Boolean) {
        testModeEnabled = enabled
        config = config.copy(testMode = enabled)
        interstitialAd = null
        rewardedInterstitialAd = null
        isInterstitialReady = false
        isRewardedReady = false
        interstitialLoadRetries = 0
        rewardedLoadRetries = 0
        log("config", "AdMob test ad units ${if (enabled) "enabled" else "disabled"}")
        if (initialized) {
            loadInterstitial()
            loadRewardedInterstitial()
        }
    }

    fun initialize(consentAccepted: Boolean, context: Context? = null) {
        if (context != null) {
            appContext = context.applicationContext
        }
        if (!consentAccepted) {
            log("init_blocked", "Consent not yet accepted")
            return
        }

        val ctx = appContext
        if (ctx == null) {
            initialized = true
            isInterstitialReady = true
            isRewardedReady = true
            log("init", "Initialized in JVM test mode (appId=${config.appId})")
            return
        }

        runOnMain {
            if (initialized) {
                loadInterstitial()
                loadRewardedInterstitial()
                return@runOnMain
            }
            if (isInitializing) return@runOnMain
            isInitializing = true

            log("init_start", "Initializing Google Mobile Ads (appId=${config.appId})")
            scope.launch(Dispatchers.IO) {
                runCatching {
                    val requestConfiguration = RequestConfiguration.Builder().build()
                    MobileAds.setRequestConfiguration(requestConfiguration)
                    MobileAds.initialize(ctx) {
                        runOnMain {
                            isInitializing = false
                            initialized = true
                            log("init", "MobileAds ready (appId=${config.appId})")
                            loadInterstitial()
                            loadRewardedInterstitial()
                        }
                    }
                }.onFailure { err ->
                    runOnMain {
                        isInitializing = false
                        initialized = false
                        Log.w(TAG, "MobileAds initialization failed: ${err.message}", err)
                        log("init_error", err.message ?: "Unknown MobileAds init error")
                    }
                }
            }
        }
    }

    fun loadInterstitial() {
        if (!initialized) {
            interstitialAd = null
            isInterstitialReady = false
            publishStatus()
            return
        }
        val ctx = appContext
        if (ctx == null) {
            isInterstitialReady = true
            publishStatus()
            return
        }

        runOnMain {
            if (isLoadingInterstitial || interstitialAd != null) return@runOnMain
            isLoadingInterstitial = true
            val unitId = activeInterstitialUnitId()
            runCatching {
                InterstitialAd.load(
                    ctx,
                    unitId,
                    AdRequest.Builder().build(),
                    object : InterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: InterstitialAd) {
                            runOnMain {
                                isLoadingInterstitial = false
                                interstitialAd = ad
                                isInterstitialReady = true
                                interstitialLoadRetries = 0
                                log("load", "Interstitial loaded ($unitId)")
                            }
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            runOnMain {
                                isLoadingInterstitial = false
                                interstitialAd = null
                                isInterstitialReady = false
                                log("load_fail", "Interstitial ($unitId, code=${loadAdError.code}): ${loadAdError.message}")
                                if (interstitialLoadRetries < 3) {
                                    interstitialLoadRetries++
                                    val retryDelay = 15_000L * interstitialLoadRetries
                                    scope.launch {
                                        delay(retryDelay)
                                        loadInterstitial()
                                    }
                                }
                            }
                        }
                    }
                )
            }.onFailure { err ->
                isLoadingInterstitial = false
                interstitialAd = null
                isInterstitialReady = false
                Log.w(TAG, "InterstitialAd.load threw: ${err.message}", err)
                log("load_fail", "Interstitial exception: ${err.message}")
            }
        }
    }

    fun loadRewardedInterstitial() {
        if (!initialized) {
            rewardedInterstitialAd = null
            isRewardedReady = false
            publishStatus()
            return
        }
        val ctx = appContext
        if (ctx == null) {
            isRewardedReady = true
            publishStatus()
            return
        }

        runOnMain {
            if (isLoadingRewarded || rewardedInterstitialAd != null) return@runOnMain
            isLoadingRewarded = true
            val unitId = activeRewardedInterstitialUnitId()
            runCatching {
                RewardedInterstitialAd.load(
                    ctx,
                    unitId,
                    AdRequest.Builder().build(),
                    object : RewardedInterstitialAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedInterstitialAd) {
                            runOnMain {
                                isLoadingRewarded = false
                                rewardedInterstitialAd = ad
                                isRewardedReady = true
                                rewardedLoadRetries = 0
                                log("load", "RewardedInterstitial loaded ($unitId)")
                            }
                        }

                        override fun onAdFailedToLoad(loadAdError: LoadAdError) {
                            runOnMain {
                                isLoadingRewarded = false
                                rewardedInterstitialAd = null
                                isRewardedReady = false
                                log("load_fail", "RewardedInterstitial ($unitId, code=${loadAdError.code}): ${loadAdError.message}")
                                if (rewardedLoadRetries < 3) {
                                    rewardedLoadRetries++
                                    val retryDelay = 15_000L * rewardedLoadRetries
                                    scope.launch {
                                        delay(retryDelay)
                                        loadRewardedInterstitial()
                                    }
                                }
                            }
                        }
                    }
                )
            }.onFailure { err ->
                isLoadingRewarded = false
                rewardedInterstitialAd = null
                isRewardedReady = false
                Log.w(TAG, "RewardedInterstitialAd.load threw: ${err.message}", err)
                log("load_fail", "RewardedInterstitial exception: ${err.message}")
            }
        }
    }

    fun shouldShowInterstitialOnLevelComplete(
        levelNumber: Int,
        adsRemoved: Boolean,
        justWatchedRewarded: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (adsRemoved || !initialized || justWatchedRewarded) return false
        if (levelNumber < config.minLevelForInterstitial) return false
        completedLevelsSinceAd++
        if (completedLevelsSinceAd < config.interstitialEveryNLevels) return false
        val elapsedSec = (nowMs - lastInterstitialShownAtMs) / 1000L
        return elapsedSec >= config.interstitialCooldownSeconds
    }

    fun shouldShowInterstitialOnRetry(
        levelNumber: Int,
        adsRemoved: Boolean,
        nowMs: Long = System.currentTimeMillis()
    ): Boolean {
        if (adsRemoved || !initialized) return false
        if (levelNumber < config.minLevelForInterstitial) return false
        failRetriesCount++
        if (failRetriesCount % config.retryInterstitialEveryNFails != 0) return false
        val elapsedSec = (nowMs - lastInterstitialShownAtMs) / 1000L
        return elapsedSec >= config.interstitialCooldownSeconds
    }

    fun showInterstitial(adsRemoved: Boolean, onClosed: () -> Unit) {
        var closedCalled = false
        fun finishOnce() {
            if (!closedCalled) {
                closedCalled = true
                onClosed()
            }
        }

        if (adsRemoved || !initialized) {
            log("skip", "Interstitial skipped (adsRemoved=$adsRemoved, init=$initialized)")
            finishOnce()
            return
        }

        val activity = currentActivity()
        val ad = interstitialAd
        if (activity != null && !activity.isFinishing && !activity.isDestroyed && ad != null) {
            interstitialAd = null
            isInterstitialReady = false
            lastInterstitialShownAtMs = System.currentTimeMillis()
            completedLevelsSinceAd = 0
            val unitId = activeInterstitialUnitId()
            log("show", "Interstitial ($unitId)")

            runCatching {
                ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdShowedFullScreenContent() {
                        runOnMain { log("show_start", "Interstitial ($unitId)") }
                    }

                    override fun onAdClicked() {
                        runOnMain { log("click", "Interstitial ($unitId)") }
                    }

                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        runOnMain {
                            log("show_fail", "Interstitial ($unitId, code=${adError.code}): ${adError.message}")
                            loadInterstitial()
                            finishOnce()
                        }
                    }

                    override fun onAdDismissedFullScreenContent() {
                        runOnMain {
                            log("complete", "Interstitial dismissed ($unitId)")
                            loadInterstitial()
                            finishOnce()
                        }
                    }
                }
                ad.show(activity)
            }.onFailure { err ->
                Log.w(TAG, "Interstitial show failed: ${err.message}", err)
                log("show_error", err.message ?: "Interstitial show failed")
                loadInterstitial()
                finishOnce()
            }
        } else {
            log("not_ready", "Interstitial not ready")
            loadInterstitial()
            finishOnce()
        }
    }

    fun showRewardedInterstitial(
        placementLabel: String,
        onRewarded: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        var finished = false
        fun finishReward() {
            if (!finished) {
                finished = true
                onRewarded()
            }
        }
        fun finishUnavailable() {
            if (!finished) {
                finished = true
                onUnavailable()
            }
        }

        if (!initialized) {
            log("fail", "RewardedInterstitial unavailable ($placementLabel)")
            finishUnavailable()
            return
        }

        val activity = currentActivity()
        val ad = rewardedInterstitialAd
        if (activity != null && !activity.isFinishing && !activity.isDestroyed && ad != null) {
            rewardedInterstitialAd = null
            isRewardedReady = false
            val unitId = activeRewardedInterstitialUnitId()
            var rewardEarned = false
            log("show", "RewardedInterstitial ($unitId) · $placementLabel")

            runCatching {
                ad.fullScreenContentCallback = object : FullScreenContentCallback() {
                    override fun onAdShowedFullScreenContent() {
                        runOnMain { log("show_start", "RewardedInterstitial ($unitId)") }
                    }

                    override fun onAdClicked() {
                        runOnMain { log("click", "RewardedInterstitial ($unitId)") }
                    }

                    override fun onAdFailedToShowFullScreenContent(adError: AdError) {
                        runOnMain {
                            log("show_fail", "RewardedInterstitial ($unitId, code=${adError.code}): ${adError.message}")
                            loadRewardedInterstitial()
                            finishUnavailable()
                        }
                    }

                    override fun onAdDismissedFullScreenContent() {
                        runOnMain {
                            log("complete", "RewardedInterstitial dismissed (rewardEarned=$rewardEarned)")
                            loadRewardedInterstitial()
                            if (rewardEarned) {
                                finishReward()
                            } else {
                                finishUnavailable()
                            }
                        }
                    }
                }

                ad.show(activity) { rewardItem ->
                    rewardEarned = true
                    log("reward", "Earned ${rewardItem.amount} ${rewardItem.type} ($placementLabel)")
                }
            }.onFailure { err ->
                Log.w(TAG, "RewardedInterstitial show failed: ${err.message}", err)
                log("show_error", err.message ?: "RewardedInterstitial show failed")
                loadRewardedInterstitial()
                finishUnavailable()
            }
        } else {
            log("not_ready", "RewardedInterstitial not ready ($placementLabel)")
            loadRewardedInterstitial()
            finishUnavailable()
        }
    }

    fun logBannerEvent(event: String, detail: String) {
        log(event, detail)
    }

    private fun log(event: String, detail: String) {
        logs.add(0, AdLogEntry(System.currentTimeMillis(), event, detail))
        if (logs.size > 30) logs.removeAt(logs.lastIndex)
        publishStatus()
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

class IapManager {
    fun purchaseRemoveAds(onSuccess: () -> Unit) {
        onSuccess()
    }

    fun restorePurchases(currentlyAdsRemoved: Boolean, onResult: (Boolean) -> Unit) {
        onResult(currentlyAdsRemoved)
    }
}
