package com.example

import com.example.core.EconomyConfig
import com.example.core.GameplayUiState
import com.example.core.SaveData
import com.example.board.LevelData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeedRushTest {

    @Test
    fun speedRushConstantsAndSaveDefaultsAreValid() {
        assertEquals(60, EconomyConfig.SPEED_RUSH_START_SECONDS)
        assertEquals(10, EconomyConfig.SPEED_RUSH_BOARD_BONUS_SECONDS)
        assertEquals(20, EconomyConfig.SPEED_RUSH_AD_EXTRA_SECONDS)
        assertTrue(EconomyConfig.COINS_PER_RUSH_BOARD > 0)

        val save = SaveData()
        assertEquals(0, save.bestRushCleared)
        assertEquals(0, save.bestRushScore)
    }

    @Test
    fun gameplayUiStateInitializesSpeedRushDefaultsCleanly() {
        val state = GameplayUiState(
            level = LevelData(
                levelNumber = 1,
                width = 4,
                height = 4,
                mask = Array(4) { BooleanArray(4) { true } },
                paths = emptyList(),
                drops = 3,
                isHard = false,
                shapeName = "Square",
                solutionOrder = emptyList(),
                longestChain = 0
            ),
            remainingPaths = emptyList(),
            dropsRemaining = 3,
            maxDrops = 3,
            isSpeedRush = true
        )
        assertTrue(state.isSpeedRush)
        assertEquals(60, state.rushSecondsLeft)
        assertEquals(0, state.rushBoardsCleared)
        assertEquals(0, state.rushScore)
        assertFalse(state.rushExpired)
        assertFalse(state.rushSecondChanceUsed)
    }
}
