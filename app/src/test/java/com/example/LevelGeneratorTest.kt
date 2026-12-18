package com.example

import com.example.ads.AdsConfig
import com.example.ads.AdsManager
import com.example.board.Cell
import com.example.board.LevelGenerator
import com.example.board.LevelSolver
import com.example.board.ScoringConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LevelGeneratorTest {

    @Test
    fun `levels up to 10000 are solvable with no overlaps and full mask coverage`() {
        val levelsToCheck = (1..2500).toList() + (2501..10000 step 7).toList()
        for (levelNum in levelsToCheck) {
            val level = LevelGenerator.generateLevel(levelNum)
            val seenCells = HashSet<Cell>()

            for (path in level.paths) {
                assertTrue("Empty path in level $levelNum", path.cells.isNotEmpty())
                for (c in path.cells) {
                    assertTrue(
                        "Cell $c out of mask in level $levelNum",
                        level.isInsideMask(c.x, c.y)
                    )
                    assertTrue(
                        "Overlapping cell $c in level $levelNum",
                        seenCells.add(c)
                    )
                }
            }

            if (levelNum > 4) {
                var maskCount = 0
                for (y in 0 until level.height) {
                    for (x in 0 until level.width) {
                        if (level.mask[y][x]) maskCount++
                    }
                }
                assertEquals(
                    "Mask coverage mismatch in level $levelNum",
                    maskCount,
                    seenCells.size
                )
            }

            val solve = LevelSolver.solve(level.paths, level.width, level.height)
            assertTrue("Level $levelNum is not solvable", solve.isSolvable)
            assertEquals(level.paths.size, solve.solutionOrder.size)
        }
    }

    @Test
    fun `scoring and star thresholds behave as specified`() {
        val flawless = ScoringConfig.calculateScore(mistakes = 0, hintsUsed = 0, elapsedSeconds = 5, pathCount = 5)
        assertEquals(1500, flawless)
        assertEquals(3, ScoringConfig.calculateStars(flawless))

        val penalized = ScoringConfig.calculateScore(mistakes = 2, hintsUsed = 1, elapsedSeconds = 20, pathCount = 5)
        assertEquals(1235, penalized)

        val floor = ScoringConfig.calculateScore(mistakes = 20, hintsUsed = 5, elapsedSeconds = 200, pathCount = 5)
        assertEquals(100, floor)
        assertEquals(1, ScoringConfig.calculateStars(floor))
    }

    @Test
    fun `interstitial frequency respects level threshold and cooldown`() {
        val ads = AdsManager(AdsConfig(minLevelForInterstitial = 4, interstitialEveryNLevels = 3, interstitialCooldownSeconds = 90))
        ads.initialize(consentAccepted = true)

        assertFalse(ads.shouldShowInterstitialOnLevelComplete(3, adsRemoved = false, justWatchedRewarded = false, nowMs = 200_000L))
        assertFalse(ads.shouldShowInterstitialOnLevelComplete(4, adsRemoved = false, justWatchedRewarded = false, nowMs = 200_000L))
        assertFalse(ads.shouldShowInterstitialOnLevelComplete(5, adsRemoved = false, justWatchedRewarded = false, nowMs = 200_000L))
        assertTrue(ads.shouldShowInterstitialOnLevelComplete(6, adsRemoved = false, justWatchedRewarded = false, nowMs = 200_000L))
        assertFalse(ads.shouldShowInterstitialOnLevelComplete(9, adsRemoved = true, justWatchedRewarded = false, nowMs = 500_000L))
    }

    @Test
    fun `endless mode generates varied solvable levels across stages and salts`() {
        val salts = listOf(123456L, 987654321L)
        for (salt in salts) {
            for (stage in 1..100) {
                val level = LevelGenerator.generateEndlessLevel(stage, salt)
                val seenCells = HashSet<Cell>()
                for (path in level.paths) {
                    assertTrue("Empty path in endless stage $stage", path.cells.isNotEmpty())
                    for (c in path.cells) {
                        assertTrue("Cell $c out of mask in endless stage $stage", level.isInsideMask(c.x, c.y))
                        assertTrue("Overlapping cell $c in endless stage $stage", seenCells.add(c))
                    }
                }
                var maskCount = 0
                for (y in 0 until level.height) {
                    for (x in 0 until level.width) {
                        if (level.mask[y][x]) maskCount++
                    }
                }
                assertEquals("Mask coverage mismatch in endless stage $stage", maskCount, seenCells.size)
                val solve = LevelSolver.solve(level.paths, level.width, level.height)
                assertTrue("Endless stage $stage is not solvable", solve.isSolvable)
            }
        }
    }
}
