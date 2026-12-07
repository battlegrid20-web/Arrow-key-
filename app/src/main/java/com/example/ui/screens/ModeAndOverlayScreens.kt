package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.BuildConfig
import com.example.ads.ActiveTestAd
import com.example.ads.AdLogEntry
import com.example.ads.AdType
import com.example.core.EconomyConfig
import com.example.core.SaveData
import com.example.localization.LocalAppStrings
import com.example.ui.theme.BoardThemes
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
import kotlinx.coroutines.delay
import java.util.Calendar

@Composable
fun DailyChallengeScreen(
    saveData: SaveData,
    onBack: () -> Unit,
    onPlayDate: (String) -> Unit
) {
    val strings = LocalAppStrings.current
    val cal = remember { Calendar.getInstance() }
    val year = cal.get(Calendar.YEAR)
    val month = cal.get(Calendar.MONTH) + 1
    val today = cal.get(Calendar.DAY_OF_MONTH)
    val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val todayKey = "%04d-%02d-%02d".format(year, month, today)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.home, tint = ChocolateText)
            }
            Spacer(Modifier.width(6.dp))
            Text(strings.dailyChallenge, style = MaterialTheme.typography.headlineMedium, color = ChocolateText)
        }

        Spacer(Modifier.height(16.dp))

        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = CreamSurface),
            elevation = CardDefaults.cardElevation(4.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "%04d-%02d".format(year, month),
                    style = MaterialTheme.typography.titleLarge,
                    color = HardPurple
                )
                // Calendar rows
                val rows = (1..daysInMonth).chunked(7)
                for (week in rows) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        for (d in week) {
                            val key = "%04d-%02d-%02d".format(year, month, d)
                            val solved = key in saveData.dailyChallengeCompletedDates
                            val unlocked = d <= today
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    solved -> EmeraldSuccess
                                    d == today -> HardPurple
                                    unlocked -> CaramelSoft
                                    else -> DividerWarm.copy(alpha = 0.4f)
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp)
                                    .clickable(enabled = unlocked) { onPlayDate(key) }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "$d",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (solved || d == today) Color.White else ChocolateText
                                    )
                                }
                            }
                        }
                        repeat(7 - week.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        Button(
            onClick = { onPlayDate(todayKey) },
            colors = ButtonDefaults.buttonColors(containerColor = HardPurple),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth().height(56.dp).testTag("daily_play_today_button")
        ) {
            Icon(Icons.Filled.PlayArrow, contentDescription = null)
            Spacer(Modifier.width(6.dp))
            Text("${strings.play} ($todayKey)", style = MaterialTheme.typography.titleLarge)
        }
    }
}

@Composable
fun BronzeLeagueScreen(
    saveData: SaveData,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val tier = when {
        saveData.leagueScore >= 6000 -> "Gold League"
        saveData.leagueScore >= 2500 -> "Silver League"
        else -> strings.bronzeLeague
    }

    val entries = remember(saveData.leagueScore) {
        listOf(
            "Aarav" to 5200,
            "Maya" to 3800,
            "Liam" to 2400,
            "Elena" to 1450,
            strings.youLabel to saveData.leagueScore,
            "Noah" to 850,
            "Sora" to 400
        ).sortedByDescending { it.second }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CreamBackground)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(20.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack, modifier = Modifier.size(48.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = strings.home, tint = ChocolateText)
            }
            Spacer(Modifier.width(6.dp))
            Text(tier, style = MaterialTheme.typography.headlineMedium, color = ChocolateText)
        }
        Spacer(Modifier.height(6.dp))
        Text(strings.leagueLeaderboard, style = MaterialTheme.typography.bodyLarge, color = ChocolateMuted)
        Spacer(Modifier.height(14.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            itemsIndexed(entries) { idx, (name, pts) ->
                val isYou = name == strings.youLabel
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = if (isYou) CaramelSoft else CreamSurface,
                    border = BorderStroke(1.dp, if (isYou) CaramelPrimary else DividerWarm),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Text("#${idx + 1}", style = MaterialTheme.typography.titleMedium, color = ChocolateMuted)
                            Icon(
                                Icons.Filled.EmojiEvents,
                                contentDescription = null,
                                tint = when (idx) {
                                    0 -> GoldStar
                                    1 -> Color(0xFFA0A8B0)
                                    2 -> CaramelPrimary
                                    else -> ChocolateMuted
                                }
                            )
                            Text(name, style = MaterialTheme.typography.titleMedium, color = ChocolateText)
                        }
                        Text("$pts pts", style = MaterialTheme.typography.titleMedium, color = CaramelPrimary, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun ThemesDialog(
    saveData: SaveData,
    onSelectOrAdUnlock: (String) -> Unit,
    onCoinUnlock: (String) -> Unit,
    onLineThicknessChange: (Float) -> Unit,
    onFontScaleChange: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = saveData.languageCode == "hi"
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = CreamBackground,
            shadowElevation = 10.dp,
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(strings.themes, style = MaterialTheme.typography.headlineMedium, color = ChocolateText)

                BoardThemes.all.forEach { palette ->
                    val unlocked = palette.id in saveData.unlockedThemes
                    val selected = palette.id == saveData.selectedThemeId
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = CreamSurface,
                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) CaramelPrimary else DividerWarm),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectOrAdUnlock(palette.id) }
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(palette.boardBg),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(14.dp)
                                            .clip(CircleShape)
                                            .background(palette.pathColor)
                                    )
                                }
                                Text(
                                    text = if (isHindi) palette.nameHi else palette.nameEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChocolateText
                                )
                            }
                            if (selected) {
                                Icon(Icons.Filled.Check, contentDescription = strings.unlocked, tint = EmeraldSuccess)
                            } else if (!unlocked) {
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Filled.Lock, contentDescription = null, tint = ChocolateMuted, modifier = Modifier.size(16.dp))
                                    TextButton(onClick = { onSelectOrAdUnlock(palette.id) }) {
                                        Text(strings.unlockWithAd, style = MaterialTheme.typography.labelSmall)
                                    }
                                    if (saveData.coins >= EconomyConfig.THEME_UNLOCK_COST_COINS) {
                                        TextButton(onClick = { onCoinUnlock(palette.id) }) {
                                            Text(strings.unlockWithCoins(EconomyConfig.THEME_UNLOCK_COST_COINS), style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                HorizontalDivider(color = DividerWarm)
                Text(strings.lineThickness, style = MaterialTheme.typography.labelLarge, color = ChocolateText)
                Slider(
                    value = saveData.lineThicknessScale,
                    onValueChange = onLineThicknessChange,
                    valueRange = 0.75f..1.45f
                )

                Text(strings.fontSize, style = MaterialTheme.typography.labelLarge, color = ChocolateText)
                Slider(
                    value = saveData.fontSizeScale,
                    onValueChange = onFontScaleChange,
                    valueRange = 0.85f..1.25f
                )

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = CaramelPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.close)
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    saveData: SaveData,
    onToggleSound: (Boolean) -> Unit,
    onToggleMusic: (Boolean) -> Unit,
    onToggleVibration: (Boolean) -> Unit,
    onToggleColorBlind: (Boolean) -> Unit,
    onSelectLanguage: (String) -> Unit,
    onRemoveAds: () -> Unit,
    onRestorePurchases: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
    onRateUs: () -> Unit,
    onContactUs: () -> Unit,
    onOpenAdDebug: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = CreamBackground,
            shadowElevation = 10.dp,
            modifier = Modifier.widthIn(max = 420.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(22.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(strings.settings, style = MaterialTheme.typography.headlineMedium, color = ChocolateText)

                SettingSwitchRow(strings.sound, saveData.soundEnabled, onToggleSound)
                SettingSwitchRow(strings.music, saveData.musicEnabled, onToggleMusic)
                SettingSwitchRow(strings.vibration, saveData.vibrationEnabled, onToggleVibration)
                SettingSwitchRow(strings.colorBlindMode, saveData.colorBlindMode, onToggleColorBlind)

                HorizontalDivider(color = DividerWarm)
                Text(strings.language, style = MaterialTheme.typography.labelLarge, color = ChocolateMuted)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedButton(
                        onClick = { onSelectLanguage("en") },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (saveData.languageCode == "en") CaramelSoft else CreamSurface
                        ),
                        modifier = Modifier.weight(1f).testTag("lang_en_button")
                    ) {
                        Text(strings.english, color = ChocolateText)
                    }
                    OutlinedButton(
                        onClick = { onSelectLanguage("hi") },
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = if (saveData.languageCode == "hi") CaramelSoft else CreamSurface
                        ),
                        modifier = Modifier.weight(1f).testTag("lang_hi_button")
                    ) {
                        Text(strings.hindi, color = ChocolateText)
                    }
                }

                HorizontalDivider(color = DividerWarm)
                Button(
                    onClick = onRemoveAds,
                    enabled = !saveData.adsRemoved,
                    colors = ButtonDefaults.buttonColors(containerColor = CaramelPrimary),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(if (saveData.adsRemoved) strings.adsRemovedBadge else strings.removeAds)
                }
                OutlinedButton(
                    onClick = onRestorePurchases,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Text(strings.restorePurchases)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onPrivacyClickFix(onOpenPrivacy)) { Text(strings.privacyPolicy) }
                    TextButton(onClick = onOpenTerms) { Text(strings.termsOfService) }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    TextButton(onClick = onRateUs) { Text(strings.rateUs) }
                    TextButton(onClick = onContactUs) { Text(strings.contactUs) }
                }

                if (BuildConfig.DEBUG) {
                    TextButton(onClick = onOpenAdDebug) {
                        Text(strings.adEventsDebug, color = HardPurple)
                    }
                }

                Text(
                    text = strings.versionLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = ChocolateMuted,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth()
                )

                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ChocolateText),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth().height(48.dp)
                ) {
                    Text(strings.close, color = Color.White)
                }
            }
        }
    }
}

private fun onPrivacyClickFix(action: () -> Unit): () -> Unit = action

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, color = ChocolateText)
        Switch(checked = checked, onCheckedChange = onChange)
    }
}

@Composable
fun HintOfferDialog(
    saveData: SaveData,
    onWatchAdHint: () -> Unit,
    onBuyWithCoins: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.watchAdForHint, color = ChocolateText) },
        text = { Text(strings.coinsLabel(saveData.coins), color = ChocolateMuted) },
        confirmButton = {
            Button(
                onClick = onWatchAdHint,
                colors = ButtonDefaults.buttonColors(containerColor = CaramelPrimary)
            ) {
                Text(strings.watchAdForHint)
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (saveData.coins >= EconomyConfig.HINT_PACK_COST_COINS) {
                    TextButton(onClick = onBuyWithCoins) {
                        Text(strings.buyHintsCoins(EconomyConfig.HINT_PACK_SIZE, EconomyConfig.HINT_PACK_COST_COINS))
                    }
                }
                TextButton(onClick = onDismiss) { Text(strings.close) }
            }
        }
    )
}

@Composable
fun QuitConfirmDialog(onConfirm: () -> Unit, onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.quitLevelTitle, color = ChocolateText) },
        text = { Text(strings.quitLevelBody, color = ChocolateMuted) },
        confirmButton = {
            Button(onClick = onConfirm, colors = ButtonDefaults.buttonColors(containerColor = CaramelPrimary)) {
                Text(strings.yes)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.no) }
        }
    )
}

@Composable
fun CloudRestoreDialog(levelNumber: Int, onUpdate: () -> Unit, onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.cloudProgressTitle, color = ChocolateText) },
        text = { Text(strings.cloudRestoreLine(levelNumber), color = ChocolateMuted) },
        confirmButton = {
            Button(onClick = onUpdate, colors = ButtonDefaults.buttonColors(containerColor = CaramelPrimary)) {
                Text(strings.update)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.skip) }
        }
    )
}

@Composable
fun LegalTextDialog(title: String, body: String, onDismiss: () -> Unit) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = ChocolateText) },
        text = { Text(body, color = ChocolateMuted) },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}

@Composable
fun AdDebugDialog(
    gameId: String,
    rewardedId: String,
    interstitialId: String,
    bannerId: String,
    initialized: Boolean,
    interstitialReady: Boolean,
    rewardedReady: Boolean,
    testModeEnabled: Boolean,
    childDirected: Boolean,
    logs: List<AdLogEntry>,
    simulateUnavailable: Boolean,
    onToggleTestMode: (Boolean) -> Unit,
    onToggleUnavailable: (Boolean) -> Unit,
    onTestInterstitial: () -> Unit,
    onTestRewarded: () -> Unit,
    onReloadAds: () -> Unit,
    onDismiss: () -> Unit
) {
    val strings = LocalAppStrings.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.adEventsDebug, color = ChocolateText) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    "Game ID: $gameId · SDK Init: $initialized · Child-Directed: $childDirected",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChocolateText
                )
                Text(
                    "Ready -> Interstitial ($interstitialId): $interstitialReady | Rewarded ($rewardedId): $rewardedReady | Banner: $bannerId",
                    style = MaterialTheme.typography.labelSmall,
                    color = ChocolateMuted
                )
                SettingSwitchRow("Unity Ads Test Mode", testModeEnabled, onToggleTestMode)
                SettingSwitchRow("Simulate Ad Unavailable", simulateUnavailable, onToggleUnavailable)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onTestInterstitial, modifier = Modifier.weight(1f)) {
                        Text("Interstitial", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(onClick = onTestRewarded, modifier = Modifier.weight(1f)) {
                        Text("Rewarded", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                    OutlinedButton(onClick = onReloadAds, modifier = Modifier.weight(1f)) {
                        Text("Reload", style = MaterialTheme.typography.labelSmall, maxLines = 1)
                    }
                }
                HorizontalDivider()
                logs.take(8).forEach { entry ->
                    Text("${entry.event.uppercase()}: ${entry.detail}", style = MaterialTheme.typography.labelSmall)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text(strings.close) }
        }
    )
}

@Composable
fun TestAdOverlayModal(
    ad: ActiveTestAd,
    onComplete: () -> Unit,
    onSkip: () -> Unit
) {
    var secondsLeft by remember(ad) { mutableIntStateOf(if (ad.type == AdType.REWARDED) 3 else 2) }
    LaunchedEffect(ad) {
        while (secondsLeft > 0) {
            delay(1000L)
            secondsLeft--
        }
    }

    Dialog(onDismissRequest = {}) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = Color(0xFF231F1D),
            shadowElevation = 12.dp,
            modifier = Modifier.widthIn(max = 360.dp).fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(ad.title, style = MaterialTheme.typography.titleLarge, color = Color.White, textAlign = TextAlign.Center)
                Text("Placement: ${ad.placementId}", style = MaterialTheme.typography.bodyMedium, color = Color.White.copy(alpha = 0.72f))
                if (ad.rewardLabel.isNotBlank()) {
                    Surface(shape = RoundedCornerShape(12.dp), color = GoldStar.copy(alpha = 0.2f)) {
                        Text(
                            text = "Reward: ${ad.rewardLabel}",
                            style = MaterialTheme.typography.labelLarge,
                            color = GoldStar,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
                LinearProgressIndicator(
                    progress = { if (secondsLeft == 0) 1f else (1f - secondsLeft / 3f).coerceIn(0.1f, 1f) },
                    modifier = Modifier.fillMaxWidth(),
                    color = GoldStar
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (ad.type == AdType.REWARDED) {
                        OutlinedButton(onClick = onSkip, modifier = Modifier.weight(1f)) {
                            Text("Skip", color = Color.White)
                        }
                    }
                    Button(
                        onClick = onComplete,
                        enabled = secondsLeft == 0,
                        colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                        modifier = Modifier.weight(1f).testTag("test_ad_complete_button")
                    ) {
                        Text(if (secondsLeft > 0) "Wait ${secondsLeft}s" else "Continue")
                    }
                }
            }
        }
    }
}
