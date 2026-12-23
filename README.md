# AdMob Lifecycle Kit

[![CI](https://github.com/ZohaibKhanDev/admob-lifecycle-kit/actions/workflows/ci.yml/badge.svg)](https://github.com/ZohaibKhanDev/admob-lifecycle-kit/actions/workflows/ci.yml)
[![JitPack](https://jitpack.io/v/ZohaibKhanDev/admob-lifecycle-kit.svg)](https://jitpack.io/#ZohaibKhanDev/admob-lifecycle-kit)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
![minSdk](https://img.shields.io/badge/minSdk-23-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FFDD00?logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/khubaibkhan)

Lifecycle-safe **AdMob** for Android 6.0+: interstitial, rewarded, rewarded interstitial, app open and adaptive banner ads, plus GDPR consent, behind one small, consistent API. Keep the kits in a ViewModel and they handle preloading, expiry, cooldowns, double taps, rotation and exactly-once results. Your screens never leak and your flow always continues.

```kotlin
interstitial.showOrContinue(activity, "level-3") { outcome -> goToNextLevel() }
```

<p align="center">
  <img src="docs/home.png" width="230" alt="Playground home">
  <img src="docs/bonus.png" width="230" alt="Rewarded interstitial intro">
  <img src="docs/log.png" width="230" alt="Live outcome log">
</p>

## Formats

| Kit | Use it for | Defaults |
|---|---|---|
| `InterstitialKit` | Natural breaks such as finishing a level | 90 s cooldown, 55 min expiry |
| `RewardedKit` | Opt-in rewards ("watch for +10 coins") | No cooldown, 1 h expiry |
| `RewardedInterstitialKit` | Rewards at transitions, after an opt-out intro | 90 s cooldown, 1 h expiry |
| `AppOpenKit` | Returning to the app from the background | 60 s cooldown, 4 h expiry |
| `BannerKit` | Anchored adaptive banners that follow the lifecycle | — |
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

Add the dependency to your app module:

```kotlin
dependencies {
    implementation("com.github.ZohaibKhanDev:admob-lifecycle-kit:1.1.0")
}
```

Add your AdMob application ID to the manifest (see [demo/src/main/AndroidManifest.xml](demo/src/main/AndroidManifest.xml)):

```xml
<meta-data
    android:name="com.google.android.gms.ads.APPLICATION_ID"
    android:value="ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy"/>
```

Prefer source? Copy the `kit` folder, add `include(":kit")` to `settings.gradle.kts` and use `implementation(project(":kit"))`.

## Usage

### 1. Consent, then the SDK

Gather consent from your first Activity on every launch. Initialize Mobile Ads only when ads may be requested.

```kotlin
override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    if (ConsentKit.canRequestAds(this)) viewModel.startAds()
    ConsentKit.gather(this, debugEea = BuildConfig.DEBUG) { result ->
        if (result.canRequestAds) viewModel.startAds()
    }
}
```

Show a privacy options entry point when it's required:

```kotlin
if (ConsentKit.privacyOptionsRequired(context)) {
    IconButton(onClick = { ConsentKit.showPrivacyOptions(activity) }) { /* … */ }
}
```

### 2. Full-screen ads in a ViewModel

```kotlin
class GameViewModel(app: Application) : AndroidViewModel(app) {
    val interstitial = InterstitialKit(app, INTERSTITIAL_ID, cooldownMs = 90_000)
    val rewarded = RewardedKit(app, REWARDED_ID)
    var coins by mutableIntStateOf(0)

    fun startAds() = viewModelScope.launch(Dispatchers.IO) {
        MobileAds.initialize(getApplication()) {
            viewModelScope.launch {
                interstitial.preload()
                rewarded.preload()
            }
        }
    }

    fun finishLevel(activity: ComponentActivity, level: Int) =
        interstitial.showOrContinue(activity, "level-$level") { outcome -> /* next level */ }

    fun watchForCoins(activity: ComponentActivity) =
        rewarded.showOrContinue(activity, "reward-${UUID.randomUUID()}",
            onReward = { reward -> coins += reward.amount }
        ) { outcome -> /* back to the shop */ }

    override fun onCleared() {
        interstitial.close()
        rewarded.close()
    }
}
```

`RewardedInterstitialKit` works like `RewardedKit`. AdMob requires an intro screen that lets the user opt out before you call `showOrContinue`; the demo shows a 3-second countdown dialog with **No thanks**.

Refresh stale inventory when the screen comes back, and observe status from Compose:

```kotlin
override fun onResume() {
    super.onResume()
    viewModel.interstitial.preload()
}

val status by viewModel.interstitial.status.collectAsState()   // IDLE, LOADING, READY, SHOWING…
```

### 3. App open ads

Create one in your `Application` and start it after consent and SDK init:

```kotlin
class App : Application() {
    lateinit var appOpen: AppOpenKit

    override fun onCreate() {
        super.onCreate()
        appOpen = AppOpenKit(this, APP_OPEN_ID, cooldownMs = 60_000) { outcome -> log(outcome) }
        appOpen.skip = { activity -> activity is SplashActivity }
    }
}

// after MobileAds.initialize:
app.appOpen.start()
```

Set `appOpen.enabled = false` during purchases or sign-in. It never shows over another full-screen ad from the kit.

### 4. Banners

```kotlin
@Composable
fun BannerSlot() {
    val owner = LocalLifecycleOwner.current
    AndroidView(factory = { context ->
        BannerKit.adaptive(context, owner, BANNER_ID, onStatus = { status -> /* … */ })
    })
}
```

### Custom requests

Every kit takes an optional trailing lambda that builds the `AdRequest`:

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
- While an ad is showing, further requests are ignored. The same key twice in a row is ignored, even after a skip, so give each break a unique, stable ID.
- Each accepted break completes exactly once. Rewards arrive through `onReward` before the outcome.
- `close()` cancels pending delivery; create a new instance if consent returns.
- After a skip or a finished ad, the kit preloads the next one. Retry `LOAD_FAILED` with `preload()`.
- State is in memory only and resets on process death.

## Demo: AdKit Playground

Open the project in Android Studio with JDK 17 and Android SDK 36, then run `demo` on a device or emulator with Google Play services. It uses Google's sample app ID and test ad units, and forces the EEA consent form in debug builds.

1. Accept the consent form. The SDK starts and every card turns `READY`.
2. **Finish level** shows an interstitial. Tap it again within 30 seconds to see `COOLDOWN`.
3. **Watch ad for +10 coins** shows a rewarded ad and updates the wallet.
4. **Play bonus round** shows the opt-out intro, then a rewarded interstitial (+25 coins).
5. Leave the app and come back for an app open ad. Do it again within 15 seconds to see `COOLDOWN`.
6. The adaptive banner sits at the bottom; the live log records every outcome.

Build from the command line:

```bash
./gradlew :kit:testDebugUnitTest :kit:assembleRelease :demo:assembleDebug
```

## Production checklist

- Replace the sample app ID and unit IDs with your own. Use test IDs during development.
- Gather consent before initializing Mobile Ads or requesting ads, and offer privacy options when required.
- Show interstitials only at natural breaks after a user action, per the [AdMob policies](https://support.google.com/admob/answer/6066980).

## Contributing

Pull requests are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md) and the [CHANGELOG](CHANGELOG.md).

## Support

If this kit saves you time, you can buy me a coffee:

<a href="https://buymeacoffee.com/khubaibkhan"><img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" alt="Buy Me a Coffee" height="48"></a>

## License

[MIT](LICENSE) © Muhammad Zohaib Imtiaz
