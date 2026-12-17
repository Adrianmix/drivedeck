# DriveDeck

DriveDeck is a lightweight, single-activity native Android Home launcher designed for Android car head units and landscape displays. Built with Kotlin, Jetpack Compose, Material 3, and the Neshan Maps SDK.

## Features

- **Android Home Launcher:** Registered with `HOME` and `DEFAULT` intent categories so you can set it as your default launcher.
- **Responsive 3-Zone Landscape Dashboard:** Adapts across head-unit screen sizes (e.g., 1024×600, 1280×720, 1920×720, 1920×1080) with a persistent left navigation rail, top status bar, and split map + telemetry/media layout.
- **Neshan Live Map & In-Map Navigation:**
  - Live vector map rendered with `org.neshan.maplibre:android-sdk-opengl`, automatic day/night styling, live GPS puck, compass re-center, and a clean schematic fallback if tiles fail to load.
  - Destination search with automatic HTTP `485` fallback: uses Neshan Search (`v1/search`) when enabled, and falls back to **Geocoding Plus** (`geocoding/v1/plus`) and **Geocoding** (`geocoding/v1`, `v6/geocoding`, `v4/geocoding`).
  - Turn-by-turn driving routes rendered directly on the map with route overview, 45° driving mode, next-maneuver card, ETA, off-route recalculation, and traffic-to-non-traffic fallback (`v4/direction` → `v4/direction/no-traffic`).
  - One-tap fallback to open a search or destination in the external Neshan navigation app.
- **GPS Speedometer:** Real-time speed readout and arc gauge with tap-to-toggle `km/h` and `mph`.
- **Universal Media Controller:** Controls active media apps (Spotify, YouTube Music, Bluetooth audio, etc.) via Android's `MediaSessionManager` and a `NotificationListenerService`.
- **Navigation Rail & Status Bar:** Searchable App Drawer overlay, Android Settings shortcut, Home button, Phone dialer button, smooth vertical media volume slider with mute toggle, clock, **Auto / Light / Dark** theme toggle, Bluetooth indicator, and network status indicator.

## Tech Stack & Specs

| Property | Value |
| --- | --- |
| Application ID | `com.aistudio.drivedeck.vrmkpx` |
| Minimum SDK | Android 8.0 (API 26) |
| Target SDK | Android 14 (API 34) |
| Compile SDK | API 36.1 |
| Language / UI | Kotlin, Jetpack Compose, Material 3 |
| Build Tools | AGP 9.1.1, Gradle 9.3.1, JDK 21 |
| Map SDK | Neshan MapLibre OpenGL SDK `13.4.1` |

## Neshan API Keys Setup

Create your API keys in the [Neshan Developer Panel](https://li.neshan.org/panel):

| Secret Name | Required | Key Type | Panel Configuration |
| --- | --- | --- | --- |
| `NESHAN_API_KEY` | Yes (for live map tiles) | Android SDK (`mobile.*`) | If you enable package restrictions, add `com.aistudio.drivedeck.vrmkpx`. |
| `NESHAN_SERVICE_API_KEY` | Optional (for in-map search & routing) | Web Service (`service.*`) | Enable services from the list below. Without this key, search opens the Neshan app. |

### Recommended Options on Your `service.` Key

- **سرویس های مکان یابی:**
  - **تبدیل آدرس به نقطه پلاس (در نظر گرفتن پلاک و مکان های شاخص در آدرس)** *(recommended — supports house numbers and landmarks/POIs)*
  - **تبدیل ادرس به نقطه** *(optional fallback)*
- **سرویس های مسیریابی و حمل و نقل:**
  - **مسیریابی با در نظر گرفتن ترافیک + تخمین زمان رسیدن** *(traffic-aware routing + ETA)*
  - **مسیریابی بدون ترافیک** *(optional fallback)*

> **Note about Search:** Neshan's full Search API (`v1/search`) requires submitting a support ticket in their panel. DriveDeck automatically uses Geocoding Plus / Geocoding until Search is activated, and switches to Search automatically once you enable it on the same `service.` key.

> Do **not** use a `web.*` key — those are for browser maps only and return HTTP `483` here.

## Building on GitHub Actions

This repository includes `.github/workflows/android-build.yml`, which installs Android SDK `36.1`, runs unit tests, builds an APK, and uploads it as a downloadable workflow artifact.

> **Important:** Keep your GitHub repository **Private** when adding real API keys as secrets. On a public repository, anyone signed into GitHub can download uploaded APK artifacts and extract keys embedded inside them.

### 1. Push to a Private GitHub Repository

Connect and push this project to a **Private** GitHub repository (from AI Studio's GitHub panel or `git push`).

### 2. Add Repository Secrets

In your GitHub repository, open **Settings → Secrets and variables → Actions → New repository secret** and add:

- `NESHAN_API_KEY` — your `mobile.` key
- `NESHAN_SERVICE_API_KEY` — your `service.` key

### 3. Trigger a Build & Download the APK

- Every push to `main` (or `master`) builds a **debug** APK automatically.
- You can also run a build anytime under **Actions → Build Android APK → Run workflow**, choose `debug` or `release`, and click **Run workflow**.
- When the run finishes, scroll to **Artifacts** at the bottom of the workflow summary, download **`DriveDeck-debug`** (a ZIP file), and extract `app-debug.apk`.

Debug builds automatically reuse `debug.keystore.base64` (the same signing key as AI Studio), so updates install cleanly over previous builds without uninstalling.

### Optional: Signed Release APK

To build a `release` APK via **Run workflow**, add these three additional repository secrets. The existing signing configuration in `app/build.gradle.kts` expects the key alias to be **`upload`**:

| Secret Name | Value |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded `.jks` / `.keystore` file (for example: `base64 -w 0 my-upload-key.jks`) |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_PASSWORD` | Password for the `upload` key alias |

## Installing on Your Device or Car Head Unit

1. Extract the `.apk` file from the downloaded artifact ZIP.
2. Transfer it to your Android phone or car head unit (Android 8.0+) and tap to install (enable **Install unknown apps** if prompted).
3. On first launch, allow:
   - **Location** — for live GPS position, speed, and routing origin.
   - **Notification access** — to display and control active music/media apps.
   - **Nearby devices (Bluetooth)** *(Android 12+)* — for the top status bar Bluetooth icon.
4. To use DriveDeck as your launcher, press the **Home** button and choose **DriveDeck** (or set it in **Settings → Apps → Default apps → Home app**).

## Building Locally

1. Install **JDK 21** and the Android SDK (`platform-tools` and `platforms;android-36.1`).
2. Copy `.env.example` to `.env` (already listed in `.gitignore`) and enter your `NESHAN_API_KEY` and `NESHAN_SERVICE_API_KEY`.
   - In AI Studio, enter these keys in the **Secrets panel** instead.
3. Restore the debug keystore from the included base64 file:
   ```bash
   tr -d '\r\n ' < debug.keystore.base64 | base64 --decode > debug.keystore
   ```
4. Run tests and build the debug APK:
   ```bash
   ./gradlew :app:testDebugUnitTest
   ./gradlew :app:assembleDebug
   ```
   The APK is written to `app/build/outputs/apk/debug/app-debug.apk`.

## Permissions

- `INTERNET`, `ACCESS_NETWORK_STATE` — map tiles, place search, routing, and network status indicator.
- `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` — GPS speed, map tracking, and route start location.
- `BLUETOOTH` (API ≤ 30) / `BLUETOOTH_CONNECT` (API 31+, `neverForLocation`) — Bluetooth indicator in the status bar.
- `BIND_NOTIFICATION_LISTENER_SERVICE` — reads active `MediaSession` playback state and sends transport commands.

## Security Warning

**Security Warning**: I have included your API keys in the generated APK file for this prototype. Please be aware that Android APKs can be easily decompiled, and these keys can be extracted by anyone who has access to the file. **Do not share this APK file publicly or with unauthorized individuals** to prevent potential misuse.
