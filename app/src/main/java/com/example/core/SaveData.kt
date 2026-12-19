package com.example.core

enum class AgeMode(val id: String) {
    STANDARD("standard"),
    KIDS("kids"),
    MASTER("master");

    companion object {
        fun fromId(raw: String?): AgeMode =
            entries.firstOrNull { it.id == raw } ?: STANDARD
    }
}

data class SaveData(
    val version: Int = CURRENT_VERSION,
    val currentLevel: Int = 1,
    val bestScores: Map<Int, Int> = emptyMap(),
    val bestStars: Map<Int, Int> = emptyMap(),
    val hintsRemaining: Int = 3,
    val undosRemaining: Int = 3,
    val coins: Int = 100,
    val soundEnabled: Boolean = true,
    val musicEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val gridVisible: Boolean = true,
    val colorBlindMode: Boolean = false,
    val lineThicknessScale: Float = 1.0f,
    val fontSizeScale: Float = 1.0f,
    val selectedThemeId: String = "cream_classic",
    val unlockedThemes: Set<String> = setOf("cream_classic", "sage_forest"),
    val languageCode: String = "en",
    val ageMode: String = AgeMode.STANDARD.id,
    val streakDays: Int = 0,
    val lastPlayedEpochDay: Long = -1L,
    val weekCompletedDaysMask: Int = 0,
    val todayCompletedCount: Int = 0,
    val todayEpochDay: Long = -1L,
    val consentAccepted: Boolean = false,
    val zoomTooltipShown: Boolean = false,
    val tutorialCompleted: Boolean = false,
    val adsRemoved: Boolean = false,
    val dailyChallengeCompletedDates: Set<String> = emptySet(),
    val dailyBonusLastClaimedEpochDay: Long = -1L,
    val leagueScore: Int = 0,
    val cloudPromptDismissedForLevel: Int = 0,
    val unlockedAchievements: Set<String> = emptySet(),
    val bestCombo: Int = 0,
    val flawlessClears: Int = 0,
    val sRankClears: Int = 0,
    val hardLevelsCleared: Int = 0,
    val bestEndlessStreak: Int = 0,
    val lastFreeSpinEpochDay: Long = -1L,
    val totalSpins: Int = 0,
    val shieldsRemaining: Int = 1,
    val missionEpochDay: Long = -1L,
    val dailyFlawlessCount: Int = 0,
    val dailyBestCombo: Int = 0,
    val dailyEndlessClears: Int = 0,
    val dailySpinCount: Int = 0,
    val claimedMissionIds: Set<String> = emptySet(),
    val bestRushCleared: Int = 0,
    val bestRushScore: Int = 0
) {

    companion object {
        const val CURRENT_VERSION = 1
    }
}

object EconomyConfig {
    const val COINS_PER_NORMAL_LEVEL = 25
    const val COINS_PER_HARD_LEVEL = 45
    const val COINS_PER_DAILY_CHALLENGE = 80
    const val COINS_PER_ENDLESS_STAGE = 30
    const val COINS_PER_RUSH_BOARD = 20
    const val SPEED_RUSH_START_SECONDS = 60
    const val SPEED_RUSH_BOARD_BONUS_SECONDS = 10
    const val SPEED_RUSH_AD_EXTRA_SECONDS = 20
    const val HINT_PACK_COST_COINS = 60
    const val HINT_PACK_SIZE = 3
    const val UNDO_PACK_COST_COINS = 45
    const val UNDO_PACK_SIZE = 3
    const val UNDOS_GRANTED_BY_AD = 1
    const val SHIELD_PACK_COST_COINS = 45
    const val SHIELDS_GRANTED_BY_AD = 1
    const val THEME_UNLOCK_COST_COINS = 120
    const val DROPS_RESTORED_BY_AD = 2
    const val HINTS_GRANTED_BY_AD = 1
    const val DAILY_FREE_HINTS = 2
}

interface ICloudSave {
    suspend fun fetchSavedLevel(): Int?
    suspend fun pushSave(saveData: SaveData): Boolean
}

class LocalCloudSave : ICloudSave {
    override suspend fun fetchSavedLevel(): Int? = null
    override suspend fun pushSave(saveData: SaveData): Boolean = true
}
