# Digicam

A free, open-source digicam-style camera app for Android. Shoot with the look of an early 2000s compact camera: yellow flash, warm color, grain, and a grid. No login, no accounts, no ads, no tracking.

## Features

- **Tap anywhere, press the shutter button, or press volume to capture.** Tapping also focuses at that point.
- **Pinch to zoom** from 1.0x up to the camera's maximum zoom ratio
- **4:3 framing, letterboxed:** preview and saved photo use `RATIO_4_3` with no cropping, so they match exactly
- **Presets:** Normal, Flash, Warm, Grain
- **Flash color:** Yellow, Red, Blue, Green, White
- **Automatic flash:** meters ambient light from the camera feed and scales flash strength for dark scenes; tap **AUTO** to switch it off and use the manual slider
- **Flash strength and grain strength:** sliders under the **TUNE** toggle so the default view stays uncluttered
- **Grid overlay:** off, rule of thirds, or center crosshair
- **Live GPU preview:** OpenGL ES shader shows the exact look before you shoot
- **Filter pipeline:** warm color grade, colored radial flash, chromatic aberration, softness, grain, vignette, and JPEG re-encode
- **Settings:** save quality, about, license
- **Saves to** `Pictures/Digicam` in your gallery

## Status

Early development. The live GPU-shader preview, automatic flash metering, capture, controls, grid, and CPU filter pipeline all work.

- [x] Camera preview and capture
- [x] Tap, shutter button, and volume-key capture
- [x] Pinch to zoom and tap to focus
- [x] 4:3 FIT_CENTER preview matching saved photos
- [x] Preset row and flash color selection
- [x] Automatic flash calculation from ambient light
- [x] Flash and grain sliders
- [x] Grid overlay
- [x] Filter pipeline (color grade, flash, grain, chromatic aberration, softness, vignette, JPEG re-encode)
- [x] Live preview with GPU shaders
- [x] Settings: save quality, about, license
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
  CameraViewModel.kt       Shared UI state, auto flash, capture requests
  model/Models.kt          Presets, flash colors, grid styles, effect params
  image/AutoFlash.kt       Ambient light metering and flash strength calculation
  image/DigicamPipeline.kt Color grade, flash, grain, aberration, softness, vignette
  image/PhotoSaver.kt      Capture, EXIF orientation, MediaStore saving
  ui/DigicamGLView.kt      OpenGL ES live shader preview
  ui/CameraScreen.kt       CameraX binding, tap-to-capture, MediaStore saving
  ui/Controls.kt           Preset row, auto-flash toggle, flash dots, bottom controls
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
