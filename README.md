# Digicam

A free, open-source digicam-style camera app for Android. Shoot with the look of an early 2000s compact camera: yellow flash, warm color, grain, and a grid. No login, no accounts, no ads, no tracking.

## Features

- **Tap or volume key to capture.** No shutter button.
- **Presets:** Normal, Flash, Warm, Grain
- **Flash color:** Yellow, Red, Blue, Green, White
- **Flash strength and grain strength:** quick sliders on the main screen
- **Grid overlay:** off, rule of thirds, or center crosshair
- **Filter pipeline:** warm color grade, colored radial flash, chromatic aberration, softness, grain, vignette, and JPEG re-encode
- **Settings:** save quality, about, license
- **Saves to** `Pictures/Digicam` in your gallery

## Status

Early development. The camera preview, capture, controls, grid, and CPU filter pipeline work. Live GPU-shader preview is the next step.

- [x] Camera preview and capture
- [x] Tap and volume-key capture
- [x] Preset row and flash color selection
- [x] Flash and grain sliders
- [x] Grid overlay
- [x] Filter pipeline (color grade, flash, grain, chromatic aberration, softness, vignette, JPEG re-encode)
- [x] Settings: save quality, about, license
- [ ] Live preview with GPU shaders
- [ ] Release signing and F-Droid metadata

## Building

Requirements:
- Android Studio (latest stable)
- Android 8.0 (API 26) or newer on the device
- JDK 17 or newer
- Android SDK Platform 37 and SDK Build Tools 36.0.0

```bash
git clone https://github.com/abdullahsubhaank/digicam.git
cd digicam
./gradlew assembleDebug
```

The debug APK is in `app/build/outputs/apk/debug/`.

Run unit tests with `./gradlew testDebugUnitTest`.

## Project structure

```
app/src/main/java/com/example/digicam/
  MainActivity.kt          Entry point, permissions, volume keys
  CameraViewModel.kt       Shared UI state and capture requests
  model/Models.kt          Presets, flash colors, grid styles, effect params
  image/DigicamPipeline.kt Color grade, flash, grain, aberration, softness, vignette
  image/PhotoSaver.kt      Capture, EXIF orientation, MediaStore saving
  ui/CameraScreen.kt       Preview, tap-to-capture, capture to MediaStore
  ui/Controls.kt           Preset row, flash dots, bottom controls
  ui/GridOverlay.kt        Grid drawing
  ui/SettingsScreen.kt     Settings
```

## Design principles

- **Simple UI.** The preview is the main screen. Controls are minimal.
- **Offline only.** No network access (`INTERNET` permission is not requested) and no accounts.
- **Free software.** All dependencies are free software and compatible with F-Droid. No Google Play Services.

## Contributing

Contributions are welcome. Open an issue before starting large changes so we can agree on the approach. See `CONTRIBUTING.md` for details.

## License

GPL-3.0-only. See `LICENSE`.

## Acknowledgments

Font license and any third-party assets will be listed here once added.
