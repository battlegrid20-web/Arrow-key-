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
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.ads.metadata.MetaData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference

/**
 * Unity Ads configuration for Arrow Flow.
 * Runs in live mode (testMode = false) across both debug and release builds.
 */
data class AdsConfig(
    val gameId: String = "800492935",
    val projectId: String = "4a8d0aaf-7684-4698-992b-d8f5c71576d9",
    val bannerPlacementId: String = "AP_Banner_Android",
    val secondaryBannerPlacementId: String = "AP_Banner_Android",
    val interstitialPlacementId: String = "BP_Interstitial_Android",
    val rewardedPlacementId: String = "BP_Rewarded_Android",
    val testMode: Boolean = BuildConfig.UNITY_ADS_TEST_MODE,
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
    val testModeEnabled: Boolean = BuildConfig.UNITY_ADS_TEST_MODE,
    val lastBannerMessage: String = "",
    val logs: List<AdLogEntry> = emptyList()
)

class AdsManager(
    initialConfig: AdsConfig = AdsConfig()
) {
    companion object {
        private const val TAG = "AdsManager"
        private const val MAX_LOAD_RETRIES = 3
        private const val BASE_RETRY_DELAY_MS = 15_000L
        private const val MIN_RELOAD_INTERVAL_MS = 10_000L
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
    private val scopeJob = SupervisorJob()
    private val scope by lazy { CoroutineScope(scopeJob + Dispatchers.Main.immediate) }

    @Volatile private var released = false
    private var isInitializing = false
    private var isLoadingInterstitial = false
    private var isLoadingRewarded = false
    private var interstitialLoadRetries = 0
    private var rewardedLoadRetries = 0
    private var initRetries = 0
    private var initRetryJob: Job? = null
    private var interstitialRetryJob: Job? = null
    private var rewardedRetryJob: Job? = null
    private var lastInterstitialLoadAttemptMs = 0L
    private var lastRewardedLoadAttemptMs = 0L
    private var lastBannerMessage: String = ""

    private var lastInterstitialShownAtMs: Long = 0L
    private var completedLevelsSinceAd: Int = 0
    private var failRetriesCount: Int = 0
    private val bannerCooldownUntilMs = HashMap<String, Long>()
    private val bannerNoFillCounts = HashMap<String, Int>()

    val logs = mutableListOf<AdLogEntry>()

    fun activeBannerPlacementId(): String = config.bannerPlacementId

    fun canLoadBanner(placementId: String, nowMs: Long = System.currentTimeMillis()): Boolean {
        val until = bannerCooldownUntilMs[placementId] ?: 0L
        return nowMs >= until
    }

    fun recordBannerLoadSuccess(placementId: String) {
        bannerCooldownUntilMs.remove(placementId)
        bannerNoFillCounts.remove(placementId)
    }

    fun recordBannerNoFill(placementId: String, nowMs: Long = System.currentTimeMillis()): Long {
        val count = (bannerNoFillCounts[placementId] ?: 0) + 1
        bannerNoFillCounts[placementId] = count
        val backoffMs = when (count) {
            1 -> 60_000L
            2 -> 180_000L
            else -> 300_000L
        }
        bannerCooldownUntilMs[placementId] = nowMs + backoffMs
        return backoffMs
    }

    fun clearBannerCooldown(placementId: String) {
        bannerCooldownUntilMs.remove(placementId)
        bannerNoFillCounts.remove(placementId)
    }

    fun bannerPlacementForSlot(isTopBanner: Boolean): String =
        if (isTopBanner && config.secondaryBannerPlacementId.isNotBlank()) {
            config.secondaryBannerPlacementId
        } else {
            config.bannerPlacementId
        }

    fun bannerPlacementCandidates(): List<String> =
        listOf(config.bannerPlacementId, config.secondaryBannerPlacementId)
            .filter { it.isNotBlank() }
            .distinct()

    fun activeInterstitialPlacementId(): String = config.interstitialPlacementId

    fun activeRewardedPlacementId(): String = config.rewardedPlacementId

    private fun runOnMain(block: () -> Unit) {
        if (released) return
        if (appContext == null) {
            block()
            return
        }
        val mainLooper = Looper.getMainLooper()
        if (Looper.myLooper() == mainLooper) {
            block()
        } else {
            Handler(mainLooper).post {
                if (!released) block()
            }
        }
    }

    private fun publishStatus() {
        _status.value = AdsStatus(
            initialized = initialized,
            isInterstitialReady = isInterstitialReady,
            isRewardedReady = isRewardedReady,
            testModeEnabled = testModeEnabled,
            lastBannerMessage = lastBannerMessage,
            logs = logs.toList()
        )
    }

    fun attachActivity(activity: Activity?) {
        if (released) return
        activityRef = activity?.let { WeakReference(it) }
        if (activity != null && appContext == null) {
            appContext = activity.applicationContext
        }
    }

    fun currentActivity(): Activity? = activityRef?.get()

    fun setTestMode(enabled: Boolean) {
        if (released) return
        testModeEnabled = enabled
        config = config.copy(testMode = enabled)
        isInterstitialReady = false
        isRewardedReady = false
        interstitialLoadRetries = 0
        rewardedLoadRetries = 0
        interstitialRetryJob?.cancel()
        rewardedRetryJob?.cancel()
        lastInterstitialLoadAttemptMs = 0L
        lastRewardedLoadAttemptMs = 0L
        log("config", "Unity Ads test mode ${if (enabled) "enabled" else "disabled"}")
        if (initialized) {
            loadInterstitial(forceImmediate = true)
            loadRewardedInterstitial(forceImmediate = true)
        }
    }

    fun initialize(consentAccepted: Boolean, context: Context? = null) {
        if (released) return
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
            log("init", "Initialized in JVM test mode (gameId=${config.gameId}, testMode=$testModeEnabled)")
            return
        }

        runOnMain {
            if (initialized && UnityAds.isInitialized) {
                loadInterstitial()
                loadRewardedInterstitial()
                return@runOnMain
            }
            if (isInitializing) return@runOnMain
            isInitializing = true

            log("init_start", "Initializing Unity Ads (gameId=${config.gameId}, testMode=$testModeEnabled)")
            runCatching {
                MetaData(ctx).apply {
                    set("gdpr.consent", true)
                    set("privacy.consent", true)
                    commit()
                }
            }.onFailure { err ->
                Log.w(TAG, "UnityAds MetaData commit skipped: ${err.message}")
            }
            runCatching {
                UnityAds.initialize(
                    ctx,
                    config.gameId,
                    testModeEnabled,
                    object : IUnityAdsInitializationListener {
                        override fun onInitializationComplete() {
                            runOnMain {
                                isInitializing = false
                                initialized = true
                                initRetries = 0
                                initRetryJob?.cancel()
                                log("init", "Unity Ads ready (gameId=${config.gameId}, testMode=$testModeEnabled)")
                                loadInterstitial(forceImmediate = true)
                                loadRewardedInterstitial(forceImmediate = true)
                            }
                        }

                        override fun onInitializationFailed(
                            error: UnityAds.UnityAdsInitializationError?,
                            message: String?
                        ) {
                            runOnMain {
                                isInitializing = false
                                initialized = false
                                val errMsg = message ?: error?.name ?: "Unknown Unity Ads init error"
                                lastBannerMessage = "Init failed: $errMsg"
                                Log.w(TAG, "UnityAds init failed ($error): $errMsg")
                                log("init_error", "$error: $errMsg")
                                scheduleInitRetry()
                            }
                        }
                    }
                )
            }.onFailure { err ->
                isInitializing = false
                initialized = false
                lastBannerMessage = "Init error: ${err.message ?: "unknown"}"
                Log.w(TAG, "UnityAds.initialize threw: ${err.message}", err)
                log("init_error", err.message ?: "Unknown UnityAds init exception")
                scheduleInitRetry()
            }
        }
    }

    private fun scheduleInitRetry() {
        if (released || initialized || initRetries >= 4) return
        initRetries++
        val retryDelay = (5_000L * initRetries).coerceAtMost(20_000L)
        initRetryJob?.cancel()
        initRetryJob = scope.launch {
            delay(retryDelay)
            if (!released && !initialized) {
                initialize(consentAccepted = true, context = appContext)
            }
        }
    }

    fun loadInterstitial(forceImmediate: Boolean = false) {
        if (released) return
        if (!initialized) {
            isInterstitialReady = false
            publishStatus()
            return
        }
        if (appContext == null) {
            isInterstitialReady = true
            publishStatus()
            return
        }

        runOnMain {
            if (!UnityAds.isInitialized || isLoadingInterstitial || isInterstitialReady) return@runOnMain
            val now = System.currentTimeMillis()
            if (!forceImmediate && now - lastInterstitialLoadAttemptMs < MIN_RELOAD_INTERVAL_MS) {
                return@runOnMain
            }
            lastInterstitialLoadAttemptMs = now
            isLoadingInterstitial = true
            val placementId = activeInterstitialPlacementId()
            runCatching {
                UnityAds.load(
                    placementId,
                    object : IUnityAdsLoadListener {
                        override fun onUnityAdsAdLoaded(loadedPlacementId: String?) {
                            runOnMain {
                                isLoadingInterstitial = false
                                isInterstitialReady = true
                                interstitialLoadRetries = 0
                                interstitialRetryJob?.cancel()
                                log("load", "Interstitial loaded (${loadedPlacementId ?: placementId})")
                            }
                        }

                        override fun onUnityAdsFailedToLoad(
                            failedPlacementId: String?,
                            error: UnityAds.UnityAdsLoadError?,
                            message: String?
                        ) {
                            runOnMain {
                                isLoadingInterstitial = false
                                isInterstitialReady = false
                                val id = failedPlacementId ?: placementId
                                val detail = "$id (${error?.name ?: "ERROR"}): ${message.orEmpty()}"
                                Log.w(TAG, "Interstitial failed to load: $detail")
                                log("load_fail", detail)
                                scheduleInterstitialRetry()
                            }
                        }
                    }
                )
            }.onFailure { err ->
                isLoadingInterstitial = false
                isInterstitialReady = false
                Log.w(TAG, "UnityAds.load threw for $placementId: ${err.message}", err)
                log("load_fail", "Interstitial exception: ${err.message}")
                scheduleInterstitialRetry()
            }
        }
    }

    private fun scheduleInterstitialRetry() {
        if (released || interstitialLoadRetries >= MAX_LOAD_RETRIES) return
        interstitialLoadRetries++
        val retryDelay = BASE_RETRY_DELAY_MS * (1L shl (interstitialLoadRetries - 1))
        interstitialRetryJob?.cancel()
        interstitialRetryJob = scope.launch {
            delay(retryDelay)
            loadInterstitial(forceImmediate = true)
        }
    }

    fun loadRewardedInterstitial(forceImmediate: Boolean = false) {
        if (released) return
        if (!initialized) {
            isRewardedReady = false
            publishStatus()
            return
        }
        if (appContext == null) {
            isRewardedReady = true
            publishStatus()
            return
        }

        runOnMain {
            if (!UnityAds.isInitialized || isLoadingRewarded || isRewardedReady) return@runOnMain
            val now = System.currentTimeMillis()
            if (!forceImmediate && now - lastRewardedLoadAttemptMs < MIN_RELOAD_INTERVAL_MS) {
                return@runOnMain
            }
            lastRewardedLoadAttemptMs = now
            isLoadingRewarded = true
            val placementId = activeRewardedPlacementId()
            runCatching {
                UnityAds.load(
                    placementId,
                    object : IUnityAdsLoadListener {
                        override fun onUnityAdsAdLoaded(loadedPlacementId: String?) {
                            runOnMain {
                                isLoadingRewarded = false
                                isRewardedReady = true
                                rewardedLoadRetries = 0
                                rewardedRetryJob?.cancel()
                                log("load", "Rewarded loaded (${loadedPlacementId ?: placementId})")
                            }
                        }

                        override fun onUnityAdsFailedToLoad(
                            failedPlacementId: String?,
                            error: UnityAds.UnityAdsLoadError?,
                            message: String?
                        ) {
                            runOnMain {
                                isLoadingRewarded = false
                                isRewardedReady = false
                                val id = failedPlacementId ?: placementId
                                val detail = "$id (${error?.name ?: "ERROR"}): ${message.orEmpty()}"
                                Log.w(TAG, "Rewarded failed to load: $detail")
                                log("load_fail", detail)
                                scheduleRewardedRetry()
                            }
                        }
                    }
                )
            }.onFailure { err ->
                isLoadingRewarded = false
                isRewardedReady = false
                Log.w(TAG, "UnityAds.load threw for $placementId: ${err.message}", err)
                log("load_fail", "Rewarded exception: ${err.message}")
                scheduleRewardedRetry()
            }
        }
    }

    private fun scheduleRewardedRetry() {
        if (released || rewardedLoadRetries >= MAX_LOAD_RETRIES) return
        rewardedLoadRetries++
        val retryDelay = BASE_RETRY_DELAY_MS * (1L shl (rewardedLoadRetries - 1))
        rewardedRetryJob?.cancel()
        rewardedRetryJob = scope.launch {
            delay(retryDelay)
            loadRewardedInterstitial(forceImmediate = true)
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

        if (released || adsRemoved || !initialized) {
            log("skip", "Interstitial skipped (adsRemoved=$adsRemoved, init=$initialized)")
            finishOnce()
            return
        }

        val activity = currentActivity()
        if (activity != null && !activity.isFinishing && !activity.isDestroyed && isInterstitialReady && UnityAds.isInitialized) {
            isInterstitialReady = false
            interstitialLoadRetries = 0
            lastInterstitialShownAtMs = System.currentTimeMillis()
            completedLevelsSinceAd = 0
            val placementId = activeInterstitialPlacementId()
            log("show", "Interstitial ($placementId)")

            runCatching {
                UnityAds.show(
                    activity,
                    placementId,
                    UnityAdsShowOptions(),
                    object : IUnityAdsShowListener {
                        override fun onUnityAdsShowStart(adPlacementId: String?) {
                            runOnMain { log("show_start", "Interstitial (${adPlacementId ?: placementId})") }
                        }

                        override fun onUnityAdsShowClick(adPlacementId: String?) {
                            runOnMain { log("click", "Interstitial (${adPlacementId ?: placementId})") }
                        }

                        override fun onUnityAdsShowFailure(
                            adPlacementId: String?,
                            error: UnityAds.UnityAdsShowError?,
                            message: String?
                        ) {
                            runOnMain {
                                log("show_fail", "Interstitial (${adPlacementId ?: placementId}, ${error?.name}): ${message.orEmpty()}")
                                loadInterstitial()
                                finishOnce()
                            }
                        }

                        override fun onUnityAdsShowComplete(
                            adPlacementId: String?,
                            state: UnityAds.UnityAdsShowCompletionState?
                        ) {
                            runOnMain {
                                log("complete", "Interstitial completed (${adPlacementId ?: placementId}, state=$state)")
                                loadInterstitial(forceImmediate = true)
                                finishOnce()
                            }
                        }
                    }
                )
            }.onFailure { err ->
                Log.w(TAG, "UnityAds.show interstitial failed: ${err.message}", err)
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

        if (released || !initialized) {
            log("fail", "Rewarded unavailable ($placementLabel)")
            finishUnavailable()
            return
        }

        val activity = currentActivity()
        if (activity != null && !activity.isFinishing && !activity.isDestroyed && isRewardedReady && UnityAds.isInitialized) {
            isRewardedReady = false
            rewardedLoadRetries = 0
            val placementId = activeRewardedPlacementId()
            log("show", "Rewarded ($placementId) · $placementLabel")

            runCatching {
                UnityAds.show(
                    activity,
                    placementId,
                    UnityAdsShowOptions(),
                    object : IUnityAdsShowListener {
                        override fun onUnityAdsShowStart(adPlacementId: String?) {
                            runOnMain { log("show_start", "Rewarded (${adPlacementId ?: placementId})") }
                        }

                        override fun onUnityAdsShowClick(adPlacementId: String?) {
                            runOnMain { log("click", "Rewarded (${adPlacementId ?: placementId})") }
                        }

                        override fun onUnityAdsShowFailure(
                            adPlacementId: String?,
                            error: UnityAds.UnityAdsShowError?,
                            message: String?
                        ) {
                            runOnMain {
                                log("show_fail", "Rewarded (${adPlacementId ?: placementId}, ${error?.name}): ${message.orEmpty()}")
                                loadRewardedInterstitial()
                                finishUnavailable()
                            }
                        }

                        override fun onUnityAdsShowComplete(
                            adPlacementId: String?,
                            state: UnityAds.UnityAdsShowCompletionState?
                        ) {
                            runOnMain {
                                val rewarded = state == UnityAds.UnityAdsShowCompletionState.COMPLETED
                                log("complete", "Rewarded completed (rewarded=$rewarded, state=$state)")
                                loadRewardedInterstitial(forceImmediate = true)
                                if (rewarded) {
                                    finishReward()
                                } else {
                                    finishUnavailable()
                                }
                            }
                        }
                    }
                )
            }.onFailure { err ->
                Log.w(TAG, "UnityAds.show rewarded failed: ${err.message}", err)
                log("show_error", err.message ?: "Rewarded show failed")
                loadRewardedInterstitial()
                finishUnavailable()
            }
        } else {
            log("not_ready", "Rewarded not ready ($placementLabel)")
            // Allow user-triggered tap to trigger a fresh load if cooldown elapsed
            if (rewardedLoadRetries >= MAX_LOAD_RETRIES &&
                System.currentTimeMillis() - lastRewardedLoadAttemptMs >= BASE_RETRY_DELAY_MS * 2
            ) {
                rewardedLoadRetries = 0
            }
            loadRewardedInterstitial()
            finishUnavailable()
        }
    }

    fun logBannerEvent(event: String, detail: String) {
        if (event == "banner_load" || event == "banner_shown") {
            lastBannerMessage = "Active"
            if (appContext != null) Log.d(TAG, "UnityAds $event: $detail")
        } else if (event == "banner_fail" || event == "banner_error") {
            lastBannerMessage = detail
            if (appContext != null) Log.w(TAG, "UnityAds $event: $detail")
        } else {
            if (appContext != null) Log.d(TAG, "UnityAds $event: $detail")
        }
        log(event, detail)
    }

    fun release() {
        released = true
        initRetryJob?.cancel()
        interstitialRetryJob?.cancel()
        rewardedRetryJob?.cancel()
        initRetryJob = null
        interstitialRetryJob = null
        rewardedRetryJob = null
        isLoadingInterstitial = false
        isLoadingRewarded = false
        isInterstitialReady = false
        isRewardedReady = false
        activityRef?.clear()
        activityRef = null
        scopeJob.cancel()
        publishStatus()
    }

    private fun log(event: String, detail: String) {
        if (released) return
        runOnMain {
            logs.add(0, AdLogEntry(System.currentTimeMillis(), event, detail))
            if (logs.size > 30) logs.removeAt(logs.lastIndex)
            publishStatus()
        }
    }
}

tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
