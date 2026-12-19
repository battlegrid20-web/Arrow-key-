package com.example

import com.example.core.DailyMissionCatalog
import com.example.core.MissionKind
import com.example.core.SaveData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DailyMissionsTest {

    @Test
    fun forEpochDaySelectsThreeDistinctKinds() {
        for (day in 20400L..20420L) {
            val picked = DailyMissionCatalog.forEpochDay(day)
            assertEquals(3, picked.size)
            assertEquals(3, picked.map { it.kind }.toSet().size)
        }
    }

    @Test
    fun evaluateResetsProgressOnNewEpochDay() {
        val yesterday = 20450L
        val today = 20451L
        val save = SaveData(
            todayEpochDay = yesterday,
            todayCompletedCount = 5,
            missionEpochDay = yesterday,
            dailyFlawlessCount = 2,
            dailyBestCombo = 7,
            dailyEndlessClears = 3,
            dailySpinCount = 2,
            claimedMissionIds = setOf("m_flawless_1", "m_spin_1")
        )

        val statuses = DailyMissionCatalog.evaluate(save, today)
        assertEquals(3, statuses.size)
        statuses.forEach { st ->
            assertEquals(0, st.progress)
            assertFalse(st.isCompleted)
            assertFalse(st.isClaimed)
            assertFalse(st.canClaim)
        }
        assertEquals(0, DailyMissionCatalog.countClaimable(save, today))
    }

    @Test
    fun evaluateMarksCompletedAndClaimedOnSameDay() {
        val day = 20455L
        val picked = DailyMissionCatalog.forEpochDay(day)
        val firstId = picked.first().id

        val save = SaveData(
            todayEpochDay = day,
            todayCompletedCount = 5,
            missionEpochDay = day,
            dailyFlawlessCount = 2,
            dailyBestCombo = 8,
            dailyEndlessClears = 4,
            dailySpinCount = 2,
            claimedMissionIds = setOf(firstId)
        )

        val statuses = DailyMissionCatalog.evaluate(save, day)
        assertTrue(statuses.all { it.isCompleted })
        assertTrue(statuses[0].isClaimed)
        assertFalse(statuses[0].canClaim)
        assertTrue(statuses[1].canClaim)
        assertTrue(statuses[2].canClaim)
        assertEquals(2, DailyMissionCatalog.countClaimable(save, day))
    }

    @Test
    fun clearLevelsAtMostOnePerDay() {
        for (day in 1000L..1050L) {
            val picked = DailyMissionCatalog.forEpochDay(day)
            val clearCount = picked.count { it.kind == MissionKind.CLEAR_LEVELS }
            assertTrue(clearCount <= 1)
        }
    }
}
