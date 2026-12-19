# DriveDeck

DriveDeck is a lightweight, single-activity native Android multimedia Home launcher designed for Android car head units and landscape displays. Built with Kotlin, Jetpack Compose, and Material 3 — with zero external API keys required.

## Features

- **Android Home Launcher:** Registered with `HOME` and `DEFAULT` intent categories so you can set it as your default launcher.
- **Multimedia-First Landscape Dashboard:** Adapts smoothly across compact landscape phones and wide head-unit displays (e.g., 1024×600, 1280×720, 1920×720, 1920×1080) with a persistent left navigation rail, top status bar, full-height **Now Playing** hero console, GPS speedometer & trip computer, and pinned Quick Apps shelf.
- **Hero Now Playing Console:**
  - Controls active media apps (Spotify, YouTube Music, podcast players, Bluetooth audio, etc.) via Android's `MediaSessionManager` and a `NotificationListenerService`.
  - Displays high-resolution album artwork with ambient tinting and **5 selectable audio-reactive visualizer styles** (`Silk Waves`, `Prism RGB`, `Radial Bars`, `Ambient Halo`, `Dual Pulse`) with volume-scaled glow and brightness.
  - Uses normalized FFT + waveform audio capture where supported by the device, with a smooth volume-scaled animated fallback on devices/emulators that restrict global audio capture.
  - **Multi-Session Source Switcher:** Tap between active media sessions right from the player header, or tap the album art / source chip to jump straight into the playing app.
  - **Fixed-Height Transport Controls:** Shuffle, Previous, `-10s`, Play/Pause, `+10s`, Next, and Repeat stay full-size on smaller screens.
- **Interactive Playlist Panel:**
  - Opens alongside the player with **Play All** and **Shuffle** buttons at the top.
  - Selecting a song, Play All, or Shuffle keeps the playlist panel open, highlights the active track immediately, and starts playback if paused.
- **GPS Speedometer, Trip Computer & Speed Limit Glow:**
  - Real-time speed readout and luminous arc gauge with tap-to-toggle `km/h` and `mph`.
  - Side telemetry panel showing live compass heading, GPS altitude, trip distance, trip duration, max speed, one-tap trip reset, and current street/neighborhood lookup.
  - Configurable **Speed Limit Alert** in App Settings: the speedometer ring softly glows **yellow** within 20 km/h (12 mph) of the limit and gently pulses **red** when over the limit.
- **Quick Apps Shelf:**
  - Fixed-size icon tiles prevent cropping on narrow screens, paired with a rounded `+` picker button to pin or unpin any installed app.
  - Shows a live indicator dot on the currently playing media app.
- **Customizable Left Navigation Rail:**
  - Includes **Apps**, **Settings** (opens a 2-option popover: *System Settings* and *App Settings*), **Home**, **Navigation** (prompts to pick your default maps app on first tap), **Phone**, and **Volume** (floating vertical slider with mute toggle).
  - Reorder buttons either by **holding and dragging** directly on the rail or from **App Settings → Sidebar Button Order**.
- **Top Status Bar:**
  - Clock, location-based **weather** with condition icon, temperature, status, and **city name** (powered by Open-Meteo and Android Geocoder with reverse-geocode fallback), **Wi-Fi network name (SSID)** or cellular signal bars, and **Bluetooth status + connected device name**.
- **App Settings Panel:**
  - **Theme mode** (`Auto` / `Light` / `Dark`), **Speed unit** (`km/h` / `mph`), **Speed limit** stepper, **Visualizer style** gallery with live previews, **Fullscreen mode** (hide/show system bars), **Sidebar button order**, **Default navigation app**, **Quick Apps**, **Media access**, and **Default Home launcher** shortcut.

## Tech Stack & Specs

| Property | Value |
| --- | --- |
| Application ID | `com.aistudio.drivedeck.vrmkpx` |
| Version | `1.0` (`versionCode 1`) |
| Minimum SDK | Android 8.0 (API 26) |
| Target SDK | Android 14 (API 34) |
| Compile SDK | API 36.1 |
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Build Tools | AGP 9.1.1, Gradle 9.3.1, JDK 21 |
| Output APK Naming | `DriveDeck-v1.0-debug.apk` / `DriveDeck-v1.0-release.apk` |
| External API Keys | None required |

## Building on GitHub Actions

This repository includes `.github/workflows/android-build.yml`, which installs Android SDK `36.1`, runs unit tests, builds a versioned APK, and uploads it as a downloadable workflow artifact. No API key secrets are needed.

- Every push to `main` (or `master`) builds a **debug** APK automatically.
- You can also run a build anytime under **Actions → Build Android APK → Run workflow**, choose `debug` or `release`, and click **Run workflow**.
- When the run finishes, scroll to **Artifacts** at the bottom of the workflow summary, download **`DriveDeck-debug`** (or **`DriveDeck-release`**), and extract `DriveDeck-v1.0-debug.apk` (or `DriveDeck-v1.0-release.apk`).

Debug builds automatically reuse `debug.keystore.base64` (the same signing key as AI Studio), so updates install cleanly over previous builds without uninstalling.

### Optional: Signed Release APK

To build a `release` APK via **Run workflow**, add these three repository secrets in **Settings → Secrets and variables → Actions**. The existing signing configuration in `app/build.gradle.kts` expects the key alias to be **`upload`**:

| Secret Name | Value |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded `.jks` / `.keystore` file (for example: `base64 -w 0 my-upload-key.jks`) |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_PASSWORD` | Password for the `upload` key alias |

## Installing on Your Device or Car Head Unit

1. Extract the `.apk` file from the downloaded artifact ZIP.
2. Transfer `DriveDeck-v1.0-debug.apk` (or `DriveDeck-v1.0-release.apk`) to your Android phone or car head unit (Android 8.0+) and tap to install (enable **Install unknown apps** if prompted).
3. On first launch, allow:
   - **Notification access** — to display album art, queue, and control active music/media apps.
   - **Location** — for the live GPS speedometer, street lookup, local weather, and Wi-Fi SSID (required by Android).
   - **Nearby devices (Bluetooth)** *(Android 12+)* — to show Bluetooth status and the connected device name in the top bar.
   - **Microphone / Audio capture** *(optional)* — used only by Android's `Visualizer` API to drive the album art equalizer glow on devices that support it.
4. To use DriveDeck as your launcher, press the **Home** button and choose **DriveDeck** (or open **App Settings → Default Home App**).

## Building Locally

1. Install **JDK 21** and the Android SDK (`platform-tools` and `platforms;android-36.1`).
2. Restore the debug keystore from the included base64 file:
   ```bash
   tr -d '\r\n ' < debug.keystore.base64 | base64 --decode > debug.keystore
   ```
3. Run tests and build the debug APK:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:assembleDebug
   ```
   The APK is written to `app/build/outputs/apk/debug/DriveDeck-v1.0-debug.apk` (release builds output `app/build/outputs/apk/release/DriveDeck-v1.0-release.apk`).

## Permissions

- `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `INTERNET` — network status, Wi-Fi SSID, weather (Open-Meteo), and reverse-geocoding fallback.
- `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` — live GPS speedometer, trip telemetry, street lookup, weather coordinates, and Wi-Fi SSID lookup.
- `BLUETOOTH` (API ≤ 30) / `BLUETOOTH_CONNECT` (API 31+, `neverForLocation`) — Bluetooth status and connected device name.
- `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS` — Android `Visualizer` frequency/waveform capture for the album art visualizer glow (falls back gracefully if unavailable).
- `BIND_NOTIFICATION_LISTENER_SERVICE` — reads active `MediaSession` metadata/queue and sends playback controls.

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for version history and release notes.
