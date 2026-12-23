# AdMob Lifecycle Kit

[![CI](https://github.com/ZohaibKhanDev/admob-lifecycle-kit/actions/workflows/ci.yml/badge.svg)](https://github.com/ZohaibKhanDev/admob-lifecycle-kit/actions/workflows/ci.yml)
[![JitPack](https://jitpack.io/v/ZohaibKhanDev/admob-lifecycle-kit.svg)](https://jitpack.io/#ZohaibKhanDev/admob-lifecycle-kit)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
![minSdk](https://img.shields.io/badge/minSdk-23-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-2.4-7F52FF?logo=kotlin&logoColor=white)
![Platforms](https://img.shields.io/badge/platforms-Android%20%7C%20iOS-lightgrey)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FFDD00?logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/khubaibkhan)

Lifecycle-safe **AdMob** for **Kotlin Multiplatform**: Android and iOS from one shared Kotlin API. Interstitial, rewarded, rewarded interstitial, app open and adaptive banner ads, plus GDPR consent. Keep the kits in shared state and they handle preloading, expiry, cooldowns, double taps, rotation and exactly-once results. Your screens never leak and your flow always continues.

```kotlin
interstitial.showOrContinue(host, "level-3") { outcome -> goToNextLevel() }
```

`host` is a `ComponentActivity` on Android and a `UIViewController` on iOS.

<p align="center">
  <img src="docs/home.png" width="230" alt="Playground on Android">
  <img src="docs/ios.png" width="230" alt="Playground on iOS">
  <img src="docs/bonus.png" width="230" alt="Rewarded interstitial intro">
</p>

## Modules

| Module | What it is | Targets |
|---|---|---|
| `admob-lifecycle-kit` | The kits, consent and the shared rules | Android, iOS |
| `admob-lifecycle-kit-compose` | `AdBanner` for Compose Multiplatform | Android, iOS |
| `demo-shared`, `demo`, `iosApp` | AdKit Playground, one Compose UI on both platforms | Android, iOS |

## Formats

| Kit | Use it for | Defaults |
|---|---|---|
| `InterstitialKit` | Natural breaks such as finishing a level | 90 s cooldown, 55 min expiry |
| `RewardedKit` | Opt-in rewards ("watch for +10 coins") | No cooldown, 1 h expiry |
| `RewardedInterstitialKit` | Rewards at transitions, after an opt-out intro | 90 s cooldown, 1 h expiry |
| `AppOpenKit` | Returning to the app from the background | 60 s cooldown, 4 h expiry |
| `AdBanner` / `BannerKit` | Anchored adaptive banners that follow the lifecycle | — |
| `ConsentKit` | Google UMP consent (GDPR, US states) and privacy options | — |

## Why

Ad code is usually copied between projects and gets the same edge cases wrong:

| Problem | What the kit does |
|---|---|
| Ad shown twice on a double tap | Duplicate keys and in-flight requests are ignored |
| Ads shown too often | Configurable cooldown that starts on dismissal |
| Stale ads served | Ads expire locally before AdMob's limits |
| Two full-screen ads at once (app open over an interstitial) | A shared lock lets only one full-screen ad show |
| Rotation loses the cached ad or the pending result | State lives in the ViewModel, not the Activity |
| Activity leaked in a callback | Callbacks receive only an `Outcome` or `Reward` |
| The game stalls when no ad is ready | Every break continues immediately with a reason |
| Banner keeps running in the background | `BannerKit` pauses, resumes and destroys with the lifecycle |

## Installation

### Android (JitPack)

Add JitPack to `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        maven("https://jitpack.io")
    }
}
```

Add the dependencies:

```kotlin
dependencies {
    implementation("com.github.ZohaibKhanDev.admob-lifecycle-kit:admob-lifecycle-kit-android:2.0.0")
    // Optional, for the Compose AdBanner:
    implementation("com.github.ZohaibKhanDev.admob-lifecycle-kit:admob-lifecycle-kit-compose-android:2.0.0")
}
```

Add your AdMob application ID to the manifest (see [demo/src/main/AndroidManifest.xml](demo/src/main/AndroidManifest.xml)):

```xml
<meta-data
    android:name="com.google.android.gms.ads.APPLICATION_ID"
    android:value="ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy"/>
```

### Kotlin Multiplatform (Android + iOS)

JitPack builds on Linux, so it can't build the iOS parts. For a KMP project, add the modules as source:

1. Copy `kit` (and `kit-compose` if you use Compose) into your project.
2. In `settings.gradle.kts`:
   ```kotlin
   include(":admob-lifecycle-kit", ":admob-lifecycle-kit-compose")
   project(":admob-lifecycle-kit").projectDir = file("kit")
   project(":admob-lifecycle-kit-compose").projectDir = file("kit-compose")
   ```
3. In your shared module, depend on them from `commonMain` and export them to your iOS framework, as in [demo-shared/build.gradle.kts](demo-shared/build.gradle.kts).

Or run `./gradlew publishToMavenLocal` on a Mac and use `mavenLocal()`.

### iOS setup

The kit talks to Google's iOS SDKs through a small Swift bridge, so there is no CocoaPods or cinterop setup.

1. In Xcode, add the Swift packages [GoogleMobileAds](https://github.com/googleads/swift-package-manager-google-mobile-ads) and [GoogleUserMessagingPlatform](https://github.com/googleads/swift-package-manager-google-user-messaging-platform).
2. Copy [GoogleMobileAdsBridge.swift](iosApp/iosApp/GoogleMobileAdsBridge.swift) into your app and change `import DemoShared` to your framework's name.
3. Install it once at launch, before creating any kit:
   ```swift
   @main
   struct iOSApp: App {
       init() { IosAdKit.shared.install(bridge: GoogleMobileAdsBridge()) }
       // …
   }
   ```
4. Add `GADApplicationIdentifier` and `SKAdNetworkItems` to `Info.plist` (see [iosApp/project.yml](iosApp/project.yml)).

## Usage

The same code runs on both platforms. Put it in `commonMain`.

### 1. Consent, then the SDK

Gather consent on every launch. Start Mobile Ads only when ads may be requested.

```kotlin
@Composable
fun App() {
    val host = currentAdHost()   // LocalActivity on Android, LocalUIViewController on iOS
    LaunchedEffect(Unit) {
        if (ConsentKit.canRequestAds()) ads.start()
        ConsentKit.gather(host, debugEea = isDebug) { result ->
            if (result.canRequestAds) ads.start()
        }
    }
}
```

Show a privacy options entry point when it's required:

```kotlin
if (ConsentKit.privacyOptionsRequired()) {
    IconButton(onClick = { ConsentKit.showPrivacyOptions(host) }) { /* … */ }
}
```

### 2. Full-screen ads

```kotlin
class Ads {
    val interstitial = InterstitialKit(INTERSTITIAL_ID, cooldownMs = 90_000)
    val rewarded = RewardedKit(REWARDED_ID)
    val appOpen = AppOpenKit(APP_OPEN_ID, cooldownMs = 60_000) { outcome -> log(outcome) }
    var coins by mutableIntStateOf(0)

    fun start() = AdKit.startSdk {
        interstitial.preload()
        rewarded.preload()
        appOpen.start()
    }

    fun finishLevel(host: AdHost, level: Int) =
        interstitial.showOrContinue(host, "level-$level") { outcome -> /* next level */ }

    fun watchForCoins(host: AdHost, id: String) =
        rewarded.showOrContinue(host, "reward-$id",
            onReward = { reward -> coins += reward.amount }
        ) { outcome -> /* back to the shop */ }

    fun close() {
        interstitial.close()
        rewarded.close()
        appOpen.close()
    }
}
```

`RewardedInterstitialKit` works like `RewardedKit`. AdMob requires an intro screen that lets the user opt out before you call `showOrContinue`; the demo shows a 3-second countdown dialog with **No thanks**.

Refresh stale ads when the screen comes back, and observe status from Compose:

```kotlin
interstitial.preload()   // safe to call often: it does nothing while loading or ready

val status by ads.interstitial.status.collectAsState()   // IDLE, LOADING, READY, SHOWING…
```

### 3. App open ads

Create one `AppOpenKit` for the whole app and call `start()` after consent and SDK start. It shows when the user returns from the background. Set `appOpen.enabled = false` during purchases or sign-in, and use `appOpen.skip = { host -> … }` for screens such as a splash screen. It never shows over another full-screen ad from the kit.

### 4. Banners

```kotlin
Scaffold(bottomBar = { AdBanner(BANNER_ID, onStatus = { status -> /* … */ }) }) { … }
```

`AdBanner` sizes itself as an anchored adaptive banner and follows the lifecycle. On Android without Compose, use `BannerKit.adaptive(context, lifecycleOwner, unitId)`.

### Android-only extras

The 1.x constructors still work on Android and take a `Context` plus an optional `AdRequest` builder:

```kotlin
InterstitialKit(app, unitId) {
    AdRequest.Builder().setContentUrl("https://example.com/quiz").build()
}
```

## Outcomes

| `Outcome` | Meaning | Cooldown starts |
|---|---|---|
| `DISMISSED` | The ad was shown and closed | Yes |
| `FAILED` | The SDK could not show the ad | No |
| `INACTIVE` | The screen wasn't active, another full-screen ad was showing, or the kit was closed | No |
| `COOLDOWN` | Too soon after the last ad | No |
| `NOT_READY` | No ad loaded yet (loading, offline or failed) | No |
| `EXPIRED` | The cached ad was too old | No |

`AdStatus` values: `IDLE`, `LOADING`, `READY`, `SHOWING`, `LOAD_FAILED`, `CLOSED`.

## Behavior

- Call every method on the main thread. Loading is single-flight.
- On iOS, install the Swift bridge before creating a kit; the kit throws a clear error if you forget.
- While an ad is showing, further requests are ignored. The same key twice in a row is ignored, even after a skip, so give each break a unique, stable ID.
- Each accepted break completes exactly once. Rewards arrive through `onReward` before the outcome.
- `close()` cancels pending delivery; create a new instance if consent returns.
- After a skip or a finished ad, the kit preloads the next one. Retry `LOAD_FAILED` with `preload()`.
- State is in memory only and resets on process death.

## Demo: AdKit Playground

One Compose Multiplatform UI ([demo-shared](demo-shared/src/commonMain/kotlin/dev/zohaib/demo)) running on both platforms. It uses Google's sample app IDs and test ad units, and forces the EEA consent form.

- **Android:** open the project in Android Studio (JDK 17, Android SDK 36) and run `demo`, on a device or emulator with Google Play services.
- **iOS:** open `iosApp/iosApp.xcodeproj` in Xcode and run it on a simulator. The first build compiles the Kotlin framework, which takes a few minutes.

Then:

1. Accept the consent form. The SDK starts and every card turns `READY`.
2. **Finish level** shows an interstitial. Tap it again within 30 seconds to see `COOLDOWN`.
3. **Watch ad for +10 coins** shows a rewarded ad and updates the wallet.
4. **Play bonus round** shows the opt-out intro, then a rewarded interstitial (+25 coins).
5. Leave the app and come back for an app open ad. Do it again within 15 seconds to see `COOLDOWN`.
6. The adaptive banner sits at the bottom; the live log records every outcome.

Build and test from the command line:

```bash
./gradlew :admob-lifecycle-kit:allTests :demo:assembleDebug
```

## Production checklist

- Replace the sample app IDs and unit IDs with your own, on both platforms. Use test IDs during development.
- Gather consent before initializing Mobile Ads or requesting ads, and offer privacy options when required.
- Show interstitials only at natural breaks after a user action, per the [AdMob policies](https://support.google.com/admob/answer/6066980).

## Contributing

Pull requests are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md) and the [CHANGELOG](CHANGELOG.md).

## Support

If this kit saves you time, you can buy me a coffee:

<a href="https://buymeacoffee.com/khubaibkhan"><img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" alt="Buy Me a Coffee" height="48"></a>

## License

[MIT](LICENSE) © Muhammad Zohaib Imtiaz
