# Contributing

Thanks for helping improve AdMob Lifecycle Kit.

1. Fork the repo and create a branch from `main`.
2. Use JDK 17 and Android SDK 36.
3. Keep decision logic in `BreakGate` so it stays unit-testable, and add a test for any behavior change.
4. Run the checks before opening a pull request:

   ```bash
   ./gradlew :kit:testDebugUnitTest :kit:assembleRelease :demo:assembleDebug
   ```

5. Use Google's test ad unit IDs only. Never commit production AdMob IDs.
6. Describe the change and how you verified it (device, Android version) in the pull request.

Bugs and ideas are welcome in [Issues](https://github.com/ZohaibKhanDev/admob-lifecycle-kit/issues).
