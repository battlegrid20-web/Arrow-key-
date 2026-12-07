# Arrow Flow — Android (Kotlin + Jetpack Compose + Google Mobile Ads)

## Google Mobile Ads (AdMob) Configuration
- **SDK Dependency**: `com.google.android.gms:play-services-ads:25.5.0` (`gradle/libs.versions.toml` + `app/build.gradle.kts`).
- **App ID**: `ca-app-pub-9273232147125452~1938855780` (`AndroidManifest.xml` `com.google.android.gms.ads.APPLICATION_ID` + `AdsConfig.appId`).
- **Banner Ad Unit ID**: `ca-app-pub-9273232147125452/4784510973`
- **Interstitial Ad Unit ID**: `ca-app-pub-9273232147125452/1827175142`
- **Rewarded Interstitial Ad Unit ID**: `ca-app-pub-9273232147125452/4401367596`

## Where AdMob Calls Are Hooked
- `app/src/main/AndroidManifest.xml`: Declares `com.google.android.gms.ads.APPLICATION_ID` and `INTERNET` / `ACCESS_NETWORK_STATE`.
- `app/src/main/java/com/example/ads/AdsManager.kt`: Initializes `MobileAds`, preloads and shows `InterstitialAd` and `RewardedInterstitialAd` with null-safety, `FullScreenContentCallback` auto-preload on dismiss/fail, and frequency/cooldown rules (`minLevelForInterstitial = 4`, every 3rd level, 90s cooldown, every 2nd retry).
- `app/src/main/java/com/example/MainActivity.kt`: Binds foreground `Activity` via `viewModel.attachActivity(this)` for full-screen and banner ads.
- `app/src/main/java/com/example/core/GameViewModel.kt`:
  - Startup / Consent: `init` (when already accepted) and `acceptConsent()` initialize `adsManager`.
  - Interstitial transitions: `handleLevelWon()` and `retryCurrentLevel()`.
  - Rewarded Interstitial hooks: `watchAdToContinueDrops()`, `watchAdForHint()`, `watchAdDoubleResultCoins()`, `claimDailyFreeBonus()`, and `selectOrUnlockThemeWithAd()`.
- `app/src/main/java/com/example/ui/screens/BootAndHomeScreens.kt`: `BannerAdSlot` mounts an AdMob `AdView` (`AdSize.BANNER`) on Home and Gameplay (`GameplayScreen.kt`) with lifecycle pause/resume/destroy handling and clean collapse when **Remove Ads** is purchased.
