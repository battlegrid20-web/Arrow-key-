package com.example

import com.example.core.SmileySpinCatalog
import com.example.core.SpinRewardType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class SmileySpinTest {

    @Test
    fun `catalog has 8 valid weighted slices with positive rewards`() {
        val slices = SmileySpinCatalog.slices
        assertEquals(8, slices.size)
        slices.forEachIndexed { idx, slice ->
            assertEquals(idx, slice.index)
            assertTrue(slice.amount > 0)
            assertTrue(slice.weight > 0)
            assertTrue(slice.titleEn.isNotBlank())
            assertTrue(slice.titleHi.isNotBlank())
        }
        assertTrue(slices.any { it.rewardType == SpinRewardType.HINTS })
        assertTrue(slices.any { it.rewardType == SpinRewardType.COINS && it.amount >= 250 })
    }

    @Test
    fun `targetWheelRotation aligns selected slice center under top pointer`() {
        val sweep = 360f / SmileySpinCatalog.slices.size
        var currentAngle = 123.5f
        for (sliceIdx in SmileySpinCatalog.slices.indices) {
            val finalAngle = SmileySpinCatalog.targetWheelRotation(
                currentDegrees = currentAngle,
                sliceIndex = sliceIdx,
                extraTurns = 6,
                jitterFraction = 0f
            )
            assertTrue(finalAngle > currentAngle + 6f * 360f - 0.01f)
            // Center of sliceIdx at rotation=0 is (sliceIdx * sweep + sweep / 2 - 90).
            // Rotating clockwise by finalAngle places it at -90 (mod 360).
            val finalPosMod = (((sliceIdx * sweep + sweep / 2f - 90f + finalAngle) % 360f) + 360f) % 360f
            assertEquals("Slice $sliceIdx alignment failed", 270f, finalPosMod, 0.05f)
            currentAngle = finalAngle
        }
    }

    @Test
    fun `weighted sampling hits multiple reward types`() {
        val rng = Random(42)
        val seenIds = HashSet<String>()
        repeat(400) {
            seenIds.add(SmileySpinCatalog.pickSlice(rng).id)
        }
        assertTrue(seenIds.size >= 6)
    }
}
