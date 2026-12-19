package com.example.core

import kotlin.random.Random

enum class MissionKind {
    CLEAR_LEVELS,
    FLAWLESS_WIN,
    HIGH_COMBO,
    ENDLESS_RUN,
    SMILEY_SPIN
}

enum class MissionRewardType {
    COINS,
    SHIELDS,
    HINTS
}

data class DailyMissionDef(
    val id: String,
    val kind: MissionKind,
    val target: Int,
    val rewardType: MissionRewardType,
    val rewardAmount: Int,
    val titleEn: String,
    val titleHi: String
)

data class DailyMissionStatus(
    val def: DailyMissionDef,
    val progress: Int,
    val isCompleted: Boolean,
    val isClaimed: Boolean
) {
    val canClaim: Boolean get() = isCompleted && !isClaimed
}

object DailyMissionCatalog {
    private val pool: List<DailyMissionDef> = listOf(
        DailyMissionDef(
            id = "m_clear_3",
            kind = MissionKind.CLEAR_LEVELS,
            target = 3,
            rewardType = MissionRewardType.COINS,
            rewardAmount = 45,
            titleEn = "Clear 3 puzzle boards today",
            titleHi = "आज 3 पहेली बोर्ड पूरे करें"
        ),
        DailyMissionDef(
            id = "m_clear_5",
            kind = MissionKind.CLEAR_LEVELS,
            target = 5,
            rewardType = MissionRewardType.SHIELDS,
            rewardAmount = 1,
            titleEn = "Clear 5 puzzle boards today",
            titleHi = "आज 5 पहेली बोर्ड पूरे करें"
        ),
        DailyMissionDef(
            id = "m_flawless_1",
            kind = MissionKind.FLAWLESS_WIN,
            target = 1,
            rewardType = MissionRewardType.COINS,
            rewardAmount = 50,
            titleEn = "Finish a board with 0 mistakes",
            titleHi = "बिना किसी गलती के एक बोर्ड जीतें"
        ),
        DailyMissionDef(
            id = "m_combo_5",
            kind = MissionKind.HIGH_COMBO,
            target = 5,
            rewardType = MissionRewardType.HINTS,
            rewardAmount = 1,
            titleEn = "Hit a ×5 Flow Combo",
            titleHi = "×5 फ़्लो कॉम्बो बनाएं"
        ),
        DailyMissionDef(
            id = "m_endless_2",
            kind = MissionKind.ENDLESS_RUN,
            target = 2,
            rewardType = MissionRewardType.SHIELDS,
            rewardAmount = 1,
            titleEn = "Solve 2 Endless Mode boards",
            titleHi = "असीमित मोड के 2 बोर्ड हल करें"
        ),
        DailyMissionDef(
            id = "m_spin_1",
            kind = MissionKind.SMILEY_SPIN,
            target = 1,
            rewardType = MissionRewardType.COINS,
            rewardAmount = 35,
            titleEn = "Spin the Smiley Wheel today",
            titleHi = "आज स्माइली व्हील घुमाएं"
        )
    )

    fun forEpochDay(epochDay: Long): List<DailyMissionDef> {
        val shuffled = pool.shuffled(Random(epochDay * 7919L + 17L))
        // Ensure diverse kinds (at most 1 CLEAR_LEVELS per day)
        val picked = mutableListOf<DailyMissionDef>()
        val usedKinds = HashSet<MissionKind>()
        for (item in shuffled) {
            if (usedKinds.add(item.kind)) {
                picked.add(item)
                if (picked.size == 3) break
            }
        }
        return picked
    }

    fun evaluate(save: SaveData, todayEpoch: Long): List<DailyMissionStatus> {
        val clearedToday = if (save.todayEpochDay == todayEpoch) save.todayCompletedCount else 0
        val activeSameDay = save.missionEpochDay == todayEpoch
        val claimedToday = if (activeSameDay) save.claimedMissionIds else emptySet()
        val flawlessToday = if (activeSameDay) save.dailyFlawlessCount else 0
        val comboToday = if (activeSameDay) save.dailyBestCombo else 0
        val endlessToday = if (activeSameDay) save.dailyEndlessClears else 0
        val spinsToday = if (activeSameDay) save.dailySpinCount else 0

        return forEpochDay(todayEpoch).map { def ->
            val raw = when (def.kind) {
                MissionKind.CLEAR_LEVELS -> clearedToday
                MissionKind.FLAWLESS_WIN -> flawlessToday
                MissionKind.HIGH_COMBO -> comboToday
                MissionKind.ENDLESS_RUN -> endlessToday
                MissionKind.SMILEY_SPIN -> spinsToday
            }
            val claimed = def.id in claimedToday
            val completed = claimed || raw >= def.target
            DailyMissionStatus(
                def = def,
                progress = if (completed) def.target else raw.coerceIn(0, def.target),
                isCompleted = completed,
                isClaimed = claimed
            )
        }
    }

    fun countClaimable(save: SaveData, todayEpoch: Long): Int =
        evaluate(save, todayEpoch).count { it.canClaim }
}
