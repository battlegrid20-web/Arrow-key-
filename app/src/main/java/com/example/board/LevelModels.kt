package com.example.board

import kotlin.math.max

data class Cell(val x: Int, val y: Int)

enum class Direction(val dx: Int, val dy: Int) {
    UP(0, -1),
    DOWN(0, 1),
    LEFT(-1, 0),
    RIGHT(1, 0);

    fun opposite(): Direction = when (this) {
        UP -> DOWN
        DOWN -> UP
        LEFT -> RIGHT
        RIGHT -> LEFT
    }

    companion object {
        fun fromDelta(dx: Int, dy: Int): Direction? = when {
            dx == 0 && dy < 0 -> UP
            dx == 0 && dy > 0 -> DOWN
            dx < 0 && dy == 0 -> LEFT
            dx > 0 && dy == 0 -> RIGHT
            else -> null
        }
    }
}

data class ArrowPath(
    val id: Int,
    val cells: List<Cell>,
    val headDir: Direction
) {
    val head: Cell get() = cells.last()
    val tail: Cell get() = cells.first()
}

data class LevelData(
    val levelNumber: Int,
    val width: Int,
    val height: Int,
    val mask: Array<BooleanArray>,
    val paths: List<ArrowPath>,
    val drops: Int,
    val isHard: Boolean,
    val shapeName: String,
    val solutionOrder: List<Int>,
    val longestChain: Int
) {
    fun isInsideMask(x: Int, y: Int): Boolean {
        if (x < 0 || y < 0 || x >= width || y >= height) return false
        return mask[y][x]
    }
}

data class DifficultySpec(
    val width: Int,
    val height: Int,
    val minPathLen: Int,
    val maxPathLen: Int,
    val drops: Int,
    val isHard: Boolean,
    val turnBias: Float
)

object DifficultyConfig {
    /**
     * Pattern from spec:
     * - Levels 1–4: easy tutorial (3x3 to 8x8, 3 drops)
     * - Levels 5+: Hard levels appear regularly every 3–5 levels (e.g. 5, 8, 12, 15, 19...)
     * - Levels 20+: larger silhouettes up to ~36x52 cells, 3–5 drops.
     */
    fun isHardLevel(levelNumber: Int): Boolean {
        if (levelNumber <= 4) return false
        val mod = (levelNumber - 5) % 10
        return mod == 0 || mod == 3 || mod == 7
    }

    fun specForLevel(levelNumber: Int): DifficultySpec {
        val hard = isHardLevel(levelNumber)
        return when {
            levelNumber == 1 -> DifficultySpec(3, 3, 3, 5, 3, false, 0.35f)
            levelNumber == 2 -> DifficultySpec(4, 4, 2, 4, 3, false, 0.35f)
            levelNumber == 3 -> DifficultySpec(5, 5, 3, 6, 3, false, 0.45f)
            levelNumber == 4 -> DifficultySpec(6, 6, 3, 6, 3, false, 0.45f)
            levelNumber < 10 -> DifficultySpec(
                width = if (hard) 10 else 8,
                height = if (hard) 12 else 9,
                minPathLen = 3,
                maxPathLen = if (hard) 9 else 7,
                drops = if (hard) 4 else 3,
                isHard = hard,
                turnBias = if (hard) 0.65f else 0.45f
            )
            levelNumber < 20 -> DifficultySpec(
                width = if (hard) 14 else 11,
                height = if (hard) 16 else 13,
                minPathLen = 3,
                maxPathLen = if (hard) 12 else 9,
                drops = if (hard) 4 else 3,
                isHard = hard,
                turnBias = if (hard) 0.7f else 0.5f
            )
            levelNumber < 50 -> {
                val growth = (levelNumber - 20) / 5
                val w = (16 + growth * 2).coerceAtMost(24)
                val h = (20 + growth * 3).coerceAtMost(32)
                DifficultySpec(
                    width = w,
                    height = h,
                    minPathLen = 3,
                    maxPathLen = if (hard) 15 else 11,
                    drops = if (hard) 5 else 4,
                    isHard = hard,
                    turnBias = if (hard) 0.74f else 0.55f
                )
            }
            else -> {
                val growth = ((levelNumber - 50) / 40).coerceAtMost(12)
                val w = (24 + growth).coerceAtMost(36)
                val h = (32 + (growth * 1.5f).toInt()).coerceAtMost(50)
                DifficultySpec(
                    width = w,
                    height = h,
                    minPathLen = 4,
                    maxPathLen = if (hard) 18 else 14,
                    drops = if (hard) 5 else 4,
                    isHard = hard,
                    turnBias = if (hard) 0.76f else 0.58f
                )
            }
        }
    }
}

object ScoringConfig {
    const val MAX_FLAWLESS_SCORE = 1500
    const val MISTAKE_PENALTY = 100
    const val HINT_PENALTY = 50
    const val TIME_PENALTY_PER_SEC = 3
    const val MIN_SCORE = 100
    const val THREE_STAR_THRESHOLD = 1200
    const val TWO_STAR_THRESHOLD = 700

    fun parTimeSeconds(pathCount: Int): Int = max(12, pathCount * 3)

    fun calculateScore(
        mistakes: Int,
        hintsUsed: Int,
        elapsedSeconds: Int,
        pathCount: Int
    ): Int {
        if (mistakes == 0 && hintsUsed == 0 && elapsedSeconds <= parTimeSeconds(pathCount)) {
            return MAX_FLAWLESS_SCORE
        }
        val overPar = max(0, elapsedSeconds - parTimeSeconds(pathCount))
        val raw = MAX_FLAWLESS_SCORE -
            mistakes * MISTAKE_PENALTY -
            hintsUsed * HINT_PENALTY -
            overPar * TIME_PENALTY_PER_SEC
        return raw.coerceIn(MIN_SCORE, MAX_FLAWLESS_SCORE)
    }

    fun calculateStars(score: Int): Int = when {
        score >= THREE_STAR_THRESHOLD -> 3
        score >= TWO_STAR_THRESHOLD -> 2
        else -> 1
    }

    fun timeRankBadge(elapsedSeconds: Int, pathCount: Int): String {
        val par = parTimeSeconds(pathCount)
        return when {
            elapsedSeconds <= (par * 0.65f).toInt().coerceAtLeast(8) -> "S"
            elapsedSeconds <= par -> "A"
            elapsedSeconds <= (par * 1.4f).toInt() -> "B"
            else -> "C"
        }
    }
}
