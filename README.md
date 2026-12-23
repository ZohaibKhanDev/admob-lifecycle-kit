# AdMob Lifecycle Kit

[![CI](https://github.com/ZohaibKhanDev/admob-lifecycle-kit/actions/workflows/ci.yml/badge.svg)](https://github.com/ZohaibKhanDev/admob-lifecycle-kit/actions/workflows/ci.yml)
[![JitPack](https://jitpack.io/v/ZohaibKhanDev/admob-lifecycle-kit.svg)](https://jitpack.io/#ZohaibKhanDev/admob-lifecycle-kit)
[![License: MIT](https://img.shields.io/badge/License-MIT-green.svg)](LICENSE)
![minSdk](https://img.shields.io/badge/minSdk-23-blue)
![Kotlin](https://img.shields.io/badge/Kotlin-2.2-7F52FF?logo=kotlin&logoColor=white)
[![Buy Me a Coffee](https://img.shields.io/badge/Buy%20Me%20a%20Coffee-FFDD00?logo=buymeacoffee&logoColor=black)](https://buymeacoffee.com/khubaibkhan)

A small, lifecycle-safe controller for **AdMob interstitial ads** on Android 6.0+. Keep one instance in a ViewModel and it handles preloading, expiry, cooldowns, duplicate taps, Activity recreation and exactly-once results. Your screen never leaks and your flow always continues.

```kotlin
ads.showOrContinue(activity, "round-42") { outcome -> showResult(outcome) }
```

## Why

Most interstitial code is copied between projects and gets the same edge cases wrong:

| Problem | What the kit does |
|---|---|
| Ad shown twice on a double tap | Duplicate keys and in-flight requests are ignored |
| Ad shown too often | Configurable cooldown that starts on dismissal |
| Stale ads served | Ads expire locally after 55 minutes |
| Rotation loses the cached ad or the pending result | State lives in the ViewModel, not the Activity |
| Activity leaked in a callback | The callback receives only an `Outcome`; nothing holds the Activity |
| The game stalls when no ad is ready | Every break continues immediately with a reason |

## Installation

### JitPack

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

Then add the dependency to your app module:

```kotlin
dependencies {
    implementation("com.github.ZohaibKhanDev:admob-lifecycle-kit:1.0.0")
}
```

### Source module

Copy the `kit` folder into your project, add `include(":kit")` to `settings.gradle.kts`, and use `implementation(project(":kit"))`.

### Manifest

Add your AdMob application ID (see [demo/src/main/AndroidManifest.xml](demo/src/main/AndroidManifest.xml)):

```xml
<meta-data
    android:name="com.google.android.gms.ads.APPLICATION_ID"
    android:value="ca-app-pub-xxxxxxxxxxxxxxxx~yyyyyyyyyy"/>
```

## Usage

Handle user consent (for example with Google's UMP SDK) and initialize Mobile Ads first. Then create the kit in an `AndroidViewModel` and call `preload()` on the main thread.

```kotlin
class GameViewModel(app: Application) : AndroidViewModel(app) {
    val ads = InterstitialKit(app, unitId = "ca-app-pub-.../...", cooldownMs = 90_000)
    val outcome = MutableStateFlow<Outcome?>(null)

    fun onSdkReady() = ads.preload()

    fun finishRound(activity: ComponentActivity, roundId: String) {
        ads.showOrContinue(activity, roundId) { outcome.value = it }
    }

    override fun onCleared() = ads.close()
}
```

Refresh stale inventory when the screen comes back:

```kotlin
override fun onResume() {
    super.onResume()
    viewModel.ads.preload()
}
```

Observe the loading state from Compose:

```kotlin
val status by viewModel.ads.status.collectAsState()
```

Need targeting or extras? Pass a custom request:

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
| `INACTIVE` | The Activity wasn't resumed, or the kit was closed | No |
| `COOLDOWN` | Too soon after the last ad | No |
| `NOT_READY` | No ad loaded yet (loading, offline or failed) | No |
| `EXPIRED` | The cached ad was older than 55 minutes | No |

`Status` values: `IDLE`, `LOADING`, `READY`, `SHOWING`, `LOAD_FAILED`, `CLOSED`.

## Behavior

- Call every method on the main thread. Loading is single-flight.
- While an ad is showing, further requests are ignored. The same key twice in a row is ignored, even after a skip, so give each break a unique, stable ID.
- Each accepted break completes exactly once. `close()` cancels pending delivery; create a new instance if consent returns.
- After a skip or a finished ad, the kit preloads the next one automatically. Retry `LOAD_FAILED` with `preload()`.
- State is in memory only and resets on process death.

## Demo: Quiz Break

Open the project in Android Studio with JDK 17 and Android SDK 36, then run the `demo` configuration on a device or emulator with Google Play services. It uses Google's sample app ID and test interstitial unit.

1. Pick an answer and tap **Finish quiz**. When the status is `READY`, a test ad appears. Close it to see `DISMISSED`.
2. Tap **Try again** and finish within 30 seconds to see `COOLDOWN`.
3. Finish before loading completes, or offline, to see `NOT_READY`.

Build from the command line:

```bash
./gradlew :kit:testDebugUnitTest :kit:assembleRelease :demo:assembleDebug
```

The APK is in `demo/build/outputs/apk/debug`, the AAR in `kit/build/outputs/aar`.

## Production checklist

- Replace the sample app ID and unit ID with your own. Use test IDs during development.
- Get consent before initializing Mobile Ads or requesting ads.
- Show interstitials only at natural breaks after a user action, per the [AdMob policies](https://support.google.com/admob/answer/6066980).

## Contributing

Pull requests are welcome. See [CONTRIBUTING.md](CONTRIBUTING.md) and the [CHANGELOG](CHANGELOG.md).

## Support

If this kit saves you time, you can buy me a coffee:

<a href="https://buymeacoffee.com/khubaibkhan"><img src="https://cdn.buymeacoffee.com/buttons/v2/default-yellow.png" alt="Buy Me a Coffee" height="48"></a>

## License

[MIT](LICENSE) © Muhammad Zohaib Imtiaz
