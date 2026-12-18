package com.example.core

import android.app.Application
import androidx.compose.runtime.mutableStateMapOf
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ads.AdsManager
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.Calendar

enum class AppScreen {
    SPLASH,
    CONSENT,
    HOME,
    GAMEPLAY,
    RESULT,
    STREAK,
    DAILY_CHALLENGE,
    BRONZE_LEAGUE,
    LEVEL_MAP,
    ACHIEVEMENTS
}

enum class ActiveModal {
    NONE,
    SETTINGS,
    THEMES,
    QUIT_CONFIRM,
    HINT_OFFER,
    CLOUD_RESTORE,
    TERMS,
    PRIVACY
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
    val showPinchTooltip: Boolean = false,
    val currentCombo: Int = 0,
    val maxComboInLevel: Int = 0,
    val isEndlessMode: Boolean = false,
    val endlessRunSalt: Long = 0L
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
    val doubledCoinsClaimed: Boolean = false,
    val maxCombo: Int = 0,
    val isEndlessMode: Boolean = false
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val saveSystem = SaveSystem(application)
    private val cloudSave: ICloudSave = LocalCloudSave()
    val soundEngine = SoundEngine()
    val haptics = HapticController(application)
    val adsManager = AdsManager()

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

    private val _cloudCandidateLevel = MutableStateFlow<Int?>(null)
    val cloudCandidateLevel: StateFlow<Int?> = _cloudCandidateLevel.asStateFlow()

    val exitingPaths = mutableStateMapOf<Int, ExitingPathAnim>()

    private var timerJob: Job? = null
    private var levelLoadJob: Job? = null
    private var prefetchJob: Job? = null
    private var saveJob: Job? = null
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

    private fun startBootFlow() {
        val targetLevel = _saveData.value.currentLevel
        prefetchLevel(targetLevel)
        viewModelScope.launch {
            delay(1050L)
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

    private fun prefetchLevel(levelNumber: Int) {
        if (levelNumber <= 0) return
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch(Dispatchers.Default) {
            runCatching { LevelGenerator.generateLevel(levelNumber) }
        }
    }

    private fun prefetchEndlessLevel(stageNumber: Int, runSalt: Long) {
        if (stageNumber <= 0) return
        prefetchJob?.cancel()
        prefetchJob = viewModelScope.launch(Dispatchers.Default) {
            runCatching { LevelGenerator.generateEndlessLevel(stageNumber, runSalt) }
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
        levelLoadJob?.cancel()
        levelLoadJob = viewModelScope.launch {
            val level = withContext(Dispatchers.Default) {
                if (isDaily) {
                    val parts = dailyDateKey.split("-")
                    val y = parts.getOrNull(0)?.toIntOrNull() ?: 2026
                    val m = parts.getOrNull(1)?.toIntOrNull() ?: 12
                    val d = parts.getOrNull(2)?.toIntOrNull() ?: 7
                    LevelGenerator.generateDailyLevel(y, m, d)
                } else {
                    LevelGenerator.generateLevel(levelNumber)
                }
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

            if (!isDaily) {
                prefetchLevel(levelNumber + 1)
            }
        }
    }

    fun startEndlessMode(
        stageNumber: Int = 1,
        runSalt: Long = System.currentTimeMillis(),
        carryDrops: Int? = null
    ) {
        if (stageNumber == 1 && carryDrops == null) {
            soundEngine.playClick()
        }
        exitingPaths.clear()
        levelLoadJob?.cancel()
        levelLoadJob = viewModelScope.launch {
            val level = withContext(Dispatchers.Default) {
                LevelGenerator.generateEndlessLevel(stageNumber, runSalt)
            }
            val startDrops = carryDrops?.coerceIn(1, level.drops) ?: level.drops
            val showZoomTip = level.isHard && !_saveData.value.zoomTooltipShown
            _gameplay.value = GameplayUiState(
                level = level,
                remainingPaths = level.paths,
                dropsRemaining = startDrops,
                maxDrops = level.drops,
                isDailyChallenge = false,
                dailyDateKey = "",
                showPinchTooltip = showZoomTip,
                isEndlessMode = true,
                endlessRunSalt = runSalt
            )
            _activeModal.value = ActiveModal.NONE
            _screen.value = AppScreen.GAMEPLAY
            startLevelTimer()
            prefetchEndlessLevel(stageNumber + 1, runSalt)
        }
    }

    private fun startLevelTimer() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(1000L)
                val state = _gameplay.value ?: break
                val paused = _screen.value != AppScreen.GAMEPLAY ||
                    _activeModal.value != ActiveModal.NONE ||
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
            for (c in p.cells) occupancy[c] = p.id
        }

        val isClear = LevelSolver.isRayClear(path, state.level.width, state.level.height, occupancy)

        if (isClear) {
            soundEngine.playSlideOut()
            haptics.pulseLight()
            exitingPaths[path.id] = ExitingPathAnim(path)
            val nextRemaining = state.remainingPaths.filter { it.id != path.id }
            val nextCombo = state.currentCombo + 1
            val updated = state.copy(
                remainingPaths = nextRemaining,
                correctTaps = state.correctTaps + 1,
                totalTaps = state.totalTaps + 1,
                hintPathId = if (state.hintPathId == path.id) null else state.hintPathId,
                showPinchTooltip = false,
                currentCombo = nextCombo,
                maxComboInLevel = maxOf(state.maxComboInLevel, nextCombo)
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
                isFailed = newDrops == 0,
                currentCombo = 0
            )
        }
    }

    private fun handleLevelWon(finalState: GameplayUiState) {
        timerJob?.cancel()
        val levelNum = finalState.level.levelNumber
        val pathCount = finalState.level.paths.size
        val comboBonus = if (finalState.maxComboInLevel >= 4) finalState.maxComboInLevel * 8 else 0
        val baseScore = ScoringConfig.calculateScore(
            mistakes = finalState.mistakes,
            hintsUsed = finalState.hintsUsed,
            elapsedSeconds = finalState.elapsedSeconds,
            pathCount = pathCount
        )
        val score = baseScore + comboBonus
        val stars = ScoringConfig.calculateStars(baseScore)
        val rank = ScoringConfig.timeRankBadge(finalState.elapsedSeconds, pathCount)
        val accuracy = if (finalState.totalTaps > 0) {
            ((finalState.correctTaps * 100f) / finalState.totalTaps).toInt().coerceIn(0, 100)
        } else 100

        val coinsEarned = when {
            finalState.isDailyChallenge -> EconomyConfig.COINS_PER_DAILY_CHALLENGE
            finalState.isEndlessMode -> EconomyConfig.COINS_PER_ENDLESS_STAGE
            finalState.level.isHard -> EconomyConfig.COINS_PER_HARD_LEVEL
            else -> EconomyConfig.COINS_PER_NORMAL_LEVEL
        }

        val todayEpoch = currentEpochDay()
        val previous = _saveData.value
        val isFirstToday = previous.lastPlayedEpochDay != todayEpoch
        pendingStreakAfterResult = !finalState.isEndlessMode && isFirstToday

        val newTodayCount = if (previous.todayEpochDay == todayEpoch) {
            previous.todayCompletedCount + 1
        } else 1

        val newScores = if (finalState.isEndlessMode) previous.bestScores else {
            previous.bestScores.toMutableMap().also {
                it[levelNum] = maxOf(it[levelNum] ?: 0, score)
            }
        }

        val newStars = if (finalState.isEndlessMode) previous.bestStars else {
            previous.bestStars.toMutableMap().also {
                it[levelNum] = maxOf(it[levelNum] ?: 0, stars)
            }
        }

        val nextCurrentLevel = if (!finalState.isDailyChallenge && !finalState.isEndlessMode && levelNum >= previous.currentLevel) {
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
                tutorialCompleted = it.tutorialCompleted || (!finalState.isEndlessMode && levelNum >= 3),
                dailyChallengeCompletedDates = updatedDailyDates,
                leagueScore = it.leagueScore + score,
                bestCombo = maxOf(it.bestCombo, finalState.maxComboInLevel),
                flawlessClears = it.flawlessClears + if (finalState.mistakes == 0) 1 else 0,
                sRankClears = it.sRankClears + if (rank == "S") 1 else 0,
                hardLevelsCleared = it.hardLevelsCleared + if (finalState.level.isHard) 1 else 0,
                bestEndlessStreak = if (finalState.isEndlessMode) maxOf(it.bestEndlessStreak, levelNum) else it.bestEndlessStreak
            )
        }
        evaluateAndGrantAchievements(toastUnlocked = !finalState.isEndlessMode)

        if (finalState.isEndlessMode) {
            soundEngine.playLevelComplete()
            haptics.pulseSuccess()
            showToast(currentStrings().endlessStageClearedToast(levelNum, coinsEarned))
            val nextDrops = (finalState.dropsRemaining + 1).coerceAtLeast(1)
            val nextStage = levelNum + 1
            val salt = finalState.endlessRunSalt
            viewModelScope.launch {
                delay(460L)
                val showInterstitial = adsManager.shouldShowInterstitialOnLevelComplete(
                    levelNumber = levelNum + 3,
                    adsRemoved = false,
                    justWatchedRewarded = justWatchedRewarded
                )
                justWatchedRewarded = false
                if (showInterstitial) {
                    soundEngine.setAdMuted(true)
                    adsManager.showInterstitial(adsRemoved = false) {
                        soundEngine.setAdMuted(false)
                        if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                        startEndlessMode(stageNumber = nextStage, runSalt = salt, carryDrops = nextDrops)
                    }
                } else {
                    startEndlessMode(stageNumber = nextStage, runSalt = salt, carryDrops = nextDrops)
                }
            }
            return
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
            isDailyChallenge = finalState.isDailyChallenge,
            maxCombo = finalState.maxComboInLevel,
            isEndlessMode = false
        )

        viewModelScope.launch {
            delay(480L)
            val showInterstitial = !finalState.isDailyChallenge &&
                adsManager.shouldShowInterstitialOnLevelComplete(
                    levelNumber = levelNum,
                    adsRemoved = false,
                    justWatchedRewarded = justWatchedRewarded
                )
            justWatchedRewarded = false
            if (showInterstitial) {
                soundEngine.setAdMuted(true)
                adsManager.showInterstitial(adsRemoved = false) {
                    soundEngine.setAdMuted(false)
                    if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                    showResultOrStreak()
                }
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
        evaluateAndGrantAchievements(toastUnlocked = true)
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
        val restart: () -> Unit = {
            if (state.isEndlessMode) {
                startEndlessMode(stageNumber = 1, runSalt = System.currentTimeMillis())
            } else {
                startLevel(state.level.levelNumber, state.isDailyChallenge, state.dailyDateKey)
            }
        }
        val shouldShowAd = adsManager.shouldShowInterstitialOnRetry(
            levelNumber = state.level.levelNumber,
            adsRemoved = false
        )
        if (shouldShowAd) {
            soundEngine.setAdMuted(true)
            adsManager.showInterstitial(adsRemoved = false) {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                restart()
            }
        } else {
            restart()
        }
    }

    fun watchAdToContinueDrops() {
        soundEngine.setAdMuted(true)
        adsManager.showRewardedInterstitial(
            placementLabel = "+${EconomyConfig.DROPS_RESTORED_BY_AD} Drops",
            onRewarded = {
                justWatchedRewarded = true
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                val curr = _gameplay.value ?: return@showRewardedInterstitial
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
    }

    fun watchAdForHint() {
        _activeModal.value = ActiveModal.NONE
        soundEngine.setAdMuted(true)
        adsManager.showRewardedInterstitial(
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
        adsManager.showRewardedInterstitial(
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
    }

    fun claimDailyFreeBonus() {
        val today = currentEpochDay()
        if (_saveData.value.dailyBonusLastClaimedEpochDay == today) return
        soundEngine.setAdMuted(true)
        adsManager.showRewardedInterstitial(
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
    }

    fun selectOrUnlockThemeWithAd(themeId: String) {
        val saved = _saveData.value
        if (themeId in saved.unlockedThemes) {
            soundEngine.playClick()
            updateSave { it.copy(selectedThemeId = themeId) }
            return
        }
        soundEngine.setAdMuted(true)
        adsManager.showRewardedInterstitial(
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
                evaluateAndGrantAchievements(toastUnlocked = true)
            },
            onUnavailable = {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                showToast(currentStrings().adNotAvailable)
            }
        )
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
        evaluateAndGrantAchievements(toastUnlocked = true)
    }

    private fun evaluateAndGrantAchievements(toastUnlocked: Boolean) {
        val current = _saveData.value
        val newlyUnlocked = AchievementCatalog.findNewlyUnlocked(current)
        if (newlyUnlocked.isEmpty()) return
        val bonusCoins = newlyUnlocked.sumOf { it.rewardCoins }
        val newIds = newlyUnlocked.map { it.id }.toSet()
        updateSave {
            it.copy(
                unlockedAchievements = it.unlockedAchievements + newIds,
                coins = it.coins + bonusCoins
            )
        }
        if (toastUnlocked) {
            val first = newlyUnlocked.first()
            val isHindi = current.languageCode == "hi"
            val title = if (isHindi) first.titleHi else first.titleEn
            showToast(currentStrings().achievementUnlockedToast(title, bonusCoins))
        }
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
        updateSave(debounceMs = 200L) { it.copy(lineThicknessScale = scale.coerceIn(0.75f, 1.5f)) }
    }

    fun setFontScale(scale: Float) {
        updateSave(debounceMs = 200L) { it.copy(fontSizeScale = scale.coerceIn(0.85f, 1.3f)) }
    }

    fun confirmQuitGameplay() {
        soundEngine.playClick()
        timerJob?.cancel()
        _activeModal.value = ActiveModal.NONE
        _screen.value = AppScreen.HOME
    }

    fun onAppPaused() {
        soundEngine.stopAmbientMusic()
        flushSaveAsync()
    }

    fun onAppResumed() {
        if (_saveData.value.consentAccepted && _saveData.value.musicEnabled) {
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

    private fun updateSave(debounceMs: Long = 80L, transform: (SaveData) -> SaveData) {
        val updated = transform(_saveData.value)
        _saveData.value = updated
        saveJob?.cancel()
        saveJob = viewModelScope.launch(Dispatchers.IO) {
            if (debounceMs > 0L) delay(debounceMs)
            saveSystem.save(_saveData.value)
        }
    }

    private fun flushSaveAsync() {
        saveJob?.cancel()
        val snapshot = _saveData.value
        saveJob = viewModelScope.launch(Dispatchers.IO) {
            saveSystem.save(snapshot)
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
        levelLoadJob?.cancel()
        prefetchJob?.cancel()
        saveJob?.cancel()
        saveSystem.save(_saveData.value)
        soundEngine.release()
        adsManager.release()
    }
}
