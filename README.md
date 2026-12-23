# AdMob Lifecycle Kit

A Kotlin interstitial controller for Android 6.0+ with a Jetpack Compose quiz demo. Keep one controller in a ViewModel so an Activity recreation preserves the cached ad, cooldown and pending result.

## Run Quiz Break

Open the repository root in Android Studio. Set the Gradle JDK to 17 and install Android SDK 36. Select the demo configuration and run on a device with Google Play services. The demo uses Google's Android sample app ID and interstitial test ID.

Choose an answer and tap Finish quiz. When READY, dismiss the test ad to see the result. Repeat within 30 seconds to see COOLDOWN. Try finishing before loading completes or offline to see NOT_READY. Rotate during a round to check the selection. The demo requires an internet connection to fetch ads.

    ./gradlew :kit:testDebugUnitTest :kit:assembleRelease :demo:assembleDebug

The debug APK is in demo/build/outputs/apk/debug. The library AAR is in kit/build/outputs/aar. Prefer the Gradle module for transitive dependencies.

## Integrate

Copy kit into your project and include(":kit") in settings.gradle.kts. Use implementation(project(":kit")) in the app. The root build declares the Android library and Kotlin Android plugins. Use Google Maven and Maven Central. See demo/src/main/AndroidManifest.xml for the application ID metadata. Replace sample IDs for production and handle consent before initializing Mobile Ads or requesting ads. Use test IDs during development.

In your AndroidViewModel, after initializing the SDK and obtaining permission to request ads, call preload on the main thread.

~~~kotlin
val ads = InterstitialKit(application, unitId, cooldownMs = 90_000)
val outcome = MutableStateFlow<Outcome?>(null)

fun finishRound(activity: ComponentActivity, roundId: String) {
    ads.showOrContinue(activity, roundId) { outcome.value = it }
}

override fun onCleared() = ads.close()
~~~

Observe ads.status and outcome from Compose. Invoke finishRound from a user action at a natural break. Give each new round a unique stable ID. Keep the callback limited to retained state so it never holds an old Activity or navigation controller. Consume the result in the current UI. Call close when the owner is permanently cleared or consent is withdrawn. Create a new instance if consent returns.

## Behavior

- All controller methods run on the main thread. Loading is single-flight. Pass a trailing lambda to construct a custom AdRequest.
- Ads expire locally after 55 minutes. Call preload on resume to refresh stale inventory. Retry failed loads explicitly or at the next active break.
- An inactive host, cooldown, expired ad or missing inventory continues immediately. Dismissal starts the cooldown. A show failure continues without starting the cooldown.
- While showing, further requests are ignored. Consecutive duplicate keys are ignored even after a skip. Each accepted break completes once on skip or terminal SDK callback. Closing cancels pending delivery. Process death resets in-memory state.
- Unit tests cover the decision logic. Device checks require a real SDK session.

MIT © Muhammad Zohaib Imtiaz
