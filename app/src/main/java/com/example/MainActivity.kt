package com.example

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ActiveModal
import com.example.core.AppScreen
import com.example.core.GameViewModel
import com.example.core.ResultUiState
import com.example.localization.LocalAppStrings
import com.example.localization.stringsForLanguage
import com.example.ui.screens.AchievementsScreen
import com.example.ui.screens.BronzeLeagueScreen
import com.example.ui.screens.CloudRestoreDialog
import com.example.ui.screens.ConsentScreen
import com.example.ui.screens.DailyChallengeScreen
import com.example.ui.screens.DailyMissionsScreen
import com.example.ui.screens.DailyStreakScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HintOfferDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalTextDialog
import com.example.ui.screens.LevelMapScreen
import com.example.ui.screens.QuitConfirmDialog
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.ShieldOfferDialog
import com.example.ui.screens.SmileySpinScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.ThemesDialog
import com.example.ui.screens.UndoOfferDialog
import com.example.ui.theme.ArrowFlowTheme
import com.example.ui.theme.CreamBackground

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableHighRefreshRate()
        viewModel.attachActivity(this)
        enableEdgeToEdge()
        setContent {
            ArrowFlowApp(viewModel = viewModel)
        }
    }

    private fun enableHighRefreshRate() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        runCatching {
            val currentDisplay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                display
            } else {
                @Suppress("DEPRECATION")
                windowManager.defaultDisplay
            } ?: return@runCatching
            val currentMode = currentDisplay.mode ?: return@runCatching
            val bestMode = currentDisplay.supportedModes
                .filter {
                    it.physicalWidth == currentMode.physicalWidth &&
                        it.physicalHeight == currentMode.physicalHeight
                }
                .maxByOrNull { it.refreshRate }
                ?: return@runCatching
            if (bestMode.modeId != currentMode.modeId && bestMode.refreshRate > currentMode.refreshRate) {
                window.attributes = window.attributes.apply {
                    preferredDisplayModeId = bestMode.modeId
                }
            }
        }
    }

    override fun onPause() {
        super.onPause()
        viewModel.onAppPaused()
    }

    override fun onResume() {
        super.onResume()
        viewModel.attachActivity(this)
        viewModel.onAppResumed()
    }

    override fun onDestroy() {
        viewModel.attachActivity(null)
        super.onDestroy()
    }
}

@Composable
fun ArrowFlowApp(viewModel: GameViewModel) {
    val saveData by viewModel.saveData.collectAsStateWithLifecycle()
    val screen by viewModel.screen.collectAsStateWithLifecycle()
    val modal by viewModel.activeModal.collectAsStateWithLifecycle()
    val gameplay by viewModel.gameplay.collectAsStateWithLifecycle()
    val result by viewModel.result.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()
    val cloudCandidate by viewModel.cloudCandidateLevel.collectAsStateWithLifecycle()

    val context = LocalContext.current
    val strings = stringsForLanguage(saveData.languageCode)
    val snackbarHostState = remember { SnackbarHostState() }

    fun shareResult(res: ResultUiState) {
        val label = if (res.isDailyChallenge) strings.dailyChallenge else strings.levelLabel(res.levelNumber)
        val shareText = "Arrow Out · $label\nScore: ${res.score} | ${res.stars}/3 Stars | Rank ${res.timeRank} (${res.accuracyPercent}% accuracy)"
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(sendIntent, strings.shareResult))
        }
    }

    fun openPlayStoreRating() {
        val pkg = context.packageName
        val marketIntent = Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$pkg"))
        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$pkg"))
        runCatching {
            context.startActivity(marketIntent)
        }.onFailure {
            runCatching {
                context.startActivity(webIntent)
            }.onFailure {
                viewModel.showToast("Thank you for playing Arrow Out!")
            }
        }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    // Predictive/system Back navigation across secondary screens
    BackHandler(enabled = screen != AppScreen.SPLASH && screen != AppScreen.CONSENT && screen != AppScreen.HOME) {
        when (screen) {
            AppScreen.GAMEPLAY -> viewModel.openModal(ActiveModal.QUIT_CONFIRM)
            AppScreen.RESULT, AppScreen.DAILY_CHALLENGE, AppScreen.BRONZE_LEAGUE,
            AppScreen.LEVEL_MAP, AppScreen.ACHIEVEMENTS, AppScreen.SMILEY_SPIN,
            AppScreen.DAILY_MISSIONS -> viewModel.navigateTo(AppScreen.HOME)
            AppScreen.STREAK -> viewModel.continueFromStreakToResult()
            else -> Unit
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        ArrowFlowTheme(fontScale = saveData.fontSizeScale) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(CreamBackground)
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = {
                        (fadeIn(tween(180, easing = FastOutSlowInEasing)) +
                            scaleIn(
                                initialScale = 0.985f,
                                animationSpec = tween(180, easing = FastOutSlowInEasing)
                            )) togetherWith
                            fadeOut(tween(130, easing = FastOutSlowInEasing))
                    },
                    label = "screenTransition",
                    modifier = Modifier.fillMaxSize()
                ) { current ->
                    when (current) {
                        AppScreen.SPLASH -> SplashScreen()

                        AppScreen.CONSENT -> ConsentScreen(
                            onAccept = { viewModel.acceptConsent() },
                            onOpenTerms = { viewModel.openModal(ActiveModal.TERMS) },
                            onOpenPrivacy = { viewModel.openModal(ActiveModal.PRIVACY) }
                        )

                        AppScreen.HOME -> HomeScreen(
                            saveData = saveData,
                            todayEpochDay = viewModel.currentEpochDay(),
                            adsManager = viewModel.adsManager,
                            onPlayClick = { viewModel.startCurrentLevel() },
                            onOpenSettings = { viewModel.openModal(ActiveModal.SETTINGS) },
                            onOpenBronzeLeague = { viewModel.navigateTo(AppScreen.BRONZE_LEAGUE) },
                            onOpenDailyChallenge = { viewModel.navigateTo(AppScreen.DAILY_CHALLENGE) },
                            onOpenLevelMap = { viewModel.navigateTo(AppScreen.LEVEL_MAP) },
                            onOpenEndlessMode = { viewModel.startEndlessMode() },
                            onOpenSpeedRush = { viewModel.startSpeedRush() },
                            onOpenSmileySpin = { viewModel.navigateTo(AppScreen.SMILEY_SPIN) },
                            onOpenDailyMissions = { viewModel.navigateTo(AppScreen.DAILY_MISSIONS) },
                            onOpenAchievements = { viewModel.navigateTo(AppScreen.ACHIEVEMENTS) },
                            onSelectAgeMode = { viewModel.setAgeMode(it) },
                            onClaimDailyGift = { viewModel.claimDailyFreeBonus() },
                            onShowLockedToast = { viewModel.showToast(it) }
                        )

                        AppScreen.GAMEPLAY -> {
                            val g = gameplay
                            if (g != null) {
                                GameplayScreen(
                                    state = g,
                                    saveData = saveData,
                                    adsManager = viewModel.adsManager,
                                    exitingPaths = viewModel.exitingPaths,
                                    onBackClick = { viewModel.openModal(ActiveModal.QUIT_CONFIRM) },
                                    onOpenThemes = { viewModel.openModal(ActiveModal.THEMES) },
                                    onOpenSettings = { viewModel.openModal(ActiveModal.SETTINGS) },
                                    onPathTapped = { viewModel.onPathTapped(it) },
                                    onUserZoomOrPan = { viewModel.onUserZoomOrPan() },
                                    onToggleGrid = { viewModel.toggleGrid() },
                                    onResetCamera = { viewModel.resetCamera() },
                                    onHintClick = { viewModel.onHintPressed() },
                                    onShieldClick = { viewModel.onShieldPressed() },
                                    onUndoClick = { viewModel.undoLastMove() },
                                    onWatchAdContinue = { viewModel.watchAdToContinueDrops() },
                                    onWatchAdRushTime = { viewModel.watchAdForRushTime() },
                                    onRetry = { viewModel.retryCurrentLevel() },
                                    onHome = { viewModel.confirmQuitGameplay() }
                                )
                            }
                        }

                        AppScreen.RESULT -> {
                            val r = result
                            if (r != null) {
                                ResultScreen(
                                    result = r,
                                    nextLevelInfo = viewModel.nextLevelInfo(),
                                    onNextLevel = { viewModel.playNextLevel() },
                                    onReplay = { viewModel.startLevel(r.levelNumber, r.isDailyChallenge) },
                                    onHome = { viewModel.navigateTo(AppScreen.HOME) },
                                    onDoubleCoinsAd = { viewModel.watchAdDoubleResultCoins() },
                                    onShare = { shareResult(r) },
                                    onPlayStarPopSound = { viewModel.soundEngine.playStarPop() }
                                )
                            }
                        }

                        AppScreen.STREAK -> DailyStreakScreen(
                            saveData = saveData,
                            onLightUpSun = { viewModel.lightUpDailyStreak() },
                            onContinue = { viewModel.continueFromStreakToResult() }
                        )

                        AppScreen.DAILY_CHALLENGE -> DailyChallengeScreen(
                            saveData = saveData,
                            onBack = { viewModel.navigateTo(AppScreen.HOME) },
                            onPlayDate = { dateKey -> viewModel.startLevel(0, isDaily = true, dailyDateKey = dateKey) }
                        )

                        AppScreen.BRONZE_LEAGUE -> BronzeLeagueScreen(
                            saveData = saveData,
                            onBack = { viewModel.navigateTo(AppScreen.HOME) }
                        )

                        AppScreen.LEVEL_MAP -> LevelMapScreen(
                            saveData = saveData,
                            onBack = { viewModel.navigateTo(AppScreen.HOME) },
                            onPlayLevel = { lvl -> viewModel.startLevel(lvl, isDaily = false) }
                        )

                        AppScreen.ACHIEVEMENTS -> AchievementsScreen(
                            saveData = saveData,
                            onBack = { viewModel.navigateTo(AppScreen.HOME) }
                        )

                        AppScreen.SMILEY_SPIN -> SmileySpinScreen(
                            saveData = saveData,
                            onBack = { viewModel.navigateTo(AppScreen.HOME) },
                            onPlayTickSound = {
                                viewModel.soundEngine.playWheelTick()
                                viewModel.haptics.pulseLight()
                            },
                            onGrantReward = { slice ->
                                viewModel.grantSmileySpinReward(slice)
                            },
                            onWatchAdForSpin = { onUnlocked ->
                                viewModel.watchAdForBonusSpin(onUnlocked)
                            }
                        )

                        AppScreen.DAILY_MISSIONS -> DailyMissionsScreen(
                            saveData = saveData,
                            todayEpochDay = viewModel.currentEpochDay(),
                            onBack = { viewModel.navigateTo(AppScreen.HOME) },
                            onClaimMission = { mission -> viewModel.claimDailyMission(mission) },
                            onWatchAdForShield = { viewModel.watchAdForShield() },
                            onBuyShieldWithCoins = { viewModel.buyShieldWithCoins() }
                        )
                    }
                }

                // Active Modals
                when (modal) {
                    ActiveModal.NONE -> Unit
                    ActiveModal.THEMES -> ThemesDialog(
                        saveData = saveData,
                        onSelectOrAdUnlock = { viewModel.selectOrUnlockThemeWithAd(it) },
                        onCoinUnlock = { viewModel.unlockThemeWithCoins(it) },
                        onLineThicknessChange = { viewModel.setLineThickness(it) },
                        onFontScaleChange = { viewModel.setFontScale(it) },
                        onDismiss = { viewModel.closeModal() }
                    )
                    ActiveModal.SETTINGS -> SettingsDialog(
                        saveData = saveData,
                        onToggleSound = { viewModel.toggleSound(it) },
                        onToggleMusic = { viewModel.toggleMusic(it) },
                        onToggleVibration = { viewModel.toggleVibration(it) },
                        onToggleColorBlind = { viewModel.toggleColorBlind(it) },
                        onSelectLanguage = { viewModel.setLanguage(it) },
                        onSelectAgeMode = { viewModel.setAgeMode(it) },
                        unityTestModeEnabled = viewModel.adsManager.testModeEnabled,
                        onOpenTerms = { viewModel.openModal(ActiveModal.TERMS) },
                        onOpenPrivacy = { viewModel.openModal(ActiveModal.PRIVACY) },
                        onRateUs = { openPlayStoreRating() },
                        onContactUs = { viewModel.showToast("support@arrowflow.example") },
                        onDismiss = { viewModel.closeModal() }
                    )
                    ActiveModal.QUIT_CONFIRM -> QuitConfirmDialog(
                        onConfirm = { viewModel.confirmQuitGameplay() },
                        onDismiss = { viewModel.closeModal() }
                    )
                    ActiveModal.HINT_OFFER -> HintOfferDialog(
                        saveData = saveData,
                        onWatchAdHint = { viewModel.watchAdForHint() },
                        onBuyWithCoins = { viewModel.buyHintPackWithCoins() },
                        onDismiss = { viewModel.closeModal() }
                    )
                    ActiveModal.SHIELD_OFFER -> ShieldOfferDialog(
                        saveData = saveData,
                        onWatchAdShield = { viewModel.watchAdForShield() },
                        onBuyWithCoins = { viewModel.buyShieldWithCoins() },
                        onDismiss = { viewModel.closeModal() }
                    )
                    ActiveModal.UNDO_OFFER -> UndoOfferDialog(
                        saveData = saveData,
                        onWatchAdUndo = { viewModel.watchAdForUndo() },
                        onBuyWithCoins = { viewModel.buyUndoPackWithCoins() },
                        onDismiss = { viewModel.closeModal() }
                    )
                    ActiveModal.CLOUD_RESTORE -> CloudRestoreDialog(
                        levelNumber = cloudCandidate ?: saveData.currentLevel,
                        onUpdate = { viewModel.applyCloudRestore() },
                        onDismiss = { viewModel.dismissCloudRestore() }
                    )
                    ActiveModal.TERMS -> LegalTextDialog(
                        title = strings.termsOfService,
                        body = "Arrow Out is provided for personal entertainment. Puzzle progress is saved locally on your device. Advertising via Unity Ads and optional rewarded videos follow Google Play policies.",
                        onDismiss = { viewModel.closeModal() }
                    )
                    ActiveModal.PRIVACY -> LegalTextDialog(
                        title = strings.privacyPolicy,
                        body = "Arrow Out stores your levels, scores, stars, and preferences locally on your device without requiring an account. Advertising consent is confirmed before initializing Unity Ads.",
                        onDismiss = { viewModel.closeModal() }
                    )
                }

                SnackbarHost(
                    hostState = snackbarHostState,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(bottom = 58.dp)
                )
            }
        }
    }
}
