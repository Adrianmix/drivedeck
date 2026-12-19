# Changelog

All notable changes to **DriveDeck** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions correspond to `versionName` (`versionCode`) in `app/build.gradle.kts`.

## [2.0] (versionCode 5) — 2026-12-19

Major driving utility, Drive Journal, and Iran-friendly weather/geocoding fallback update.

### Added
- **Iran-Friendly Weather & Street/City Fallbacks:** Keyless fallback chain (`wttr.in` → `Open-Meteo` → `MET Norway`) for live weather and (`Android Geocoder` → `OpenStreetMap Nominatim` → `Komoot Photon` → `BigDataCloud`) for street and city lookup, plus offline NOAA sunrise/sunset calculation.
- **Drive Journal:** Full-screen local journal (`drive_journal.json`) for saved trips, fuel stops, service records, and notes with category filter chips, summary pills, inline composer, and automatic saving when resetting trips ≥ 100 m (no backup/restore UI).
- **Persistent Odometer & Dual Trip Meters:** Tracks lifetime odometer and independent `Trip A` / `Trip B` counters persisted across restarts.
- **Auto Day/Night by Sun & Night Clock:** Automatically follows local sunrise/sunset when brightness is set to `Auto`, and adds a glare-free dimmed **Night Clock** overlay with live speed, date, temperature, and street/city line.
- **Auto-Show Live Navigation Card:** Automatically slides the Quick Apps card to active turn-by-turn navigation notifications when a route starts and returns when navigation ends.
- **Car-Friendly Media Gestures & Bluetooth Auto-Play:** Swipe left/right on album art to skip next/previous, double-tap to play/pause, single-tap to open the player, and optionally resume playback when Bluetooth audio connects.
- **Interactive Top Bar Shortcuts:** Tapping the clock toggles 12h/24h format (with date underneath), tapping Wi-Fi/Network opens the internet panel/Wi-Fi settings, tapping Bluetooth opens Bluetooth settings (or requests permission), and tapping the moon icon launches **Night Clock**.

### Fixed
- **RTL Telemetry Isolation:** Wrapped numeric telemetry values, clocks, temperatures, and units in LTR layout direction so speedometers, Trip A/B counters, and journal metrics never reverse on RTL locales while preserving RTL street names and Persian notes.

## [1.3] (versionCode 4) — 2026-12-19

Music player layout alignment and scrolling text polish.

### Added
- **Auto-Scrolling Track Metadata:** Added smooth `basicMarquee` horizontal scrolling on long track **titles**, **artist names**, and **album labels** (resets cleanly on track changes and stays static when text fits).

### Changed
- **Docked Player Controls & Top Music Info:** Anchored album artwork and track info cleanly toward the top of the music card while docking the seekbar, timestamps, and playback transport buttons firmly to the bottom.
- **Tighter Seekbar & Timestamp Spacing:** Reduced the stacked seekbar section height from `88dp` to `52dp` so elapsed/total timestamps sit right beneath the seekbar line while preserving a full `48dp` touch target on the remaining/total toggle.

## [1.2] (versionCode 3) — 2026-12-19

Responsive music player fix across all phone sizes and cockpit themes.

### Fixed
- **Music Player Overlap on Compact Screens & Split Themes:** Rebuilt `MediaCard` height budgeting to reserve exact space for the seekbar, timestamps, and bottom transport bar, size the album artwork dynamically around its visualizer halo so it never overlaps adjacent controls, merge the **Playlist** button into the hero row on compact heights, and place elapsed/remaining timestamps inline beside the seekbar when vertical headroom is tight.
- **LTR Playback Controls on RTL Locales:** Forced standard left-to-right ordering on the seekbar and transport buttons (`Shuffle`, `Previous`, `Play/Pause`, `Next`, `Repeat`) while keeping track title, artist, and album text direction automatic (`TextDirection.Content`) for Persian/Arabic tracks.

## [1.1] (versionCode 2) — 2026-12-19

Major cockpit theme, App Settings, and navigation update.

### Added
- **Dedicated About Tab** next to **System** in **App Settings** featuring a brief app overview, full version/build badge (`Version 1.1 (Build 2)`), system diagnostics pills (**Cockpit**, **Units**, **Sync**), a copyable support email (`m.pouhassani@gmail.com` via `support_email` in `strings.xml`) with one-tap **Email** action (falls back to copying if no email app is installed), and an **in-app Changelog** timeline.
- **4 New Cockpit Themes & Layouts** alongside **Classic** *(Cyan · Left Rail)*: **Sport GT** *(Crimson · Dial Left)*, **Riviera EV** *(Mint · Right Rail)*, **Amber Deck** *(Gold · Bottom Dock)*, and **Nordic** *(Indigo · Wide Strip)* — all supporting `Auto` / `Light` / `Dark` brightness modes with distinct palettes, card geometry, and popover anchoring.
- **Horizontal Bottom Dock (`NavigationDockBar`)** for the **Amber Deck** layout and mirrored right-rail popover placement for **Riviera EV**.
- **Dedicated Themes Tab** in App Settings with a live hero cockpit preview, inline `Auto` / `Light` / `Dark` brightness switches, and an adaptive 5-theme gallery with miniature layout previews.
- **Swipeable Live Navigation Notifications** in the Quick Apps card using a `HorizontalPager`, allowing left/right swiping between pinned Quick Apps and active navigation notifications (Google Maps, Waze, Neshan, and compatible apps) with `NotificationListenerService` rebind fallback, `RemoteViews` text extraction fallback, and accented app icon badges.
- **Persian / Arabic Street Name Support:** Bundled the **Vazirmatn** font and automatic RTL content direction for street names displayed under the speedometer.
- **Media Control Animations:** Added tactile spring press/click animations to the hero media player transport buttons.

### Changed & Optimized
- **Redesigned App Settings Console:** Upgraded from a cramped side-navigation layout to a full-width, top-tab floating automotive console (**Display**, **Themes**, **Driving**, **Media**, **System**, **About**) with tuned pill spacing so every tab stays easy to reach on wide, short head-unit displays.
  - **Display:** Brightness mode cards, active theme spotlight (*Browse 5 Themes*), fullscreen live frame preview toggle, and sidebar button order.
  - **Driving:** Side-by-side unit and speed limit controls, 3-zone visual alert bar (*Normal*, *Caution*, *Over limit*), and quick preset tiles.
  - **Media:** 5-across visualizer style gallery and live media/navigation sync status banner.
- **Settings Gear Popover:** Upgraded with icon badges and descriptive subtitles for *System Settings* and *App Settings*.
- **Visualizer Labels:** Aligned display labels with the in-app style gallery (`Ambient Glow`, `Pulse Rings`).
- **Version Bump:** Updated `versionName` to `1.1` and `versionCode` to `2`.

### Fixed
- **Speedometer Street Name Layout:** Resolved cropping, squeezing, and descender clipping on smaller landscape screens.
- **Navigation Notification Visibility on Home:** Fixed empty-field notification parsing via `RemoteViews` fallback, listener rebinding (`requestRebind`), and swipe gesture / page indicator layout in the Quick Apps container.
- **Preview & Emulator Updates Not Applying:** Restored the default Gradle APK output filenames (`app-debug.apk` / `app-release.apk`) so the preview emulator installs new builds properly, while GitHub Actions continues packaging versioned artifacts (`DriveDeck-v1.1-debug.apk` / `DriveDeck-v1.1-release.apk`).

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
