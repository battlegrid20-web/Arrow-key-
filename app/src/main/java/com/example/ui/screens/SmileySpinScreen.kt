package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.core.SaveData
import com.example.core.SmileyMood
import com.example.core.SmileySpinCatalog
import com.example.core.SpinRewardType
import com.example.core.SpinSlice
import com.example.localization.LocalAppStrings
import com.example.ui.theme.CaramelDark
import com.example.ui.theme.CaramelPrimary
import com.example.ui.theme.CaramelSoft
import com.example.ui.theme.ChocolateMuted
import com.example.ui.theme.ChocolateText
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.EmeraldSuccess
import com.example.ui.theme.GoldStar
import com.example.ui.theme.HardPurple
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.random.Random

private val WheelSpinEasing = CubicBezierEasing(0.12f, 0.90f, 0.22f, 1.0f)

@Composable
fun SmileySpinScreen(
    saveData: SaveData,
    onBack: () -> Unit,
    onPlayTickSound: () -> Unit,
    onGrantReward: (SpinSlice) -> Unit,
    onWatchAdForSpin: (onUnlocked: () -> Unit) -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = saveData.languageCode == "hi"
    val scope = rememberCoroutineScope()

    val wheelRotation = remember { Animatable(0f) }
    val pointerBounce = remember { Animatable(0f) }
    val confettiAnim = remember { Animatable(1f) }

    var isSpinning by remember { mutableStateOf(false) }
    var lastWonSlice by remember { mutableStateOf<SpinSlice?>(null) }
    var bulbPhase by remember { mutableIntStateOf(0) }

    fun launchWheelSpin() {
        if (isSpinning) return
        val winner = SmileySpinCatalog.pickSlice()
        isSpinning = true
        lastWonSlice = null

        val jitter = (Random.nextFloat() - 0.5f) * 0.45f
        val targetDeg = SmileySpinCatalog.targetWheelRotation(
            currentDegrees = wheelRotation.value,
            sliceIndex = winner.index,
            extraTurns = 6,
            jitterFraction = jitter
        )

        scope.launch {
            var lastPeg = floor(wheelRotation.value / 45f).toInt()
            wheelRotation.animateTo(
                targetValue = targetDeg,
                animationSpec = tween(durationMillis = 3600, easing = WheelSpinEasing)
            ) {
                val currentPeg = floor(value / 45f).toInt()
                if (currentPeg != lastPeg) {
                    lastPeg = currentPeg
                    bulbPhase = (bulbPhase + 1) % 2
                    onPlayTickSound()
                    launch {
                        pointerBounce.snapTo(-18f)
                        pointerBounce.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    }
                }
            }
            isSpinning = false
            lastWonSlice = winner
            onGrantReward(winner)
            confettiAnim.snapTo(0f)
            confettiAnim.animateTo(1f, tween(1800, easing = FastOutSlowInEasing))
        }
    }

    val bgBrush = remember {
        Brush.verticalGradient(listOf(Color(0xFFFFF7E8), CreamBackground, Color(0xFFF3E4CE)))
    }
    val confettiColors = remember {
        listOf(GoldStar, CaramelPrimary, EmeraldSuccess, HardPurple, Color(0xFF3A8BB2))
    }
    val confettiAngles = remember {
        List(24) { i ->
            val rad = (i * (360f / 24f)) * (PI / 180.0)
            cos(rad).toFloat() to sin(rad).toFloat()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top Header
            Row(
                modifier = Modifier.widthIn(max = 560.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = { if (!isSpinning) onBack() },
                        modifier = Modifier.testTag("smiley_spin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = strings.home,
                            tint = ChocolateText
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = strings.smileySpin,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChocolateText
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CreamSurface,
                        border = BorderStroke(1.dp, DividerWarm)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.MonetizationOn, contentDescription = null, tint = GoldStar, modifier = Modifier.size(16.dp))
                            Text("${saveData.coins}", style = MaterialTheme.typography.labelLarge, color = ChocolateText)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CreamSurface,
                        border = BorderStroke(1.dp, DividerWarm)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Filled.Lightbulb, contentDescription = null, tint = CaramelPrimary, modifier = Modifier.size(16.dp))
                            Text("${saveData.hintsRemaining}", style = MaterialTheme.typography.labelLarge, color = ChocolateText)
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.smileySpinSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = ChocolateMuted,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(14.dp))

            // Animated Smiley Spin Wheel
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .widthIn(max = 330.dp)
                    .fillMaxWidth(0.86f)
                    .aspectRatio(1f)
            ) {
                SmileyWheelCanvas(
                    rotationDeg = wheelRotation.value,
                    pointerTiltDeg = pointerBounce.value,
                    bulbPhase = bulbPhase,
                    isSpinning = isSpinning,
                    onCenterTap = {
                        if (!isSpinning) {
                            onWatchAdForSpin { launchWheelSpin() }
                        }
                    }
                )

                // Win Confetti Burst over wheel
                if (confettiAnim.value < 0.99f) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val p = confettiAnim.value
                        val alpha = (1f - p).coerceIn(0f, 1f)
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val maxR = size.minDimension * 0.56f
                        for (i in confettiAngles.indices) {
                            val (dx, dy) = confettiAngles[i]
                            val dist = (0.18f + p * 0.82f) * maxR
                            val r = (10f * (1f - p * 0.45f)).coerceAtLeast(3f)
                            drawCircle(
                                color = confettiColors[i % confettiColors.size].copy(alpha = alpha),
                                radius = r,
                                center = Offset(cx + dx * dist, cy + dy * dist)
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Celebration Reward Banner when a spin finishes
            AnimatedVisibility(
                visible = lastWonSlice != null,
                enter = fadeIn(tween(240)) + scaleIn(initialScale = 0.88f, animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            ) {
                lastWonSlice?.let { won ->
                    val rewardTitle = if (isHindi) won.titleHi else won.titleEn
                    val winScale by animateFloatAsState(
                        targetValue = 1f,
                        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
                        label = "winCardScale"
                    )
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = Color(won.colorHex).copy(alpha = 0.16f),
                        border = BorderStroke(1.5.dp, Color(won.colorHex)),
                        modifier = Modifier
                            .widthIn(max = 420.dp)
                            .fillMaxWidth()
                            .scale(winScale)
                            .testTag("smiley_spin_reward_card")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = Color(won.colorHex),
                                modifier = Modifier.size(44.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (won.rewardType == SpinRewardType.HINTS) Icons.Filled.Lightbulb else Icons.Filled.SentimentVerySatisfied,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(24.dp)
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.spinWinHeadline,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = ChocolateMuted
                                )
                                Text(
                                    text = rewardTitle,
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = ChocolateText,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // Primary Action Button — always gated behind Unity Rewarded Ad
            Button(
                onClick = {
                    if (!isSpinning) {
                        onWatchAdForSpin { launchWheelSpin() }
                    }
                },
                enabled = !isSpinning,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CaramelPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(22.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .height(60.dp)
                    .testTag("smiley_spin_action_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.VideoLibrary,
                    contentDescription = null,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isSpinning) strings.spinningLabel else strings.adBonusSpinCta,
                    style = MaterialTheme.typography.titleLarge
                )
            }

            Spacer(Modifier.height(10.dp))

            // Stats & Fair Odds Transparency Pill
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CreamSurface,
                    border = BorderStroke(1.dp, DividerWarm)
                ) {
                    Text(
                        text = strings.totalSpinsLabel(saveData.totalSpins),
                        style = MaterialTheme.typography.labelLarge,
                        color = ChocolateText,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.dailyResetNote,
                style = MaterialTheme.typography.labelSmall,
                color = ChocolateMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
        }
    }
}

@Composable
private fun SmileyWheelCanvas(
    rotationDeg: Float,
    pointerTiltDeg: Float,
    bulbPhase: Int,
    isSpinning: Boolean,
    onCenterTap: () -> Unit
) {
    val textMeasurer = rememberTextMeasurer()
    val slices = SmileySpinCatalog.slices
    val sweepAngle = 360f / slices.size
    val labelStyle = remember {
        TextStyle(
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White
        )
    }
    val measuredLabels = remember(slices) {
        slices.map { textMeasurer.measure(it.shortLabel, labelStyle) }
    }

    val pointerPath = remember { Path() }
    val sliceSeparatorStroke = remember { Stroke(width = 3.5f) }
    val smileyOutlineStroke = remember { Stroke(width = 3.2f, cap = StrokeCap.Round, join = StrokeJoin.Round) }

    Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val diameter = size.minDimension * 0.90f
            val radius = diameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f + size.minDimension * 0.02f)

            // Outer Gold Bezel Shadow + Rim
            drawCircle(
                color = ChocolateText.copy(alpha = 0.16f),
                radius = radius + 16f,
                center = Offset(center.x, center.y + 6f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFFFE082), Color(0xFFD9942A)),
                    center = center,
                    radius = radius + 16f
                ),
                radius = radius + 14f,
                center = center
            )

            // Rotating Slices + Smileys + Reward Labels
            rotate(degrees = rotationDeg, pivot = center) {
                val wheelRect = Rect(
                    left = center.x - radius,
                    top = center.y - radius,
                    right = center.x + radius,
                    bottom = center.y + radius
                )
                for (i in slices.indices) {
                    val slice = slices[i]
                    val startAngle = i * sweepAngle - 90f
                    drawArc(
                        color = Color(slice.colorHex),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = true,
                        topLeft = wheelRect.topLeft,
                        size = Size(diameter, diameter)
                    )
                    // Subtle inner highlight ring
                    drawArc(
                        color = Color.White.copy(alpha = 0.25f),
                        startAngle = startAngle,
                        sweepAngle = sweepAngle,
                        useCenter = true,
                        topLeft = wheelRect.topLeft,
                        size = Size(diameter, diameter),
                        style = sliceSeparatorStroke
                    )

                    val midAngle = startAngle + sweepAngle / 2f
                    val midRad = midAngle * (PI / 180.0)
                    val smileyCenter = Offset(
                        x = center.x + cos(midRad).toFloat() * (radius * 0.69f),
                        y = center.y + sin(midRad).toFloat() * (radius * 0.69f)
                    )

                    // Orient smiley upright relative to wedge outward ray
                    rotate(degrees = midAngle + 90f, pivot = smileyCenter) {
                        drawSmileyFace(
                            mood = slice.mood,
                            center = smileyCenter,
                            faceRadius = radius * 0.135f,
                            outlineStroke = smileyOutlineStroke
                        )
                    }

                    // Reward text tucked cleanly closer to hub
                    val labelLayout = measuredLabels[i]
                    val textAnchor = Offset(
                        x = center.x + cos(midRad).toFloat() * (radius * 0.43f),
                        y = center.y + sin(midRad).toFloat() * (radius * 0.43f)
                    )
                    rotate(degrees = midAngle + 90f, pivot = textAnchor) {
                        drawText(
                            textLayoutResult = labelLayout,
                            topLeft = Offset(
                                x = textAnchor.x - labelLayout.size.width / 2f,
                                y = textAnchor.y - labelLayout.size.height / 2f
                            )
                        )
                    }
                }

                // Metallic pegs between slices
                for (i in slices.indices) {
                    val pegRad = (i * sweepAngle - 90f) * (PI / 180.0)
                    val pegPos = Offset(
                        x = center.x + cos(pegRad).toFloat() * (radius + 2f),
                        y = center.y + sin(pegRad).toFloat() * (radius + 2f)
                    )
                    drawCircle(color = Color.White, radius = 5.5f, center = pegPos)
                    drawCircle(color = CaramelDark, radius = 5.5f, center = pegPos, style = Stroke(2f))
                }
            }

            // 16 Decorative Rim Bulbs
            for (b in 0 until 16) {
                val bulbRad = (b * (360f / 16f)) * (PI / 180.0)
                val bulbPos = Offset(
                    x = center.x + cos(bulbRad).toFloat() * (radius + 8f),
                    y = center.y + sin(bulbRad).toFloat() * (radius + 8f)
                )
                val lit = (b + bulbPhase) % 2 == 0
                drawCircle(
                    color = if (lit) Color(0xFFFFF8E1) else Color(0xFFE6A12E),
                    radius = 4.2f,
                    center = bulbPos
                )
            }

            // Top 12-o'clock Pointer Ticker
            val pointerBaseY = center.y - radius - 20f
            rotate(degrees = pointerTiltDeg, pivot = Offset(center.x, pointerBaseY)) {
                pointerPath.rewind()
                pointerPath.moveTo(center.x - 16f, pointerBaseY)
                pointerPath.lineTo(center.x + 16f, pointerBaseY)
                pointerPath.lineTo(center.x, pointerBaseY + 34f)
                pointerPath.close()
                drawPath(pointerPath, color = ChocolateText)
                drawPath(pointerPath, color = Color(0xFFFFD54F), style = Stroke(width = 3.5f, join = StrokeJoin.Round))
                drawCircle(color = Color(0xFFFFD54F), radius = 8f, center = Offset(center.x, pointerBaseY + 4f))
            }
        }

        // Center Hub SPIN Medallion
        Surface(
            shape = CircleShape,
            color = CreamSurface,
            border = BorderStroke(3.dp, GoldStar),
            shadowElevation = 8.dp,
            modifier = Modifier
                .size(66.dp)
                .clickable(enabled = !isSpinning, onClick = onCenterTap)
                .testTag("smiley_wheel_center_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.SentimentVerySatisfied,
                    contentDescription = LocalAppStrings.current.smileySpin,
                    tint = CaramelPrimary,
                    modifier = Modifier.size(34.dp)
                )
            }
        }
    }
}

private fun DrawScope.drawSmileyFace(
    mood: SmileyMood,
    center: Offset,
    faceRadius: Float,
    outlineStroke: Stroke
) {
    val lineColor = ChocolateText
    val eyeOffsetX = faceRadius * 0.34f
    val eyeOffsetY = -faceRadius * 0.16f

    // Face Disc
    drawCircle(
        color = if (mood == SmileyMood.HINT_BULB) Color(0xFFFFF3B0) else Color(0xFFFFD54F),
        radius = faceRadius,
        center = center
    )
    drawCircle(
        color = Color(0xFF9C5E14),
        radius = faceRadius,
        center = center,
        style = Stroke(width = 2.4f)
    )

    // Rosy cheeks
    drawCircle(
        color = Color(0xFFFF8A80).copy(alpha = 0.55f),
        radius = faceRadius * 0.16f,
        center = Offset(center.x - faceRadius * 0.52f, center.y + faceRadius * 0.14f)
    )
    drawCircle(
        color = Color(0xFFFF8A80).copy(alpha = 0.55f),
        radius = faceRadius * 0.16f,
        center = Offset(center.x + faceRadius * 0.52f, center.y + faceRadius * 0.14f)
    )

    when (mood) {
        SmileyMood.COOL_SHADES -> {
            // Sunglasses
            val lensW = faceRadius * 0.52f
            val lensH = faceRadius * 0.32f
            drawRect(
                color = lineColor,
                topLeft = Offset(center.x - faceRadius * 0.62f, center.y - faceRadius * 0.32f),
                size = Size(lensW, lensH)
            )
            drawRect(
                color = lineColor,
                topLeft = Offset(center.x + faceRadius * 0.10f, center.y - faceRadius * 0.32f),
                size = Size(lensW, lensH)
            )
            drawLine(
                color = lineColor,
                start = Offset(center.x - faceRadius * 0.12f, center.y - faceRadius * 0.20f),
                end = Offset(center.x + faceRadius * 0.12f, center.y - faceRadius * 0.20f),
                strokeWidth = 3f
            )
        }
        SmileyMood.BIG_LAUGH -> {
            // Happy squinting ^ ^ eyes
            for (dir in listOf(-1f, 1f)) {
                val ex = center.x + dir * eyeOffsetX
                val ey = center.y + eyeOffsetY
                val eyePath = Path().apply {
                    moveTo(ex - faceRadius * 0.18f, ey + faceRadius * 0.08f)
                    lineTo(ex, ey - faceRadius * 0.10f)
                    lineTo(ex + faceRadius * 0.18f, ey + faceRadius * 0.08f)
                }
                drawPath(eyePath, color = lineColor, style = outlineStroke)
            }
        }
        SmileyMood.STAR_EYES -> {
            // Sparkle star eyes
            for (dir in listOf(-1f, 1f)) {
                val ex = center.x + dir * eyeOffsetX
                val ey = center.y + eyeOffsetY
                drawCircle(color = Color(0xFFD97706), radius = faceRadius * 0.19f, center = Offset(ex, ey))
                drawCircle(color = Color.White, radius = faceRadius * 0.08f, center = Offset(ex, ey))
            }
        }
        SmileyMood.KING_CROWN -> {
            // Royal Crown above face + classic eyes
            val crownPath = Path().apply {
                moveTo(center.x - faceRadius * 0.55f, center.y - faceRadius * 0.78f)
                lineTo(center.x - faceRadius * 0.60f, center.y - faceRadius * 1.25f)
                lineTo(center.x - faceRadius * 0.22f, center.y - faceRadius * 1.00f)
                lineTo(center.x, center.y - faceRadius * 1.32f)
                lineTo(center.x + faceRadius * 0.22f, center.y - faceRadius * 1.00f)
                lineTo(center.x + faceRadius * 0.60f, center.y - faceRadius * 1.25f)
                lineTo(center.x + faceRadius * 0.55f, center.y - faceRadius * 0.78f)
                close()
            }
            drawPath(crownPath, color = Color(0xFFFFEA75))
            drawPath(crownPath, color = Color(0xFF9C5E14), style = Stroke(2.2f, join = StrokeJoin.Round))
            drawCircle(color = lineColor, radius = faceRadius * 0.11f, center = Offset(center.x - eyeOffsetX, center.y + eyeOffsetY))
            drawCircle(color = lineColor, radius = faceRadius * 0.11f, center = Offset(center.x + eyeOffsetX, center.y + eyeOffsetY))
        }
        SmileyMood.PARTY_POP -> {
            // Party hat + joyful eyes
            val hatPath = Path().apply {
                moveTo(center.x - faceRadius * 0.42f, center.y - faceRadius * 0.78f)
                lineTo(center.x, center.y - faceRadius * 1.42f)
                lineTo(center.x + faceRadius * 0.42f, center.y - faceRadius * 0.78f)
                close()
            }
            drawPath(hatPath, color = HardPurple)
            drawCircle(color = GoldStar, radius = faceRadius * 0.13f, center = Offset(center.x, center.y - faceRadius * 1.42f))
            drawCircle(color = lineColor, radius = faceRadius * 0.11f, center = Offset(center.x - eyeOffsetX, center.y + eyeOffsetY))
            drawCircle(color = lineColor, radius = faceRadius * 0.11f, center = Offset(center.x + eyeOffsetX, center.y + eyeOffsetY))
        }
        else -> {
            drawCircle(color = lineColor, radius = faceRadius * 0.11f, center = Offset(center.x - eyeOffsetX, center.y + eyeOffsetY))
            drawCircle(color = lineColor, radius = faceRadius * 0.11f, center = Offset(center.x + eyeOffsetX, center.y + eyeOffsetY))
        }
    }

    // Smile / Open Grin Mouth
    val mouthRect = Rect(
        left = center.x - faceRadius * 0.45f,
        top = center.y - faceRadius * 0.08f,
        right = center.x + faceRadius * 0.45f,
        bottom = center.y + faceRadius * 0.56f
    )
    if (mood == SmileyMood.HAPPY_GRIN || mood == SmileyMood.BIG_LAUGH || mood == SmileyMood.KING_CROWN) {
        drawArc(
            color = lineColor,
            startAngle = 10f,
            sweepAngle = 160f,
            useCenter = true,
            topLeft = mouthRect.topLeft,
            size = mouthRect.size
        )
        drawArc(
            color = Color.White,
            startAngle = 18f,
            sweepAngle = 144f,
            useCenter = true,
            topLeft = Offset(mouthRect.left + faceRadius * 0.08f, mouthRect.top + faceRadius * 0.06f),
            size = Size(mouthRect.width - faceRadius * 0.16f, mouthRect.height * 0.42f)
        )
    } else {
        drawArc(
            color = lineColor,
            startAngle = 15f,
            sweepAngle = 150f,
            useCenter = false,
            topLeft = mouthRect.topLeft,
            size = mouthRect.size,
            style = outlineStroke
        )
    }
}
