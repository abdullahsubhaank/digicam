# Contributing to Digicam

Thanks for helping out.

1. Open an issue first for anything bigger than a small fix, so we can agree on the approach.
2. Fork the repo and create a branch.
3. Keep the UI minimal. New controls need a strong reason.
4. Filter effects go in `filter/` as pure functions on pixel arrays, with a unit test.
5. Run `./gradlew test` and `./gradlew assembleDebug` before opening a pull request.
6. Only add dependencies that are free software and compatible with F-Droid. No Google Play Services, analytics, or closed-source libraries.

By contributing, you agree your changes are licensed under GPL-3.0-only.
