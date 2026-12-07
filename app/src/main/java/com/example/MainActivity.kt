package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.core.ActiveModal
import com.example.core.AppScreen
import com.example.core.GameViewModel
import com.example.localization.LocalAppStrings
import com.example.localization.stringsForLanguage
import com.example.ui.screens.AdDebugDialog
import com.example.ui.screens.BronzeLeagueScreen
import com.example.ui.screens.CloudRestoreDialog
import com.example.ui.screens.ConsentScreen
import com.example.ui.screens.DailyChallengeScreen
import com.example.ui.screens.DailyStreakScreen
import com.example.ui.screens.GameplayScreen
import com.example.ui.screens.HintOfferDialog
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LegalTextDialog
import com.example.ui.screens.QuitConfirmDialog
import com.example.ui.screens.ResultScreen
import com.example.ui.screens.SettingsDialog
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.TestAdOverlayModal
import com.example.ui.screens.ThemesDialog
import com.example.ui.theme.ArrowFlowTheme

class MainActivity : ComponentActivity() {

    private val viewModel: GameViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        viewModel.attachActivity(this)
        enableEdgeToEdge()
        setContent {
            ArrowFlowApp(viewModel = viewModel)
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
    val activeTestAd by viewModel.activeTestAd.collectAsStateWithLifecycle()
    val cloudCandidate by viewModel.cloudCandidateLevel.collectAsStateWithLifecycle()

    val strings = stringsForLanguage(saveData.languageCode)
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearToast()
    }

    // Predictive/system Back navigation across secondary screens
    BackHandler(enabled = screen != AppScreen.SPLASH && screen != AppScreen.CONSENT && screen != AppScreen.HOME) {
        when (screen) {
            AppScreen.GAMEPLAY -> viewModel.openModal(ActiveModal.QUIT_CONFIRM)
            AppScreen.RESULT, AppScreen.DAILY_CHALLENGE, AppScreen.BRONZE_LEAGUE -> viewModel.navigateTo(AppScreen.HOME)
            AppScreen.STREAK -> viewModel.continueFromStreakToResult()
            else -> Unit
        }
    }

    CompositionLocalProvider(LocalAppStrings provides strings) {
        ArrowFlowTheme(fontScale = saveData.fontSizeScale) {
            Box(modifier = Modifier.fillMaxSize()) {
                AnimatedContent(
                    targetState = screen,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "screenTransition"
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
                                    onWatchAdContinue = { viewModel.watchAdToContinueDrops() },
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
                        onRemoveAds = { viewModel.purchaseRemoveAds() },
                        onRestorePurchases = { viewModel.restorePurchases() },
                        onOpenTerms = { viewModel.openModal(ActiveModal.TERMS) },
                        onOpenPrivacy = { viewModel.openModal(ActiveModal.PRIVACY) },
                        onRateUs = { viewModel.showToast("Thank you for playing Arrow Flow!") },
                        onContactUs = { viewModel.showToast("support@arrowflow.example") },
                        onOpenAdDebug = { viewModel.openModal(ActiveModal.AD_DEBUG) },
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
                    ActiveModal.CLOUD_RESTORE -> CloudRestoreDialog(
                        levelNumber = cloudCandidate ?: saveData.currentLevel,
                        onUpdate = { viewModel.applyCloudRestore() },
                        onDismiss = { viewModel.dismissCloudRestore() }
                    )
                    ActiveModal.TERMS -> LegalTextDialog(
                        title = strings.termsOfService,
                        body = "Arrow Flow is provided for personal, non-commercial entertainment. Progress is stored locally on your device. In-app purchases and optional rewarded ads follow Google Play policies.",
                        onDismiss = { viewModel.closeModal() }
                    )
                    ActiveModal.PRIVACY -> LegalTextDialog(
                        title = strings.privacyPolicy,
                        body = "Arrow Flow stores your puzzle progress and preferences locally on your device. Ad consent preferences are respected before initializing advertising SDKs.",
                        onDismiss = { viewModel.closeModal() }
                    )
                    ActiveModal.AD_DEBUG -> {
                        val adStatus by viewModel.adsManager.status.collectAsStateWithLifecycle()
                        AdDebugDialog(
                            gameId = viewModel.adsManager.config.gameId,
                            rewardedId = viewModel.adsManager.config.rewardedId,
                            interstitialId = viewModel.adsManager.config.interstitialId,
                            bannerId = viewModel.adsManager.config.bannerId,
                            initialized = adStatus.initialized,
                            interstitialReady = adStatus.isInterstitialReady,
                            rewardedReady = adStatus.isRewardedReady,
                            testModeEnabled = adStatus.testModeEnabled,
                            childDirected = viewModel.adsManager.config.childDirected,
                            logs = adStatus.logs,
                            simulateUnavailable = adStatus.simulateUnavailable,
                            onToggleTestMode = { viewModel.toggleAdTestMode(it) },
                            onToggleUnavailable = { viewModel.toggleSimulateAdUnavailable(it) },
                            onTestInterstitial = { viewModel.testInterstitialNow() },
                            onTestRewarded = { viewModel.testRewardedNow() },
                            onReloadAds = { viewModel.reloadAdsNow() },
                            onDismiss = { viewModel.closeModal() }
                        )
                    }
                }

                activeTestAd?.let { ad ->
                    TestAdOverlayModal(
                        ad = ad,
                        onComplete = { viewModel.dismissTestAd(true) },
                        onSkip = { viewModel.dismissTestAd(false) }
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
