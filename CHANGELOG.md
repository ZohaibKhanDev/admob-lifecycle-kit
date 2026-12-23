# Changelog

All notable changes to this project are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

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
