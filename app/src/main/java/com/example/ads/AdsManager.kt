package com.example.ads

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.BuildConfig
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsLoadOptions
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.ads.metadata.MetaData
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
 * Unity Ads configuration for Arrow Flow.
 *
 * Confirm exact full IDs for Rewarded and Interstitial from Unity Dashboard -> Placements
 * if any placement name differs from BP_Rewarded_Android / BP_Interstitial_Android.
 */
data class AdsConfig(
    val gameId: String = "800492935",
    val testMode: Boolean = false,
    val childDirected: Boolean = true,
    val interstitialId: String = "BP_Interstitial_Android",
    val rewardedId: String = "BP_Rewarded_Android",
    val bannerId: String = "BP_Banner_Android",
    val fallbackInterstitialId: String = "Interstitial_Android",
    val fallbackRewardedId: String = "Rewarded_Android",
    val fallbackBannerId: String = "Banner_Android",
    val minLevelForInterstitial: Int = 4,
    val interstitialEveryNLevels: Int = 3,
    val interstitialCooldownSeconds: Int = 90,
    val retryInterstitialEveryNFails: Int = 2
)

enum class AdType { INTERSTITIAL, REWARDED, BANNER }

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
    val simulateUnavailable: Boolean = false,
    val logs: List<AdLogEntry> = emptyList()
)

object ConsentBridge {
    var gdprConsent: Boolean = false
        private set
    var privacyConsent: Boolean = false
        private set
    var childDirected: Boolean = true
        private set

    fun applyConsent(accepted: Boolean, childDirectedMode: Boolean, context: Context? = null) {
        gdprConsent = accepted
        privacyConsent = accepted
        childDirected = childDirectedMode

        if (context == null) return
        runCatching {
            val gdprMeta = MetaData(context.applicationContext)
            gdprMeta["gdpr.consent"] = accepted
            gdprMeta.commit()

            val privacyMeta = MetaData(context.applicationContext)
            privacyMeta["privacy.consent"] = accepted
            privacyMeta["privacy.useroveragelimit"] = !childDirectedMode
            privacyMeta["user.nonbehavioral"] = childDirectedMode
            privacyMeta.commit()
        }.onFailure {
            Log.w("ConsentBridge", "MetaData commit skipped: ${it.message}")
        }
    }
}

data class ActiveTestAd(
    val type: AdType,
    val placementId: String,
    val title: String,
    val rewardLabel: String,
    val onCompleted: () -> Unit,
    val onSkippedOrFailed: () -> Unit
)

class AdsManager(
    initialConfig: AdsConfig = AdsConfig()
) {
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
    var simulateUnavailable: Boolean = false
        set(value) {
            field = value
            publishStatus()
        }

    private val _status = MutableStateFlow(
        AdsStatus(testModeEnabled = initialConfig.testMode)
    )
    val status: StateFlow<AdsStatus> = _status.asStateFlow()

    private var activityRef: WeakReference<Activity>? = null
    private var appContext: Context? = null
    private val scope by lazy { CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate) }
    private var initRetryAttempt = 0

    private var lastInterstitialShownAtMs: Long = 0L
    private var completedLevelsSinceAd: Int = 0
    private var failRetriesCount: Int = 0

    private var activeInterstitialPlacementId: String = initialConfig.interstitialId
    private var activeRewardedPlacementId: String = initialConfig.rewardedId
    private var interstitialFallbackTried = false
    private var rewardedFallbackTried = false
    private var interstitialLoadRetries = 0
    private var rewardedLoadRetries = 0

    val logs = mutableListOf<AdLogEntry>()

    var activeTestAd: ActiveTestAd? = null
        private set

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
            simulateUnavailable = simulateUnavailable,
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

    fun setTestMode(enabled: Boolean, reinitialize: Boolean = true) {
        testModeEnabled = enabled
        config = config.copy(testMode = enabled)
        log("config", "Test mode set to $enabled")
        val ctx = appContext
        if (reinitialize && ctx != null && ConsentBridge.gdprConsent) {
            initialized = false
            isInterstitialReady = false
            isRewardedReady = false
            publishStatus()
            initialize(consentAccepted = true, context = ctx)
        } else {
            publishStatus()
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
        ConsentBridge.applyConsent(consentAccepted, config.childDirected, ctx)

        if (ctx == null) {
            initialized = true
            isInterstitialReady = !simulateUnavailable
            isRewardedReady = !simulateUnavailable
            log("init", "Initialized in JVM test mode (gameId=${config.gameId}, childDirected=${config.childDirected})")
            return
        }

        if (UnityAds.isInitialized) {
            initialized = true
            log("init", "UnityAds already initialized (gameId=${config.gameId})")
            loadInterstitial()
            loadRewarded()
            return
        }

        log("init_start", "Initializing UnityAds gameId=${config.gameId}, testMode=$testModeEnabled, childDirected=${config.childDirected}")
        runCatching {
            UnityAds.initialize(
                ctx,
                config.gameId,
                testModeEnabled,
                object : IUnityAdsInitializationListener {
                    override fun onInitializationComplete() {
                        runOnMain {
                            initialized = true
                            initRetryAttempt = 0
                            log("init", "UnityAds ready (gameId=${config.gameId}, testMode=$testModeEnabled)")
                            loadInterstitial()
                            loadRewarded()
                        }
                    }

                    override fun onInitializationFailed(
                        error: UnityAds.UnityAdsInitializationError?,
                        message: String?
                    ) {
                        runOnMain {
                            initialized = false
                            log("init_fail", "${error?.name}: $message")
                            scheduleInitRetry()
                        }
                    }
                }
            )
        }.onFailure { err ->
            log("init_error", err.message ?: "Unknown init error")
            scheduleInitRetry()
        }
    }

    private fun scheduleInitRetry() {
        val ctx = appContext ?: return
        if (!ConsentBridge.gdprConsent || initRetryAttempt >= 4) return
        val delayMs = (2000L shl initRetryAttempt).coerceAtMost(30_000L)
        initRetryAttempt++
        scope.launch {
            delay(delayMs)
            if (!initialized && ConsentBridge.gdprConsent) {
                initialize(consentAccepted = true, context = ctx)
            }
        }
    }

    fun loadInterstitial() {
        if (!initialized || simulateUnavailable) {
            isInterstitialReady = false
            publishStatus()
            return
        }
        if (appContext == null) {
            isInterstitialReady = true
            publishStatus()
            return
        }
        val targetPlacement = activeInterstitialPlacementId
        runCatching {
            UnityAds.load(targetPlacement, UnityAdsLoadOptions(), object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementId: String) {
                    runOnMain {
                        isInterstitialReady = true
                        interstitialLoadRetries = 0
                        log("load", "Interstitial loaded: $placementId")
                    }
                }

                override fun onUnityAdsFailedToLoad(
                    placementId: String,
                    error: UnityAds.UnityAdsLoadError,
                    message: String
                ) {
                    runOnMain {
                        isInterstitialReady = false
                        val isBiddingErr = error == UnityAds.UnityAdsLoadError.INVALID_ARGUMENT ||
                            message.contains("adMarkup", ignoreCase = true) ||
                            message.contains("objectId", ignoreCase = true) ||
                            message.contains("bidding", ignoreCase = true)
                        if (isBiddingErr && !interstitialFallbackTried &&
                            targetPlacement != config.fallbackInterstitialId
                        ) {
                            interstitialFallbackTried = true
                            activeInterstitialPlacementId = config.fallbackInterstitialId
                            log("load_fallback", "$placementId failed ($message); falling back to ${config.fallbackInterstitialId}")
                            loadInterstitial()
                        } else {
                            log("load_fail", "$placementId: ${error.name} - $message")
                            if (!isBiddingErr && interstitialLoadRetries < 3) {
                                interstitialLoadRetries++
                                scope.launch {
                                    delay(10_000L * interstitialLoadRetries)
                                    loadInterstitial()
                                }
                            }
                        }
                    }
                }
            })
        }.onFailure {
            isInterstitialReady = false
            log("load_fail", "$targetPlacement: ${it.message}")
        }
    }

    fun loadRewarded() {
        if (!initialized || simulateUnavailable) {
            isRewardedReady = false
            publishStatus()
            return
        }
        if (appContext == null) {
            isRewardedReady = true
            publishStatus()
            return
        }
        val targetPlacement = activeRewardedPlacementId
        runCatching {
            UnityAds.load(targetPlacement, UnityAdsLoadOptions(), object : IUnityAdsLoadListener {
                override fun onUnityAdsAdLoaded(placementId: String) {
                    runOnMain {
                        isRewardedReady = true
                        rewardedLoadRetries = 0
                        log("load", "Rewarded loaded: $placementId")
                    }
                }

                override fun onUnityAdsFailedToLoad(
                    placementId: String,
                    error: UnityAds.UnityAdsLoadError,
                    message: String
                ) {
                    runOnMain {
                        isRewardedReady = false
                        val isBiddingErr = error == UnityAds.UnityAdsLoadError.INVALID_ARGUMENT ||
                            message.contains("adMarkup", ignoreCase = true) ||
                            message.contains("objectId", ignoreCase = true) ||
                            message.contains("bidding", ignoreCase = true)
                        if (isBiddingErr && !rewardedFallbackTried &&
                            targetPlacement != config.fallbackRewardedId
                        ) {
                            rewardedFallbackTried = true
                            activeRewardedPlacementId = config.fallbackRewardedId
                            log("load_fallback", "$placementId failed ($message); falling back to ${config.fallbackRewardedId}")
                            loadRewarded()
                        } else {
                            log("load_fail", "$placementId: ${error.name} - $message")
                            if (!isBiddingErr && rewardedLoadRetries < 3) {
                                rewardedLoadRetries++
                                scope.launch {
                                    delay(10_000L * rewardedLoadRetries)
                                    loadRewarded()
                                }
                            }
                        }
                    }
                }
            })
        }.onFailure {
            isRewardedReady = false
            log("load_fail", "$targetPlacement: ${it.message}")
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
        if (adsRemoved || !initialized || simulateUnavailable) {
            log("skip", "Interstitial skipped (adsRemoved=$adsRemoved, init=$initialized)")
            onClosed()
            return
        }

        val activity = currentActivity()
        if (activity != null && !activity.isFinishing && !activity.isDestroyed && isInterstitialReady) {
            isInterstitialReady = false
            lastInterstitialShownAtMs = System.currentTimeMillis()
            completedLevelsSinceAd = 0
            val showPlacement = activeInterstitialPlacementId
            log("show", showPlacement)
            runCatching {
                UnityAds.show(
                    activity,
                    showPlacement,
                    UnityAdsShowOptions(),
                    object : IUnityAdsShowListener {
                        override fun onUnityAdsShowFailure(
                            placementId: String,
                            error: UnityAds.UnityAdsShowError,
                            message: String
                        ) {
                            runOnMain {
                                log("show_fail", "$placementId: ${error.name} - $message")
                                loadInterstitial()
                                onClosed()
                            }
                        }

                        override fun onUnityAdsShowStart(placementId: String) {
                            runOnMain { log("show_start", placementId) }
                        }

                        override fun onUnityAdsShowClick(placementId: String) {
                            runOnMain { log("click", placementId) }
                        }

                        override fun onUnityAdsShowComplete(
                            placementId: String,
                            state: UnityAds.UnityAdsShowCompletionState
                        ) {
                            runOnMain {
                                log("complete", "$placementId (${state.name})")
                                loadInterstitial()
                                onClosed()
                            }
                        }
                    }
                )
            }.onFailure {
                log("show_error", it.message ?: "Interstitial show failed")
                loadInterstitial()
                onClosed()
            }
            return
        }

        if (testModeEnabled && appContext != null && !simulateUnavailable) {
            lastInterstitialShownAtMs = System.currentTimeMillis()
            completedLevelsSinceAd = 0
            activeTestAd = ActiveTestAd(
                type = AdType.INTERSTITIAL,
                placementId = config.interstitialId,
                title = "Unity Ads Test Preview — Interstitial",
                rewardLabel = "",
                onCompleted = {
                    activeTestAd = null
                    log("complete_fallback", config.interstitialId)
                    loadInterstitial()
                    onClosed()
                },
                onSkippedOrFailed = {
                    activeTestAd = null
                    loadInterstitial()
                    onClosed()
                }
            )
        } else {
            log("not_ready", "Interstitial not ready (${config.interstitialId})")
            loadInterstitial()
            onClosed()
        }
    }

    fun showRewarded(
        placementLabel: String,
        onRewarded: () -> Unit,
        onUnavailable: () -> Unit
    ) {
        if (!initialized || simulateUnavailable) {
            log("fail", "Rewarded unavailable ($placementLabel)")
            onUnavailable()
            loadRewarded()
            return
        }

        val activity = currentActivity()
        if (activity != null && !activity.isFinishing && !activity.isDestroyed && isRewardedReady) {
            isRewardedReady = false
            val showPlacement = activeRewardedPlacementId
            log("show", "$showPlacement ($placementLabel)")
            runCatching {
                UnityAds.show(
                    activity,
                    showPlacement,
                    UnityAdsShowOptions(),
                    object : IUnityAdsShowListener {
                        override fun onUnityAdsShowFailure(
                            placementId: String,
                            error: UnityAds.UnityAdsShowError,
                            message: String
                        ) {
                            runOnMain {
                                log("show_fail", "$placementId: ${error.name} - $message")
                                loadRewarded()
                                onUnavailable()
                            }
                        }

                        override fun onUnityAdsShowStart(placementId: String) {
                            runOnMain { log("show_start", placementId) }
                        }

                        override fun onUnityAdsShowClick(placementId: String) {
                            runOnMain { log("click", placementId) }
                        }

                        override fun onUnityAdsShowComplete(
                            placementId: String,
                            state: UnityAds.UnityAdsShowCompletionState
                        ) {
                            runOnMain {
                                log("complete", "$placementId (${state.name})")
                                loadRewarded()
                                if (state == UnityAds.UnityAdsShowCompletionState.COMPLETED) {
                                    onRewarded()
                                } else {
                                    onUnavailable()
                                }
                            }
                        }
                    }
                )
            }.onFailure {
                log("show_error", it.message ?: "Rewarded show failed")
                loadRewarded()
                onUnavailable()
            }
            return
        }

        if (testModeEnabled && !simulateUnavailable) {
            activeTestAd = ActiveTestAd(
                type = AdType.REWARDED,
                placementId = config.rewardedId,
                title = "Unity Ads Test Preview — Rewarded",
                rewardLabel = placementLabel,
                onCompleted = {
                    activeTestAd = null
                    log("complete_fallback", "${config.rewardedId} ($placementLabel)")
                    loadRewarded()
                    onRewarded()
                },
                onSkippedOrFailed = {
                    activeTestAd = null
                    log("fail", "Rewarded skipped ($placementLabel)")
                    loadRewarded()
                    onUnavailable()
                }
            )
        } else {
            log("not_ready", "Rewarded not ready (${config.rewardedId})")
            loadRewarded()
            onUnavailable()
        }
    }

    fun dismissTestAd(completed: Boolean) {
        val current = activeTestAd ?: return
        if (completed) current.onCompleted() else current.onSkippedOrFailed()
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
