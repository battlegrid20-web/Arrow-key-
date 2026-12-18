package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material.icons.filled.WbSunny
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.board.DifficultyConfig
import com.example.core.ResultUiState
import com.example.core.SaveData
import com.example.localization.LocalAppStrings
import com.example.ui.theme.CaramelPrimary
import com.example.ui.theme.ChocolateMuted
import com.example.ui.theme.ChocolateText
import com.example.ui.theme.CoralError
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldStar
import com.example.ui.theme.HardPurple
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private data class ConfettiPiece(
    val xFrac: Float,
    val speed: Float,
    val phase: Float,
    val size: Float,
    val color: Color
)

@Composable
fun ResultScreen(
    result: ResultUiState,
    nextLevelInfo: Pair<Int, Boolean>,
    onNextLevel: () -> Unit,
    onReplay: () -> Unit,
    onHome: () -> Unit,
    onDoubleCoinsAd: () -> Unit,
    onShare: () -> Unit = {},
    onPlayStarPopSound: () -> Unit
) {
    val strings = LocalAppStrings.current
    var visibleStars by remember(result.levelNumber) { mutableIntStateOf(0) }
    val scoreAnim = remember(result.levelNumber) { Animatable(0f) }

    LaunchedEffect(result.levelNumber) {
        scoreAnim.animateTo(
            targetValue = result.score.toFloat(),
            animationSpec = tween(durationMillis = 850, easing = FastOutSlowInEasing)
        )
    }

    LaunchedEffect(result.levelNumber, result.stars) {
        visibleStars = 0
        for (i in 1..result.stars) {
            delay(220L)
            visibleStars = i
            onPlayStarPopSound()
        }
    }

    val confettiProgress = remember { Animatable(0f) }
    LaunchedEffect(result.levelNumber) {
        confettiProgress.animateTo(1f, animationSpec = tween(3600))
    }
    val confetti = remember {
        val rng = Random(42)
        val palette = listOf(GoldStar, EmeraldSuccess, HardPurple, CaramelPrimary, Color(0xFF3B9AE1))
        List(36) {
            ConfettiPiece(
                xFrac = rng.nextFloat(),
                speed = 0.6f + rng.nextFloat() * 0.9f,
                phase = rng.nextFloat(),
                size = 8f + rng.nextFloat() * 10f,
                color = palette[it % palette.size]
            )
        }
    }

    val headline = when {
        result.mistakes == 0 && result.hintsUsed == 0 -> strings.flawless
        result.mistakes <= 2 -> strings.perfect
        else -> strings.great
    }

    val (nextLvlNum, nextIsHard) = nextLevelInfo

    val resultBgBrush = remember {
        Brush.radialGradient(
            colors = listOf(Color(0xFFF6B97A), Color(0xFFD98744), CaramelPrimary)
        )
    }
    val rayAngles = remember {
        val rayCount = 16
        List(rayCount) { i ->
            val angle = (i * (360f / rayCount)) * (Math.PI / 180.0)
            cos(angle).toFloat() to sin(angle).toFloat()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(resultBgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // Sunburst & Confetti Canvas (precomputed trig + deferred state reads)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height * 0.25f)
            val rayColor = Color.White.copy(alpha = 0.08f)
            val maxDim = size.maxDimension
            for (i in rayAngles.indices) {
                val (cx, sy) = rayAngles[i]
                drawLine(
                    color = rayColor,
                    start = center,
                    end = Offset(center.x + cx * maxDim, center.y + sy * maxDim),
                    strokeWidth = 38f
                )
            }

            val progress = confettiProgress.value
            if (progress < 0.99f) {
                val alpha = (1f - progress).coerceIn(0f, 1f)
                for (i in confetti.indices) {
                    val c = confetti[i]
                    val y = ((c.phase + progress * c.speed) % 1.15f) * size.height
                    val x = c.xFrac * size.width + sin((progress * 10f + c.phase * 6f).toDouble()).toFloat() * 24f
                    drawCircle(
                        color = c.color.copy(alpha = alpha),
                        radius = c.size,
                        center = Offset(x, y)
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(14.dp))

            // 3 Popping Gold Stars
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                for (i in 1..3) {
                    val earned = i <= visibleStars
                    val scale by animateFloatAsState(
                        targetValue = if (earned) 1f else 0.78f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "starScale"
                    )
                    Icon(
                        imageVector = Icons.Filled.Star,
                        contentDescription = null,
                        tint = if (earned) GoldStar else Color.White.copy(alpha = 0.35f),
                        modifier = Modifier
                            .size(if (i == 2) 66.dp else 52.dp)
                            .scale(scale)
                    )
                }
            }

            Spacer(Modifier.height(10.dp))
            Text(
                text = headline,
                style = MaterialTheme.typography.displayLarge,
                color = Color.White
            )
            Spacer(Modifier.height(16.dp))

            // Cream Stats Card
            Card(
                shape = RoundedCornerShape(26.dp),
                colors = CardDefaults.cardColors(containerColor = CreamSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    StatRow(
                        label = strings.difficulty,
                        value = if (result.isHard) strings.hardLabel else strings.normalLabel,
                        valueColor = if (result.isHard) HardPurple else ChocolateText
                    )
                    HorizontalDivider(color = DividerWarm, modifier = Modifier.padding(vertical = 10.dp))
                    StatRowWithBadge(
                        label = strings.time,
                        value = "%02d:%02d".format(result.elapsedSeconds / 60, result.elapsedSeconds % 60),
                        badge = result.timeRank
                    )
                    HorizontalDivider(color = DividerWarm, modifier = Modifier.padding(vertical = 10.dp))
                    StatRow(
                        label = strings.score,
                        value = "${scoreAnim.value.toInt()}",
                        valueColor = CaramelPrimary
                    )
                    HorizontalDivider(color = DividerWarm, modifier = Modifier.padding(vertical = 10.dp))
                    StatRow(
                        label = strings.todaysLevels,
                        value = "${result.todaysLevels}",
                        valueColor = ChocolateText
                    )
                    Spacer(Modifier.height(16.dp))
                    // Bottom strip: Accuracy, Mistakes, Hints used
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CreamBackground,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            MiniStat(Icons.Filled.TrackChanges, "${result.accuracyPercent}%", strings.accuracy, EmeraldSuccess)
                            MiniStat(Icons.Filled.Close, "×${result.mistakes}", strings.mistakes, CoralError)
                            if (result.maxCombo >= 2) {
                                MiniStat(Icons.Filled.Bolt, "×${result.maxCombo}", strings.bestComboLabel, CaramelPrimary)
                            } else {
                                MiniStat(Icons.Filled.Lightbulb, "${result.hintsUsed}", strings.hintsUsed, CaramelPrimary)
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(18.dp))

            // 5-Level Progress Strip
            if (!result.isDailyChallenge) {
                val startStrip = (result.levelNumber - 1).coerceAtLeast(1)
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    for (offset in 0 until 5) {
                        val lvl = startStrip + offset
                        val isNext = lvl == nextLvlNum
                        val isHard = DifficultyConfig.isHardLevel(lvl)
                        val done = lvl <= result.levelNumber
                        val bg = when {
                            isHard -> HardPurple
                            done -> EmeraldSuccess
                            else -> CaramelPrimary
                        }
                        Surface(
                            shape = CircleShape,
                            color = if (isNext) bg else bg.copy(alpha = 0.72f),
                            shadowElevation = if (isNext) 6.dp else 1.dp,
                            modifier = Modifier.size(if (isNext) 46.dp else 36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "$lvl",
                                    style = if (isNext) MaterialTheme.typography.titleMedium else MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(18.dp))
            }

            // Primary Next Level Button
            Button(
                onClick = onNextLevel,
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (!result.isDailyChallenge && nextIsHard) HardPurple else CaramelPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(22.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .height(62.dp)
                    .testTag("result_next_level_button")
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (result.isDailyChallenge) strings.home else strings.nextLevel,
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    }
                    if (!result.isDailyChallenge && nextIsHard) {
                        Text(
                            text = strings.hardLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.9f)
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // Secondary Row: Replay, Home, Share, Watch Ad x2 Coins
            Row(
                modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onReplay,
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = CreamSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("result_replay_button")
                ) {
                    Icon(Icons.Filled.Refresh, contentDescription = strings.replay, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = onHome,
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = CreamSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("result_home_button")
                ) {
                    Icon(Icons.Filled.Home, contentDescription = strings.home, modifier = Modifier.size(18.dp))
                }
                OutlinedButton(
                    onClick = onShare,
                    colors = ButtonDefaults.outlinedButtonColors(containerColor = CreamSurface),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(1f).height(48.dp).testTag("result_share_button")
                ) {
                    Icon(Icons.Filled.Share, contentDescription = strings.shareResult, modifier = Modifier.size(18.dp))
                }
                Button(
                    onClick = onDoubleCoinsAd,
                    enabled = !result.doubledCoinsClaimed,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = GoldStar,
                        contentColor = ChocolateText
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.weight(2.1f).height(48.dp).testTag("result_double_coins_button")
                ) {
                    Text(
                        text = if (result.doubledCoinsClaimed) "+${result.coinsEarned}" else strings.doubleCoinsAd,
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@Composable
private fun StatRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = ChocolateMuted)
        Text(value, style = MaterialTheme.typography.titleLarge, color = valueColor, fontWeight = FontWeight.Bold)
    }
}

@Composable
private fun StatRowWithBadge(label: String, value: String, badge: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = ChocolateMuted)
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(value, style = MaterialTheme.typography.titleLarge, color = ChocolateText, fontWeight = FontWeight.Bold)
            Surface(
                shape = CircleShape,
                color = if (badge == "S") GoldStar else EmeraldSuccess,
                modifier = Modifier.size(26.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(badge, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun MiniStat(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    tint: Color
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(16.dp))
            Text(value, style = MaterialTheme.typography.titleMedium, color = ChocolateText, fontWeight = FontWeight.Bold)
        }
        Text(label, style = MaterialTheme.typography.labelSmall, color = ChocolateMuted)
    }
}

@Composable
fun DailyStreakScreen(
    saveData: SaveData,
    onLightUpSun: () -> Int,
    onContinue: () -> Unit
) {
    val strings = LocalAppStrings.current
    var lit by remember { mutableStateOf(false) }
    var streakNumber by remember { mutableIntStateOf(saveData.streakDays) }
    val sunScale by animateFloatAsState(
        targetValue = if (lit) 1.18f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "sunScale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = if (!lit) strings.tapSunTitle else strings.dailyStreak,
                style = MaterialTheme.typography.headlineMedium,
                color = ChocolateText,
                textAlign = TextAlign.Center
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(180.dp)
                    .scale(sunScale)
                    .clickable(enabled = !lit) {
                        streakNumber = onLightUpSun()
                        lit = true
                    }
                    .testTag("streak_sun_button")
            ) {
                if (lit) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawCircle(
                            brush = Brush.radialGradient(
                                listOf(GoldStar.copy(alpha = 0.5f), Color.Transparent)
                            )
                        )
                    }
                }
                Icon(
                    imageVector = Icons.Filled.WbSunny,
                    contentDescription = strings.tapSunTitle,
                    tint = if (lit) GoldStar else Color(0xFFBDB4A7),
                    modifier = Modifier.size(120.dp)
                )
            }

            if (lit) {
                Text(
                    text = "$streakNumber",
                    fontSize = 54.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = CaramelPrimary
                )
                Text(
                    text = strings.dailyStreak,
                    style = MaterialTheme.typography.titleLarge,
                    color = ChocolateText
                )

                val dayNames = listOf("M", "T", "W", "T", "F", "S", "S")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    dayNames.forEachIndexed { idx, d ->
                        val checked = (saveData.weekCompletedDaysMask and (1 shl idx)) != 0
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Surface(
                                shape = CircleShape,
                                color = if (checked) GoldStar else DividerWarm,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (checked) {
                                        Icon(
                                            imageVector = Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(d, style = MaterialTheme.typography.labelSmall, color = ChocolateMuted)
                        }
                    }
                }

                Text(
                    text = strings.streakReadySubtitle,
                    style = MaterialTheme.typography.bodyLarge,
                    color = ChocolateMuted,
                    textAlign = TextAlign.Center
                )

                Spacer(Modifier.height(8.dp))
                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(containerColor = CaramelPrimary),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.fillMaxWidth().height(56.dp).testTag("streak_continue_button")
                ) {
                    Text(strings.continueLabel, style = MaterialTheme.typography.titleLarge)
                }
            }
        }
    }
}
