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
    ACHIEVEMENTS,
    SMILEY_SPIN,
    DAILY_MISSIONS
}

enum class ActiveModal {
    NONE,
    SETTINGS,
    THEMES,
    QUIT_CONFIRM,
    HINT_OFFER,
    SHIELD_OFFER,
    UNDO_OFFER,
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
    val endlessRunSalt: Long = 0L,
    val shieldArmed: Boolean = false,
    val moveHistory: List<ArrowPath> = emptyList(),
    val movesUsed: Int = 0,
    val moveTarget: Int = 0,
    val ageMode: AgeMode = AgeMode.STANDARD,
    val consecutiveBlockedTaps: Int = 0,
    val isSpeedRush: Boolean = false,
    val rushSecondsLeft: Int = EconomyConfig.SPEED_RUSH_START_SECONDS,
    val rushBoardsCleared: Int = 0,
    val rushScore: Int = 0,
    val rushCoinsEarned: Int = 0,
    val rushExpired: Boolean = false,
    val rushSecondChanceUsed: Boolean = false,
    val rushNewBest: Boolean = false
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

            val mode = AgeMode.STANDARD
            val startDrops = when (mode) {
                AgeMode.KIDS -> (level.drops + 2).coerceAtLeast(5)
                AgeMode.MASTER -> 2
                AgeMode.STANDARD -> level.drops
            }
            val moveTarget = when (mode) {
                AgeMode.MASTER -> level.paths.size + 1
                AgeMode.KIDS -> level.paths.size + 8
                AgeMode.STANDARD -> level.paths.size + 4
            }
            val showZoomTip = level.isHard && !_saveData.value.zoomTooltipShown
            _gameplay.value = GameplayUiState(
                level = level,
                remainingPaths = level.paths,
                dropsRemaining = startDrops,
                maxDrops = startDrops,
                isDailyChallenge = isDaily,
                dailyDateKey = dailyDateKey,
                showPinchTooltip = showZoomTip,
                moveTarget = moveTarget,
                ageMode = mode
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
            val mode = AgeMode.STANDARD
            val maxDrops = when (mode) {
                AgeMode.KIDS -> (level.drops + 2).coerceAtLeast(5)
                AgeMode.MASTER -> 2
                AgeMode.STANDARD -> level.drops
            }
            val startDrops = carryDrops?.coerceIn(1, maxDrops) ?: maxDrops
            val showZoomTip = level.isHard && !_saveData.value.zoomTooltipShown
            _gameplay.value = GameplayUiState(
                level = level,
                remainingPaths = level.paths,
                dropsRemaining = startDrops,
                maxDrops = maxDrops,
                isDailyChallenge = false,
                dailyDateKey = "",
                showPinchTooltip = showZoomTip,
                isEndlessMode = true,
                endlessRunSalt = runSalt,
                moveTarget = level.paths.size + if (mode == AgeMode.MASTER) 1 else 4,
                ageMode = mode
            )
            _activeModal.value = ActiveModal.NONE
            _screen.value = AppScreen.GAMEPLAY
            startLevelTimer()
            prefetchEndlessLevel(stageNumber + 1, runSalt)
        }
    }

    fun startSpeedRush(
        stageNumber: Int = 1,
        runSalt: Long = System.currentTimeMillis(),
        secondsLeft: Int = EconomyConfig.SPEED_RUSH_START_SECONDS,
        boardsCleared: Int = 0,
        rushScore: Int = 0,
        rushCoinsEarned: Int = 0,
        secondChanceUsed: Boolean = false
    ) {
        if (stageNumber == 1 && boardsCleared == 0) {
            soundEngine.playClick()
        }
        exitingPaths.clear()
        levelLoadJob?.cancel()
        levelLoadJob = viewModelScope.launch {
            val level = withContext(Dispatchers.Default) {
                LevelGenerator.generateEndlessLevel(stageNumber, runSalt)
            }
            val startDrops = level.drops.coerceAtLeast(3)
            _gameplay.value = GameplayUiState(
                level = level,
                remainingPaths = level.paths,
                dropsRemaining = startDrops,
                maxDrops = startDrops,
                isSpeedRush = true,
                endlessRunSalt = runSalt,
                rushSecondsLeft = secondsLeft.coerceAtLeast(1),
                rushBoardsCleared = boardsCleared,
                rushScore = rushScore,
                rushCoinsEarned = rushCoinsEarned,
                rushExpired = false,
                rushSecondChanceUsed = secondChanceUsed,
                moveTarget = level.paths.size + 4,
                ageMode = AgeMode.STANDARD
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
                    state.isFailed ||
                    state.rushExpired
                if (!paused) {
                    if (state.isSpeedRush) {
                        val nextLeft = (state.rushSecondsLeft - 1).coerceAtLeast(0)
                        if (nextLeft in 1..5) {
                            haptics.pulseLight()
                        }
                        if (nextLeft == 0) {
                            val previous = _saveData.value
                            val isNewBest = (state.rushBoardsCleared > previous.bestRushCleared) ||
                                (state.rushScore > previous.bestRushScore)
                            updateSave {
                                it.copy(
                                    bestRushCleared = maxOf(it.bestRushCleared, state.rushBoardsCleared),
                                    bestRushScore = maxOf(it.bestRushScore, state.rushScore)
                                )
                            }
                            soundEngine.playError()
                            _gameplay.value = state.copy(
                                elapsedSeconds = state.elapsedSeconds + 1,
                                rushSecondsLeft = 0,
                                rushExpired = true,
                                rushNewBest = isNewBest
                            )
                            break
                        } else {
                            _gameplay.value = state.copy(
                                elapsedSeconds = state.elapsedSeconds + 1,
                                rushSecondsLeft = nextLeft
                            )
                        }
                    } else {
                        _gameplay.value = state.copy(elapsedSeconds = state.elapsedSeconds + 1)
                    }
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
        if (state.isFailed || state.rushExpired) return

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
                maxComboInLevel = maxOf(state.maxComboInLevel, nextCombo),
                moveHistory = state.moveHistory + path,
                movesUsed = state.movesUsed + 1,
                consecutiveBlockedTaps = 0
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
            if (state.shieldArmed) {
                soundEngine.playTap()
                haptics.pulseLight()
                _gameplay.value = state.copy(
                    shieldArmed = false,
                    totalTaps = state.totalTaps + 1,
                    movesUsed = state.movesUsed + 1,
                    shakingPathId = path.id,
                    shakingNonce = state.shakingNonce + 1
                )
                showToast(currentStrings().shieldSavedToast)
            } else {
                soundEngine.playError()
                haptics.pulseError()
                val isKids = state.ageMode == AgeMode.KIDS
                val newDrops = if (isKids) {
                    (state.dropsRemaining - 1).coerceAtLeast(1)
                } else {
                    (state.dropsRemaining - 1).coerceAtLeast(0)
                }
                val blockedCount = state.consecutiveBlockedTaps + 1
                val autoHintId = if (isKids && blockedCount >= 2) {
                    LevelSolver.pickBestHint(state.remainingPaths, state.level.width, state.level.height)?.id
                } else state.hintPathId
                _gameplay.value = state.copy(
                    dropsRemaining = newDrops,
                    mistakes = state.mistakes + 1,
                    totalTaps = state.totalTaps + 1,
                    movesUsed = state.movesUsed + 1,
                    shakingPathId = path.id,
                    shakingNonce = state.shakingNonce + 1,
                    isFailed = !isKids && newDrops == 0,
                    currentCombo = 0,
                    hintPathId = autoHintId,
                    consecutiveBlockedTaps = if (isKids && blockedCount >= 2) 0 else blockedCount
                )
                if (autoHintId != null && autoHintId != state.hintPathId) {
                    viewModelScope.launch {
                        delay(4200L)
                        val curr = _gameplay.value
                        if (curr != null && curr.hintPathId == autoHintId) {
                            _gameplay.value = curr.copy(hintPathId = null)
                        }
                    }
                }
            }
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

        if (finalState.isSpeedRush) {
            val coinsThisBoard = EconomyConfig.COINS_PER_RUSH_BOARD
            val nextCleared = finalState.rushBoardsCleared + 1
            val nextRushScore = finalState.rushScore + score
            val nextRushCoins = finalState.rushCoinsEarned + coinsThisBoard
            val nextSeconds = (finalState.rushSecondsLeft + EconomyConfig.SPEED_RUSH_BOARD_BONUS_SECONDS).coerceAtMost(99)
            val prev = _saveData.value
            val isNewBest = nextCleared > prev.bestRushCleared || nextRushScore > prev.bestRushScore
            updateSave {
                it.copy(
                    coins = it.coins + coinsThisBoard,
                    leagueScore = it.leagueScore + score,
                    bestCombo = maxOf(it.bestCombo, finalState.maxComboInLevel),
                    bestRushCleared = maxOf(it.bestRushCleared, nextCleared),
                    bestRushScore = maxOf(it.bestRushScore, nextRushScore)
                )
            }
            soundEngine.playLevelComplete()
            haptics.pulseSuccess()
            showToast(currentStrings().speedRushBoardClearedToast(nextCleared, coinsThisBoard))
            val salt = finalState.endlessRunSalt
            val usedSecondChance = finalState.rushSecondChanceUsed
            viewModelScope.launch {
                delay(280L)
                startSpeedRush(
                    stageNumber = nextCleared + 1,
                    runSalt = salt,
                    secondsLeft = nextSeconds,
                    boardsCleared = nextCleared,
                    rushScore = nextRushScore,
                    rushCoinsEarned = nextRushCoins,
                    secondChanceUsed = usedSecondChance
                )
            }
            if (isNewBest) {
                evaluateAndGrantAchievements(toastUnlocked = false)
            }
            return
        }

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
            val sameMissionDay = it.missionEpochDay == todayEpoch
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
                bestEndlessStreak = if (finalState.isEndlessMode) maxOf(it.bestEndlessStreak, levelNum) else it.bestEndlessStreak,
                missionEpochDay = todayEpoch,
                dailyFlawlessCount = (if (sameMissionDay) it.dailyFlawlessCount else 0) + if (finalState.mistakes == 0) 1 else 0,
                dailyBestCombo = maxOf(if (sameMissionDay) it.dailyBestCombo else 0, finalState.maxComboInLevel),
                dailyEndlessClears = (if (sameMissionDay) it.dailyEndlessClears else 0) + if (finalState.isEndlessMode) 1 else 0,
                dailySpinCount = if (sameMissionDay) it.dailySpinCount else 0,
                claimedMissionIds = if (sameMissionDay) it.claimedMissionIds else emptySet()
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
                val adFree = _saveData.value.adsRemoved
                val showInterstitial = adsManager.shouldShowInterstitialOnLevelComplete(
                    levelNumber = levelNum + 3,
                    adsRemoved = adFree,
                    justWatchedRewarded = justWatchedRewarded
                )
                justWatchedRewarded = false
                if (showInterstitial) {
                    soundEngine.setAdMuted(true)
                    adsManager.showInterstitial(adsRemoved = adFree) {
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
            val adFree = _saveData.value.adsRemoved
            val showInterstitial = !finalState.isDailyChallenge &&
                adsManager.shouldShowInterstitialOnLevelComplete(
                    levelNumber = levelNum,
                    adsRemoved = adFree,
                    justWatchedRewarded = justWatchedRewarded
                )
            justWatchedRewarded = false
            if (showInterstitial) {
                soundEngine.setAdMuted(true)
                adsManager.showInterstitial(adsRemoved = adFree) {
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
                delay(if (state.ageMode == AgeMode.KIDS) 4200L else 2200L)
                val curr = _gameplay.value
                if (curr != null && curr.hintPathId == best.id) {
                    _gameplay.value = curr.copy(hintPathId = null)
                }
            }
        }
    }

    fun undoLastMove() {
        val state = _gameplay.value ?: return
        if (state.isFailed || state.moveHistory.isEmpty()) return
        val saved = _saveData.value
        if (saved.undosRemaining <= 0) {
            soundEngine.playClick()
            _activeModal.value = ActiveModal.UNDO_OFFER
            return
        }
        val lastPath = state.moveHistory.last()
        soundEngine.playTap()
        haptics.pulseLight()
        exitingPaths.remove(lastPath.id)
        updateSave { it.copy(undosRemaining = (it.undosRemaining - 1).coerceAtLeast(0)) }
        _gameplay.value = state.copy(
            remainingPaths = state.remainingPaths + lastPath,
            moveHistory = state.moveHistory.dropLast(1),
            correctTaps = (state.correctTaps - 1).coerceAtLeast(0),
            totalTaps = (state.totalTaps - 1).coerceAtLeast(0),
            movesUsed = (state.movesUsed - 1).coerceAtLeast(0),
            currentCombo = (state.currentCombo - 1).coerceAtLeast(0)
        )
    }

    fun watchAdForUndo() {
        _activeModal.value = ActiveModal.NONE
        soundEngine.setAdMuted(true)
        adsManager.showRewardedInterstitial(
            placementLabel = "+${EconomyConfig.UNDOS_GRANTED_BY_AD} Undo",
            onRewarded = {
                justWatchedRewarded = true
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                updateSave { it.copy(undosRemaining = it.undosRemaining + EconomyConfig.UNDOS_GRANTED_BY_AD) }
            },
            onUnavailable = {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                showToast(currentStrings().adNotAvailable)
            }
        )
    }

    fun buyUndoPackWithCoins() {
        val saved = _saveData.value
        if (saved.coins < EconomyConfig.UNDO_PACK_COST_COINS) {
            showToast(currentStrings().coinsLabel(saved.coins))
            return
        }
        soundEngine.playClick()
        updateSave {
            it.copy(
                coins = it.coins - EconomyConfig.UNDO_PACK_COST_COINS,
                undosRemaining = it.undosRemaining + EconomyConfig.UNDO_PACK_SIZE
            )
        }
        _activeModal.value = ActiveModal.NONE
    }

    fun onShieldPressed() {
        val state = _gameplay.value ?: return
        if (state.isFailed || state.shieldArmed) return
        val saved = _saveData.value
        if (saved.shieldsRemaining <= 0) {
            soundEngine.playClick()
            _activeModal.value = ActiveModal.SHIELD_OFFER
            return
        }
        soundEngine.playTap()
        haptics.pulseLight()
        updateSave { it.copy(shieldsRemaining = (it.shieldsRemaining - 1).coerceAtLeast(0)) }
        _gameplay.value = state.copy(shieldArmed = true)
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
            when {
                state.isSpeedRush -> startSpeedRush()
                state.isEndlessMode -> startEndlessMode(stageNumber = 1, runSalt = System.currentTimeMillis())
                else -> startLevel(state.level.levelNumber, state.isDailyChallenge, state.dailyDateKey)
            }
        }
        val adFree = _saveData.value.adsRemoved
        val shouldShowAd = adsManager.shouldShowInterstitialOnRetry(
            levelNumber = state.level.levelNumber,
            adsRemoved = adFree
        )
        if (shouldShowAd) {
            soundEngine.setAdMuted(true)
            adsManager.showInterstitial(adsRemoved = adFree) {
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

    fun watchAdForRushTime() {
        soundEngine.setAdMuted(true)
        adsManager.showRewardedInterstitial(
            placementLabel = "+${EconomyConfig.SPEED_RUSH_AD_EXTRA_SECONDS}s Speed Rush",
            onRewarded = {
                justWatchedRewarded = true
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                val curr = _gameplay.value ?: return@showRewardedInterstitial
                _gameplay.value = curr.copy(
                    rushSecondsLeft = EconomyConfig.SPEED_RUSH_AD_EXTRA_SECONDS,
                    rushExpired = false,
                    rushSecondChanceUsed = true
                )
                startLevelTimer()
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

    fun watchAdForShield() {
        _activeModal.value = ActiveModal.NONE
        soundEngine.setAdMuted(true)
        adsManager.showRewardedInterstitial(
            placementLabel = "+${EconomyConfig.SHIELDS_GRANTED_BY_AD} Shield",
            onRewarded = {
                justWatchedRewarded = true
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                updateSave { it.copy(shieldsRemaining = it.shieldsRemaining + EconomyConfig.SHIELDS_GRANTED_BY_AD) }
            },
            onUnavailable = {
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                showToast(currentStrings().adNotAvailable)
            }
        )
    }

    fun buyShieldWithCoins() {
        val saved = _saveData.value
        if (saved.coins < EconomyConfig.SHIELD_PACK_COST_COINS) {
            showToast(currentStrings().coinsLabel(saved.coins))
            return
        }
        soundEngine.playClick()
        updateSave {
            it.copy(
                coins = it.coins - EconomyConfig.SHIELD_PACK_COST_COINS,
                shieldsRemaining = it.shieldsRemaining + 1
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

    fun grantSmileySpinReward(slice: SpinSlice) {
        soundEngine.playLevelComplete()
        haptics.pulseSuccess()
        val todayEpoch = currentEpochDay()
        updateSave { prev ->
            val sameMissionDay = prev.missionEpochDay == todayEpoch
            prev.copy(
                coins = if (slice.rewardType == SpinRewardType.COINS) prev.coins + slice.amount else prev.coins,
                hintsRemaining = if (slice.rewardType == SpinRewardType.HINTS) prev.hintsRemaining + slice.amount else prev.hintsRemaining,
                totalSpins = prev.totalSpins + 1,
                missionEpochDay = todayEpoch,
                dailyFlawlessCount = if (sameMissionDay) prev.dailyFlawlessCount else 0,
                dailyBestCombo = if (sameMissionDay) prev.dailyBestCombo else 0,
                dailyEndlessClears = if (sameMissionDay) prev.dailyEndlessClears else 0,
                dailySpinCount = (if (sameMissionDay) prev.dailySpinCount else 0) + 1,
                claimedMissionIds = if (sameMissionDay) prev.claimedMissionIds else emptySet()
            )
        }
        evaluateAndGrantAchievements(toastUnlocked = true)
    }

    fun claimDailyMission(mission: DailyMissionDef) {
        val today = currentEpochDay()
        val current = _saveData.value
        val targetStatus = DailyMissionCatalog.evaluate(current, today)
            .firstOrNull { it.def.id == mission.id } ?: return
        if (!targetStatus.canClaim) return

        soundEngine.playStarPop()
        haptics.pulseSuccess()
        updateSave { prev ->
            val sameMissionDay = prev.missionEpochDay == today
            val baseClaimed = if (sameMissionDay) prev.claimedMissionIds else emptySet()
            prev.copy(
                missionEpochDay = today,
                dailyFlawlessCount = if (sameMissionDay) prev.dailyFlawlessCount else 0,
                dailyBestCombo = if (sameMissionDay) prev.dailyBestCombo else 0,
                dailyEndlessClears = if (sameMissionDay) prev.dailyEndlessClears else 0,
                dailySpinCount = if (sameMissionDay) prev.dailySpinCount else 0,
                claimedMissionIds = baseClaimed + mission.id,
                coins = if (mission.rewardType == MissionRewardType.COINS) prev.coins + mission.rewardAmount else prev.coins,
                shieldsRemaining = if (mission.rewardType == MissionRewardType.SHIELDS) prev.shieldsRemaining + mission.rewardAmount else prev.shieldsRemaining,
                hintsRemaining = if (mission.rewardType == MissionRewardType.HINTS) prev.hintsRemaining + mission.rewardAmount else prev.hintsRemaining
            )
        }
        evaluateAndGrantAchievements(toastUnlocked = true)
    }

    fun watchAdForBonusSpin(onUnlocked: () -> Unit) {
        soundEngine.setAdMuted(true)
        adsManager.showRewardedInterstitial(
            placementLabel = "Smiley Spin Bonus",
            onRewarded = {
                justWatchedRewarded = true
                soundEngine.setAdMuted(false)
                if (_saveData.value.musicEnabled) soundEngine.startAmbientMusic()
                onUnlocked()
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

    fun setAgeMode(mode: AgeMode) {
        soundEngine.playClick()
        updateSave { it.copy(ageMode = mode.id) }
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
        if (_saveData.value.consentAccepted) {
            if (!adsManager.initialized) {
                adsManager.initialize(consentAccepted = true, context = getApplication())
            } else {
                adsManager.loadInterstitial()
                adsManager.loadRewardedInterstitial()
            }
            if (_saveData.value.musicEnabled) {
                soundEngine.startAmbientMusic()
            }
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
