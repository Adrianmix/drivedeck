<div align="center">

<img src="docs/assets/app-icon.png" alt="DriveDeck icon" width="92" />

# DriveDeck

**A next-gen, keyless Android Home launcher for car head units and landscape displays.**

Built-in music player with clip-free crossfade · Tap-to-switch Dashboard Clock · 3-zone Night Clock · Offline-ready OpenStreetMap · Auto-updates — **all in less than 4 MB download size.**

[![Version](https://img.shields.io/badge/version-v3.45%20(Build%2057)-38BDF8?style=for-the-badge)](https://github.com/Adrianmix/drivedeck/releases/latest)
[![Download Size](https://img.shields.io/badge/download-%3C%204%20MB-34D399?style=for-the-badge)](https://github.com/Adrianmix/drivedeck/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%2B)-0F172A?style=for-the-badge&logo=android&logoColor=3DDC84)](https://github.com/Adrianmix/drivedeck/releases/latest)
[![Kotlin & Compose](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://github.com/Adrianmix/drivedeck)
[![API Keys](https://img.shields.io/badge/API%20Keys-Zero%20Required-F59E0B?style=for-the-badge)](https://adrianmix.github.io/drivedeck/)

**[Live Website](https://adrianmix.github.io/drivedeck/) · [Download Latest APK](https://github.com/Adrianmix/drivedeck/releases/latest) · [Google Drive Mirror](https://drive.google.com/drive/folders/196GX2ee9nSW1_Mhn1pv0rtQXap5h1QKl?usp=sharing) · [Changelog](CHANGELOG.md) · [Report a Bug](https://github.com/Adrianmix/drivedeck/issues)**

<br />

<img src="docs/assets/classic-dashboard.png" alt="DriveDeck v3.45 Classic Dark Dashboard" width="100%" />

</div>

---

## Highlights

- **Ultra-lightweight:** **Less than 4 MB download size** with R8 shrinking, zero ads, zero accounts, zero trackers, and zero API keys required.
- **Built-in DriveDeck Music (Default):** Ready from first launch with a compact bottom permission banner, persistent resume queue/position across power-offs, independent background playback, **USB flash-drive filtering**, two-pane Music Panel, DSP/EQ session hook, and a **clip-free prebuffered crossfade** (instant manual skips). Also controls Spotify, YouTube Music, Poweramp, jetAudio, and Bluetooth audio.
- **Dashboard Clock Mode & 3-Zone Night Clock:** Tap the speedometer card to switch the entire panel into **Clock / Date / Weather** mode with 6 natively-scaled faces uniformly styled to your active theme (picker in **Settings → Themes**). Switch to the glare-free obsidian **3-Zone Night Clock** with borderless expandable media controls, display-only turn-by-turn directions, swipe-to-dim brightness, HUD mirror, pixel shift, and sunset/idle auto-open.
- **Shamsi (Solar Hijri) Calendar Support:** Bundled **Vazirmatn** font with automatic RTL rendering for Persian/Arabic streets, songs, and dates, plus a **Show Shamsi Calendar Only** toggle in **Settings → System**.
- **6 Cockpit Themes & 3×6 Style Galleries:** **Classic**, **Sport GT**, **Riviera EV**, **Amber Deck**, **Nordic**, and **Titanium** — paired with 6 speedometer gauges, 6 live audio visualizers, and 6 clock faces.
- **Keyless OpenStreetMap (Optional):** Off by default to keep startup instant on 1–2 GB head units. Includes dark-mode remapping, offline area packs, nearest-first Nominatim/Photon search, adaptive GPS pointer glide, and multi-engine failover (**OSRM**, **Valhalla**, **BRouter**) with live ping diagnostics.
- **GPS Speedometer, Trips & Drive Journal:** Live `km/h` or `mph` readout, smart fix filtering, speed limit glow & chime, Trip A/B, lifetime odometer, and an auto-recording Drive Journal with CSV export.
- **Automatic In-App Updates:** Checks GitHub Releases every 12 hours, shows a dismissible dashboard banner when a new version drops, downloads the signed APK over verified HTTPS, and launches Android's installer in one tap.
- **Redesigned About & QR Sharing:** 2-column landscape hero card, live Device & Status panel, manual update checks, offline ZXing QR codes for GitHub/Releases/Website, recent highlights, and copyable debug info.

---

## Screenshots (v3.45)

| Classic Dashboard | Dashboard Clock (Flip Retro) | 3-Zone Night Clock |
| :---: | :---: | :---: |
| ![Classic Dashboard](docs/assets/classic-dashboard.png) | ![Dashboard Clock](docs/assets/dashboard-clock.png) | ![Night Clock](docs/assets/night-clock.png) |

| Two-Pane Music Panel (USB) | Settings → Themes | About & Live Updates |
| :---: | :---: | :---: |
| ![Music Panel](docs/assets/music-panel.png) | ![Settings Themes](docs/assets/app-settings.png) | ![About Page](docs/assets/about-page.png) |

| Sport GT | Riviera EV | Amber Deck |
| :---: | :---: | :---: |
| ![Sport GT](docs/assets/sport-theme.png) | ![Riviera EV](docs/assets/riviera-theme.png) | ![Amber Deck](docs/assets/amber-theme.png) |

---

## Installation

1. Download the signed release APK (**less than 4 MB**) from **[GitHub Releases](https://github.com/Adrianmix/drivedeck/releases/latest)** or the **[Google Drive mirror](https://drive.google.com/drive/folders/196GX2ee9nSW1_Mhn1pv0rtQXap5h1QKl?usp=sharing)**.
2. Install on any Android **8.0+ (API 26+)** head unit or landscape display (optimized for `1024×600` to `1920×1080`).
3. On first launch, grant **Location**, **Music Library**, **Notification Access**, and optionally **Bluetooth** (Android 12+) and **Audio Visualizer**.
4. Open **App Settings → Diagnostics → Default Home App** to set DriveDeck as your launcher and enable **Launch on Boot**.

Future updates are delivered automatically inside the app via the floating update banner or **Settings → About → Check Updates**.

---

## Tech Stack

| Property | Value |
| --- | --- |
| Application ID | `com.aistudio.drivedeck.vrmkpx` |
| Current Release | `v3.45` (`versionCode 57`) |
| Download Size | **Less than 4 MB** (signed R8 release APK) |
| Minimum / Target SDK | Android 8.0 (API 26) / Android 14 (API 34) |
| Compile SDK | API 36.1 |
| UI & Architecture | Kotlin, Jetpack Compose, Material 3, Coroutines/Flow |
| Media Engine | Media3 ExoPlayer (background `MediaSessionService`) |
| QR Generation | ZXing Core (100% offline) |
| Build Tools | AGP 9.1.1, Gradle 9.3.1, JDK 21 |
| API Keys Required | **None** |

---

## Building & Releasing

### GitHub Actions (Signed Release APK)

Push a version tag to build a signed R8 release APK and publish it directly to **GitHub Releases**:

```bash
git tag v3.45
git push origin v3.45
```

Configure these three repository secrets under **Settings → Secrets and variables → Actions** (key alias: `upload`):

| Secret Name | Value |
| --- | --- |
| `RELEASE_KEYSTORE_BASE64` | Base64-encoded `.jks` / `.keystore` file (`base64 -w 0 my-upload-key.jks`) |
| `RELEASE_STORE_PASSWORD` | Keystore password |
| `RELEASE_KEY_PASSWORD` | Password for the `upload` key alias |

### GitHub Pages Website

The website lives in `docs/` and auto-deploys via `.github/workflows/deploy-pages.yml` on every push to `main`. In **Settings → Pages**, set **Source** to **GitHub Actions**.

### Build Locally

```bash
tr -d '\r\n ' < debug.keystore.base64 | base64 --decode > debug.keystore
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
```

---

## Permissions

- `INTERNET`, `ACCESS_NETWORK_STATE`, `ACCESS_WIFI_STATE` — Wi-Fi status, keyless weather (`wttr.in`, `Open-Meteo`, `MET Norway`), reverse-geocoding fallbacks (`Nominatim`, `Photon`, `BigDataCloud`), map tiles, and GitHub update checks.
- `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION` — GPS speedometer, trip computer, street lookup, local weather, and Wi-Fi SSID.
- `BLUETOOTH` (API ≤ 30) / `BLUETOOTH_CONNECT` (API 31+, `neverForLocation`) — Bluetooth status & connected device name.
- `RECORD_AUDIO`, `MODIFY_AUDIO_SETTINGS` — Android `Visualizer` FFT capture for audio-reactive album art glow (falls back smoothly when restricted).
- `BIND_NOTIFICATION_LISTENER_SERVICE` — external media controls, album art, queue, and turn-by-turn navigation notifications.
- `REQUEST_INSTALL_PACKAGES` — one-tap installation of signed updates downloaded inside the app.

---

## Credits & History

- Map data © [OpenStreetMap](https://www.openstreetmap.org/copyright) contributors.
- Routing powered by OSRM, Valhalla, and BRouter public instances.
- Full release notes: **[CHANGELOG.md](CHANGELOG.md)**.

<div align="center">

If DriveDeck improves your drive, please consider giving the repo a ⭐ **Star** on GitHub!

</div>
