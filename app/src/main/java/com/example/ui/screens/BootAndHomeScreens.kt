package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.ads.AdsManager
import com.example.ads.findActivity
import com.example.core.SaveData
import android.os.Handler
import android.os.Looper
import com.example.localization.LocalAppStrings
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize
import java.util.concurrent.atomic.AtomicBoolean
import com.example.ui.theme.CaramelDark
import com.example.ui.theme.CaramelPrimary
import com.example.ui.theme.CaramelSoft
import com.example.ui.theme.ChocolateMuted
import com.example.ui.theme.ChocolateText
import com.example.ui.theme.CreamBackground
import com.example.ui.theme.CreamSurface
import com.example.ui.theme.CreamSurfaceVariant
import com.example.ui.theme.DividerWarm
import com.example.ui.theme.GoldStar
import com.example.ui.theme.HardPurple
import com.example.ui.theme.HardPurpleSoft
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun SplashScreen() {
    val strings = LocalAppStrings.current
    val drawProgress = remember { Animatable(0f) }
    val syncProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        drawProgress.animateTo(1f, animationSpec = tween(620, easing = FastOutSlowInEasing))
        syncProgress.animateTo(1f, animationSpec = tween(420))
    }

    val splashGradient = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFAF2E6), CreamBackground, Color(0xFFEEE0CC))
        )
    }
    val emblemStroke = remember { Stroke(width = 14f, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    val arrowHeadStroke = remember { Stroke(width = 13f, cap = StrokeCap.Round, join = StrokeJoin.Round) }
    val seg1 = remember { Path() }
    val seg2 = remember { Path() }
    val arrow1 = remember { Path() }
    val arrow2 = remember { Path() }
    val p1 = remember { Path() }
    val p2 = remember { Path() }
    val pm1 = remember { PathMeasure() }
    val pm2 = remember { PathMeasure() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(splashGradient)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))

            // Animated self-drawing Arrow Flow emblem (zero allocations per frame)
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = CreamSurface,
                border = BorderStroke(1.dp, DividerWarm),
                shadowElevation = 8.dp,
                modifier = Modifier.size(124.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxSize().padding(22.dp)) {
                    val w = size.width
                    val h = size.height
                    p1.rewind()
                    p1.moveTo(w * 0.15f, h * 0.65f)
                    p1.lineTo(w * 0.15f, h * 0.22f)
                    p1.lineTo(w * 0.72f, h * 0.22f)

                    p2.rewind()
                    p2.moveTo(w * 0.85f, h * 0.38f)
                    p2.lineTo(w * 0.85f, h * 0.80f)
                    p2.lineTo(w * 0.28f, h * 0.80f)

                    pm1.setPath(p1, false)
                    seg1.rewind()
                    pm1.getSegment(0f, pm1.length * drawProgress.value, seg1, true)
                    drawPath(seg1, color = ChocolateText, style = emblemStroke)

                    pm2.setPath(p2, false)
                    seg2.rewind()
                    pm2.getSegment(0f, pm2.length * drawProgress.value, seg2, true)
                    drawPath(seg2, color = CaramelPrimary, style = emblemStroke)

                    if (drawProgress.value > 0.82f) {
                        arrow1.rewind()
                        arrow1.moveTo(w * 0.60f, h * 0.10f)
                        arrow1.lineTo(w * 0.76f, h * 0.22f)
                        arrow1.lineTo(w * 0.60f, h * 0.34f)
                        drawPath(arrow1, color = ChocolateText, style = arrowHeadStroke)

                        arrow2.rewind()
                        arrow2.moveTo(w * 0.40f, h * 0.68f)
                        arrow2.lineTo(w * 0.24f, h * 0.80f)
                        arrow2.lineTo(w * 0.40f, h * 0.92f)
                        drawPath(arrow2, color = CaramelPrimary, style = arrowHeadStroke)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displayLarge,
                color = ChocolateText
            )
            Spacer(Modifier.height(14.dp))
            Text(
                text = strings.splashQuote,
                style = MaterialTheme.typography.bodyLarge,
                color = ChocolateMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "— ${strings.appName}",
                style = MaterialTheme.typography.labelLarge,
                color = CaramelDark
            )

            Spacer(Modifier.weight(1f))

            LinearProgressIndicator(
                progress = { syncProgress.value.coerceIn(0.08f, 1f) },
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(6.dp)
                    .clip(CircleShape),
                color = CaramelPrimary,
                trackColor = CreamSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            Text(
                text = strings.splashSyncing,
                style = MaterialTheme.typography.bodyMedium,
                color = ChocolateMuted,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
fun ConsentScreen(
    onAccept: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit
) {
    val strings = LocalAppStrings.current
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
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            Text(
                text = strings.welcomeTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = ChocolateText,
                textAlign = TextAlign.Center
            )

            Card(
                shape = RoundedCornerShape(24.dp),
                colors = CardDefaults.cardColors(containerColor = CreamSurface),
                elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_consent_puzzle),
                    contentDescription = strings.welcomeTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(220.dp),
                    contentScale = ContentScale.Crop
                )
            }

            Text(
                text = strings.consentBody,
                style = MaterialTheme.typography.bodyLarge,
                color = ChocolateMuted,
                textAlign = TextAlign.Center
            )

            Row(
                horizontalArrangement = Arrangement.spacedBy(20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = CaramelDark,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append(strings.termsOfService)
                        }
                    },
                    modifier = Modifier
                        .clickable(onClick = onOpenTerms)
                        .padding(8.dp)
                        .testTag("terms_link")
                )
                Text(
                    text = buildAnnotatedString {
                        withStyle(
                            SpanStyle(
                                color = CaramelDark,
                                fontWeight = FontWeight.Bold,
                                textDecoration = TextDecoration.Underline
                            )
                        ) {
                            append(strings.privacyPolicy)
                        }
                    },
                    modifier = Modifier
                        .clickable(onClick = onOpenPrivacy)
                        .padding(8.dp)
                        .testTag("privacy_link")
                )
            }

            Spacer(Modifier.height(6.dp))

            Button(
                onClick = onAccept,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CaramelPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp)
                    .testTag("consent_accept_button")
            ) {
                Text(
                    text = strings.accept,
                    style = MaterialTheme.typography.titleLarge
                )
            }
        }
    }
}

@Composable
fun HomeScreen(
    saveData: SaveData,
    todayEpochDay: Long,
    adsManager: AdsManager,
    onPlayClick: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenBronzeLeague: () -> Unit,
    onOpenDailyChallenge: () -> Unit,
    onOpenLevelMap: () -> Unit = {},
    onOpenEndlessMode: () -> Unit = {},
    onOpenAchievements: () -> Unit = {},
    onClaimDailyGift: () -> Unit,
    onShowLockedToast: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val todayLabel = remember {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date())
    }
    val bonusClaimed = saveData.dailyBonusLastClaimedEpochDay == todayEpochDay

    val homeGradient = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFAF3E8), CreamBackground, Color(0xFFEDE0CD))
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(homeGradient)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(CaramelSoft.copy(alpha = 0.48f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.27f),
                        radius = size.width * 0.55f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.27f),
                    radius = size.width * 0.55f
                )
            }
            .statusBarsPadding(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Top bar with Coins, Daily Gift, and Settings hex gear
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = CreamSurface,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            tint = GoldStar,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "${saveData.coins}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChocolateText
                        )
                    }
                }

                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (bonusClaimed) CreamSurfaceVariant else CaramelSoft,
                    modifier = Modifier
                        .clickable(enabled = !bonusClaimed, onClick = onClaimDailyGift)
                        .testTag("daily_gift_button")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.CardGiftcard,
                            contentDescription = strings.dailyFreeBonus,
                            tint = if (bonusClaimed) ChocolateMuted else CaramelDark,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = if (bonusClaimed) strings.claimedToday else strings.dailyFreeBonus,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (bonusClaimed) ChocolateMuted else CaramelDark
                        )
                    }
                }
            }

            Surface(
                shape = CircleShape,
                color = CreamSurface,
                shadowElevation = 3.dp,
                modifier = Modifier.size(48.dp)
            ) {
                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("home_settings_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Hexagon,
                            contentDescription = null,
                            tint = DividerWarm,
                            modifier = Modifier.size(34.dp)
                        )
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = strings.settings,
                            tint = ChocolateText,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        Spacer(Modifier.weight(0.6f))

        // Wordmark & minimalist arrow emblem
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Surface(
                shape = RoundedCornerShape(24.dp),
                color = CreamSurface,
                border = BorderStroke(1.5.dp, DividerWarm),
                shadowElevation = 6.dp,
                modifier = Modifier.size(80.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Image(
                        painter = painterResource(id = R.drawable.arrow_out_icon),
                        contentDescription = strings.appName,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(24.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = strings.appName,
                style = MaterialTheme.typography.displayLarge,
                color = ChocolateText
            )
            if (saveData.streakDays > 0) {
                Spacer(Modifier.height(6.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CaramelSoft
                ) {
                    Text(
                        text = "${saveData.streakDays} ${strings.dailyStreak}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CaramelDark,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(Modifier.height(26.dp))

        // Horizontally scrollable carousel of mode cards
        val leagueUnlocked = saveData.currentLevel >= 11
        val dailyUnlocked = saveData.currentLevel >= 20

        LazyRow(
            contentPadding = PaddingValues(horizontal = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            item {
                val totalStars = saveData.bestStars.values.sum()
                ModeCarouselCard(
                    title = strings.levelMap,
                    subtitle = if (totalStars > 0) "★ $totalStars · ${strings.levelLabel(saveData.currentLevel)}" else strings.levelLabel(saveData.currentLevel),
                    icon = Icons.Filled.Map,
                    accent = Color(0xFF4D7E5D),
                    locked = false,
                    testTag = "card_level_map",
                    onClick = onOpenLevelMap
                )
            }
            item {
                val endlessSub = if (saveData.bestEndlessStreak > 0) {
                    "${strings.bestEndlessLabel(saveData.bestEndlessStreak)} · ∞"
                } else {
                    strings.unlimitedLevelsBadge
                }
                ModeCarouselCard(
                    title = strings.endlessMode,
                    subtitle = endlessSub,
                    icon = Icons.Filled.AllInclusive,
                    accent = Color(0xFF3A7CA5),
                    locked = false,
                    testTag = "card_endless_mode",
                    onClick = onOpenEndlessMode
                )
            }
            item {
                ModeCarouselCard(
                    title = strings.achievements,
                    subtitle = strings.unlockedCountLabel(saveData.unlockedAchievements.size, 10),
                    icon = Icons.Filled.MilitaryTech,
                    accent = GoldStar,
                    locked = false,
                    testTag = "card_achievements",
                    onClick = onOpenAchievements
                )
            }
            item {
                ModeCarouselCard(
                    title = strings.bronzeLeague,
                    subtitle = if (leagueUnlocked) "${saveData.leagueScore} pts" else strings.unlockLevel(11),
                    icon = Icons.Filled.EmojiEvents,
                    accent = CaramelPrimary,
                    locked = !leagueUnlocked,
                    testTag = "card_bronze_league",
                    onClick = {
                        if (leagueUnlocked) onOpenBronzeLeague()
                        else onShowLockedToast(strings.unlockLevel(11))
                    }
                )
            }
            item {
                ModeCarouselCard(
                    title = strings.dailyChallenge,
                    subtitle = if (dailyUnlocked) todayLabel else "${todayLabel} · ${strings.unlockLevel(20)}",
                    icon = Icons.Filled.CalendarMonth,
                    accent = HardPurple,
                    locked = !dailyUnlocked,
                    testTag = "card_daily_challenge",
                    onClick = {
                        if (dailyUnlocked) onOpenDailyChallenge()
                        else onShowLockedToast(strings.unlockLevel(20))
                    }
                )
            }
        }

        Spacer(Modifier.weight(1f))

        // Large Play button with current level
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Button(
                onClick = onPlayClick,
                colors = ButtonDefaults.buttonColors(
                    containerColor = CaramelPrimary,
                    contentColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                elevation = ButtonDefaults.buttonElevation(defaultElevation = 6.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .testTag("home_play_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = null,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "${strings.play} — ${strings.levelLabel(saveData.currentLevel)}",
                    style = MaterialTheme.typography.titleLarge
                )
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun ModeCarouselCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accent: Color,
    locked: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (locked) CreamSurfaceVariant.copy(alpha = 0.72f) else CreamSurface
        ),
        border = BorderStroke(1.dp, DividerWarm),
        elevation = CardDefaults.cardElevation(defaultElevation = if (locked) 0.dp else 4.dp),
        modifier = Modifier
            .width(178.dp)
            .height(142.dp)
            .alpha(if (locked) 0.78f else 1f)
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = accent.copy(alpha = 0.14f),
                    modifier = Modifier.size(42.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
                if (locked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = subtitle,
                        tint = ChocolateMuted,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = ChocolateText,
                    maxLines = 1
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ChocolateMuted,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
fun BannerAdSlot(
    adsRemoved: Boolean,
    adsManager: AdsManager? = null
) {
    if (adsRemoved) {
        Spacer(Modifier.height(8.dp))
        return
    }
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val lifecycleOwner = LocalLifecycleOwner.current
    val adsStatus = adsManager?.status?.collectAsStateWithLifecycle()?.value
    val isReadyToLoad = adsStatus?.initialized == true
    val bannerPlacementId = adsManager?.activeBannerPlacementId() ?: "BP_Banner_Android"
    var bannerLoaded by remember(bannerPlacementId, isReadyToLoad) { mutableStateOf(false) }
    val mainHandler = remember { Handler(Looper.getMainLooper()) }

    val destroyedFlag = remember(activity, isReadyToLoad, bannerPlacementId) { AtomicBoolean(false) }

    val bannerView = remember(activity, isReadyToLoad, bannerPlacementId) {
        if (activity != null && !activity.isFinishing && !activity.isDestroyed && adsManager != null && isReadyToLoad) {
            runCatching {
                BannerView(activity, bannerPlacementId, UnityBannerSize(320, 50)).apply {
                    listener = object : BannerView.Listener() {
                        override fun onBannerLoaded(bannerAdView: BannerView?) {
                            mainHandler.post {
                                if (!destroyedFlag.get()) {
                                    bannerLoaded = true
                                    adsManager.logBannerEvent("banner_load", bannerPlacementId)
                                }
                            }
                        }

                        override fun onBannerShown(bannerAdView: BannerView?) {
                            mainHandler.post {
                                if (!destroyedFlag.get()) {
                                    adsManager.logBannerEvent("banner_shown", bannerPlacementId)
                                }
                            }
                        }

                        override fun onBannerClick(bannerAdView: BannerView?) {
                            mainHandler.post {
                                if (!destroyedFlag.get()) {
                                    adsManager.logBannerEvent("banner_click", bannerPlacementId)
                                }
                            }
                        }

                        override fun onBannerFailedToLoad(bannerAdView: BannerView?, errorInfo: BannerErrorInfo?) {
                            mainHandler.post {
                                if (!destroyedFlag.get()) {
                                    bannerLoaded = false
                                    adsManager.logBannerEvent(
                                        "banner_fail",
                                        "$bannerPlacementId (${errorInfo?.errorCode}): ${errorInfo?.errorMessage.orEmpty()}"
                                    )
                                }
                            }
                        }

                        override fun onBannerLeftApplication(bannerAdView: BannerView?) {
                            mainHandler.post {
                                if (!destroyedFlag.get()) {
                                    adsManager.logBannerEvent("banner_left_app", bannerPlacementId)
                                }
                            }
                        }
                    }
                    load()
                }
            }.onFailure {
                adsManager.logBannerEvent("banner_error", "${it.message}")
            }.getOrNull()
        } else null
    }

    fun destroyBannerOnce() {
        if (bannerView != null && destroyedFlag.compareAndSet(false, true)) {
            runCatching {
                bannerView.listener = null
                bannerView.destroy()
            }
        }
    }

    DisposableEffect(lifecycleOwner, bannerView) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_DESTROY) {
                destroyBannerOnce()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            destroyBannerOnce()
        }
    }

    Surface(
        color = CreamSurfaceVariant.copy(alpha = 0.7f),
        border = BorderStroke(1.dp, DividerWarm),
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .testTag("banner_ad_slot")
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (!bannerLoaded) {
                Text(
                    text = LocalAppStrings.current.appName,
                    style = MaterialTheme.typography.labelSmall,
                    color = ChocolateMuted.copy(alpha = 0.55f),
                    fontSize = 11.sp
                )
            }
            if (bannerView != null) {
                key(bannerView) {
                    AndroidView(
                        factory = { bannerView },
                        onRelease = { destroyBannerOnce() },
                        modifier = Modifier.width(320.dp).height(50.dp)
                    )
                }
            }
        }
    }
}
