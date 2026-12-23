# Changelog

All notable changes to this project are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [2.0.0] - 2026-12-23

### Added
- **Kotlin Multiplatform.** The kits, consent and rules now live in `commonMain` and run on Android and iOS (arm64 and simulator arm64; the core module also targets x64).
- iOS support through a small Swift bridge (`IosAdsBridge`) over Google Mobile Ads and UMP from Swift Package Manager.
- `admob-lifecycle-kit-compose` module with `AdBanner` for Compose Multiplatform.
- `AdKit.startSdk` to start Mobile Ads from shared code.
- AdKit Playground on iOS: the same Compose UI as Android.
- CI job on macOS that runs the shared tests on the iOS simulator.

### Changed
- **Breaking:** modules are renamed `admob-lifecycle-kit` and `admob-lifecycle-kit-compose`. Android coordinates are now `com.github.ZohaibKhanDev.admob-lifecycle-kit:admob-lifecycle-kit-android`.
- **Breaking:** shared constructors take a unit ID and no `Context`; the context comes from `androidx.startup`. The 1.x Android constructors with a `Context` still work.
- `ConsentKit.canRequestAds()` and `privacyOptionsRequired()` no longer need a `Context` (the old overloads remain on Android).

### Fixed
- Android: app open ads could return `INACTIVE` on return because the check ran before the activity was fully resumed.

## [1.1.0] - 2026-12-23

### Added
- `RewardedKit` and `RewardedInterstitialKit` with exactly-once `Reward` delivery.
- `AppOpenKit`: app open ads on return to the foreground, with `enabled`, `skip` and cooldown.
- `BannerKit.adaptive`: anchored adaptive banners that pause, resume and destroy with the lifecycle.
- `ConsentKit`: Google UMP consent gathering, privacy options and debug EEA geography.
- A cross-format lock so two full-screen ads never show at once.
- `isReady` on every full-screen kit.
- AdKit Playground demo: a polished Compose app that exercises every format with a live outcome log.

### Changed
- **Breaking:** `InterstitialKit.Status` is now the top-level `AdStatus`.
- Expiry is per format: interstitial 55 min, rewarded 1 h, app open 4 h.

## [1.0.0] - 2026-12-23

### Added
- `InterstitialKit`: single-flight preload, 55-minute local expiry, cooldown, duplicate-key protection and exactly-once outcome delivery.
- `Outcome` values: `DISMISSED`, `FAILED`, `INACTIVE`, `COOLDOWN`, `NOT_READY`, `EXPIRED`.
- Quiz Break Jetpack Compose demo that uses Google's test IDs.
- JitPack publishing, GitHub Actions CI, issue templates.

### Changed
- `showOrContinue` after `close()` now continues with `INACTIVE` instead of throwing.
- Demo refreshes stale inventory in `onResume`.
