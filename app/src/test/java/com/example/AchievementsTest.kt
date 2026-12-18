package com.example

import com.example.core.AchievementCatalog
import com.example.core.SaveData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AchievementsTest {

    @Test
    fun `newly unlocked achievements trigger on milestones without duplicates`() {
        val fresh = SaveData()
        assertTrue(AchievementCatalog.findNewlyUnlocked(fresh).isEmpty())

        val progressed = SaveData(
            currentLevel = 12,
            bestStars = mapOf(1 to 3, 2 to 3, 3 to 3, 4 to 3, 5 to 3),
            bestCombo = 7,
            flawlessClears = 1,
            sRankClears = 1,
            hardLevelsCleared = 1,
            streakDays = 3,
            unlockedThemes = setOf("cream_classic", "sage_forest", "midnight_ink")
        )
        val newlyUnlocked = AchievementCatalog.findNewlyUnlocked(progressed)
        val ids = newlyUnlocked.map { it.id }.toSet()
        assertTrue("first_flow" in ids)
        assertTrue("flawless_eye" in ids)
        assertTrue("speed_solver" in ids)
        assertTrue("combo_master" in ids)
        assertTrue("hard_conqueror" in ids)
        assertTrue("level_10" in ids)
        assertTrue("star_collector" in ids)
        assertTrue("streak_3" in ids)
        assertTrue("theme_curator" in ids)

        val alreadyRecorded = progressed.copy(unlockedAchievements = ids)
        assertEquals(0, AchievementCatalog.findNewlyUnlocked(alreadyRecorded).size)
    }
}
