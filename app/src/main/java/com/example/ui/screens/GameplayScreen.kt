package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CenterFocusStrong
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.GridOff
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PanToolAlt
import androidx.compose.material.icons.filled.Pinch
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.WaterDrop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.example.ads.AdsManager
import com.example.board.ArrowPath
import com.example.core.AgeMode
import com.example.core.GameplayUiState
import com.example.core.SaveData
import com.example.localization.LocalAppStrings
import com.example.ui.board.BoardCanvas
import com.example.ui.board.ExitingPathAnim
import com.example.ui.theme.BoardThemes
import com.example.ui.theme.CaramelDark
import com.example.ui.theme.CaramelPrimary
import com.example.ui.theme.ChocolateMuted
import com.example.ui.theme.ChocolateText
import com.example.ui.theme.CoralError
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.DropBlue
import com.example.ui.theme.DropLostBeige
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.HardPurple
import com.example.ui.theme.HardPurpleSoft

@Composable
fun GameplayScreen(
    state: GameplayUiState,
    saveData: SaveData,
    adsManager: AdsManager,
    exitingPaths: Map<Int, ExitingPathAnim>,
    onBackClick: () -> Unit,
    onOpenThemes: () -> Unit,
    onOpenSettings: () -> Unit,
    onPathTapped: (ArrowPath) -> Unit,
    onUserZoomOrPan: () -> Unit,
    onToggleGrid: () -> Unit,
    onResetCamera: () -> Unit,
    onHintClick: () -> Unit,
    onShieldClick: () -> Unit = {},
    onUndoClick: () -> Unit = {},
    onWatchAdContinue: () -> Unit,
    onWatchAdRushTime: () -> Unit = {},
    onRetry: () -> Unit,
    onHome: () -> Unit
) {
    val strings = LocalAppStrings.current
    val boardTheme = BoardThemes.byId(saveData.selectedThemeId)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(boardTheme.boardBg)
    ) {
        // Top Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onBackClick,
                modifier = Modifier.size(48.dp).testTag("gameplay_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = strings.home,
                    tint = boardTheme.pathColor
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val topTitle = when {
                    state.isSpeedRush -> strings.speedRush
                    state.isEndlessMode -> strings.endlessStageLabel(state.level.levelNumber)
                    state.isDailyChallenge -> strings.dailyChallenge
                    else -> strings.levelLabel(state.level.levelNumber)
                }
                Text(
                    text = topTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = boardTheme.pathColor
                )
                if (state.isSpeedRush) {
                    val urgent = state.rushSecondsLeft <= 15
                    val minutes = state.rushSecondsLeft / 60
                    val secs = state.rushSecondsLeft % 60
                    val timerText = "$minutes:${secs.toString().padStart(2, '0')}"
                    val timerColor = when {
                        urgent -> CoralError
                        state.rushSecondsLeft <= 30 -> CaramelPrimary
                        else -> EmeraldSuccess
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = timerColor.copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, timerColor.copy(alpha = 0.5f)),
                            modifier = Modifier.testTag("rush_timer_pill")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Timer,
                                    contentDescription = null,
                                    tint = timerColor,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = timerText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = timerColor,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = boardTheme.accentColor.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "×${state.rushBoardsCleared}",
                                style = MaterialTheme.typography.labelSmall,
                                color = boardTheme.accentColor,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                } else if (state.level.isHard) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = HardPurpleSoft
                    ) {
                        Text(
                            text = strings.hardLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = HardPurple,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                if (state.level.isHard) {
                    IconButton(
                        onClick = onHintClick,
                        modifier = Modifier.size(48.dp).testTag("gameplay_top_hard_hint_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lightbulb,
                            contentDescription = strings.watchAdForHint,
                            tint = HardPurple
                        )
                    }
                }
                Box {
                    IconButton(
                        onClick = onOpenThemes,
                        modifier = Modifier.size(48.dp).testTag("gameplay_themes_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = strings.themes,
                            tint = boardTheme.pathColor
                        )
                    }
                    Surface(
                        shape = CircleShape,
                        color = boardTheme.accentColor,
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 6.dp, bottom = 6.dp)
                            .size(16.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text("A", fontSize = 9.sp, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.size(48.dp).testTag("gameplay_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Settings,
                        contentDescription = strings.settings,
                        tint = boardTheme.pathColor
                    )
                }
            }
        }

        HorizontalDivider(color = boardTheme.dotColor.copy(alpha = 0.55f), thickness = 1.dp)

        // Sleek animated progress bar + Water Drops Lives Row
        val totalPaths = state.level.paths.size.coerceAtLeast(1)
        val clearedPaths = (totalPaths - state.remainingPaths.size).coerceIn(0, totalPaths)
        val levelProgress by animateFloatAsState(
            targetValue = clearedPaths.toFloat() / totalPaths.toFloat(),
            animationSpec = spring(stiffness = Spring.StiffnessLow),
            label = "levelProgress"
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                LinearProgressIndicator(
                    progress = { levelProgress },
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape),
                    color = boardTheme.accentColor,
                    trackColor = boardTheme.dotColor.copy(alpha = 0.38f)
                )
                if (state.currentCombo >= 2) {
                    val comboScale by animateFloatAsState(
                        targetValue = if (state.currentCombo >= 4) 1.06f else 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "comboScale"
                    )
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = boardTheme.accentColor.copy(alpha = 0.18f),
                        modifier = Modifier.scale(comboScale)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = boardTheme.accentColor,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.comboLabel(state.currentCombo),
                                style = MaterialTheme.typography.labelSmall,
                                color = boardTheme.accentColor,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = boardTheme.dotColor.copy(alpha = 0.25f)
                ) {
                    Text(
                        text = "$clearedPaths/$totalPaths",
                        style = MaterialTheme.typography.labelSmall,
                        color = boardTheme.pathColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until state.maxDrops) {
                    val alive = i < state.dropsRemaining
                    val dropColor by animateColorAsState(
                        targetValue = if (alive) DropBlue else DropLostBeige.copy(alpha = 0.55f),
                        animationSpec = tween(240),
                        label = "dropColor"
                    )
                    val dropScale by animateFloatAsState(
                        targetValue = if (alive) 1f else 0.82f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "dropScale"
                    )
                    Icon(
                        imageVector = Icons.Filled.WaterDrop,
                        contentDescription = null,
                        tint = dropColor,
                        modifier = Modifier
                            .padding(horizontal = 4.dp)
                            .size(25.dp)
                            .scale(dropScale)
                    )
                }
                AnimatedVisibility(visible = state.ageMode == AgeMode.KIDS || state.ageMode == AgeMode.MASTER) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.ageMode == AgeMode.KIDS) EmeraldSuccess.copy(alpha = 0.16f) else HardPurpleSoft,
                        border = BorderStroke(1.dp, if (state.ageMode == AgeMode.KIDS) EmeraldSuccess else HardPurple),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Text(
                            text = if (state.ageMode == AgeMode.KIDS) strings.modeKids else strings.movesLabel(state.movesUsed, state.moveTarget),
                            style = MaterialTheme.typography.labelSmall,
                            color = if (state.ageMode == AgeMode.KIDS) EmeraldSuccess else HardPurple,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
                AnimatedVisibility(visible = state.shieldArmed) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = EmeraldSuccess.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, EmeraldSuccess),
                        modifier = Modifier.padding(start = 8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = strings.shieldArmedLabel,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = strings.shieldArmedLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Interactive Board Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            BoardCanvas(
                level = state.level,
                activePaths = state.remainingPaths,
                exitingPaths = exitingPaths,
                shakingPathId = state.shakingPathId,
                shakingNonce = state.shakingNonce,
                hintPathId = state.hintPathId,
                gridVisible = saveData.gridVisible,
                colorBlindMode = saveData.colorBlindMode,
                lineThicknessScale = saveData.lineThicknessScale,
                theme = boardTheme,
                resetCameraSignal = state.resetCameraSignal,
                onPathTapped = onPathTapped,
                onUserZoomOrPan = onUserZoomOrPan
            )

            // Non-blocking Tutorial Bubble for Levels 1–3
            if (!saveData.tutorialCompleted && state.level.levelNumber in 1..3 && !state.isDailyChallenge && !state.isEndlessMode) {
                val msg = when (state.level.levelNumber) {
                    1 -> strings.tapArrowTutorial
                    2 -> strings.avoidRedTutorial
                    else -> strings.tryHintTutorial
                }
                TutorialBubbleOverlay(
                    text = msg,
                    showHand = state.level.levelNumber == 1,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 12.dp, start = 20.dp, end = 20.dp)
                )
            }

            // First Hard Level Pinch-to-Zoom Tooltip
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 18.dp)
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.showPinchTooltip,
                    enter = fadeIn(),
                    exit = fadeOut()
                ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = ChocolateText.copy(alpha = 0.88f),
                    shadowElevation = 6.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Pinch,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.pinchToZoomTooltip,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White
                        )
                    }
                }
            }
        }
        }

        // Bottom Floating Controls Row (Grid toggle, Reset camera, Hint bulb with red counter badge)
        val isDarkBoard = boardTheme.id == "midnight_ink" || boardTheme.id == "neon_pulse"
        val dockBg = if (isDarkBoard) Color(0xFF2B2622) else CreamSurface
        val dockBorder = if (isDarkBoard) Color(0xFF473E35) else DividerWarm
        val dockIconTint = if (isDarkBoard) Color(0xFFF2E6D8) else ChocolateText

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Surface(
                    shape = CircleShape,
                    color = dockBg,
                    border = BorderStroke(1.dp, dockBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(54.dp)
                ) {
                    IconButton(
                        onClick = onToggleGrid,
                        modifier = Modifier.testTag("gameplay_grid_toggle_button")
                    ) {
                        Icon(
                            imageVector = if (saveData.gridVisible) Icons.Filled.GridOn else Icons.Filled.GridOff,
                            contentDescription = "Toggle dot grid",
                            tint = dockIconTint
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = dockBg,
                    border = BorderStroke(1.dp, dockBorder),
                    shadowElevation = 4.dp,
                    modifier = Modifier.size(54.dp)
                ) {
                    IconButton(
                        onClick = onResetCamera,
                        modifier = Modifier.testTag("gameplay_fit_board_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CenterFocusStrong,
                            contentDescription = "Center board",
                            tint = dockIconTint
                        )
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Undo button with remaining badge
                Box(modifier = Modifier.size(58.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = dockBg,
                        border = BorderStroke(1.dp, dockBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(54.dp).align(Alignment.Center)
                    ) {
                        IconButton(
                            onClick = onUndoClick,
                            enabled = state.moveHistory.isNotEmpty(),
                            modifier = Modifier.testTag("gameplay_undo_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = strings.undoLabel,
                                tint = if (state.moveHistory.isNotEmpty()) dockIconTint else dockIconTint.copy(alpha = 0.35f),
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (saveData.undosRemaining > 0) CaramelPrimary else ChocolateMuted,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${saveData.undosRemaining}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Safety Shield with emerald badge
                Box(modifier = Modifier.size(58.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = if (state.shieldArmed) EmeraldSuccess.copy(alpha = 0.2f) else dockBg,
                        border = BorderStroke(
                            width = if (state.shieldArmed) 2.dp else 1.dp,
                            color = if (state.shieldArmed) EmeraldSuccess else dockBorder
                        ),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(54.dp).align(Alignment.Center)
                    ) {
                        IconButton(
                            onClick = onShieldClick,
                            modifier = Modifier.testTag("gameplay_shield_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Shield,
                                contentDescription = strings.shieldLabel,
                                tint = EmeraldSuccess,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = if (state.shieldArmed || saveData.shieldsRemaining > 0) EmeraldSuccess else ChocolateMuted,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (state.shieldArmed) "✓" else "${saveData.shieldsRemaining}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Hint Bulb with red badge
                Box(modifier = Modifier.size(58.dp)) {
                    Surface(
                        shape = CircleShape,
                        color = dockBg,
                        border = BorderStroke(1.dp, dockBorder),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(54.dp).align(Alignment.Center)
                    ) {
                        IconButton(
                            onClick = onHintClick,
                            modifier = Modifier.testTag("gameplay_hint_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Lightbulb,
                                contentDescription = strings.watchAdForHint,
                                tint = boardTheme.accentColor,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    Surface(
                        shape = CircleShape,
                        color = CoralError,
                        shadowElevation = 2.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "${saveData.hintsRemaining}",
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }

    // Speed Rush Time's Up Summary Dialog
    if (state.rushExpired) {
        Dialog(onDismissRequest = {}) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = CreamBackground,
                border = BorderStroke(1.dp, DividerWarm),
                shadowElevation = 12.dp,
                modifier = Modifier.widthIn(max = 360.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFFE85D3F).copy(alpha = 0.16f),
                        modifier = Modifier.size(66.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.Bolt,
                                contentDescription = null,
                                tint = Color(0xFFE85D3F),
                                modifier = Modifier.size(36.dp)
                            )
                        }
                    }
                    if (state.rushNewBest) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = EmeraldSuccess
                        ) {
                            Text(
                                text = strings.newBestBadge,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.ExtraBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(
                        text = strings.timesUpTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChocolateText,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = strings.timesUpSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChocolateMuted,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = CreamSurface,
                        border = BorderStroke(1.dp, DividerWarm),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${state.rushBoardsCleared}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = CaramelDark,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = strings.boardsClearedLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChocolateMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "${state.rushScore}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = ChocolateText,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = strings.score,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChocolateMuted
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "+${state.rushCoinsEarned}",
                                    style = MaterialTheme.typography.headlineMedium,
                                    color = EmeraldSuccess,
                                    fontWeight = FontWeight.ExtraBold
                                )
                                Text(
                                    text = strings.coinsLabel(saveData.coins),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = ChocolateMuted,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    if (!state.rushSecondChanceUsed) {
                        Button(
                            onClick = onWatchAdRushTime,
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE85D3F)),
                            shape = RoundedCornerShape(18.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("rush_watch_ad_button")
                        ) {
                            Icon(Icons.Filled.Timer, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.rushSecondChanceAd, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rush_play_again_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.playAgain)
                        }
                        OutlinedButton(
                            onClick = onHome,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("rush_home_button")
                        ) {
                            Text(strings.home)
                        }
                    }
                }
            }
        }
    }

    // Fail Popup: Out of drops!
    if (state.isFailed) {
        Dialog(onDismissRequest = {}) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = CreamBackground,
                shadowElevation = 10.dp,
                modifier = Modifier.widthIn(max = 360.dp)
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = CoralError.copy(alpha = 0.14f),
                        modifier = Modifier.size(64.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Filled.WaterDrop,
                                contentDescription = null,
                                tint = CoralError,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                    }
                    Text(
                        text = strings.outOfDrops,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChocolateText
                    )
                    Text(
                        text = strings.outOfDropsSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChocolateMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(Modifier.height(4.dp))
                    Button(
                        onClick = onWatchAdContinue,
                        colors = ButtonDefaults.buttonColors(containerColor = CaramelPrimary),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier.fillMaxWidth().height(52.dp).testTag("fail_watch_ad_button")
                    ) {
                        Text(strings.watchAdToContinue, style = MaterialTheme.typography.labelLarge)
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("fail_retry_button")
                        ) {
                            Icon(Icons.Filled.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(strings.retry)
                        }
                        OutlinedButton(
                            onClick = onHome,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.weight(1f).height(48.dp).testTag("fail_home_button")
                        ) {
                            Text(strings.home)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TutorialBubbleOverlay(
    text: String,
    showHand: Boolean,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = CreamSurface,
        border = BorderStroke(1.dp, DividerWarm),
        shadowElevation = 6.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (showHand) {
                val transition = rememberInfiniteTransition(label = "tutorialHand")
                val bob by transition.animateFloat(
                    initialValue = 0f,
                    targetValue = 7f,
                    animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
                    label = "bob"
                )
                Icon(
                    imageVector = Icons.Filled.PanToolAlt,
                    contentDescription = null,
                    tint = CaramelPrimary,
                    modifier = Modifier.size(24.dp).offset(y = bob.dp)
                )
            }
            Text(
                text = text,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = ChocolateText
            )
        }
    }
}
