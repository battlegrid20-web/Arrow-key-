# Arrow Flow — Android (Kotlin + Jetpack Compose + Unity Ads)

## Unity Ads Configuration
- **SDK Dependency**: `com.unity3d.ads:unity-ads:4.18.0` (`gradle/libs.versions.toml` + `app/build.gradle.kts`).
- **Game ID**: `800492935` (`AdsConfig.gameId` in `AdsManager.kt`, `testMode = BuildConfig.UNITY_ADS_TEST_MODE` — `true` in debug, `false` in release).
- **Banner Placement ID**: `BP_Banner_Android`
- **Interstitial Placement ID**: `BP_Interstitial_Android`
- **Rewarded Placement ID**: `BP_Rewarded_Android`

## Where Unity Ads Calls Are Hooked
- `app/src/main/AndroidManifest.xml`: Declares `INTERNET` and `ACCESS_NETWORK_STATE`.
- `app/src/main/java/com/example/ads/AdsManager.kt`: Initializes `UnityAds`, preloads and shows Interstitial (`BP_Interstitial_Android`) and Rewarded (`BP_Rewarded_Android`) placements with null-safety, auto-preload on completion/failure, and frequency/cooldown rules (`minLevelForInterstitial = 4`, every 3rd level, 90s cooldown, every 2nd retry).
- `app/src/main/java/com/example/MainActivity.kt`: Binds foreground `Activity` via `viewModel.attachActivity(this)` for full-screen and banner ads.
- `app/src/main/java/com/example/core/GameViewModel.kt`:
  - Startup / Consent: `init` (when already accepted) and `acceptConsent()` initialize `adsManager`.
  - Interstitial transitions: `handleLevelWon()` and `retryCurrentLevel()`.
  - Rewarded hooks: `watchAdToContinueDrops()`, `watchAdForHint()`, `watchAdDoubleResultCoins()`, `claimDailyFreeBonus()`, and `selectOrUnlockThemeWithAd()`.
- `app/src/main/java/com/example/ui/screens/BootAndHomeScreens.kt`: `BannerAdSlot` mounts a Unity Ads `BannerView` (`UnityBannerSize(320, 50)`) on Home and Gameplay (`GameplayScreen.kt`) with clean `destroy()` on dispose and collapse when **Remove Ads** is purchased.
