package com.example

import com.example.ads.AdsConfig
import com.example.ads.AdsManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AdsManagerTest {

    @Test
    fun `default configuration matches requested unity ads credentials with test mode disabled`() {
        val config = AdsConfig()
        assertEquals("800492935", config.gameId)
        assertEquals("BP_Banner_Android", config.bannerPlacementId)
        assertEquals("BP_Interstitial_Android", config.interstitialPlacementId)
        assertEquals("BP_Rewarded_Android", config.rewardedPlacementId)
        assertFalse("Unity Ads testMode must be disabled for live ads", BuildConfig.UNITY_ADS_TEST_MODE)
        assertFalse("AdsConfig must default to live mode (testMode = false)", config.testMode)
    }

    @Test
    fun `consent is required before initializing unity ads`() {
        val ads = AdsManager(AdsConfig(testMode = true))
        ads.initialize(consentAccepted = false)
        assertFalse(ads.initialized)
        assertFalse(ads.isInterstitialReady)
        assertFalse(ads.isRewardedReady)

        ads.initialize(consentAccepted = true)
        assertTrue(ads.initialized)
        assertTrue(ads.isInterstitialReady)
        assertTrue(ads.isRewardedReady)
    }

    @Test
    fun `showInterstitial skips cleanly when adsRemoved or uninitialized and invokes onClosed once`() {
        val uninitAds = AdsManager(AdsConfig(testMode = true))
        var closedCount = 0
        uninitAds.showInterstitial(adsRemoved = false) { closedCount++ }
        assertEquals(1, closedCount)

        val ads = AdsManager(AdsConfig(testMode = true))
        ads.initialize(consentAccepted = true)
        var removedClosedCount = 0
        ads.showInterstitial(adsRemoved = true) { removedClosedCount++ }
        assertEquals(1, removedClosedCount)
    }

    @Test
    fun `showRewardedInterstitial never grants reward when uninitialized or activity missing`() {
        val ads = AdsManager(AdsConfig(testMode = true))
        var rewarded = 0
        var unavailable = 0

        ads.showRewardedInterstitial(
            placementLabel = "Test",
            onRewarded = { rewarded++ },
            onUnavailable = { unavailable++ }
        )
        assertEquals(0, rewarded)
        assertEquals(1, unavailable)

        ads.initialize(consentAccepted = true)
        // No foreground Activity attached -> must safely report unavailable and never grant reward
        ads.showRewardedInterstitial(
            placementLabel = "Test",
            onRewarded = { rewarded++ },
            onUnavailable = { unavailable++ }
        )
        assertEquals(0, rewarded)
        assertEquals(2, unavailable)
    }

    @Test
    fun `release cancels retries clears readiness and blocks further ad calls`() {
        val ads = AdsManager(AdsConfig(testMode = true))
        ads.initialize(consentAccepted = true)
        assertTrue(ads.isInterstitialReady)

        ads.release()
        assertFalse(ads.isInterstitialReady)
        assertFalse(ads.isRewardedReady)

        var closed = 0
        ads.showInterstitial(adsRemoved = false) { closed++ }
        assertEquals(1, closed)
    }
}
