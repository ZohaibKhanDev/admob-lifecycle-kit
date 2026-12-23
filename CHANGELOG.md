# Changelog

All notable changes to this project are documented here. The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/) and the project uses [Semantic Versioning](https://semver.org/).

## [1.0.0] - 2026-12-23

### Added
- `InterstitialKit`: single-flight preload, 55-minute local expiry, cooldown, duplicate-key protection and exactly-once outcome delivery.
- `Outcome` values: `DISMISSED`, `FAILED`, `INACTIVE`, `COOLDOWN`, `NOT_READY`, `EXPIRED`.
- Quiz Break Jetpack Compose demo that uses Google's test IDs.
- JitPack publishing, GitHub Actions CI, issue templates.

### Changed
- `showOrContinue` after `close()` now continues with `INACTIVE` instead of throwing.
- Demo refreshes stale inventory in `onResume`.
