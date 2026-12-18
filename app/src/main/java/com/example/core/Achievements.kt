package com.example.core

data class AchievementDef(
    val id: String,
    val titleEn: String,
    val titleHi: String,
    val descEn: String,
    val descHi: String,
    val rewardCoins: Int,
    val target: Int
)

data class AchievementStatus(
    val def: AchievementDef,
    val progress: Int,
    val isUnlocked: Boolean
)

object AchievementCatalog {
    val all: List<AchievementDef> = listOf(
        AchievementDef(
            id = "first_flow",
            titleEn = "First Flow",
            titleHi = "पहली जीत",
            descEn = "Complete your very first puzzle level",
            descHi = "अपना पहला पहेली स्तर पूरा करें",
            rewardCoins = 25,
            target = 1
        ),
        AchievementDef(
            id = "flawless_eye",
            titleEn = "Flawless Eye",
            titleHi = "सटीक नज़र",
            descEn = "Clear a level with zero mistakes",
            descHi = "बिना किसी गलती के एक स्तर पूरा करें",
            rewardCoins = 40,
            target = 1
        ),
        AchievementDef(
            id = "speed_solver",
            titleEn = "Speed Solver",
            titleHi = "तेज़ खिलाड़ी",
            descEn = "Achieve an S time rank on any level",
            descHi = "किसी भी स्तर पर S समय रैंक प्राप्त करें",
            rewardCoins = 45,
            target = 1
        ),
        AchievementDef(
            id = "combo_master",
            titleEn = "Flow Master",
            titleHi = "फ़्लो मास्टर",
            descEn = "Reach a ×6 arrow combo without a mistake",
            descHi = "बिना गलती के ×6 कॉम्बो बनाएं",
            rewardCoins = 40,
            target = 6
        ),
        AchievementDef(
            id = "hard_conqueror",
            titleEn = "Hard Conqueror",
            titleHi = "कठिन विजेता",
            descEn = "Solve a Hard challenge level",
            descHi = "एक कठिन चुनौती स्तर हल करें",
            rewardCoins = 50,
            target = 1
        ),
        AchievementDef(
            id = "level_10",
            titleEn = "Rising Tactician",
            titleHi = "उभरता रणनीतिकार",
            descEn = "Complete 10 levels",
            descHi = "10 स्तर पूरे करें",
            rewardCoins = 60,
            target = 10
        ),
        AchievementDef(
            id = "level_25",
            titleEn = "Grand Strategist",
            titleHi = "महा रणनीतिकार",
            descEn = "Complete 25 levels",
            descHi = "25 स्तर पूरे करें",
            rewardCoins = 100,
            target = 25
        ),
        AchievementDef(
            id = "star_collector",
            titleEn = "Star Collector",
            titleHi = "सितारा संग्राहक",
            descEn = "Earn 15 total stars across levels",
            descHi = "स्तरों में कुल 15 सितारे जीतें",
            rewardCoins = 60,
            target = 15
        ),
        AchievementDef(
            id = "streak_3",
            titleEn = "Steady Spark",
            titleHi = "निरंतर चमक",
            descEn = "Build a 3-day daily streak",
            descHi = "3 दिन की दैनिक स्ट्रीक बनाएं",
            rewardCoins = 50,
            target = 3
        ),
        AchievementDef(
            id = "theme_curator",
            titleEn = "Theme Curator",
            titleHi = "थीम संग्राहक",
            descEn = "Unlock 3 board themes",
            descHi = "3 बोर्ड थीम अनलॉक करें",
            rewardCoins = 50,
            target = 3
        )
    )

    fun evaluate(save: SaveData): List<AchievementStatus> {
        val clearedLevels = (save.currentLevel - 1).coerceAtLeast(save.bestScores.size)
        val totalStars = save.bestStars.values.sum()
        return all.map { def ->
            val rawProgress = when (def.id) {
                "first_flow" -> clearedLevels
                "flawless_eye" -> save.flawlessClears
                "speed_solver" -> save.sRankClears
                "combo_master" -> save.bestCombo
                "hard_conqueror" -> save.hardLevelsCleared
                "level_10" -> clearedLevels
                "level_25" -> clearedLevels
                "star_collector" -> totalStars
                "streak_3" -> save.streakDays
                "theme_curator" -> save.unlockedThemes.size
                else -> 0
            }
            val clamped = rawProgress.coerceIn(0, def.target)
            val unlocked = def.id in save.unlockedAchievements || rawProgress >= def.target
            AchievementStatus(
                def = def,
                progress = if (unlocked) def.target else clamped,
                isUnlocked = unlocked
            )
        }
    }

    fun findNewlyUnlocked(save: SaveData): List<AchievementDef> {
        return evaluate(save)
            .filter { it.isUnlocked && it.def.id !in save.unlockedAchievements }
            .map { it.def }
    }
}
