# Digicam

A free, open-source digicam-style camera app for Android. Shoot with the look of an early 2000s compact camera: yellow flash, warm color, grain, and a grid. No login, no accounts, no ads, no tracking.

## Features

- Tap anywhere or press a volume key to capture. No shutter button.
- Presets: Normal, Flash, Warm, Grain
- Flash color: yellow, red, blue, green, white
- Flash and grain strength sliders on the main screen
- Pinch to zoom, long press to focus
- 4:3 preview (`FIT_CENTER`, letterboxed) matching the saved photo, with no cropping
- Grid overlay: off, rule of thirds, or crosshair (preview only, never in the saved photo)
- Saves to `Pictures/Digicam` in your gallery

## Status

Early development. Known gaps:
- Live preview is unfiltered. The look is applied to saved photos only.
- Processing copies the bitmap at each step. Merging steps into one pass is planned.
- Photos are capped at 2400px on the long side to keep memory use safe.

## Building

Requirements:
- Android Studio (latest stable)
- JDK 17
- Android 8.0 (API 26) or newer on the device

```bash
git clone https://github.com/abdullahsubhaank/digicam.git
cd digicam
./gradlew assembleDebug
```

The debug APK is in `app/build/outputs/apk/debug/`.

Run the filter tests with:

```bash
./gradlew test
```

## Design principles

- Simple UI. The preview is the main screen.
- Offline only. No network access (`INTERNET` permission is not requested) and no accounts.
- Free software. All dependencies are free software compatible with F-Droid. No Google Play Services.

## Contributing

Open an issue before starting large changes. See `CONTRIBUTING.md`.

## License

GPL-3.0-only. See `LICENSE`.
