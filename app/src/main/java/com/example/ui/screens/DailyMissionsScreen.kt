package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AllInclusive
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.SentimentVerySatisfied
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.DailyMissionCatalog
import com.example.core.DailyMissionDef
import com.example.core.DailyMissionStatus
import com.example.core.EconomyConfig
import com.example.core.MissionKind
import com.example.core.MissionRewardType
import com.example.core.SaveData
import com.example.localization.LocalAppStrings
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

@Composable
fun DailyMissionsScreen(
    saveData: SaveData,
    todayEpochDay: Long,
    onBack: () -> Unit,
    onClaimMission: (DailyMissionDef) -> Unit,
    onWatchAdForShield: () -> Unit,
    onBuyShieldWithCoins: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = saveData.languageCode == "hi"
    val missions = remember(saveData, todayEpochDay) {
        DailyMissionCatalog.evaluate(saveData, todayEpochDay)
    }

    val bgGradient = remember {
        Brush.verticalGradient(
            colors = listOf(Color(0xFFFAF3E8), CreamBackground, Color(0xFFEDE0CD))
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgGradient)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("missions_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.home,
                        tint = ChocolateText
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = strings.dailyMissions,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ChocolateText
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = EmeraldSuccess.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.4f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = strings.shieldLabel,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${saveData.shieldsRemaining}",
                            style = MaterialTheme.typography.labelLarge,
                            color = EmeraldSuccess,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = CreamSurface,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.MonetizationOn,
                            contentDescription = null,
                            tint = GoldStar,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "${saveData.coins}",
                            style = MaterialTheme.typography.labelLarge,
                            color = ChocolateText,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(6.dp))
        Text(
            text = strings.dailyMissionsSubtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = ChocolateMuted,
            modifier = Modifier
                .widthIn(max = 560.dp)
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
        )

        Spacer(Modifier.height(14.dp))

        LazyColumn(
            modifier = Modifier
                .widthIn(max = 560.dp)
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(missions, key = { it.def.id }) { status ->
                MissionCard(
                    status = status,
                    isHindi = isHindi,
                    onClaim = { onClaimMission(status.def) }
                )
            }

            item {
                Spacer(Modifier.height(4.dp))
                ShieldArmoryCard(
                    shieldsRemaining = saveData.shieldsRemaining,
                    coins = saveData.coins,
                    onWatchAdForShield = onWatchAdForShield,
                    onBuyShieldWithCoins = onBuyShieldWithCoins
                )
            }
        }
    }
}

@Composable
private fun MissionCard(
    status: DailyMissionStatus,
    isHindi: Boolean,
    onClaim: () -> Unit
) {
    val strings = LocalAppStrings.current
    val def = status.def
    val borderColor by animateColorAsState(
        targetValue = when {
            status.canClaim -> EmeraldSuccess
            status.isClaimed -> DividerWarm
            else -> DividerWarm
        },
        label = "missionBorder"
    )
    val kindIcon = when (def.kind) {
        MissionKind.CLEAR_LEVELS -> Icons.Filled.TaskAlt
        MissionKind.FLAWLESS_WIN -> Icons.Filled.AutoAwesome
        MissionKind.HIGH_COMBO -> Icons.Filled.Bolt
        MissionKind.ENDLESS_RUN -> Icons.Filled.AllInclusive
        MissionKind.SMILEY_SPIN -> Icons.Filled.SentimentVerySatisfied
    }
    val rewardIcon = when (def.rewardType) {
        MissionRewardType.COINS -> Icons.Filled.MonetizationOn
        MissionRewardType.SHIELDS -> Icons.Filled.Shield
        MissionRewardType.HINTS -> Icons.Filled.Lightbulb
    }
    val rewardColor = when (def.rewardType) {
        MissionRewardType.COINS -> GoldStar
        MissionRewardType.SHIELDS -> EmeraldSuccess
        MissionRewardType.HINTS -> CaramelPrimary
    }
    val rewardLabel = when (def.rewardType) {
        MissionRewardType.COINS -> "+${def.rewardAmount}"
        MissionRewardType.SHIELDS -> "+${def.rewardAmount} ${strings.shieldLabel}"
        MissionRewardType.HINTS -> "+${def.rewardAmount}"
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (status.isClaimed) CreamSurfaceVariant.copy(alpha = 0.72f) else CreamSurface
        ),
        border = BorderStroke(if (status.canClaim) 1.5.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (status.isClaimed) 0.dp else 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (status.isCompleted) EmeraldSuccess.copy(alpha = 0.16f) else CaramelSoft,
                        modifier = Modifier.size(44.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (status.isClaimed) Icons.Filled.CheckCircle else kindIcon,
                                contentDescription = null,
                                tint = if (status.isCompleted) EmeraldSuccess else CaramelDark,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isHindi) def.titleHi else def.titleEn,
                            style = MaterialTheme.typography.titleMedium,
                            color = ChocolateText,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(Modifier.height(2.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = rewardIcon,
                                contentDescription = null,
                                tint = rewardColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = rewardLabel,
                                style = MaterialTheme.typography.labelMedium,
                                color = ChocolateMuted,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }

                Spacer(Modifier.width(8.dp))

                when {
                    status.isClaimed -> {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = EmeraldSuccess.copy(alpha = 0.14f)
                        ) {
                            Text(
                                text = strings.claimedBadge,
                                style = MaterialTheme.typography.labelMedium,
                                color = EmeraldSuccess,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                            )
                        }
                    }
                    status.canClaim -> {
                        Button(
                            onClick = onClaim,
                            colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("claim_mission_${def.id}")
                        ) {
                            Text(
                                text = strings.claimReward,
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White
                            )
                        }
                    }
                    else -> {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = CaramelSoft
                        ) {
                            Text(
                                text = "${status.progress}/${def.target}",
                                style = MaterialTheme.typography.labelLarge,
                                color = CaramelDark,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }

            LinearProgressIndicator(
                progress = { (status.progress.toFloat() / def.target.coerceAtLeast(1)).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(CircleShape),
                color = if (status.isCompleted) EmeraldSuccess else CaramelPrimary,
                trackColor = DividerWarm.copy(alpha = 0.55f)
            )
        }
    }
}

@Composable
private fun ShieldArmoryCard(
    shieldsRemaining: Int,
    coins: Int,
    onWatchAdForShield: () -> Unit,
    onBuyShieldWithCoins: () -> Unit
) {
    val strings = LocalAppStrings.current
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = CreamSurface),
        border = BorderStroke(1.dp, EmeraldSuccess.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    shape = CircleShape,
                    color = EmeraldSuccess.copy(alpha = 0.16f),
                    modifier = Modifier.size(46.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Shield,
                            contentDescription = strings.shieldLabel,
                            tint = EmeraldSuccess,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "${strings.shieldLabel} · $shieldsRemaining",
                        style = MaterialTheme.typography.titleMedium,
                        color = ChocolateText,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.shieldSavedToast,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChocolateMuted
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onBuyShieldWithCoins,
                    enabled = coins >= EconomyConfig.SHIELD_PACK_COST_COINS,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("missions_buy_shield_coins_button")
                ) {
                    Text(
                        text = strings.buyShieldCoins(EconomyConfig.SHIELD_PACK_COST_COINS),
                        style = MaterialTheme.typography.labelLarge
                    )
                }
                Button(
                    onClick = onWatchAdForShield,
                    colors = ButtonDefaults.buttonColors(containerColor = EmeraldSuccess),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("missions_watch_ad_shield_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayCircle,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = strings.watchAdForShield,
                        style = MaterialTheme.typography.labelLarge,
                        color = Color.White,
                        maxLines = 1
                    )
                }
            }
        }
    }
}
