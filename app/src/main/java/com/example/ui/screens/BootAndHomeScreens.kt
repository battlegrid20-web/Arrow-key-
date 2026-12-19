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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CardGiftcard
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.core.AgeMode
import com.example.core.DailyMissionCatalog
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
import com.example.ui.theme.EmeraldSuccess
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
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 460.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.weight(1f))

            // Official Arrow Out app logo
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = Color(0xFFB2D4D8),
                border = BorderStroke(1.5.dp, DividerWarm),
                shadowElevation = 10.dp,
                modifier = Modifier.size(138.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_app_logo),
                    contentDescription = strings.appName,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(30.dp)),
                    contentScale = ContentScale.Crop
                )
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
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(containerColor = CreamSurface),
                border = BorderStroke(1.dp, DividerWarm),
                elevation = CardDefaults.cardElevation(defaultElevation = 8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_consent_puzzle_hq_1797683291400),
                    contentDescription = strings.welcomeTitle,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(244.dp),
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
    onOpenSpeedRush: () -> Unit = {},
    onOpenSmileySpin: () -> Unit = {},
    onOpenDailyMissions: () -> Unit = {},
    onOpenAchievements: () -> Unit = {},
    onSelectAgeMode: (AgeMode) -> Unit = {},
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
                        colors = listOf(CaramelSoft.copy(alpha = 0.56f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.25f),
                        radius = size.width * 0.62f
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.25f),
                    radius = size.width * 0.62f
                )
            },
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

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = CircleShape,
                    color = GoldStar.copy(alpha = 0.22f),
                    border = BorderStroke(1.5.dp, GoldStar),
                    shadowElevation = 3.dp,
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onOpenSmileySpin,
                        modifier = Modifier.testTag("home_smiley_spin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.SentimentVerySatisfied,
                            contentDescription = strings.smileySpin,
                            tint = CaramelDark,
                            modifier = Modifier.size(24.dp)
                        )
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
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(4.dp))

            // Upgraded Brand Header with emblem + title + v2.0 badge (mini streak removed)
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color(0xFFB2D4D8),
                    border = BorderStroke(1.5.dp, DividerWarm),
                    shadowElevation = 8.dp,
                    modifier = Modifier.size(66.dp)
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_app_logo),
                        contentDescription = strings.appName,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(20.dp)),
                        contentScale = ContentScale.Crop
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = strings.appName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = ChocolateText,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CaramelSoft,
                            border = BorderStroke(1.dp, CaramelPrimary.copy(alpha = 0.25f))
                        ) {
                            Text(
                                text = "v2.0",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaramelDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.unlimitedLevelsBadge,
                        style = MaterialTheme.typography.labelLarge,
                        color = ChocolateMuted
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Featured Hero Banner
            HomeHeroBanner(
                levelNumber = saveData.currentLevel,
                totalStars = saveData.bestStars.values.sum(),
                onClick = onPlayClick,
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
            )

            Spacer(Modifier.height(20.dp))

            // Horizontally scrollable carousel of mode cards
            val leagueUnlocked = saveData.currentLevel >= 11
            val dailyUnlocked = saveData.currentLevel >= 20

            val claimableMissions = remember(saveData, todayEpochDay) {
                DailyMissionCatalog.countClaimable(saveData, todayEpochDay)
            }

            LazyRow(
                contentPadding = PaddingValues(horizontal = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                item {
                    ModeCarouselCard(
                        title = strings.speedRush,
                        subtitle = if (saveData.bestRushCleared > 0) {
                            strings.speedRushBestLabel(saveData.bestRushCleared)
                        } else {
                            strings.speedRushSubtitle
                        },
                        icon = Icons.Filled.Bolt,
                        accent = Color(0xFFE85D3F),
                        locked = false,
                        badgeText = if (saveData.bestRushCleared == 0) "NEW" else null,
                        testTag = "card_speed_rush",
                        onClick = onOpenSpeedRush
                    )
                }
                item {
                    ModeCarouselCard(
                        title = strings.smileySpin,
                        subtitle = if (saveData.totalSpins > 0) strings.totalSpinsLabel(saveData.totalSpins) else strings.freeSpinReady,
                        icon = Icons.Filled.SentimentVerySatisfied,
                        accent = GoldStar,
                        locked = false,
                        testTag = "card_smiley_spin",
                        onClick = onOpenSmileySpin
                    )
                }
                item {
                    ModeCarouselCard(
                        title = strings.dailyMissions,
                        subtitle = strings.claimableCountLabel(claimableMissions),
                        icon = Icons.Filled.TaskAlt,
                        accent = EmeraldSuccess,
                        locked = false,
                        testTag = "card_daily_missions",
                        badgeText = if (claimableMissions > 0) "$claimableMissions" else null,
                        onClick = onOpenDailyMissions
                    )
                }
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

            Spacer(Modifier.height(14.dp))
        }

        // Large gradient Play button cleanly anchored at bottom
        val playGradient = remember {
            Brush.horizontalGradient(
                colors = listOf(Color(0xFFDB7F3B), CaramelPrimary, CaramelDark)
            )
        }
        Column(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                onClick = onPlayClick,
                shape = RoundedCornerShape(24.dp),
                color = Color.Transparent,
                shadowElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(62.dp)
                    .testTag("home_play_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .background(playGradient)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${strings.play} — ${strings.levelLabel(saveData.currentLevel)}",
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeroBanner(
    levelNumber: Int,
    totalStars: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    val scrimBrush = remember {
        Brush.horizontalGradient(
            colors = listOf(
                Color(0xFFFAF3E8).copy(alpha = 0.94f),
                Color(0xFFFAF3E8).copy(alpha = 0.72f),
                Color(0xFFFAF3E8).copy(alpha = 0.14f),
                Color.Transparent
            )
        )
    }

    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = CreamSurface),
        border = BorderStroke(1.2.dp, DividerWarm),
        elevation = CardDefaults.cardElevation(defaultElevation = 10.dp),
        modifier = modifier
            .height(196.dp)
            .clickable(onClick = onClick)
            .testTag("home_hero_banner")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Image(
                painter = painterResource(id = R.drawable.img_home_hero_banner_hq_1797683289798),
                contentDescription = strings.appName,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(scrimBrush)
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = CaramelSoft
                    ) {
                        Text(
                            text = strings.unlimitedLevelsBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = CaramelDark,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                        )
                    }
                    if (totalStars > 0) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CreamBackground.copy(alpha = 0.92f)
                        ) {
                            Text(
                                text = "★ $totalStars",
                                style = MaterialTheme.typography.labelSmall,
                                color = ChocolateText,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Column(modifier = Modifier.fillMaxWidth(0.62f)) {
                    Text(
                        text = strings.levelLabel(levelNumber),
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChocolateText,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.heroBannerSubtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChocolateMuted,
                        maxLines = 2
                    )
                }
            }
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
    badgeText: String? = null,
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
                } else if (badgeText != null) {
                    Surface(
                        shape = CircleShape,
                        color = accent
                    ) {
                        Text(
                            text = badgeText,
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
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
    adsManager: AdsManager? = null,
    isTopBanner: Boolean = false
) {
    if (adsRemoved) {
        return
    }
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val isTablet = maxWidth >= 728.dp
        val bannerWidthDp = if (isTablet) 728 else 320
        val bannerHeightDp = if (isTablet) 90 else 50
        val slotHeightDp = if (isTablet) 96.dp else 56.dp
        val context = LocalContext.current
        val activity = remember(context) { context.findActivity() }
        val lifecycleOwner = LocalLifecycleOwner.current
        val adsStatus = adsManager?.status?.collectAsStateWithLifecycle()?.value
        val isReadyToLoad = adsStatus?.initialized == true
        val primaryPlacementId = remember(adsManager, isTopBanner) {
            adsManager?.bannerPlacementForSlot(isTopBanner) ?: "AP_Banner_Android"
        }
        val alternatePlacementId = remember(adsManager, isTopBanner) {
            adsManager?.bannerPlacementCandidates()?.firstOrNull { it != primaryPlacementId }
        }
        var bannerPlacementId by remember(primaryPlacementId, isReadyToLoad) { mutableStateOf(primaryPlacementId) }
        var triedAlternate by remember(primaryPlacementId, isReadyToLoad) { mutableStateOf(false) }
        var bannerLoaded by remember(bannerPlacementId, isReadyToLoad) { mutableStateOf(false) }
        var lastFailedAtMs by remember(bannerPlacementId, isReadyToLoad) { mutableStateOf(0L) }
        var retryCount by remember(bannerPlacementId, isReadyToLoad) { mutableIntStateOf(0) }
        val mainHandler = remember(activity, isReadyToLoad, bannerPlacementId) { Handler(Looper.getMainLooper()) }

        val destroyedFlag = remember(activity, isReadyToLoad, bannerPlacementId) { AtomicBoolean(false) }
        val initialLoadStarted = remember(activity, isReadyToLoad, bannerPlacementId) { AtomicBoolean(false) }

        val bannerView = remember(activity, isReadyToLoad, bannerPlacementId, bannerWidthDp, bannerHeightDp) {
            if (activity != null && !activity.isFinishing && !activity.isDestroyed && adsManager != null && isReadyToLoad) {
                runCatching {
                    BannerView(activity, bannerPlacementId, UnityBannerSize(bannerWidthDp, bannerHeightDp)).apply {
                    visibility = android.view.View.VISIBLE
                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                    listener = object : BannerView.Listener() {
                        override fun onBannerLoaded(bannerAdView: BannerView?) {
                            mainHandler.post {
                                if (!destroyedFlag.get()) {
                                    bannerLoaded = true
                                    lastFailedAtMs = 0L
                                    retryCount = 0
                                    bannerAdView?.visibility = android.view.View.VISIBLE
                                    bannerAdView?.bringToFront()
                                    bannerAdView?.requestLayout()
                                    bannerAdView?.invalidate()
                                    (bannerAdView?.parent as? android.view.View)?.let { parentView ->
                                        parentView.visibility = android.view.View.VISIBLE
                                        parentView.requestLayout()
                                        parentView.invalidate()
                                    }
                                    adsManager.recordBannerLoadSuccess(bannerPlacementId)
                                    adsManager.logBannerEvent("banner_load", bannerPlacementId)
                                }
                            }
                        }

                        override fun onBannerShown(bannerAdView: BannerView?) {
                            mainHandler.post {
                                if (!destroyedFlag.get()) {
                                    bannerLoaded = true
                                    bannerAdView?.visibility = android.view.View.VISIBLE
                                    bannerAdView?.bringToFront()
                                    bannerAdView?.requestLayout()
                                    bannerAdView?.invalidate()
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
                                    lastFailedAtMs = System.currentTimeMillis()
                                    val code = errorInfo?.errorCode?.name ?: "NO_FILL"
                                    val isNoFill = code.contains("NO_FILL", ignoreCase = true) ||
                                        errorInfo?.errorMessage.orEmpty().contains("No ad fill", ignoreCase = true)
                                    val isPlacementNotFound = code.contains("PLACEMENT_NOT_FOUND", ignoreCase = true) ||
                                        errorInfo?.errorMessage.orEmpty().contains("Placement not found", ignoreCase = true)
                                    adsManager.logBannerEvent(
                                        "banner_fail",
                                        "$bannerPlacementId ($code): ${errorInfo?.errorMessage.orEmpty()}"
                                    )
                                    if (isNoFill || isPlacementNotFound) {
                                        adsManager.recordBannerNoFill(bannerPlacementId)
                                        if (isPlacementNotFound && !triedAlternate && alternatePlacementId != null) {
                                            triedAlternate = true
                                            bannerPlacementId = alternatePlacementId
                                        }
                                    } else if (!triedAlternate && alternatePlacementId != null) {
                                        triedAlternate = true
                                        mainHandler.postDelayed({
                                            if (!destroyedFlag.get() && !bannerLoaded) {
                                                bannerPlacementId = alternatePlacementId
                                            }
                                        }, 2_000L)
                                    } else if (retryCount < 2) {
                                        retryCount += 1
                                        val delayMs = if (retryCount == 1) 45_000L else 120_000L
                                        mainHandler.postDelayed({
                                            if (!destroyedFlag.get() && !bannerLoaded) {
                                                adsManager.logBannerEvent("banner_load_start", "$bannerPlacementId (retry $retryCount)")
                                                runCatching { load() }
                                            }
                                        }, delayMs)
                                    }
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
                }
            }.onFailure {
                lastFailedAtMs = System.currentTimeMillis()
                adsManager.logBannerEvent("banner_error", "${it.message}")
            }.getOrNull()
        } else null
    }

    fun destroyBannerOnce() {
        mainHandler.removeCallbacksAndMessages(null)
        if (bannerView != null && destroyedFlag.compareAndSet(false, true)) {
            runCatching {
                bannerView.listener = null
                (bannerView.parent as? android.view.ViewGroup)?.removeView(bannerView)
                bannerView.destroy()
            }
        }
    }

    DisposableEffect(lifecycleOwner, bannerView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> {
                    val cooldownElapsed = adsManager?.canLoadBanner(bannerPlacementId) ?: true
                    if (bannerView != null && !bannerLoaded && !destroyedFlag.get() && initialLoadStarted.get() && cooldownElapsed) {
                        mainHandler.postDelayed({
                            if (!destroyedFlag.get() && !bannerLoaded && (adsManager?.canLoadBanner(bannerPlacementId) != false)) {
                                adsManager?.logBannerEvent("banner_load_start", "$bannerPlacementId (resume)")
                                runCatching { bannerView.load() }
                            }
                        }, if (isTopBanner) 1_100L else 250L)
                    }
                }
                Lifecycle.Event.ON_DESTROY -> destroyBannerOnce()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            destroyBannerOnce()
        }
    }

    val tapRetryModifier = if (!bannerLoaded && adsManager != null) {
        Modifier.clickable {
            retryCount = 0
            lastFailedAtMs = 0L
            triedAlternate = false
            adsManager.clearBannerCooldown(bannerPlacementId)
            if (bannerPlacementId != primaryPlacementId) {
                adsManager.clearBannerCooldown(primaryPlacementId)
                bannerPlacementId = primaryPlacementId
            } else if (bannerView != null && !destroyedFlag.get()) {
                adsManager.logBannerEvent("banner_load_start", "$bannerPlacementId (tap)")
                runCatching { bannerView.load() }
            } else {
                adsManager.initialize(consentAccepted = true, context = context)
            }
        }
    } else {
        Modifier
    }

    Surface(
        color = CreamSurfaceVariant.copy(alpha = 0.88f),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(slotHeightDp)
            .then(tapRetryModifier)
            .testTag(if (isTopBanner) "top_banner_ad_slot" else "banner_ad_slot")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!isTopBanner) {
                HorizontalDivider(color = DividerWarm, thickness = 1.dp)
            }
            Box(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                if (!bannerLoaded) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CaramelSoft,
                            border = BorderStroke(1.dp, CaramelPrimary.copy(alpha = 0.45f))
                        ) {
                            Text(
                                text = "AD",
                                style = MaterialTheme.typography.labelSmall,
                                color = CaramelDark,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 10.sp,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                        Text(
                            text = LocalAppStrings.current.appName,
                            style = MaterialTheme.typography.labelSmall,
                            color = ChocolateMuted.copy(alpha = 0.72f),
                            fontSize = 11.sp,
                            maxLines = 1
                        )
                    }
                }
                if (bannerView != null) {
                    key(bannerView) {
                        AndroidView(
                            factory = { ctx ->
                                val density = ctx.resources.displayMetrics.density
                                val widthPx = (bannerWidthDp * density + 0.5f).toInt()
                                val heightPx = (bannerHeightDp * density + 0.5f).toInt()
                                android.widget.FrameLayout(ctx).apply {
                                    layoutParams = android.view.ViewGroup.LayoutParams(
                                        android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                                        heightPx
                                    )
                                    clipChildren = false
                                    clipToPadding = false
                                    setBackgroundColor(android.graphics.Color.TRANSPARENT)
                                    (bannerView.parent as? android.view.ViewGroup)?.removeView(bannerView)
                                    bannerView.visibility = android.view.View.VISIBLE
                                    addView(
                                        bannerView,
                                        android.widget.FrameLayout.LayoutParams(
                                            widthPx,
                                            heightPx,
                                            android.view.Gravity.CENTER
                                        )
                                    )
                                    mainHandler.postDelayed({
                                        if (!destroyedFlag.get() &&
                                            initialLoadStarted.compareAndSet(false, true) &&
                                            (adsManager?.canLoadBanner(bannerPlacementId) != false)
                                        ) {
                                            adsManager?.logBannerEvent("banner_load_start", bannerPlacementId)
                                            runCatching { bannerView.load() }
                                        }
                                    }, if (isTopBanner) 1_100L else 200L)
                                }
                            },
                            update = { container ->
                                container.visibility = android.view.View.VISIBLE
                                container.requestLayout()
                                bannerView.requestLayout()
                            },
                            onRelease = { destroyBannerOnce() },
                            modifier = Modifier.fillMaxWidth().height(bannerHeightDp.dp)
                        )
                    }
                }
            }
            if (isTopBanner) {
                HorizontalDivider(color = DividerWarm, thickness = 1.dp)
            }
        }
    }
    }
}
