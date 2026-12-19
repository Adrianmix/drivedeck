# Changelog

All notable changes to **DriveDeck** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions correspond to `versionName` (`versionCode`) in `app/build.gradle.kts`.

## [1.0] (versionCode 1) — 2026-12-18

Initial car head-unit release.

### Added
- **Hero Now Playing Console** with `MediaSessionManager` control, multi-session switcher, album art ambient tinting, interactive seek bar, and tappable total/remaining time.
- **5 Selectable Audio-Reactive Visualizer Styles** (`Silk Waves`, `Prism RGB`, `Radial Bars`, `Ambient Halo`, `Dual Pulse`) with mini previews in App Settings and volume-scaled brightness/glow.
- **Playlist Overlay** featuring **Play All** and **Shuffle** controls at the top, active-track highlighting, and instant playback.
- **GPS Speedometer & Trip Computer** with `km/h` / `mph` toggle, compass heading, altitude, trip distance, trip duration, max speed, reset button, and street/neighborhood lookup.
- **Speed Limit Glow Alert** configurable from App Settings — softly glows **yellow** within 20 km/h (12 mph) of the limit and gently pulses **red** when over the limit.
- **Top Status Bar** with clock, live **weather** (icon, temperature, status, and city name via Open-Meteo), **Wi-Fi SSID** / cellular signal bars, and **Bluetooth status + connected device name**.
- **Customizable Left Navigation Rail** with Apps, 2-option Settings popover (*System Settings* and *App Settings*), Home, Navigation (first-time app picker), Phone, and floating vertical Volume slider with mute. Supports both **hold-and-drag reordering** on the rail and reordering in App Settings.
- **Quick Apps Shelf** with fixed non-cropping square tiles, rounded `+` button, live playing indicator, and searchable app pinning picker.
- **App Settings Panel** including Theme (`Auto` / `Light` / `Dark`), Speed Unit, Speed Limit stepper, Visualizer Style picker, Fullscreen mode toggle, Sidebar Button Order, Default Navigation App, Quick Apps manager, Media Access status, and Default Home App shortcut.
- **Versioned APK Output Naming:** Debug and release builds now include the app version (`DriveDeck-v1.0-debug.apk`, `DriveDeck-v1.0-release.apk`).

### Changed & Optimized
- **Smoothness / Performance:**
  - Decoupled live audio spectrum updates from the root dashboard state so only the media card recomposes during playback.
  - Replaced root `SideEffect` system-bar updates with `LaunchedEffect(isDarkTheme, fullscreenEnabled)` to eliminate repeated `WindowInsetsController` calls on every state tick.
  - Precomputed trigonometry lookup tables and constant halo arrays in `AlbumVisualizer` and `SpeedometerCard`, added GPU layer isolation (`graphicsLayer`) on animated canvases, and skipped offscreen `saveLayer` in light mode.
  - Cancelled superseded in-flight app reload jobs in `InstalledAppsRepository` to avoid redundant icon decoding on rapid package/lifecycle events.
  - Skipped redundant DataStore writes when a long-press rail drag ends without changing button order.

### Fixed
- **Playlist staying open:** Selecting a track, **Play All**, or **Shuffle** keeps the playlist panel open, immediately highlights the chosen item, and resumes playback if paused.
- **Visualizer stability & fallback:** Guarded `Visualizer(0)` initialization against AudioFlinger errors (`status -1` / `initCheck -3`) by verifying effect availability and latching unavailable after failure, preventing logcat error spam while keeping a smooth volume-scaled animated fallback during playback.
- **Weather retry throttling:** Recorded `lastUpdatedMs` on failed weather requests so offline/rate-limited states respect the 60-second retry interval instead of retrying on every GPS update.
- **Speed limit stepper in mph:** Capped the speed limit stepper at `140 mph` (matching the gauge scale) instead of `220 mph`, and aligned the minimum step-down threshold with the selected unit.
