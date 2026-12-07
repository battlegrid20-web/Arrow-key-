# Arrow Flow — Android (Kotlin + Jetpack Compose + Unity Ads)

## Unity Ads Live Configuration
- **SDK Dependency**: `com.unity3d.ads:unity-ads:4.13.1` (`gradle/libs.versions.toml` + `app/build.gradle.kts`).
- **Game ID**: `800492935`
- **Live Run Mode**: `AdsConfig.testMode = false` by default.
- **Primary / Bidding Placements**: `BP_Rewarded_Android`, `BP_Interstitial_Android`, `BP_Banner_Android`
- **Automatic Waterfall Fallback Placements**: `Rewarded_Android`, `Interstitial_Android`, `Banner_Android` (automatically used if a `BP_*` placement fails with `adMarkup is missing`, `objectId is missing`, or `INVALID_ARGUMENT` in standalone Unity Ads SDK).
- **Child-Directed / COPPA Compliance**: `AdsConfig.childDirected = true` commits `gdpr.consent`, `privacy.consent`, `privacy.useroveragelimit = false`, and `user.nonbehavioral = true` via `ConsentBridge` prior to `UnityAds.initialize`, and `AndroidManifest.xml` removes `ACCESS_ADSERVICES_*` and `AD_ID` permissions for Google Play Families safety.

## Where Unity Ads Calls Are Hooked
- `app/src/main/java/com/example/ads/AdsManager.kt`: `AdsConfig`, `ConsentBridge`, `AdsManager.initialize`, `loadInterstitial()`, `loadRewarded()`, `showInterstitial()`, `showRewarded()` (reward granted strictly on `UnityAdsShowCompletionState.COMPLETED`), frequency/cooldown rules (`minLevelForInterstitial = 4`, every 3rd level, 90s cooldown, every 2nd retry).
- `app/src/main/java/com/example/MainActivity.kt`: Binds foreground `Activity` via `viewModel.attachActivity(this)` for `UnityAds.show` and `BannerView`.
- `app/src/main/java/com/example/core/GameViewModel.kt`:
  - Startup / Consent: `init` (when already accepted) and `acceptConsent()` initialize `adsManager`.
  - Interstitials: `handleLevelWon()` and `retryCurrentLevel()` invoke `showInterstitial` subject to cooldown and `adsRemoved`.
  - Rewarded: `watchAdToContinueDrops()`, `watchAdForHint()`, `watchAdDoubleResultCoins()`, `claimDailyFreeBonus()`, and `selectOrUnlockThemeWithAd()`.
- `app/src/main/java/com/example/ui/screens/BootAndHomeScreens.kt`: `BannerAdSlot` mounts `BannerView(activity, activeBannerPlacement, UnityBannerSize(320, 50))` on Home and Gameplay (`GameplayScreen.kt`), with `BP_Banner_Android -> Banner_Android` fallback and cleanup on dispose or **Remove Ads**.

## Build & Release Steps for Live Run
1. **Unity Dashboard**: Under Game ID `800492935`, verify **Waterfall** placements (`Rewarded_Android`, `Interstitial_Android`, `Banner_Android`) exist if not using LevelPlay Mediation, confirm **Override client test mode** is OFF for live traffic, and set COPPA/age designation to match child-directed mode.
2. **Legal & Support**: Replace the Privacy Policy, Terms of Service, and support email (`support@arrowflow.example`) in `MainActivity.kt`.
3. **Google Play Console**: Declare "Yes, my app contains ads", publish `app-ads.txt` on your developer domain, complete Data Safety & Families/Age rating questionnaires, and build a signed release AAB (`targetSdk = 36`, `minSdk = 24`).
