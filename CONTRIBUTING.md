# Contributing to Digicam

Thanks for helping out! Digicam is a small, free, offline-only Android camera app, so we try to keep both the UI and the dependency tree simple.

## Before you start

- Open an issue before beginning a large change so we can agree on the approach.
- All contributions must be compatible with GPL-3.0-only and F-Droid: no proprietary libraries, no Google Play Services, no analytics, no `INTERNET` permission.
- Keep the preview as the main screen. Avoid adding a shutter button, accounts, or ads.

## Development

1. Open the project in Android Studio (JDK 17 or newer, SDK Platform 37, Build Tools 36.0.0).
2. Build and test:
   ```bash
   ./gradlew assembleDebug testDebugUnitTest
   ```
3. Install on a device running Android 8.0 (API 26) or newer, or run the emulator.
4. Check that photos are saved to `Pictures/Digicam` and that the chosen preset, flash color, sliders, and grid are reflected in the saved image.

## Code style

- Follow official Kotlin style (`kotlin.code.style=official`).
- Keep effect parameters in `model/Models.kt` as plain data so they can be reused by the future GPU shader preview.
- Add unit tests for pure logic (parameter math, state transitions) when you change it.

## Pull requests

- Keep PRs focused on one change.
- Describe what changed, how you tested it, and any screenshots of the preview or resulting photos.
- By contributing, you agree that your work is licensed under GPL-3.0-only.
