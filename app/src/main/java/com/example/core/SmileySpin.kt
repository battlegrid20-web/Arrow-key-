package com.example.core

import kotlin.random.Random

enum class SpinRewardType {
    COINS,
    HINTS
}

enum class SmileyMood {
    HAPPY_GRIN,
    HINT_BULB,
    COOL_SHADES,
    STAR_EYES,
    WARM_SMILE,
    PARTY_POP,
    BIG_LAUGH,
    KING_CROWN
}

data class SpinSlice(
    val id: String,
    val index: Int,
    val mood: SmileyMood,
    val shortLabel: String,
    val titleEn: String,
    val titleHi: String,
    val rewardType: SpinRewardType,
    val amount: Int,
    val colorHex: Long,
    val weight: Int
)

object SmileySpinCatalog {
    val slices: List<SpinSlice> = listOf(
        SpinSlice(
            id = "coins_25",
            index = 0,
            mood = SmileyMood.HAPPY_GRIN,
            shortLabel = "+25",
            titleEn = "+25 Coins",
            titleHi = "+25 सिक्के",
            rewardType = SpinRewardType.COINS,
            amount = 25,
            colorHex = 0xFF4D9E6B,
            weight = 24
        ),
        SpinSlice(
            id = "hint_1",
            index = 1,
            mood = SmileyMood.HINT_BULB,
            shortLabel = "+1 Hint",
            titleEn = "+1 Hint",
            titleHi = "+1 संकेत",
            rewardType = SpinRewardType.HINTS,
            amount = 1,
            colorHex = 0xFF3A8BB2,
            weight = 16
        ),
        SpinSlice(
            id = "coins_50",
            index = 2,
            mood = SmileyMood.COOL_SHADES,
            shortLabel = "+50",
            titleEn = "+50 Coins",
            titleHi = "+50 सिक्के",
            rewardType = SpinRewardType.COINS,
            amount = 50,
            colorHex = 0xFFD07C3E,
            weight = 18
        ),
        SpinSlice(
            id = "coins_100",
            index = 3,
            mood = SmileyMood.STAR_EYES,
            shortLabel = "+100",
            titleEn = "+100 Coins",
            titleHi = "+100 सिक्के",
            rewardType = SpinRewardType.COINS,
            amount = 100,
            colorHex = 0xFFE6A52E,
            weight = 10
        ),
        SpinSlice(
            id = "coins_35",
            index = 4,
            mood = SmileyMood.WARM_SMILE,
            shortLabel = "+35",
            titleEn = "+35 Coins",
            titleHi = "+35 सिक्के",
            rewardType = SpinRewardType.COINS,
            amount = 35,
            colorHex = 0xFF6B9C5E,
            weight = 20
        ),
        SpinSlice(
            id = "hint_2",
            index = 5,
            mood = SmileyMood.PARTY_POP,
            shortLabel = "+2 Hints",
            titleEn = "+2 Hints",
            titleHi = "+2 संकेत",
            rewardType = SpinRewardType.HINTS,
            amount = 2,
            colorHex = 0xFF7D5BA6,
            weight = 6
        ),
        SpinSlice(
            id = "coins_60",
            index = 6,
            mood = SmileyMood.BIG_LAUGH,
            shortLabel = "+60",
            titleEn = "+60 Coins",
            titleHi = "+60 सिक्के",
            rewardType = SpinRewardType.COINS,
            amount = 60,
            colorHex = 0xFFD36455,
            weight = 14
        ),
        SpinSlice(
            id = "jackpot_250",
            index = 7,
            mood = SmileyMood.KING_CROWN,
            shortLabel = "250 ★",
            titleEn = "250 Jackpot Coins!",
            titleHi = "250 जैकपॉट सिक्के!",
            rewardType = SpinRewardType.COINS,
            amount = 250,
            colorHex = 0xFFF2B705,
            weight = 2
        )
    )

    fun pickSlice(random: Random = Random.Default): SpinSlice {
        val totalWeight = slices.sumOf { it.weight }
        var roll = random.nextInt(totalWeight)
        for (slice in slices) {
            if (roll < slice.weight) return slice
            roll -= slice.weight
        }
        return slices.first()
    }

    /**
     * Slice `i` starts at `i * sweep - 90` when rotation = 0 (so slice 0 sits clockwise right of 12 o'clock).
     * Center of slice `i` at rotation = 0 is `i * sweep + sweep / 2 - 90`.
     * To bring center of slice `sliceIndex` directly under top pointer (`-90` degrees),
     * we want `(centerAtZero + finalRotation) % 360 == -90`.
     */
    fun targetWheelRotation(
        currentDegrees: Float,
        sliceIndex: Int,
        sliceCount: Int = slices.size,
        extraTurns: Int = 6,
        jitterFraction: Float = 0f
    ): Float {
        val sweep = 360f / sliceCount
        val jitter = jitterFraction.coerceIn(-0.32f, 0.32f) * sweep
        val desiredMod = (-(sliceIndex * sweep + sweep / 2f + jitter) % 360f + 360f) % 360f
        val currentMod = ((currentDegrees % 360f) + 360f) % 360f
        val delta = ((desiredMod - currentMod) + 360f) % 360f
        return currentDegrees + (extraTurns.coerceAtLeast(3) * 360f) + delta
    }
}
