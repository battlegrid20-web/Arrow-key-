package com.example

import com.example.core.AgeMode
import com.example.core.EconomyConfig
import com.example.core.SaveData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class AgeModesTest {

    @Test
    fun ageModeResolvesExpectedValuesAndDefaultsToStandard() {
        assertEquals(AgeMode.KIDS, AgeMode.fromId("kids"))
        assertEquals(AgeMode.MASTER, AgeMode.fromId("master"))
        assertEquals(AgeMode.STANDARD, AgeMode.fromId("standard"))
        assertEquals(AgeMode.STANDARD, AgeMode.fromId("unknown"))
        assertEquals(AgeMode.STANDARD, AgeMode.fromId(null))
    }

    @Test
    fun saveDataDefaultsHaveLocalUndoAndLiveAdsEnabled() {
        val save = SaveData()
        assertEquals(3, save.undosRemaining)
        assertEquals(AgeMode.STANDARD.id, save.ageMode)
        assertFalse(save.adsRemoved)
        assertEquals(3, EconomyConfig.UNDO_PACK_SIZE)
    }
}
