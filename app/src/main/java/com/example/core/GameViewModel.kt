package com.example.core

import android.app.Application
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.ActiveTestAd
import com.example.ads.AdsManager
import com.example.ads.IapManager
import com.example.audio.HapticController
import com.example.audio.SoundEngine
import com.example.board.ArrowPath
import com.example.board.DifficultyConfig
import com.example.board.LevelData
import com.example.board.LevelGenerator
import com.example.board.LevelSolver
import com.example.board.ScoringConfig
import com.example.localization.stringsForLanguage
import com.example.ui.board.ExitingPathAnim
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.Calendar

enum class AppScreen {
    SPLASH,
    CONSENT,
    HOME,
    GAMEPLAY,
    RESULT,
    STREAK,
    DAILY_CHALLENGE,
    BRONZE_LEAGUE
}

enum class ActiveModal {
    NONE,
    SETTINGS,
    THEMES,
    QUIT_CONFIRM,
    HINT_OFFER,
    CLOUD_RESTORE,
    TERMS,
    PRIVACY,
    AD_DEBUG
}

data class GameplayUiState(
    val level: LevelData,
    val remainingPaths: List<ArrowPath>,
    val dropsRemaining: Int,
    val maxDrops: Int,
    val mistakes: Int = 0,
    val hintsUsed: Int = 0,
    val correctTaps: Int = 0,
    val totalTaps: Int = 0,
    val elapsedSeconds: Int = 0,
    val hintPathId: Int? = null,
    val shakingPathId: Int? = null,
    val shakingNonce: Int = 0,
    val isFailed: Boolean = false,
    val isDailyChallenge: Boolean = false,
    val dailyDateKey: String = "",
    val resetCameraSignal: Int = 0,
    val showPinchTooltip: Boolean = false
)

data class ResultUiState(
    val levelNumber: Int,
    val isHard: Boolean,
    val score: Int,
    val stars: Int,
    val elapsedSeconds: Int,
    val timeRank: String,
    val accuracyPercent: Int,
    val mistakes: Int,
    val hintsUsed: Int,
    val coinsEarned: Int,
    val todaysLevels: Int,
    val isDailyChallenge: Boolean,
    val doubledCoinsClaimed: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val saveSystem = SaveSystem(application)
    private val cloudSave: ICloudSave = LocalCloudSave()
    val soundEngine = SoundEngine()
    val haptics = HapticController(application)
    val adsManager = AdsManager()
    val iapManager = IapManager()

    private val _saveData = MutableStateFlow(saveSystem.load())
    val saveData: StateFlow<SaveData> = _saveData.asStateFlow()

    private val _screen = MutableStateFlow(AppScreen.SPLASH)
    val screen: StateFlow<AppScreen> = _screen.asStateFlow()

    private val _activeModal = MutableStateFlow(ActiveModal.NONE)
    val activeModal: StateFlow<ActiveModal> = _activeModal.asStateFlow()

    private val _gameplay = MutableStateFlow<GameplayUiState?>(null)
    val gameplay: StateFlow<GameplayUiState?> = _gameplay.asStateFlow()

    private val _result = MutableStateFlow<ResultUiState?>(null)
    val result: StateFlow<ResultUiState?> = _result.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    private val _activeTestAd = MutableStateFlow<ActiveTestAd?>(null)
    val activeTestAd: StateFlow<ActiveTestAd?> = _activeTestAd.asStateFlow()

    private val _cloudCandidateLevel = MutableStateFlow<Int?>(null)
    val cloudCandidateLevel: StateFlow<Int?> = _cloudCandidateLevel.asStateFlow()

    val exitingPaths = mutableStateMapOf<Int, ExitingPathAnim>()

    private var timerJob: Job? = null
    private var justWatchedRewarded = false
    private var pendingStreakAfterResult = false

    init {
        val initial = _saveData.value
        soundEngine.soundEnabled = initial.soundEnabled
        soundEngine.musicEnabled = initial.musicEnabled
        haptics.enabled = initial.vibrationEnabled
        if (initial.consentAccepted) {
            adsManager.initialize(consentAccepted = true, context = getApplication())
        }
        startBootFlow()
    }

    fun attachActivity(activity: android.app.Activity?) {
        adsManager.attachActivity(activity)
    }

    fun toggleAdTestMode(enabled: Boolean) {
        adsManager.setTestMode(enabled)
    }

    private fun startBootFlow() {
        viewModelScope.launch {
            delay(1750L)
            val saved = _saveData.value
            if (!saved.consentAccepted) {
                _screen.value = AppScreen.CONSENT
            } else {
                _screen.value = AppScreen.HOME
                soundEngine.startAmbientMusic()
                checkCloudRestore()
            }
        }
    }

    private fun checkCloudRestore() {
        viewModelScope.launch {
            val remote = cloudSave.fetchSavedLevel()
            val local = _saveData.value
            if (remote != null && remote > local.currentLevel && remote > local.cloudPromptDismissedForLevel) {
                _cloudCandidateLevel.value = remote
                _activeModal.value = ActiveModal.CLOUD_RESTORE
            }
        }
    }

    fun acceptConsent() {
        soundEngine.playClick()
        updateSave { it.copy(consentAccepted = true) }
        adsManager.initialize(consentAccepted = true, context = getApplication())
        _screen.value = AppScreen.HOME
        soundEngine.startAmbientMusic()
    }

    fun applyCloudRestore() {
        val target = _cloudCandidateLevel.value ?: return
        soundEngine.playClick()
        updateSave { it.copy(currentLevel = target, cloudPromptDismissedForLevel = target) }
        _activeModal.value = ActiveModal.NONE
    }

    fun dismissCloudRestore() {
        val target = _cloudCandidateLevel.value ?: 0
        updateSave { it.copy(cloudPromptDismissedForLevel = target) }
        _activeModal.value = ActiveModal.NONE
    }

    fun openModal(modal: ActiveModal) {
        soundEngine.playClick()
        _activeModal.value = modal
    }

    fun closeModal() {
        _activeModal.value = ActiveModal.NONE
    }

    fun navigateTo(target: AppScreen) {
        soundEngine.playClick()
        if (target != AppScreen.GAMEPLAY) {
            timerJob?.cancel()
        }
        _screen.value = target
    }

    fun startCurrentLevel() {
        startLevel(_saveData.value.currentLevel, isDaily = false)
    }

    fun startLevel(levelNumber: Int, isDaily: Boolean = false, dailyDateKey: String = "") {
        soundEngine.playClick()
        exitingPaths.clear()
        val level = if (isDaily) {
            val parts = dailyDateKey.split("-")
            val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
            val m = parts.getOrNull(1)?.toIntOrNull() ?: 12
            val d = parts.getOrNull(2)?.toIntOrNull() ?: 7
            LevelGenerator.generateDailyLevel(y, m, d)
        } else {
            LevelGenerator.generateLevel(levelNumber)
        }

        val showZoomTip = level.isHard && !_saveData.value.zoomTooltipShown
        _gameplay.value = GameplayUiState(
            level = level,
            remainingPaths = level.paths,
            dropsRemaining = level.drops,
            maxDrops = level.drops,
            isDailyChallenge = isDaily,
            dailyDateKey = dailyDateKey,
            showPinchTooltip = showZoomTip
        )
        _activeModal.value = ActiveModal.NONE
        _screen.value = AppScreen.GAMEPLAY
        startLevelTimer()
    }

    private fun startLevelTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _gameplay.value ?: break
                val paused = _screen.value != AppScreen.GAMEPLAY ||
                    _activeModal.value != ActiveModal.NONE ||
                    _activeTestAd.value != null ||
                    state.isFailed
                if (!paused) {
                    _gameplay.value = state.copy(elapsedSeconds = state.elapsedSeconds + 1)
                }
            }
        }
    }

    fun onUserZoomOrPan() {
        val state = _gameplay.value ?: return
        if (state.showPinchTooltip) {
            _gameplay.value = state.copy(showPinchTooltip = false)
            updateSave { it.copy(zoomTooltipShown = true) }
        }
    }

    fun onPathTapped(path: ArrowPath) {
        val state = _gameplay.value ?: return
        if (state.isFailed) return

        val occupancy = HashMap<com.example.board.Cell, Int>(state.remainingPaths.size * 6)
        for (p in state.remainingPaths) {
            if (p.id != path.id) {
                for (c in p.cells) occupancy[c] = p.id
            }
        }

        val isClear = LevelSolver.isRayClear(path, state.level.width, state.level.height, occupancy) &&
            !LevelSolver.hasSelfRayCollision(path, state.level.width, state.level.height)

        if (isClear) {
            soundEngine.playSlideOut()
            haptics.pulseLight()
            exitingPaths[path.id] = ExitingPathAnim(path)
            val nextRemaining = state.remainingPaths.filter { it.id != path.id }
            val updated = state.copy(
                remainingPaths = nextRemaining,
                correctTaps = state.correctTaps + 1,
                totalTaps = state.totalTaps + 1,
                hintPathId = if (state.hintPathId == path.id) null else state.hintPathId,
                showPinchTooltip = false
            )
            _gameplay.value = updated

            if (updated.showPinchTooltip != state.showPinchTooltip) {
                updateSave { it.copy(zoomTooltipShown = true) }
            }

            // Cleanup exiting animation entry after completion
            viewModelScope.launch {
                delay(460L)
                exitingPaths.remove(path.id)
            }

            if (nextRemaining.isEmpty()) {
                handleLevelWon(updated)
            }
        } else {
            soundEngine.playError()
            haptics.pulseError()
            val newDrops = (state.dropsRemaining - 1).coerceAtLeast(0)
            _gameplay.value = state.copy(
                dropsRemaining = newDrops,
                mistakes = state.mistakes + 1,
                totalTaps = state.totalTaps + 1,
                shakingPathId = path.id,
                shakingNonce = state.shakingNonce + 1,
                isFailed = newDrops == 0
            )
        }
    }

    private fun handleLevelWon(finalState: GameplayUiState) {
        timerJob?.cancel()
        val levelNum = finalState.level.levelNumber
        val pathCount = finalState.level.paths.size
        val score = ScoringConfig.calculateScore(
            mistakes = finalState.mistakes,
            hintsUsed = finalState.hintsUsed,
            elapsedSeconds = finalState.elapsedSeconds,
            pathCount = pathCount
        )
        val stars = ScoringConfig.calculateStars(score)
        val rank = ScoringConfig.timeRankBadge(finalState.elapsedSeconds, pathCount)
        val accuracy = if (finalState.totalTaps > 0) {
            ((finalState.correctTaps * 100f) / finalState.totalTaps).toInt().coerceIn(0, 100)
        } else 100

        val coinsEarned = when {
            finalState.isDailyChallenge -> EconomyConfig.COINS_PER_DAILY_CHALLENGE
            finalState.level.isHard -> EconomyConfig.COINS_PER_HARD_LEVEL
            else -> EconomyConfig.COINS_PER_NORMAL_LEVEL
        }

        val todayEpoch = currentEpochDay()
        val previous = _saveData.value
        val isFirstToday = previous.lastPlayedEpochDay != todayEpoch
        pendingStreakAfterResult = isFirstToday

        val newTodayCount = if (previous.todayEpochDay == todayEpoch) {
            previous.todayCompletedCount + 1
        } else 1

        val newScores = previous.bestScores.toMutableMap()
        newScores[levelNum] = maxOf(newScores[levelNum] ?: 0, score)

        val newStars = previous.bestStars.toMutableMap()
        newStars[levelNum] = maxOf(newStars[levelNum] ?: 0, stars)

        val nextCurrentLevel = if (!finalState.isDailyChallenge && levelNum >= previous.currentLevel) {
            levelNum + 1
        } else previous.currentLevel

        val updatedDailyDates = if (finalState.isDailyChallenge && finalState.dailyDateKey.isNotBlank()) {
            previous.dailyChallengeCompletedDates + finalState.dailyDateKey
        } else previous.dailyChallengeCompletedDates

        updateSave {
            it.copy(
                currentLevel = nextCurrentLevel,
                bestScores = newScores,
                bestStars = newStars,
                coins = it.coins + coinsEarned,
                todayCompletedCount = newTodayCount,
                todayEpochDay = todayEpoch,
                tutorialCompleted = it.tutorialCompleted || levelNum >= 3,
                dailyChallengeCompletedDates = updatedDailyDates,
                leagueScore = it.leagueScore + score
            )
        }

        _result.value = ResultUiState(
            levelNumber = levelNum,
            isHard = finalState.level.isHard,
            score = score,
            stars = stars,
            elapsedSeconds = finalState.elapsedSeconds,
            timeRank = rank,
            accuracyPercent = accuracy,
            mistakes = finalState.mistakes,
            hintsUsed = finalState.hintsUsed,
            coinsEarned = coinsEarned,
            todaysLevels = newTodayCount,
            isDailyChallenge = finalState.isDailyChallenge
        )

        viewModelScope.launch {
            delay(480L)
            val showInterstitial = !finalState.isDailyChallenge &&
                adsManager.shouldShowInterstitialOnLevelComplete(
                    levelNumber = levelNum,
                    adsRemoved = _saveData.value.adsRemoved,
                    justWatchedRewarded = justWatchedRewarded
                )
            justWatchedRewarded = false
            if (showInterstitial) {
                soundEngine.setAdMuted(true)
                adsManager.showInterstitial(_saveData.value.adsRemoved) {
                    soundEngine.setAdMuted(false)
                    if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                    showResultOrStreak()
                }
                _activeTestAd.value = adsManager.activeTestAd
            } else {
                showResultOrStreak()
            }
        }
    }

    private fun showResultOrStreak() {
        soundEngine.playLevelComplete()
        haptics.pulseSuccess()
        if (pendingStreakAfterResult) {
            pendingStreakAfterResult = false
            _screen.value = AppScreen.STREAK
        } else {
            _screen.value = AppScreen.RESULT
        }
    }

    fun lightUpDailyStreak(): Int {
        soundEngine.playStreakSun()
        haptics.pulseSuccess()
        val today = currentEpochDay()
        val prev = _saveData.value
        val newStreak = when {
            prev.lastPlayedEpochDay == today -> prev.streakDays.coerceAtLeast(1)
            prev.lastPlayedEpochDay == today - 1L -> prev.streakDays + 1
            else -> 1
        }
        val dayBit = dayOfWeekMaskBit()
        val weekMask = if (prev.lastPlayedEpochDay < today - 6L) dayBit else (prev.weekCompletedDaysMask or dayBit)

        updateSave {
            it.copy(
                streakDays = newStreak,
                lastPlayedEpochDay = today,
                weekCompletedDaysMask = weekMask
            )
        }
        return newStreak
    }

    fun continueFromStreakToResult() {
        soundEngine.playClick()
        _screen.value = AppScreen.RESULT
    }

    fun onHintPressed() {
        val state = _gameplay.value ?: return
        if (state.isFailed) return
        val saved = _saveData.value
        if (saved.hintsRemaining <= 0) {
            soundEngine.playClick()
            _activeModal.value = ActiveModal.HINT_OFFER
            return
        }

        val best = LevelSolver.pickBestHint(state.remainingPaths, state.level.width, state.level.height)
        if (best != null) {
            soundEngine.playTap()
            haptics.pulseLight()
            updateSave { it.copy(hintsRemaining = (it.hintsRemaining - 1).coerceAtLeast(0)) }
            _gameplay.value = state.copy(
                hintPathId = best.id,
                hintsUsed = state.hintsUsed + 1
            )
            viewModelScope.launch {
                delay(2200L)
                val curr = _gameplay.value
                if (curr != null && curr.hintPathId == best.id) {
                    _gameplay.value = curr.copy(hintPathId = null)
                }
            }
        }
    }

    fun toggleGrid() {
        soundEngine.playClick()
        updateSave { it.copy(gridVisible = !it.gridVisible) }
    }

    fun resetCamera() {
        soundEngine.playClick()
        val state = _gameplay.value ?: return
        _gameplay.value = state.copy(resetCameraSignal = state.resetCameraSignal + 1)
    }

    fun retryCurrentLevel() {
        val state = _gameplay.value ?: return
        val shouldShowAd = adsManager.shouldShowInterstitialOnRetry(
            levelNumber = state.level.levelNumber,
            adsRemoved = _saveData.value.adsRemoved
        )
        if (shouldShowAd) {
            soundEngine.setAdMuted(true)
            adsManager.showInterstitial(_saveData.value.adsRemoved) {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                startLevel(state.level.levelNumber, state.isDailyChallenge, state.dailyDateKey)
            }
            _activeTestAd.value = adsManager.activeTestAd
        } else {
            startLevel(state.level.levelNumber, state.isDailyChallenge, state.dailyDateKey)
        }
    }

    fun watchAdToContinueDrops() {
        soundEngine.setAdMuted(true)
        adsManager.showRewarded(
            placementLabel = "+${EconomyConfig.DROPS_RESTORED_BY_AD} Drops",
            onRewarded = {
                justWatchedRewarded = true
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                val curr = _gameplay.value ?: return@showRewarded
                _gameplay.value = curr.copy(
                    dropsRemaining = EconomyConfig.DROPS_RESTORED_BY_AD.coerceAtMost(curr.maxDrops),
                    isFailed = false
                )
            },
            onUnavailable = {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                showToast(currentStrings().adNotAvailable)
            }
        )
        _activeTestAd.value = adsManager.activeTestAd
    }

    fun watchAdForHint() {
        _activeModal.value = ActiveModal.NONE
        soundEngine.setAdMuted(true)
        adsManager.showRewarded(
            placementLabel = "+${EconomyConfig.HINTS_GRANTED_BY_AD} Hint",
            onRewarded = {
                justWatchedRewarded = true
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                updateSave { it.copy(hintsRemaining = it.hintsRemaining + EconomyConfig.HINTS_GRANTED_BY_AD) }
            },
            onUnavailable = {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                showToast(currentStrings().adNotAvailable)
            }
        )
        _activeTestAd.value = adsManager.activeTestAd
    }

    fun buyHintPackWithCoins() {
        val saved = _saveData.value
        if (saved.coins < EconomyConfig.HINT_PACK_COST_COINS) {
            showToast(currentStrings().coinsLabel(saved.coins))
            return
        }
        soundEngine.playClick()
        updateSave {
            it.copy(
                coins = it.coins - EconomyConfig.HINT_PACK_COST_COINS,
                hintsRemaining = it.hintsRemaining + EconomyConfig.HINT_PACK_SIZE
            )
        }
        _activeModal.value = ActiveModal.NONE
    }

    fun watchAdDoubleResultCoins() {
        val res = _result.value ?: return
        if (res.doubledCoinsClaimed) return
        soundEngine.setAdMuted(true)
        adsManager.showRewarded(
            placementLabel = "×2 Coins (+${res.coinsEarned})",
            onRewarded = {
                justWatchedRewarded = true
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                updateSave { it.copy(coins = it.coins + res.coinsEarned) }
                _result.value = res.copy(
                    coinsEarned = res.coinsEarned * 2,
                    doubledCoinsClaimed = true
                )
            },
            onUnavailable = {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                showToast(currentStrings().adNotAvailable)
            }
        )
        _activeTestAd.value = adsManager.activeTestAd
    }

    fun claimDailyFreeBonus() {
        val today = currentEpochDay()
        if (_saveData.value.dailyBonusLastClaimedEpochDay == today) return
        soundEngine.setAdMuted(true)
        adsManager.showRewarded(
            placementLabel = "+${EconomyConfig.DAILY_FREE_HINTS} Daily Hints",
            onRewarded = {
                justWatchedRewarded = true
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                updateSave {
                    it.copy(
                        hintsRemaining = it.hintsRemaining + EconomyConfig.DAILY_FREE_HINTS,
                        dailyBonusLastClaimedEpochDay = today
                    )
                }
            },
            onUnavailable = {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                showToast(currentStrings().adNotAvailable)
            }
        )
        _activeTestAd.value = adsManager.activeTestAd
    }

    fun selectOrUnlockThemeWithAd(themeId: String) {
        val saved = _saveData.value
        if (themeId in saved.unlockedThemes) {
            soundEngine.playClick()
            updateSave { it.copy(selectedThemeId = themeId) }
            return
        }
        soundEngine.setAdMuted(true)
        adsManager.showRewarded(
            placementLabel = "Unlock Theme",
            onRewarded = {
                justWatchedRewarded = true
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                updateSave {
                    it.copy(
                        unlockedThemes = it.unlockedThemes + themeId,
                        selectedThemeId = themeId
                    )
                }
            },
            onUnavailable = {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                showToast(currentStrings().adNotAvailable)
            }
        )
        _activeTestAd.value = adsManager.activeTestAd
    }

    fun unlockThemeWithCoins(themeId: String) {
        val saved = _saveData.value
        if (saved.coins < EconomyConfig.THEME_UNLOCK_COST_COINS) return
        soundEngine.playClick()
        updateSave {
            it.copy(
                coins = it.coins - EconomyConfig.THEME_UNLOCK_COST_COINS,
                unlockedThemes = it.unlockedThemes + themeId,
                selectedThemeId = themeId
            )
        }
    }

    fun dismissTestAd(completed: Boolean) {
        adsManager.dismissTestAd(completed)
        _activeTestAd.value = adsManager.activeTestAd
    }

    fun toggleSound(enabled: Boolean) {
        soundEngine.soundEnabled = enabled
        updateSave { it.copy(soundEnabled = enabled) }
        if (enabled) soundEngine.playClick()
    }

    fun toggleMusic(enabled: Boolean) {
        soundEngine.musicEnabled = enabled
        updateSave { it.copy(musicEnabled = enabled) }
        if (enabled) soundEngine.startAmbientMusic() else soundEngine.stopAmbientMusic()
    }

    fun toggleVibration(enabled: Boolean) {
        haptics.enabled = enabled
        updateSave { it.copy(vibrationEnabled = enabled) }
        if (enabled) haptics.pulseLight()
    }

    fun toggleColorBlind(enabled: Boolean) {
        soundEngine.playClick()
        updateSave { it.copy(colorBlindMode = enabled) }
    }

    fun setLanguage(code: String) {
        soundEngine.playClick()
        updateSave { it.copy(languageCode = code) }
    }

    fun setLineThickness(scale: Float) {
        updateSave { it.copy(lineThicknessScale = scale.coerceIn(0.75f, 1.5f)) }
    }

    fun setFontScale(scale: Float) {
        updateSave { it.copy(fontSizeScale = scale.coerceIn(0.85f, 1.3f)) }
    }

    fun purchaseRemoveAds() {
        soundEngine.playClick()
        iapManager.purchaseRemoveAds {
            updateSave { it.copy(adsRemoved = true) }
            showToast(currentStrings().adsRemovedBadge)
        }
    }

    fun restorePurchases() {
        soundEngine.playClick()
        iapManager.restorePurchases(_saveData.value.adsRemoved) { restored ->
            showToast(if (restored) currentStrings().adsRemovedBadge else currentStrings().restorePurchases)
        }
    }

    fun toggleSimulateAdUnavailable(unavailable: Boolean) {
        adsManager.simulateUnavailable = unavailable
        if (!unavailable && _saveData.value.consentAccepted) {
            adsManager.loadInterstitial()
            adsManager.loadRewarded()
        }
    }

    fun testInterstitialNow() {
        _activeModal.value = ActiveModal.NONE
        soundEngine.setAdMuted(true)
        adsManager.showInterstitial(_saveData.value.adsRemoved) {
            soundEngine.setAdMuted(false)
            if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
        }
        _activeTestAd.value = adsManager.activeTestAd
    }

    fun testRewardedNow() {
        _activeModal.value = ActiveModal.NONE
        soundEngine.setAdMuted(true)
        adsManager.showRewarded(
            placementLabel = "+1 Test Hint",
            onRewarded = {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                updateSave { it.copy(hintsRemaining = it.hintsRemaining + 1) }
                showToast("+1 Hint granted from Unity Rewarded Ad!")
            },
            onUnavailable = {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                showToast(currentStrings().adNotAvailable)
            }
        )
        _activeTestAd.value = adsManager.activeTestAd
    }

    fun reloadAdsNow() {
        adsManager.loadInterstitial()
        adsManager.loadRewarded()
    }

    fun confirmQuitGameplay() {
        soundEngine.playClick()
        timerJob?.cancel()
        _activeModal.value = ActiveModal.NONE
        _screen.value = AppScreen.HOME
    }

    fun onAppPaused() {
        soundEngine.stopAmbientMusic()
        saveSystem.save(_saveData.value)
    }

    fun onAppResumed() {
        if (_saveData.value.consentAccepted && _saveData.value.musicEnabled && _activeTestAd.value == null) {
            soundEngine.startAmbientMusic()
        }
    }

    fun clearToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun nextLevelInfo(): Pair<Int, Boolean> {
        val next = (_result.value?.levelNumber ?: _saveData.value.currentLevel) + 1
        return next to DifficultyConfig.isHardLevel(next)
    }

    fun playNextLevel() {
        val res = _result.value
        if (res != null && res.isDailyChallenge) {
            navigateTo(AppScreen.HOME)
        } else {
            val next = (res?.levelNumber ?: _saveData.value.currentLevel) + 1
            startLevel(next, isDaily = false)
        }
    }

    fun currentEpochDay(): Long {
        val cal = Calendar.getInstance()
        val ms = cal.timeInMillis + cal.timeZone.getOffset(cal.timeInMillis)
        return ms / 86_400_000L
    }

    private fun dayOfWeekMaskBit(): Int {
        val dow = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
        // Map Monday=0 .. Sunday=6
        val idx = when (dow) {
            Calendar.MONDAY -> 0
            Calendar.TUESDAY -> 1
            Calendar.WEDNESDAY -> 2
            Calendar.THURSDAY -> 3
            Calendar.FRIDAY -> 4
            Calendar.SATURDAY -> 5
            else -> 6
        }
        return 1 shl idx
    }

    private fun currentStrings() = stringsForLanguage(_saveData.value.languageCode)

    private fun updateSave(transform: (SaveData) -> SaveData) {
        val updated = transform(_saveData.value)
        _saveData.value = updated
        saveSystem.save(updated)
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        soundEngine.release()
    }
}
