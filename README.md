# DriveDeck

DriveDeck is a lightweight, single-activity native Android multimedia Home launcher designed for Android car head units and landscape displays. Built with Kotlin, Jetpack Compose, and Material 3 — with zero external API keys required.

## Features

- **Android Home Launcher:** Registered with `HOME` and `DEFAULT` intent categories so you can set it as your default launcher.
- **5 Cockpit Themes & Layouts (`Auto` / `Light` / `Dark`):**
  - Switch between **Classic** *(Cyan · Left Rail)*, **Sport GT** *(Crimson · Dial Left)*, **Riviera EV** *(Mint · Right Rail)*, **Amber Deck** *(Gold · Bottom Dock)*, and **Nordic** *(Indigo · Wide Strip)* — each with its own palette, card geometry, border treatment, and dashboard arrangement.
  - Adapts smoothly across compact landscape phones and wide head-unit displays (e.g., 1024×600, 1280×720, 1920×720, 1920×1080).
- **Hero Now Playing Console:**
  - Controls active media apps (Spotify, YouTube Music, podcast players, Bluetooth audio, etc.) via Android's `MediaSessionManager` and a `NotificationListenerService`.
  - Displays high-resolution album artwork with ambient tinting and **5 selectable audio-reactive visualizer styles** (`Silk Waves`, `Prism RGB`, `Radial Bars`, `Ambient Glow`, `Pulse Rings`) that flow continuously in idle, paused, and playing states regardless of reported device volume.
  - Uses normalized FFT + waveform audio capture where supported by the device, with a smooth harmonic animated flow when idle, paused, or on devices/head units that restrict global audio capture or use custom MCU volume controllers.
  - **Multi-Session Source Switcher & Music Player Picker:** Tap between active media sessions right from the player header, tap the album art to jump straight into the playing app, or when idle tap the album art to open a searchable **Music Player Picker** (launch any player, set/unset a **Default Music Player**, or open App Settings).
  - **Car-Friendly Media Gestures & Auto-Play:** Swipe left/right on album art to skip next/previous, double-tap to play/pause, single-tap to open the active player (or picker when idle), and optionally auto-play when DriveDeck starts (**Auto-Play on Car Start**) or when Bluetooth audio connects (**Auto-Play on Bluetooth**).
  - **Responsive Transport Controls & Equalizer (EQ/DSP) Shortcut:** Shuffle, Previous, `-10s`, Play/Pause, `+10s`, Next, Repeat, Seek Bar, and a quick **EQ** button (opens your chosen default EQ/DSP app, or a searchable picker with a **System EQ** fallback on first tap) — each individually toggleable in **App Settings → Media** — with tactile spring press animations, cleanly aligned bottom-docked seekbar timestamps, automatic track-change progress sync, and `basicMarquee` auto-scrolling for long track metadata.
- **Interactive Playlist Panel:**
  - Opens alongside the player with **Play All** and **Shuffle** buttons at the top.
  - Selecting a song, Play All, or Shuffle keeps the playlist panel open, highlights the active track immediately, and starts playback if paused.
- **GPS Speedometer, Dual Trip Meters, Odometer & Speed Limit Glow:**
  - Real-time speed readout and luminous arc gauge with tap-to-toggle `km/h` and `mph`.
  - Side telemetry panel showing live compass heading, GPS altitude, persistent lifetime **Odometer**, switchable **Trip A / Trip B** distance/duration/max speed, one-tap trip reset (auto-saves trips ≥ 100 m to the **Drive Journal**), quick **Journal** shortcut, and current street/neighborhood lookup.
  - **Multilingual Street Names:** Bundles the **Vazirmatn** font with automatic RTL content direction so Persian/Arabic street names render cleanly, while isolating numeric telemetry and units in LTR layout.
  - Configurable **Speed Limit Alert** in App Settings: the speedometer ring softly glows **yellow** within 20 km/h (12 mph) of the limit and gently pulses **red** when over the limit.
- **Drive Journal (Local):**
  - Full-width floating logbook storing completed **Drives**, **Fuel** stops, **Service** records, and **Notes** locally on device (`drive_journal.json`).
  - Includes summary pills (Odometer, Trips, Logged), category filters, inline entry composer, and manual "Save Trip" button.
- **Swipeable Quick Apps & Live Navigation Card:**
  - Swipe left/right between your pinned **Quick Apps** shelf and live **Navigation Notification** cards (supports Google Maps, Waze, Neshan, and compatible turn-by-turn notifications via `NotificationListenerService`, including `RemoteViews` text fallback and accented app badges).
  - Optionally auto-slides to the live navigation card when a route starts and returns to Quick Apps when it ends.
  - Quick Apps feature fixed-size icon tiles to prevent cropping on narrow screens, a rounded `+` picker button keyed per exact app activity (supporting multi-icon apps independently), and a live indicator dot on the currently playing media app.
- **Customizable App Drawer & Navigation Rail / Bottom Dock:**
  - Filter installed apps instantly and tap the eye icon in the **Apps** drawer header to **show or hide individual app icons** (saved across restarts).
  - Includes **Night Clock**, **Apps**, **Settings** (opens **App Settings** directly; **System Settings** is inside **App Settings → System**), **Home**, **Navigation** (prompts to pick your default maps app on first tap), **Phone**, **BT Player** (prompts to pick your default Bluetooth player app on first tap), and **Volume** (floating vertical slider showing your device's real step range such as `/ 15`, `/ 30`, or `/ 40`, with automatic fallback compatibility for car head-unit MCUs and mute/unmute toggle — hideable in **Sidebar Buttons** for units with custom volume hardware).
  - Automatically renders as a **left rail** (`Classic`, `Sport GT`, `Nordic`), **right rail** (`Riviera EV`), or **horizontal bottom dock** (`Amber Deck`), with popovers anchored to match.
  - Reorder buttons either by **holding and dragging** directly on the rail or from **App Settings → System / Display → Sidebar Buttons**, where you can also **show or hide** any item except **Settings**.
- **Top Status Bar & Always-Visible Connectivity Icons:**
  - Interactive clock + date (tap to toggle **12h / 24h**), location-based **weather** with condition icon, temperature, status, and **city name** (Iran-friendly keyless fallback chain: **`wttr.in` → `Open-Meteo` → `MET Norway`** and **`Android Geocoder` → `OpenStreetMap Nominatim` → `Komoot Photon` → `BigDataCloud`**, plus offline NOAA sunrise/sunset calculation), tappable **Wi-Fi / Network** icon (always shown, even when disconnected; opens internet panel / Wi-Fi settings), and tappable **Bluetooth** icon + connected device name (always shown, muted when disconnected).
- **Top-Tab App Settings Console:**
  - Full-width floating dashboard organized into 6 top tabs for comfortable visibility on wide, short car screens:
    - **Display:** Brightness mode (`Auto` / `Light` / `Dark`), **Auto Day/Night by Sun** (with sunrise/sunset times), **Night Clock** launcher, active theme spotlight (*Browse 5 Themes*), fullscreen live frame preview toggle, and sidebar button order/visibility.
    - **Themes:** Live hero cockpit preview, inline `Auto` / `Light` / `Dark` toggles, and an adaptive 5-theme gallery with miniature layout previews.
    - **Driving:** Side-by-side speed unit and speed limit alert controls, 3-zone visual alert bar, quick preset tiles, **Auto-Show Live Navigation** toggle, and **Drive Journal** shortcut.
    - **Media:** 5-across visualizer style gallery with live previews, **Player Controls** visibility switches (Seek Bar, Shuffle, Previous, `-10s`, `+10s`, Next, Repeat, EQ), media/navigation sync banner, **Auto-Play on Car Start**, and **Auto-Play on Bluetooth** toggles.
    - **System:** Navigation app, **Default Music Player**, **Equalizer (EQ) App**, **Bluetooth Player App**, Quick Apps manager, Default Home App shortcut, and **System Settings**.
    - **About:** Brief app overview, full version/build badge, system diagnostics pills, one-tap **Email** launcher (with clipboard fallback), copyable support email (`m.pouhassani@gmail.com` — edit `support_email` in `app/src/main/res/values/strings.xml` to change it anytime), and an **in-app Changelog**.

## Tech Stack & Specs

| Property | Value |
| --- | --- |
| Application ID | `com.aistudio.drivedeck.vrmkpx` |
| Version | `2.6` (`versionCode 11`) |
| Minimum SDK | Android 8.0 (API 26) |
| Target SDK | Android 14 (API 34) |
| Compile SDK | API 36.1 |
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Build Tools | AGP 9.1.1, Gradle 9.3.1, JDK 21 |
| Output APK Naming | `DriveDeck-v2.6-debug.apk` / `DriveDeck-v2.6-release.apk` *(GitHub Actions)* |
| External API Keys | None required |

## Building on GitHub Actions

This repository includes `.github/workflows/android-build.yml`, which installs Android SDK `36.1`, runs unit tests, builds a versioned APK, and uploads it as a downloadable workflow artifact. No API key secrets are needed.

- Every push to `main` (or `master`) builds a **debug** APK automatically.
- You can also run a build anytime under **Actions → Build Android APK → Run workflow**, choose `debug` or `release`, and click **Run workflow**.
- When the run finishes, scroll to **Artifacts** at the bottom of the workflow summary, download **`DriveDeck-debug`** (or **`DriveDeck-release`**), and extract `DriveDeck-v2.6-debug.apk` (or `DriveDeck-v2.6-release.apk`).

Both `.github/workflows/android-build.yml` and `.github/workflows/release-apk.yml` resolve the debug signing key in priority order: **`DEBUG_KEYSTORE_BASE64` repository secret → committed `debug.keystore.base64` → cached CI keystore (`drivedeck-debug-keystore-v1`)**. That prevents build failures if `debug.keystore.base64` isn't synced to GitHub while keeping updates installable in place. For permanent signing that survives cache expiration, add the contents of `debug.keystore.base64` as a repository secret named **`DEBUG_KEYSTORE_BASE64`**. *(If you previously installed an APK signed with a different key, uninstall that one copy first to move onto the shared key.)*

### Optional: Signed Release APK

To build a `release` APK via **Run workflow**, add these three repository secrets in **Settings → Secrets and variables → Actions**. The existing signing configuration in `app/build.gradle.kts` expects the key alias to be **`upload`**:

| Secret Name | Value |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded `.jks` / `.keystore` file (for example: `base64 -w 0 my-upload-key.jks`) |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_PASSWORD` | Password for the `upload` key alias |

## Installing on Your Device or Car Head Unit

1. Extract the `.apk` file from the downloaded artifact ZIP.
2. Transfer `DriveDeck-v2.6-debug.apk` (or `DriveDeck-v2.6-release.apk`) to your Android phone or car head unit (Android 8.0+) and tap to install (enable **Install unknown apps** if prompted).
3. On first launch, allow:
   - **Notification access** — to display album art, queue, media controls, and live navigation notification cards.
   - **Location** — for the live GPS speedometer, street lookup, local weather, and Wi-Fi SSID (required by Android).
   - **Nearby devices (Bluetooth)** *(Android 12+)* — to show Bluetooth status and the connected device name in the top bar.
   - **Microphone / Audio capture** *(optional)* — used only by Android's `Visualizer` API to drive the album art equalizer glow on devices that support it.
4. To use DriveDeck as your launcher, press the **Home** button and choose **DriveDeck** (or open **App Settings → System → Default Home App**).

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
   The APK is written to `app/build/outputs/apk/debug/app-debug.apk` (release builds output `app/build/outputs/apk/release/app-release.apk`). GitHub Actions artifacts automatically package versioned copies (`DriveDeck-v2.6-debug.apk` / `DriveDeck-v2.6-release.apk`).

## Permissions

- `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE`, `INTERNET` — network status, Wi-Fi SSID, keyless weather (`wttr.in`, `Open-Meteo`, `MET Norway`), and reverse-geocoding fallbacks (`Nominatim`, `Photon`, `BigDataCloud`).
- `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` — live GPS speedometer, trip telemetry, street lookup, weather coordinates, and Wi-Fi SSID lookup.
- `BLUETOOTH` (API ≤ 30) / `BLUETOOTH_CONNECT` (API 31+, `neverForLocation`) — Bluetooth status and connected device name.
- `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS` — Android `Visualizer` frequency/waveform capture for the album art visualizer glow (falls back gracefully if unavailable).
- `BIND_NOTIFICATION_LISTENER_SERVICE` — reads active `MediaSession` metadata/queue, playback controls, and live navigation notifications.

## Support

For questions or bug reports, open **App Settings → About** in the app or email **`m.pouhassani@gmail.com`**. To change the support email later, update the `support_email` string in `app/src/main/res/values/strings.xml`.

## Changelog

See [CHANGELOG.md](CHANGELOG.md) for version history and release notes.
