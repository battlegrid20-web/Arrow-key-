package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MonetizationOn
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.board.DifficultyConfig
import com.example.core.AchievementCatalog
import com.example.core.SaveData
import com.example.localization.LocalAppStrings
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

@Composable
fun LevelMapScreen(
    saveData: SaveData,
    onBack: () -> Unit,
    onPlayLevel: (Int) -> Unit
) {
    val strings = LocalAppStrings.current
    val maxDisplayLevel = (saveData.currentLevel + 5).coerceAtLeast(15)
    val levels = remember(maxDisplayLevel) { (1..maxDisplayLevel).toList() }
    val totalStars = remember(saveData.bestStars) { saveData.bestStars.values.sum() }
    val clearedCount = (saveData.currentLevel - 1).coerceAtLeast(saveData.bestScores.size)

    val bgBrush = remember {
        Brush.verticalGradient(listOf(Color(0xFFFAF3E8), CreamBackground))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("level_map_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.home,
                        tint = ChocolateText
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.levelMap,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChocolateText
                    )
                    Text(
                        text = strings.tapLevelToPlay,
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChocolateMuted
                    )
                }
                Spacer(Modifier.width(8.dp))
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = CaramelSoft,
                    border = BorderStroke(1.dp, CaramelPrimary.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = strings.unlimitedLevelsBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = CaramelPrimary,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            // Summary Stats Card
            Card(
                shape = RoundedCornerShape(22.dp),
                colors = CardDefaults.cardColors(containerColor = CreamSurface),
                border = BorderStroke(1.dp, DividerWarm),
                elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SummaryMetric(
                        icon = Icons.Filled.Star,
                        tint = GoldStar,
                        value = "$totalStars",
                        label = strings.totalStarsLabel
                    )
                    SummaryMetric(
                        icon = Icons.Filled.CheckCircle,
                        tint = EmeraldSuccess,
                        value = "$clearedCount",
                        label = strings.levelsClearedLabel
                    )
                    SummaryMetric(
                        icon = Icons.Filled.Bolt,
                        tint = CaramelPrimary,
                        value = "×${saveData.bestCombo}",
                        label = strings.bestComboLabel
                    )
                }
            }

            Spacer(Modifier.height(14.dp))

            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 86.dp),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(levels, key = { it }) { lvl ->
                    val unlocked = lvl <= saveData.currentLevel
                    val isCurrent = lvl == saveData.currentLevel
                    val isHard = DifficultyConfig.isHardLevel(lvl)
                    val stars = saveData.bestStars[lvl] ?: 0

                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = when {
                            isCurrent -> CaramelSoft
                            unlocked -> CreamSurface
                            else -> CreamSurfaceVariant.copy(alpha = 0.65f)
                        },
                        border = BorderStroke(
                            width = if (isCurrent) 2.dp else 1.dp,
                            color = when {
                                isCurrent -> CaramelPrimary
                                isHard && unlocked -> HardPurple.copy(alpha = 0.5f)
                                else -> DividerWarm
                            }
                        ),
                        shadowElevation = if (unlocked) 3.dp else 0.dp,
                        modifier = Modifier
                            .height(86.dp)
                            .clickable(enabled = unlocked) { onPlayLevel(lvl) }
                            .testTag("level_node_$lvl")
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize().padding(8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.End
                            ) {
                                if (!unlocked) {
                                    Icon(
                                        imageVector = Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = ChocolateMuted,
                                        modifier = Modifier.size(13.dp)
                                    )
                                } else if (isHard) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = HardPurpleSoft
                                    ) {
                                        Text(
                                            text = strings.hardLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = HardPurple,
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                        )
                                    }
                                } else {
                                    Spacer(Modifier.height(14.dp))
                                }
                            }

                            Text(
                                text = "$lvl",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (unlocked) ChocolateText else ChocolateMuted,
                                fontWeight = FontWeight.ExtraBold
                            )

                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                for (s in 1..3) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (s <= stars) GoldStar else DividerWarm,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryMetric(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    value: String,
    label: String
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = ChocolateText,
                fontWeight = FontWeight.ExtraBold
            )
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ChocolateMuted,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun AchievementsScreen(
    saveData: SaveData,
    onBack: () -> Unit
) {
    val strings = LocalAppStrings.current
    val isHindi = saveData.languageCode == "hi"
    val statuses = remember(saveData) { AchievementCatalog.evaluate(saveData) }
    val unlockedCount = statuses.count { it.isUnlocked }
    val progressFrac = if (statuses.isNotEmpty()) unlockedCount.toFloat() / statuses.size.toFloat() else 0f

    val bgBrush = remember {
        Brush.verticalGradient(listOf(Color(0xFFFAF3E8), CreamBackground))
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(bgBrush)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(modifier = Modifier.widthIn(max = 600.dp).fillMaxSize()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("achievements_back_button")
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = strings.home,
                        tint = ChocolateText
                    )
                }
                Spacer(Modifier.width(6.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.achievements,
                        style = MaterialTheme.typography.headlineMedium,
                        color = ChocolateText
                    )
                    Text(
                        text = strings.unlockedCountLabel(unlockedCount, statuses.size),
                        style = MaterialTheme.typography.bodyMedium,
                        color = ChocolateMuted
                    )
                }
            }

            Spacer(Modifier.height(10.dp))

            LinearProgressIndicator(
                progress = { progressFrac },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                color = GoldStar,
                trackColor = CreamSurfaceVariant
            )

            Spacer(Modifier.height(14.dp))

            LazyColumn(
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f).fillMaxWidth()
            ) {
                items(statuses, key = { it.def.id }) { item ->
                    val title = if (isHindi) item.def.titleHi else item.def.titleEn
                    val desc = if (isHindi) item.def.descHi else item.def.descEn
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = if (item.isUnlocked) CreamSurface else CreamSurfaceVariant.copy(alpha = 0.7f),
                        border = BorderStroke(
                            width = if (item.isUnlocked) 1.5.dp else 1.dp,
                            color = if (item.isUnlocked) GoldStar.copy(alpha = 0.8f) else DividerWarm
                        ),
                        shadowElevation = if (item.isUnlocked) 3.dp else 0.dp,
                        modifier = Modifier.fillMaxWidth().testTag("achievement_${item.def.id}")
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = if (item.isUnlocked) GoldStar.copy(alpha = 0.2f) else DividerWarm.copy(alpha = 0.4f),
                                modifier = Modifier.size(46.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (item.isUnlocked) Icons.Filled.EmojiEvents else Icons.Filled.Lock,
                                        contentDescription = null,
                                        tint = if (item.isUnlocked) CaramelPrimary else ChocolateMuted,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = ChocolateText,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = desc,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ChocolateMuted
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    LinearProgressIndicator(
                                        progress = { (item.progress.toFloat() / item.def.target.toFloat()).coerceIn(0f, 1f) },
                                        modifier = Modifier.weight(1f).height(5.dp).clip(CircleShape),
                                        color = if (item.isUnlocked) EmeraldSuccess else CaramelPrimary,
                                        trackColor = DividerWarm
                                    )
                                    Text(
                                        text = "${item.progress}/${item.def.target}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ChocolateMuted
                                    )
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (item.isUnlocked) EmeraldSuccess.copy(alpha = 0.14f) else CaramelSoft
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MonetizationOn,
                                        contentDescription = null,
                                        tint = if (item.isUnlocked) EmeraldSuccess else GoldStar,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "+${item.def.rewardCoins}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (item.isUnlocked) EmeraldSuccess else ChocolateText,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
