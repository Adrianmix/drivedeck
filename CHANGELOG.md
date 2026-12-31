# Changelog

All notable changes to **DriveDeck** are documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions correspond to `versionName` (`versionCode`) in `app/build.gradle.kts`.

## [3.45] (versionCode 57) — 2026-12-31

Fixes clipped **Dashboard Clock** faces on the main speedometer card, moves Dashboard Clock controls into **Settings → Themes**, unifies face colors with the active DriveDeck theme, and adds a **Show Shamsi Calendar Only** option.

### Fixed
- **Dashboard Clock Face Sizing (`SpeedometerClockFace`):** Replaced post-layout `graphicsLayer` scaling with dedicated responsive faces (`DashboardResponsiveClockFace`, `DashboardAnalogClock`, `DashboardFlipRetroClock`, `DashboardHudClock`, `DashboardFramedDigitalClock`) sized directly to the card pane constraints so every clock face fits cleanly with balanced padding and zero clipping.

### Changed
- **Dashboard Clock Settings (`AppSettingsThemeCards`, `AppSettingsOverlay`):** Removed the face-switcher chip from the main speedometer clock card and added a **Dashboard Clock** section under **Settings → Themes** with an independent mode toggle and 2×3 live preview face picker.
- **Uniform Theme Palette (`SpeedometerClockFace`, `NightClockStyleCard`):** All 6 Dashboard Clock faces now strictly use the active DriveDeck theme colors via `rememberDashboardClockPalette()`, both on the dashboard card and in Settings previews.

### Added
- **Shamsi Calendar Only (`ShamsiDate`, `LauncherPreferences`, `SystemSettingsSection`):** Added a persisted `shamsiOnlyDate` toggle under **Shamsi Date** in **Settings → System** that hides the Gregorian weekday/date on both the Dashboard Clock card and Night Clock when Shamsi Date is active.

## [3.44] (versionCode 56) — 2026-12-31

Replaces tapping the main speedometer to toggle `km/h`/`mph` (still available in **Settings**) with a smooth full-card switch to **Clock, Date & Weather** mode using all 6 Night Clock styles independently.

### Changed
- **Speedometer Card Tap Mode (`SpeedometerCard`, `SpeedometerClockFace`):** Tapping the speedometer gauge now smoothly transitions the entire card between **Speedometer** and **Clock / Date / Weather** mode (tap anywhere on the clock face to return to the gauge). Keeps **Trip A/B**, **Journal**, and **Reset Trip** buttons working independently while in speedometer mode.
- **Independent Dashboard Clock Style (`LauncherPreferences`, `LauncherViewModel`):** Added persisted `showClockOnSpeedometer` and `dashboardClockStyle` preferences completely separate from **Night Clock**, reusing all 6 clock face renderers (`Digital Clean`, `Analog Chrono`, `Analog Minimal`, `Flip Retro`, `Dash HUD`, `Night Red`) with theme-aware colors, Shamsi date support, live weather, and an inline style switcher chip.

## [3.43] (versionCode 55) — 2026-12-30

Adds an automatic startup update checker with a floating new-version dashboard banner and built-in signed APK downloading and installation directly inside DriveDeck.

### Added
- **Auto Update Checker & Shared State (`AppUpdateManager`):** Automatically checks GitHub Releases (`releases/latest`) once every 12 hours shortly after startup (controllable via **Auto-check updates** inside **Settings → About**), sharing live check and download status across the dashboard and About page.
- **Floating New-Version Banner (`AppUpdateBanner`):** Displays a compact dismissible top banner on the dashboard when a newer release is available (hidden during Night Clock and App Settings), with live progress bar, cancel/retry, and one-tap **Install**.
- **In-App APK Downloader & Installer (`AppUpdateChecker`, `FileProvider`, `REQUEST_INSTALL_PACKAGES`):** Selects the signed release `.apk` asset from GitHub Releases, validates HTTPS GitHub hosts/redirects, streams to app-private `cacheDir/updates/`, and launches Android's package installer (prompting for unknown-sources install permission on Android 8.0+ if not yet granted).

### Removed
- **About Page Mini Status Pills:** Removed the 3 mini status tag chips under **Device & Status** for a cleaner readout.

## [3.42] (versionCode 54) — 2026-12-30

Redesigns **Settings → About** with a two-column landscape hero card, live GitHub release update checking, phone-scannable QR codes, quick links, copyable debug info, recent release highlights, and expandable open-source credits.

### Added
- **2-Column Hero & Live Status (`AppSettingsAboutSection`, `AboutDeviceInfo`):** Pairs the app icon, name, tagline, version/build pill, and inline **Check Updates** control with a live **Device & Status** panel showing model, Android version/API, display resolution, total RAM, active theme, speed units, and notification sync state.
- **Live GitHub Update Checker (`AppUpdateChecker`):** Checks `https://api.github.com/repos/Adrianmix/drivedeck/releases/latest` on tap and displays up-to-date status, a new-version download button, or a concise error message.
- **Phone-Scannable QR Code Modal (`AboutQrCodeDialog`, `QrCodeBitmap`):** Generates crisp offline QR codes (via ZXing Core) with tabs for **GitHub**, **Releases**, and **Website**.
- **Quick Links, Release Notes & Credits (`AppSettingsAboutDialogs`):** Adds a responsive quick-links grid (**GitHub Repo**, **Releases**, **Report a Bug**, **Website**, **Scan QR Code**, **Copy Debug Info**), an expandable **What's New** release highlights card, expandable **Credits & Open-Source Licenses** rows, and a **Creator & Privacy** footer.

## [3.41] (versionCode 53) — 2026-12-30

Refines the **Night Clock** side cards and fade behavior, and keeps the built-in **DriveDeck Music** player visible and ready right from first launch with a compact bottom permission banner.

### Changed
- **Night Clock Side Cards (`NightClockSidePanels`, `NightClockOverlay`):** Removed the outer borders from both the left media box and right turn-by-turn box, disabled tap-to-open-map on the turn-by-turn card so it is display-only, and faded the top-right close button out together with the bottom return hint.
- **Built-In Player Ready on First Launch (`MediaCard`, `LauncherViewModel`):** Always shows the player card on the main screen from the start instead of replacing it with the full-card notification access prompt, automatically scans and preloads local music on launch when permission is available, and displays a sleek compact permission banner at the bottom of the player for missing music or notification access.

## [3.40] (versionCode 52) — 2026-12-30

Reimagines **Night Clock** with a spacious 3-zone landscape layout, swipeable live clock face picker, full per-element visibility toggles (from **Clock Only** to **All Visible**), custom brightness gestures, and night driving automations.

### Added
- **3-Zone Side Layout (`NightClockOverlay`, `NightClockSidePanels`):** Keeps extras clean and uncluttered by placing a dimmed **Media Control Box** on the left (tap once to smoothly expand playback controls while the clock glides right; auto-dims back after 6 seconds) and a dimmed **Turn-by-Turn Navigation Box** on the right (supports built-in OSM routes and external navigation notifications).
- **Hold-to-Switch Face Picker (`HorizontalPager`):** Press and hold on the clock to swipe through all 6 live clock faces, previewing each in real time with dot indicators and one-tap selection.
- **Full Per-Element Toggles & Presets (`NightClockSettingsExtras`):** Added **Clock Only** and **All Visible** quick presets plus individual switches for Date, Seconds, Speed, Speed Limit Alert, Weather, Street/City, Compass Heading, Trip Info, Status Dots (GPS/BT/NET), Left Media Box, Right Turn-by-Turn Box, and Auto-Fade Hint.
- **Display, Tint & Driving Extras:** Added global **Default / Night Red / Amber** color tint overrides for all styles, real scoped **Custom Night Brightness** with vertical swipe-to-dim and brightness pill, **Anti-Burn-In Pixel Shift**, **Windshield HUD Mirror**, **Double-Tap to Exit**, animated **Flip Retro** split-flap roll, pulsing speed limit alerts, **Auto-Open at Sunset**, and **Idle Auto-Open** timers (`Off / 2m / 5m / 10m`).

### Changed
- **Adaptive Clock Ticker & Auto-Scaling:** Scales clock faces smoothly for 7"–12" displays via `BoxWithConstraints` and ticks every second only when an analog face, seconds readout, or face picker is active (minute-aligned otherwise).

## [3.39] (versionCode 51) — 2026-12-30

Makes the built-in **DriveDeck Music** player remember where you left off across restarts and play independently in the background, replaces the glitchy crossfade with a clip-free prebuffered blend (with no fade on manual skips), and fixes **Auto-Play on Start** for local music.

### Fixed
- **Remembers Last Song, Queue & Position (`LocalMusicPlaybackStore`):** Persists the active track ID/URI, queue order, playback position, shuffle, and repeat mode automatically while playing (every 3s), on pause, seek, track change, settings change, and car power-off/task removal. Resumes from the exact saved song and timestamp instead of resetting to track #1.
- **Independent Background Playback (`LocalMusicRuntime`):** Moved `LocalMusicController` into a process-scoped runtime singleton so opening App Settings, changing themes, navigating launcher panels, or switching to other apps never stops music, kills the playback service, or resets the playlist.
- **Glitch-Free Crossfade & Exact Fade Behavior (`LocalMusicController`):** Replaced the transient tail-player crossfade (which re-seeked the playing song and caused audio spikes, hiccups, and clips) with a dual-player **prebuffered standby role-swap** that waits for `STATE_READY` before blending on a smooth 60 Hz monotonic clock with non-clipping cosine S-curve gains (`gainIn + gainOut == 1.0`). Added a brief silence hold on pause to prevent AudioTrack flush pops, and ensured **manual track skips** (`Previous`, `Next`, selecting a track) switch immediately with **no fade or crossfade**.
- **Auto-Play on Car Start & Bluetooth (`LauncherViewModel`):** Fixed the startup race where `autoPlayOnStart` checked the empty library before scanning finished and gave up. It now waits for the local library scan/restore (with retries for slow head-unit storage mounts), starts idempotently behind **Night Clock** if enabled, resumes from the saved position, and also supports the built-in player for **Bluetooth Auto-Play**.

## [3.38] (versionCode 50) — 2026-12-30

Refines the **Playlist** and built-in **Music Panel** for faster, roomier car head-unit browsing with compact icon actions, a side-by-side two-pane Music Panel, album art thumbnails in lists, and a live USB removable storage music filter button.

### Added
- **USB Removable Storage Music Button (`Music Panel`):** Added a **USB** icon button alongside **Add Folder** and **Rescan** in the Music Panel header. It enables automatically when a removable USB drive is connected (with live hot-plug mount/unmount detection), and tapping it scans and displays **USB music only** (tap again to return to all music). Added volume-aware `MediaStore` scanning plus a readable directory fallback for head units that mount USB drives without indexing them.
- **Album Art Thumbnails in Music & Playlist Lists (`TrackArtworkThumbnail`):** Displays async cached album art thumbnails (bounded `LruCache`, off-main-thread decoding capped at `96 px` `RGB_565`) across **Music Panel** songs, playlist, drilldown, albums, and artists lists as well as **Playlist** overlay rows.

### Changed
- **Compact Playlist Toolbar (`PlaylistOverlay`):** Replaced the full-width **Play All** and **Shuffle** buttons above the track list with compact icon-only buttons aligned beside the slim **Playlist | Browse** switcher, giving the song list more vertical space.
- **Two-Pane Side-by-Side Music Panel (`MusicPanelOverlay`):** Split the built-in Music Panel on wide/landscape displays into a left control pane (compact **Mini Player** with Previous / Play-Pause / Next, search field, track count with icon-only **Play All** & **Shuffle** buttons, and a 2-column category grid) and a right full-height scrollable music list, while keeping a stacked fallback on narrow portrait screens.

## [3.37] (versionCode 49) — 2026-12-30

Fixes weather staying stuck on **Loading…** and street names never resolving on Android 13+ devices when the platform `Geocoder` fails or stalls, and adds a Google Drive APK releases button to the project landing page.

### Fixed
- **Weather Stuck on Loading & Missing Street Names (`WeatherTracker`):** Implemented `Geocoder.GeocodeListener.onError` on Android 13+ (previously omitted, causing an infinite suspend when Android's built-in Geocoder errored on devices without Google services or where it is blocked), added a `2.5s` timeout around both API 33+ and legacy Geocoder lookups so fallbacks (**Nominatim → Photon → BigDataCloud → offline cache**) always run promptly, updated the weather UI immediately without waiting for reverse geocoding, and ensured `cancel()` resets `isLoading`.

### Changed
- **Landing Page Google Drive Releases Button (`docs/index.html`):** Added **Google Drive APKs** buttons pointing to the shared APK release folder alongside GitHub Releases and updated the page version badge to `v3.37 (Build 49)`.

## [3.36] (versionCode 48) — 2026-12-30

Makes the navigation pointer track smoothly without falling behind while driving, adds selectable routing and weather service providers with live ping diagnostics (defaulting to Auto fastest-reachable selection), and speeds up route failover when servers are blocked or rate-limited.

### Added
- **Selectable Routing & Weather Services with Live Pings (`App Settings → Diagnostics`):** Added a **Routing & Weather Services** card with a parallel **Ping** probe, live latency/status badges (`ms`, `Blocked`, `Rate limit`, `DNS failed`, `Timeout`), and tappable options defaulting to **Auto (Fastest)** for both **Routing** (`OSRM (.de)`, `OSRM (.org)`, `Valhalla (.de)`, `BRouter (.de)`) and **Weather** (`wttr.in`, `Open-Meteo`, `MET Norway`). Selections persist across restarts and backup/restore, and manual weather switches refresh immediately.
- **Auto Provider Ranking by Health & Latency:** Updated `OsmMapRepository` and `WeatherTracker` to rank **Auto** candidates by reachability and lowest measured ping/RTT (remembering the last working provider) while respecting explicit manual locks.

### Fixed
- **Lagging Navigation Pointer & Slow Route Redraw:** Lowered GPS update intervals (`500 ms`, `250 ms` min, `0 ms` batch delay), added displacement-based bearing fallback when hardware omits heading, replaced the fixed `900 ms` pointer glide with a crisp adaptive duration (`140–380 ms`) matched to actual fix cadence, tightened heading/rotation animations (`220 ms`), and pre-projected route polylines in normalized unit-world space with viewport culling and pixel simplification inside `OsmMapCard`.
- **Second-Destination Routing Failures:** Applied consistent cooldown tracking across all 4 routing engines (including Valhalla and BRouter), shortened network timeouts (`4.5s` connect / `8s` read) so blocked hosts fail over rapidly instead of stalling, and reset `lastRerouteAtMs` and `isRerouting` inside `clearRoute()`.

## [3.35] (versionCode 47) — 2026-12-30

Makes the built-in **DriveDeck Music** player the default choice inside the Music Player Picker and Default Apps settings, and ensures the Playlist overlay always opens on the opposite side of the player across every dashboard theme.

### Changed
- **Built-in Default in Music Player Picker:** Added **DriveDeck Music** (`LocalMusicConstants.LOCAL_SOURCE_PACKAGE`) at the top of the **Music Player Picker** as the default selection when no external player is set, synced **App Settings → System → Default Apps → Music** to display **DriveDeck Music**, and routed selecting/launching it directly into the built-in player and Music Panel without treating it as an external Android package.
- **Playlist Always Opens Opposite the Player:** Updated dashboard layout placement in **Sport GT** (`PERFORMANCE`), **Riviera EV** (`EMERALD_EV`), **Titanium**, and narrow fallback layouts so opening the **Playlist** panel appears over the speedometer side rather than covering the media player card.

## [3.34] (versionCode 46) — 2026-12-30

Fixes the foreground service force-close crash during built-in music playback and eliminates main-thread visualizer stalls that could trigger an ANR dialog.

### Fixed
- **Foreground Service Crash (`ForegroundServiceDidNotStartInTimeException`):** Updated `LocalMusicPlaybackService` to create a silent media notification channel, promote immediately to foreground with `FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK` inside `onStartCommand()`, use a valid monochrome vector icon (`ic_music_notification`), override `onUpdateNotification()` to prevent duplicate notifications, safely stop itself if started without an active session, and wire notification-shade Previous / Play-Pause / Next controls directly to `LocalMusicController`.
- **Main-Thread ANR / Freeze Risk:** Moved `AudioVisualizerMonitor`'s native `Visualizer` creation and release IPC calls onto a dedicated serial background thread (`drivedeck-visualizer`) with clean executor shutdown in `LauncherViewModel.onCleared()`.
- **Lifecycle & Null-Safety Hardening:** Guarded all fade-in/fade-out/skip coroutines in `LocalMusicController` against released `ExoPlayer` instances, synced `isServiceRunning` across service stops/restarts, and replaced unsafe `!!` assertions in `WeatherTracker` with local non-null checks.

## [3.33] (versionCode 45) — 2026-12-30

Sets DriveDeck's built-in music player as the default audio source, adds a first-launch permissions setup modal with automatic music scan & first-track preload, replaces Queue with a populated Playlist view, and removes the duplicate DriveDeck player chip.

### Added
- **First-Launch Permissions Setup Modal:** Shows a car-friendly setup modal on the very first launch covering **Location & GPS**, **Music Library**, **Audio Visualizer**, **Bluetooth Status** (Android 12+), and **Notification Access**, with individual **Allow** / **Open** controls, live **Granted** status updates on resume, **Grant All**, **Later**, and **Start Driving** actions.
- **Auto-Scan & Ready-to-Play Preload:** Once music library permission is granted, DriveDeck automatically scans local songs and stages the first track paused inside the player (with album art and duration loaded, without allocating `ExoPlayer` until Play is tapped).

### Changed
- **Built-in Player as Default:** DriveDeck Music is now selected by default so local songs are immediately ready without requiring a third-party app.
- **Playlist Replaces Queue:** Renamed the **Queue** tab to **Playlist** in both the Music Panel and the dashboard Playlist overlay, automatically showing all scanned local songs when nothing is playing yet.

### Fixed
- **Duplicate DriveDeck Player Source Chip:** Filtered DriveDeck's own package name and `LocalMusicPlaybackService` session out of external `MediaSessionManager` results so **DriveDeck Music** only appears once in the player source switcher.

## [3.32] (versionCode 44) — 2026-12-30

Adds a built-in local music player with DSP/equalizer session support, smooth fades & optional crossfade, a dedicated Music Panel on the sidebar, and updates the GitHub repository URL to `drivedeck`.

### Added
- **Built-in Local Music Player (Media3 ExoPlayer):** Plays local audio files directly inside DriveDeck without requiring a third-party music app, with lazy player allocation, background `MediaSessionService` playback (steering-wheel controls, audio focus, becoming-noisy pause), and seamless switching alongside external apps (`Spotify`, `YouTube Music`, `Poweramp`, `jetAudio`, Bluetooth).
- **DSP / Equalizer Session & Direct Visualizer Hook:** Keeps a single persistent `audioSessionId`, broadcasts `ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION` / `CLOSE`, passes `EXTRA_AUDIO_SESSION` when opening the **EQ** button, and attaches `AudioVisualizerMonitor` directly to the local player session for crisp live FFT capture (with automatic fallback to global mix `0`).
- **Fade & Optional Crossfade:** Added **Fade on Play / Pause / Skip** (smooth cosine volume ramp) and configurable **Track Crossfade** (`Off` / `2s` / `4s` / `6s`, automatically bypassed in Performance Mode and Repeat-One) inside **App Settings → Media → Built-in Music Player**.
- **Dedicated Music Panel & Sidebar Icon (`RailButtonId.MUSIC`):** Added a customizable **Music** icon to the sidebar/dock opening a car-friendly panel with **Songs**, **Albums**, **Artists**, **Folders**, and **Queue** tabs, live search, **Play All** / **Shuffle**, **Rescan**, runtime audio permission prompt, zero-permission **Pick Folder** (SAF) option, and a bottom mini now-playing bar.

### Fixed
- **GitHub Repository URL:** Updated all repository links from `github.com/Adrianmix/drivedesk` to `github.com/Adrianmix/drivedeck` across `strings.xml`, `docs/index.html`, and `docs/script.js`.

## [3.31] (versionCode 43) — 2026-12-28

Improves OFF-state switch toggle contrast across all cockpit themes and updates the About GitHub repository URL.

### Fixed
- **Clearer OFF-State Switch Toggles:** Added a shared `driveDeckSwitchColors()` helper used by all switches in **App Settings** so OFF toggles have a clearly lifted neutral track, crisp outline, and bright thumb instead of blending into the dark card background and looking blocked.
- **GitHub Repository URL:** Updated `github_repo_url` in **App Settings → About** to `https://github.com/Adrianmix/drivedesk`.

## [3.30] (versionCode 42) — 2026-12-28

Improves default Home launcher recognition on car head units and prevents automatic playback from stealing the foreground on startup.

### Fixed
- **Dedicated `HOME` Intent Filter:** Separated `CATEGORY_HOME` + `CATEGORY_DEFAULT` from `CATEGORY_LAUNCHER` into its own `<intent-filter>` in `AndroidManifest.xml` so custom car head-unit ROMs always recognize DriveDeck as a Home launcher.
- **Home Task Flag on Boot Launch:** Updated `BootCompletedReceiver` to launch `MainActivity` with `ACTION_MAIN` and `CATEGORY_HOME`.
- **Auto-Play Opening Music Player Over Launcher:** Gated `schedulePlayerWakeIfNeeded()` behind `allowActivityWake` so **Auto-Play on Car Start** and **Auto-Play on Bluetooth** wake playback in the background (via media session, Poweramp service/API, and broadcasts) without launching the music app's screen over DriveDeck.

## [3.29] (versionCode 41) — 2026-12-28

Eliminates lag after repeated launches, filters stale/coarse GPS fixes so the map tracks accurately, keeps Map driving state intact across Player ↔ Map swipes, and adds GPS source & accuracy to Diagnostics.

### Added
- **GPS Source & Accuracy in Diagnostics:** Added a **GPS source** row (e.g., `gps · ±5 m`, `fused · ±12 m`, `network · ±850 m`) to **App Settings → Diagnostics → GPS, Network & Weather** and the copyable full diagnostics report.

### Fixed
- **Wrong or Frozen Map Location While Speedometer Works:** Added fix-quality filtering in `SpeedometerTracker` to reject `NaN`/Null Island `(0, 0)` coordinates, cached lookups overwriting live fixes, out-of-order timestamps, and coarse network/cell fixes overwriting recent GPS fixes (while still supporting budget head units that omit accuracy).
- **Map Resetting to Static Overview on Tab Switch:** Preserved `OsmMapSessionState` (camera center, zoom, GPS follow, driving mode, heading-up, and active navigation state) across Player ↔ Map pager disposals so returning to the Map tab keeps tracking live GPS.
- **Lag After Repeated Launches:** Replaced the 60 fps `OsmMapCard` recomposition/prefetch storm with draw-phase marker gliding and discrete tile-index prefetch keys, switched stationary tile filtering to `FilterQuality.Medium`, capped concurrent tile downloads/remaps with a `Semaphore` (`3` low-RAM / `5` standard) cancelled cleanly in `cancelPending()`, fixed partial legacy `LocationListener` leaks on restart, guarded duplicate Bluetooth profile proxy bindings in `SystemStatusMonitor`, and skipped redundant main-thread artwork scaling/accent scans in `MediaSessionHelper` when the bitmap `generationId` is unchanged.

## [3.28] (versionCode 40) — 2026-12-28

Resilient turn-by-turn routing with BRouter & real failure diagnostics, reliable Poweramp resume after pause, and sharper album art for jetAudio and other players.

### Added
- **Independent BRouter Routing Engine (`brouter.de`):** Added keyless `GET /brouter` (`profile=car-fast&format=geojson&timode=3`) alongside **OSRM** (`routing.openstreetmap.de` & `router.project-osrm.org`) and **Valhalla** (`valhalla1.openstreetmap.de`), with full `VoiceHint` decoding and geometric turn-step fallback so driving directions survive single-host blocks or timeouts.
- **Valhalla `GET` Fallback:** When a carrier, proxy, or VPN drops `POST` bodies, DriveDeck automatically retries Valhalla via `GET /route?json=...`.
- **Last Route Check in Diagnostics:** Added per-endpoint routing diagnostics (e.g., `OSRM(.de): HTTP 403 · OSRM(.org): Timed out · Valhalla: DNS lookup failed · BRouter: OK`) to **App Settings → Diagnostics → Map & Offline Cache** and the copyable full diagnostics report.

### Fixed
- **Misleading VPN Routing Errors:** Replaced the generic `"Check connection or VPN"` alert with exact short error causes (`DNS lookup failed`, `Timed out`, `SSL/TLS error`, `Connection refused`, `HTTP 429/403`, or `NoRoute`) and pointed users to **Diagnostics** for per-server details.
- **Poweramp Closing / Unresponsive After Pause:** Added `FLAG_INCLUDE_STOPPED_PACKAGES` and `FLAG_RECEIVER_FOREGROUND` to Poweramp API and legacy media broadcasts, added `PlayerService` wake fallback for `CMD_RESUME`/`CMD_TOGGLE_PLAY_PAUSE`, prioritized Poweramp's API directly when its session disappears, added a 650 ms resume verification check for stale/stopped `MediaSession`s, and added a **Keep Service** tip inside the Diagnostics Poweramp card.
- **Low-Quality Album Art (jetAudio & Similar Players):** Raised artwork resolution cap to **512 px** (**320 px** on low-RAM units), selected the largest bitmap across `MediaMetadataCompat`, platform `MediaMetadata`, and notification `BigPictureStyle` / `largeIcon` extras, added async high-resolution local URI decoding (`METADATA_KEY_ALBUM_ART_URI` / `ART_URI` / `DISPLAY_ICON_URI`), and preserved existing sharper art during same-track metadata updates.

## [3.27] (versionCode 39) — 2026-12-28

Reorganized App Settings across all tabs, added 4 new styles (completing 2×3 galleries), unified Shamsi date, added Visualizer Idle Mode toggle, and updated About to point to the open-source GitHub repository.

### Added
- **6th Styles Across All Galleries:**
  - **Titanium** cockpit theme (`DashboardTheme.TITANIUM` — brushed steel palette, Speedometer top-left, Media top-right, wide Quick Apps strip bottom).
  - **Night Red** Night Clock style (`NightClockStyle.NIGHT_RED` — dark-adaptation crimson digital face).
  - **Twin Arc** speedometer style (`SpeedometerStyle.HORIZON_DUAL` — symmetrical dual curved arc gauge).
  - **Starlight Dots** visualizer style (`VisualizerStyle.SPECTRUM_DOTS` — radial dot equalizer ring).
- **Visualizer Idle Mode Toggle (`Active` / `Off`):** Added `visualizerIdleMode` preference (default `true`) in **App Settings → Media**. When set to **Off**, the visualizer pauses gently while media is paused and reveals the **Visualizer Intensity** slider.
- **Open Source GitHub Card:** Added an **Open Source** card in **App Settings → About** linking to `github_repo_url` with one-tap **Open** and **Copy** buttons.

### Changed
- **Display Tab:** Simplified **Brightness Mode** buttons to compact icon + title pills (no mini previews), moved **Performance Mode** and **Home Clock Shamsi Date** to **System**, and grouped **Sidebar Position**, **Sidebar Alignment**, and **Sidebar Buttons** into a dedicated **Sidebar Settings** card (renaming "Rail" wording to **Sidebar**).
- **Themes Tab:** Removed the top active-theme hero banner, arranged all 6 cockpit themes and 6 Night Clock styles into clean **2×3** grids, renamed the Night Clock action button from `Open` to **Preview**, and removed duplicate sidebar/Shamsi controls.
- **Driving Tab:** Arranged all 6 speedometer styles into a **2×3** grid, stacked **Speed Unit** full-width above **Speed Limit Alert** (removing empty space), added numeric scale labels under the 3-zone bar, placed **Speed Limit Chime** inside **Speed Limit Alert**, and moved **Offline Areas** to **System**.
- **Media Tab:** Arranged all 6 visualizer styles into a **2×3** grid and moved **Visualizer Intensity** inside the `!visualizerIdleMode` condition.
- **System Tab:** Compacted **Default Apps** into a single row (4 across on wide screens, 2×2 on narrow), removed **Battery Optimization** (kept in **Diagnostics**), unified both Shamsi toggles into one **Shamsi (Solar Hijri) Date** switch controlling both the home clock and Night Clock, and added **Performance Mode** and **Offline Areas**.
- **About Tab:** Replaced the placeholder car icon with the actual installer app icon (`#0D1117` backdrop) and removed personal email and the in-app changelog in favor of the open-source GitHub repository card.

## [3.26] (versionCode 38) — 2026-12-28

Smooth GPS dot, navigation arrowhead, and follow camera motion between fixes.

### Added
- **Smooth GPS Puck & Follow Camera Gliding:** Added `OsmMapMath.interpolateGeoPoint` (antimeridian-safe) and a `900 ms` linear glide (`Animatable`) in `OsmMapCard` so the GPS dot, navigation arrowhead, and following map camera glide smoothly between GPS updates instead of jumping point to point (snaps cleanly on large teleports `> 500 m`, tiny `< 0.5 m` parked jitter, or in Performance Mode).
- **Smooth Arrowhead & Bearing Cone Rotation:** Animated both the Driving Mode arrowhead heading and the normal-mode GPS heading cone via shortest-angle `380 ms` interpolation (`OsmMapMath.shortestAngleTarget`) so turns stay smooth even in North-up mode.

## [3.25] (versionCode 37) — 2026-12-28

Clean, readable dark-mode street labels with zero black-outline ringing.

### Fixed
- **Dark-Mode Street Name Outline Ringing:** Made `OsmMapMath.transformOsmDarkTilePixel` strictly monotonic (`0..255` maps smoothly from bright off-white labels → visible slate-gray road casings → calm dark slate land → sleek dark asphalt/halos). Previously, dark text drawn over white roads passed through a non-monotonic valley, carving a jagged black outline around every letter (e.g., `Marina Drive` and Farsi street names).

## [3.24] (versionCode 36) — 2026-12-28

Readable street labels (Farsi & English) and smoother anti-aliased roads on high-DPI phones.

### Fixed
- **Readable Street Labels on High-DPI Phones:** Raised `tileScale` cap from `1.55f` to `2.75f` so `256 px` OpenStreetMap tiles render at true device-DPI physical size instead of shrinking to half-size specks on modern phones.
- **Smoother Anti-Aliased Roads & Calm Highway Colors:** Softened the `lum 240..255` ramp in `OsmMapMath.transformOsmDarkTilePixel` (removing the steep `7.2×` edge cliff), widened hue feathering, calmed neon orange/yellow highway colors into muted amber/terracotta, and relaxed light/dark `buildOsmFallbackTileFilter` contrast so text halos and curved road edges stay clean instead of jagged or speckled.

## [3.23] (versionCode 35) — 2026-12-28

Smoother map zooming, animated recenter countdown, and a bigger unobstructed navigation map.

### Fixed
- **Smooth Map Zooming (No Black Flashes):** Replaced discrete integer zoom jumps with continuous `Animatable` fractional zoom (`280 ms` easing) and 1:1 pinch zooming. Added tile pyramid fallback (`computeAncestorTileCrop`, `computeChildTileCoords`) with edge-snapped tile rectangles, eager target-zoom prefetching, and cross-style fallback so tiles stay visible while new zoom levels load.
- **Release APK Build Fix (`FullBackupContent` Lint Error):** Removed redundant `<exclude>` tags for `osm_tiles/` and `offline_areas/` from `backup_rules.xml` and `data_extraction_rules.xml`, since the explicit `<include>` allowlist already excludes all other paths.

### Added
- **Animated Recenter & 5-Second Auto-Return Timer:** Tapping **Recenter** now smoothly animates both zoom and position back to live GPS while transitioning the anchor ratio (`0.50 ↔ 0.68`). During active navigation, panning, pinching, or zooming away starts a 5-second auto-recenter timer shown as a circular countdown ring on the recenter button.

### Changed
- **Maneuver Banner Moved Into Live Navigation Card:** Removed the turn-by-turn maneuver banner completely from the map canvas during active navigation so the map gets full height (the **Route Brief** preview card remains on the map before pressing **Start**). The **Live Navigation** page in the Quick Apps card now auto-switches into view when driving starts and displays the active built-in maneuver, `Driving` / `Rerouting…` badge, remaining distance/ETA, and inline **Search**, **Steps**, and **Cancel (`×`)** buttons. Tapping the card body jumps straight to the Map tab.

## [3.22] (versionCode 34) — 2026-12-28

Reliability, navigation, journal, backup, and head-unit setup upgrade (excluding TTS, hardware controls, and voice search).

### Added
- **Favorites & Recent Destinations:** Added persistent `Home`, `Work`, and up to 6 recent places (`SavedPlacesRepository`, `saved_places.json`) with quick-launch chips on the map and **Save Home** / **Save Work** pins inside the **Route Brief** card.
- **Off-Route Auto-Rerouting, Wall-Clock ETA & Auto-Zoom:** Automatically recalculates the route when driving more than `85 m` off the active polyline (18s cooldown with a `"Rerouting…"` badge), shows wall-clock arrival ETA and a route progress bar in the maneuver banner, and adjusts Driving Mode zoom smoothly by speed with hysteresis while respecting manual zoom changes.
- **Bounded Offline Map Tile Caching:** Added **Cache Map Tiles** (zoom `12..14`, capped at 96 tiles with gentle pacing, progress bar, and **Cancel**) inside downloaded **Offline Areas** cards.
- **Drive Journal Editing, CSV Export & 30-Day Stats:** Added inline entry editing, a 4-pill summary strip (`Odometer`, `30d Distance`, `30d Fuel`, `Peak Speed`), and one-tap **Export CSV** via Android's share sheet with zero storage permissions.
- **Settings Backup, Import & Reset:** Added JSON **Export**, **Import** (via `OpenDocument`), and **Reset to Defaults** (with confirmation dialog; preserves odometer and journal) in **App Settings → System**.
- **Keep Screen On & Optional Speed-Limit Chime:** Added **Keep Screen On** (`FLAG_KEEP_SCREEN_ON`) in **App Settings → System** and an optional audible **Speed Limit Chime** (`ToneGenerator`, 20s cooldown, no TTS) in **App Settings → Driving**.
- **Head-Unit Setup Checklist:** Added a dismissible checklist card at the top of **App Settings → Diagnostics** tracking Notification Access, Default Home App, Location, and Unrestricted Battery.

### Changed
- **Lazy Audio Visualizer Permission:** Stopped requesting `RECORD_AUDIO` during first-launch setup; users can grant it on demand via **Enable Mic** in **App Settings → Media**.
- **Unified User-Agent & Memory/Backup Hygiene:** Centralized network `User-Agent` strings (`AppNetworkConstants`), added `onTrimMemory()` / `onLowMemory()` cache trimming, cached offline weather JSON in memory, updated Android Auto Backup rules to preserve settings/journal/places while excluding map caches, and improved light/dark map tile cross-style fallback on theme switches.
- **Endpoint Cooldown / Circuit Breaker:** Added `EndpointCooldownTracker` so unreachable tile or routing mirrors are skipped temporarily instead of stalling requests.

## [3.21] (versionCode 33) — 2026-12-27

More reliable turn-by-turn routing with Valhalla fallback and accurate error reporting.

### Added
- **Keyless Valhalla Routing Fallback:** Added `POST https://valhalla1.openstreetmap.de/route` with native `polyline6` decoding (`OsmMapMath.decodePolyline6`, `parseValhallaRoute`, `mapValhallaManeuver`) as an independent third routing engine after `routing.openstreetmap.de/routed-car` (now tried first) and `router.project-osrm.org`.

### Fixed
- **Accurate Routing Diagnostics & GPS Guard:** Guarded `routeOnMapTo` so it shows `"Waiting for GPS location to calculate directions."` instead of silently routing from Tehran fallback coordinates before a GPS fix. Reads HTTP error bodies to distinguish `"NoRoute"` / `"NoSegment"` (Valhalla `442`/`171`), HTTP `429` throttling, and other HTTP status codes instead of always blaming VPN connectivity.
- **Slower-Network Resilience:** Increased API connect/read timeouts to `10s / 15s`, loosened `Accept` header to `application/json, */*`, and appended `alternatives=false` on OSRM queries for smaller, faster payloads.

## [3.20] (versionCode 32) — 2026-12-27

Nearest-first map search sorting and inline distance labels.

### Changed
- **Nearest-First Map Search:** Updated `OsmMapRepository.searchPlaces` to query a wider 15-result pool, try a bounded local Nominatim search (`±0.55°`) first when GPS is available (falling back to unbounded Nominatim → Photon), and sort results strictly ascending by straight-line distance from the user's position via `OsmMapMath.sortSearchResultsByNearest`.

### Added
- **Search Result Distance Labels:** Added optional `distanceMeters` to `OsmSearchResult` and displayed compact LTR tabular distance badges (`m` / `km`) next to each search result row in `OsmMapCard.kt`.

## [3.19] (versionCode 31) — 2026-12-27

Customizable speedometer gauge styles with live theme-aware previews.

### Added
- **5 Selectable Speedometer Styles:** Created `SpeedometerStyles.kt` and added `SpeedometerStyle` persistence (`ARC_CLASSIC`, `ANALOG_NEEDLE`, `SEGMENTED_LED`, `DIGITAL_MINIMAL`, `SPORT_TACH`).
  - **Classic Arc:** Existing 270° rimmed luminous arc with 40 micro-ticks.
  - **Analog Dial:** Circular instrument bezel with redline ticks and a ring-mounted tapered precision needle that keeps center speed digits unobscured.
  - **Segmented:** 24-block motorsport/EV LED arc with progressive theme gradient and redline top segments.
  - **Minimal HUD:** Oversized glare-free digital readout framed by subtle corner brackets and a sleek bottom progress bar.
  - **Sport Split:** Bold 240° racing arc with upper redline band, inner radial hash marks, and baseline accent chord.
- **Speedometer Style Gallery:** Added a responsive live preview picker at the top of **App Settings → Driving** (5-across on wide displays, 3+2 on narrower screens) respecting all 5 themes, speed limit glow, and Performance Mode.

## [3.18] (versionCode 30) — 2026-12-27

Responsive sizing and button-clipping fixes for smaller displays and short landscape aspect ratios.

### Fixed
- **Connect Media Players & Interactive Map Prompts:** Updated `NotificationAccessPrompt` (`MediaCard.kt`) and `OsmMapStartPrompt` (`OsmMapCard.kt`) to measure real available `maxHeight`, tighten vertical spacing/icon sizes on compact cards, use `heightIn(min = 48.dp)` buttons with single-line ellipsis, and add `verticalScroll` safety so action buttons (**Grant Access**, **Start Map**, **Open Nav App**) never clip.
- **Map Controls Overlap on Short Screens:** Switched the right-side `+`, `−`, and **Recenter** map control pills into a horizontal row above the bottom bar when card height is below `275.dp`, eliminating overlap with the **Stop** button while keeping full `48.dp` touch targets.
- **Speedometer Telemetry Column Clipping:** Raised the compact-height breakpoint (`< 235.dp`, tight `< 200.dp`), tightened vertical padding and row gaps, and added `verticalScroll` to the right telemetry column in `SpeedometerCard.kt` so **Odo**, **Journal**, and **Reset** remain fully visible without clipping.

## [3.17] (versionCode 29) — 2026-12-27

Map road-line sharpness and anti-aliasing upgrade for dark mode.

### Fixed
- **Smooth Anti-Aliased Road Lines & Labels:** Rebuilt `OsmMapMath.transformOsmDarkTilePixel` using a continuous piecewise-linear neutral curve and `smoothstep` hue blending (zero hard threshold jumps). Eliminates jagged stair-stepped orange highways, hollow double-line minor road borders (from gray casings turning brighter than anti-aliased road edges), and speckled noise inside curved street labels.
- **Readable River & Park Labels:** Interpolates blue water and green park tones continuously from light readable labels (dark original text) down to deep muted navy/emerald fills.

### Changed
- **Sharper High-DPI Map Rendering:** Enabled `FilterQuality.High` when drawing scaled/rotated map tiles outside Performance Mode, capped `tileScale` to `1.0f..1.55f` for crisper road lines on high-DPI displays, and softened the post-remap dark-mode `ColorMatrix` multiplier (`1.02f`) to avoid re-clipping anti-aliased edges.

## [3.16] (versionCode 28) — 2026-12-27

Hotfix removing CARTO tile endpoints after CARTO began serving `"API KEY REQUIRED"` watermark tiles without a key.

### Fixed
- **Keyless OpenStreetMap Tiles Only:** Removed `basemaps.cartocdn.com` so the map never shows `"API KEY REQUIRED · carto.com/basemaps/apikey"` tiles. Map tiles now load directly from keyless OpenStreetMap mirrors (`tile.openstreetmap.org` → `a.tile.openstreetmap.fr/osmfr` → `b.tile.openstreetmap.fr/osmfr`) with the pixel-level dark-mode remapper keeping minor roads crisp and rivers blue.

### Changed
- **Automatic Watermark Cache Cleanup & Shared Disk Cache:** Automatically deletes any leftover `cdark_` / `clight_` CARTO cache files on startup and stores a single shared `osm_` tile on disk reused across light and dark modes (`odark_` / `olight_` in memory).

## [3.15] (versionCode 27) — 2026-12-27

Theme-aware map coloring, expanded Diagnostics, wider Performance Mode coverage, and App Settings polish.

### Fixed
- **Map Colors Across Dark, Light & All 5 Themes:** Switched primary keyless map tiles to **CARTO Dark Matter** (dark mode) and **CARTO Voyager** (light mode) with OpenStreetMap mirrors as fallback, replaced the naive RGB-inversion matrix with a pixel-level dark remapper (`OsmMapMath.transformOsmDarkTilePixel`) so minor roads remain crisp and rivers stay blue, added per-theme subtle color tinting, and updated route casing and GPS puck contrast for both light and dark modes.
- **Material 3 Theme Surface Containers & Cleanup:** Populated `surfaceContainerLowest..Highest`, `outlineVariant`, and `errorContainer`/`onErrorContainer` across all 5 themes × Light/Dark, switched the map tile `USER_AGENT` to `BuildConfig.VERSION_NAME`, and removed unused imports and stale tab-count comments.

### Changed
- **Expanded Performance Mode:** Extended `DriveDeckTheme.isPerformanceMode` to the map (instant rotation snap, no placeholder grid lines, zero shadow elevation on floating pills/cards, faster loading overlay), **Player | Map** pager (`scrollToPage` + `0 ms` tab transitions), Offline Areas chips, Media ambient glow, and App Settings tabs/chips/segmented controls, with tighter low-RAM tile memory/disk caps.
- **Updated App Settings Descriptions:** Refreshed **Driving**, **Media**, **System**, **Diagnostics**, and **Performance Mode** descriptions to match the latest modules and controls.

### Added
- **Expanded Head-Unit Diagnostics:** Upgraded **App Settings → Diagnostics** with **Device & Performance** (free/total RAM, low-RAM flag, Perf Mode, map tile RAM cap), **Head-Unit Health & Permissions** (clickable **Default Home App** and **Battery Optimization** rows, boot/location/Bluetooth/audio status), **GPS, Network & Weather** (fix, coordinates, altitude, network type, weather provider/location/age), **Map & Offline Cache** (tile count, storage size, active source, offline packs, and **Clear Cache**), **Legacy Media Fallbacks** (auto-wake, last known player, notification & legacy broadcast fallbacks), and a unified full diagnostics report.

## [3.14] (versionCode 26) — 2026-12-26

Map usability and polish update: adds a compass **North** button, a smooth loading screen for slower head units, and moves the OpenStreetMap credit off the map into **App Settings → About**.

### Added
- **Compass North Button:** Added a compact North-up / compass button on the bottom-left of the map whose needle points true North as the map rotates. In **Driving Mode**, tapping toggles smoothly between **North-up** and **heading-up** rotation.
- **Map Loading Screen:** Added a lightweight `OsmMapLoadingOverlay` that displays a spinner, live online/offline status text, and a **Cancel** button while initial map tiles and GPS load on weaker devices.

### Changed
- **OpenStreetMap Attribution Moved to About:** Removed the `© OpenStreetMap` pill from the map canvas for a cleaner driving view and added a dedicated **Map & Data Attribution** card (ODbL, tiles, Nominatim/Photon search, OSRM routing, and offline street packs) in **App Settings → About**.

## [3.13] (versionCode 25) — 2026-12-26

Performance & navigation polish: the built-in map module is now optional and hidden by default for low-end head units, destinations show a **Route Brief** preview before navigation begins, and the Driving Mode navigation arrowhead is noticeably larger.

### Added
- **Built-in Map Module Toggle (Off by Default):** Added **Built-in Map Module** under **App Settings → Driving**. When disabled (default), DriveDeck renders `MediaCard` directly with zero pager, zero map composition, and zero tile/location route processing on startup. Turning it off clears active routes and cancels pending requests immediately.
- **Route Brief Preview Card:** Selecting a search result or long-pressing a destination now fits the full route on screen and displays a **Route Ready** preview card showing destination name (with Persian RTL support), ETA, distance, step count, expandable **Steps**, **Cancel**, and a prominent **Start** button to launch heading-up **Driving Mode**.

### Changed
- **Larger Navigation Arrowhead:** Scaled up the white-outlined Driving Mode chevron puck (~50% larger) with a thicker border and glow halo for instant readability while driving.

## [3.12] (versionCode 24) — 2026-12-26

Heading-up navigation upgrade for **Driving Mode**: smoother map rotation aligned to your driving direction, a navigation arrowhead puck, and a cleaner map HUD without the redundant speed pill.

### Changed
- **Cleaner Driving HUD:** Removed the bottom-left speed pill from `OsmMapCard` (and dropped unused `speedUnit` pass-through) since the main speedometer card sits right beside the map.

### Added
- **Heading-Up Map Rotation:** `Driving Mode` now smoothly rotates the OpenStreetMap tiles, route line, and destination pin using shortest-angle interpolation (`OsmMapMath.shortestAngleTarget`) driven by live GPS bearing (with initial route-azimuth fallback via `OsmMapMath.bearingDegrees`). Pan and long-press gestures inverse-rotate accurately, and circular tile radius loading prevents blank corners while turning.
- **Navigation Arrowhead Puck:** Replaced the round GPS dot in Driving Mode with a crisp, white-outlined navigation chevron pointing straight ahead along your route.

## [3.11] (versionCode 23) — 2026-12-26

Bug fix and performance upgrade for the **Player | Map** console: fixes map tile bleed over the Player page, adds an opt-in **Start Map** gate with live Internet/GPS readiness status, and introduces automatic **Driving Mode** when navigating.

### Fixed
- **Map Covering the Player Card:** Added `clipToBounds()` on `HorizontalPager` and `OsmMapCard`'s root and `Canvas`, and switched the pager to `beyondViewportPageCount = 0` so off-screen map tiles never bleed over the Player or bottom switcher bar.

### Added
- **Start Map Screen & Stop Control:** Opening the **Map** tab now shows a lightweight ready card with a note to turn on **Internet & GPS**, live status chips (`Internet On/Off`, `GPS Ready / Waiting`), a **Start Map** button, and an **Open Nav App** shortcut. A **Stop** button inside the map unloads the map anytime to free CPU and memory.
- **Automatic Driving Mode:** Selecting a search result or long-pressing a destination now automatically switches the map into **Driving Mode** — close follow zoom (`17`), lower GPS anchor showing more road ahead, enlarged heading cone, live speed pill (`km/h` or `mph`), bold maneuver banner with `Driving` badge, and a one-tap **Overview / Drive** toggle.

## [3.10] (versionCode 22) — 2026-12-26

Interactive map upgrade: turns the hero console into a swipeable **Player | Map** card with a built-in OpenStreetMap view, destination search, and turn-by-turn driving directions — with zero API keys and zero new dependencies.

### Added
- **Swipeable Player | Map Hero Console:** Wrapped `MediaCard` in `PlayerMapPagerCard` with a bottom `Player | Map` switcher bar (`48 dp` touch targets) and an active route indicator dot on **Map**. Pauses the audio visualizer while viewing the map to conserve CPU/RAM on car head units, and disables horizontal pager dragging on the map page so panning, pinching, and long-pressing never conflict.
- **Built-in OpenStreetMap Tile Renderer:** Added pure Jetpack Compose `OsmMapCard`, `OsmMapRepository`, and `OsmMapMath` with Web Mercator raster tiles (`tile.openstreetmap.org` → `tile.openstreetmap.fr` fallback), bounded LRU memory + disk cache (`filesDir/osm_tiles/`), glare-free dark-mode tile tinting, live GPS dot with heading cone, zoom `+`/`-`/recenter controls, and external navigation app shortcut.
- **Keyless Search & Turn-by-Turn Directions:** Added place search (`Nominatim` → `Photon`), long-press-anywhere routing, and driving directions (`OSRM` → `routing.openstreetmap.de/routed-car/`) with route polyline fitting, destination pin, maneuver banner, remaining distance/ETA, expandable step list, and **Clear Route**.

## [3.9] (versionCode 21) — 2026-12-26

Offline readiness release: caches 12–24 hour weather forecasts locally, downloads nearby city street packs for offline driving, and lets you inspect and manage downloaded cities right inside App Settings.

### Added
- **Offline Weather Forecast Cache (12–24h):** Parses and caches hourly forecasts from all three keyless providers (`wttr.in`, `Open-Meteo`, `MET Norway`) under internal storage (`filesDir/offline_areas/`). Automatically serves the closest matching hour when offline and appends a subtle **Offline** tag in the top status bar.
- **Downloadable City Street Packs & Auto-Cached Routes:** Added `OfflineAreaRepository` using OpenStreetMap Overpass API mirrors (`overpass-api.de` → `overpass.kumi.systems`) to save named streets inside a selectable `5 km` / `10 km` / `15 km` radius plus automatic background caching of streets driven while online, with fast equirectangular nearest-street lookup offline.
- **Offline Areas Manager:** Added an **Offline Areas** card under **App Settings → Driving** displaying the cached weather summary, radius chips, **Download Current Area** button with progress/error status, a **Downloaded Cities** list (city name, radius badge, street count, storage size, forecast hours, updated time, **Refresh**, and **Delete**), and a footer showing total storage + auto-cached driven streets (with **Clear**).

## [3.8] (versionCode 20) — 2026-12-26

Head-unit reliability release tailored for **Alps K80_bsp** / MediaTek car units: boot/quick-boot launch, paused player wake-up & session retention, and stock music player recognition.

### Added
- **Launch on Boot & Quick-Boot:** Added `RECEIVE_BOOT_COMPLETED`, `BootCompletedReceiver` (handling `BOOT_COMPLETED` and `QUICKBOOT_POWERON`), and a **Launch on Boot** toggle under **App Settings → System → Home & Device** backed by device-protected storage so DriveDeck opens automatically after the head unit finishes booting.
- **Default Home Role & Battery Optimization Shortcuts:** Upgraded **Default Home App** to request Android's `RoleManager.ROLE_HOME` prompt on API 29+ (with `ACTION_HOME_SETTINGS` fallback) and added a **Battery Optimization** row opening system exemption settings so aggressive vendor power managers (e.g., DuraSpeed) stop killing DriveDeck and media players.
- **Stock Player Recognition:** Added a dynamic legacy media broadcast listener (`com.android.music.*`, `com.mediatek.music.*`, `com.syu.music.*`, `com.tw.music.*`, etc.) and an ongoing `MediaStyle` / `CATEGORY_TRANSPORT` notification fallback (including Play/Pause/Prev/Next `PendingIntent` actions) for pre-installed players that do not publish a standard `MediaSession`.
- **Auto-Wake Closed Player:** Added an **Auto-Wake Closed Player** toggle under **App Settings → Media → Playback Automation** (enabled by default).

### Fixed
- **Paused Player Disappearing & Dead Controls:** Preserved the last-known track, artwork, and player package when a paused player's `MediaSession` is destroyed, and upgraded Play/Pause/Next/Previous fallback commands to try notification actions, Poweramp API commands, targeted `ACTION_MEDIA_BUTTON`, legacy `musicservicecommand`, global media keys, and optional player wake-launch recovery.

## [3.7] (versionCode 19) — 2026-12-25

Major responsiveness and low-RAM head-unit optimization release targeting scrolling lag and app-launch stutter, plus an automatic **Performance Mode** toggle and R8-optimized release builds.

### Added
- **Performance Mode (`Auto` / `On` / `Off`):** Added a **Performance Mode** selector under **App Settings → Display**. **Auto** turns on automatically on devices with ≤ 2 GB RAM (or Android low-RAM flag), disabling heavy shadows, ambient gradients, marquee loops, speed-limit pulsing, idle visualizer animations, and offscreen `saveLayer` blending inside **Prism RGB**.

### Changed
- **R8 Release Build Optimization:** Enabled `isMinifyEnabled = true` and `isShrinkResources = true` for `release` builds with keep rules for `HeadUnitNotificationListenerService`, `MainActivity`, `BuildConfig`, `PowerampApiHelper`, and enums — significantly faster scrolling and launch performance compared to debug APKs.

### Fixed
- **App Return & Recomposition Stutter:** Stopped `InstalledAppsRepository.start()` from unconditionally reloading and re-decoding all app icons whenever returning from another app, debounced package-change reloads (`350 ms`), memoized resolved app lists against app-selection preferences only, and separated 1-second media playback position ticks (`positionMs`) from the root dashboard state.
- **Scrolling & Overlay Open Lag:** Precomputed lowercase app search keys, lowered icon/artwork bitmap caps on low-RAM hardware (`72 px` icons, `256 px` artwork) and called `prepareToDraw()` off the main thread, added `contentType` keys to lazy lists/grids, cached `MediaSeekBar` and `AppSettingsOverlay` gradients with `drawWithCache`, used opaque scrims in Performance Mode, and replaced heavy full-screen `scaleIn`/`scaleOut` overlay transitions with snappy fade-only animations.

## [3.6] (versionCode 18) — 2026-12-20

Reorganizes App Settings for faster scanning on wide car head-unit displays, cleans up unused code, and applies deep rendering and memory optimizations for smooth 60 fps performance on 2 GB RAM devices.

### Changed
- **Reorganized App Settings:** Moved **Auto Day/Night by Sun** into the **Brightness Mode** card, arranged the 8 **Player Controls** switches into a compact 2-column grid on wide screens, and split **System** into **Default Apps** and **Home & Device** cards.
- **Code Cleanup:** Removed dead `ActiveThemeSpotlightCard` and `ScreenFramePreview` composables along with unused imports.

### Fixed
- **60 fps & 2 GB RAM Performance Optimizations:** Isolated live audio spectrum reads to the `Canvas` Draw phase so the media card and Settings no longer recompose 20–60×/sec; cached visualizer `Path`, `RectF`, `Stroke`, and `Brush` objects (replacing 16 per-frame `RadialGradient` allocations); paused visualizer and ambient glow animations behind full-screen overlays; skipped redundant silent FFT emissions; lowered `Visualizer` FFT capture size/rate automatically on low-RAM hardware; and reduced cached app icon bitmaps from `128×128` to `96×96` (~44% less icon memory).

## [3.5] (versionCode 17) — 2026-12-20

Adds options to automatically show the **Night Clock** first when DriveDeck starts and to switch the home screen clock's date to **Shamsi (Solar Hijri)**.

### Added
- **Open Night Clock on Car Start:** Added an **Open on Car Start** toggle under **App Settings → Themes → Night Clock** that launches the Night Clock once on fresh startup while staying dismissed when closed or rotating.
- **Home Screen Shamsi Date:** Added a **Home Clock Shamsi Date** toggle under **App Settings → Display** to display the Persian (Solar Hijri) date with RTL formatting and the bundled Vazirmatn font beneath the home screen clock.

## [3.4] (versionCode 16) — 2026-12-20

Closes the gap between album artwork and visualizer across all 5 styles and rebuilds **Prism RGB** as a crisp white-core additive RGB ring with pure Red, Green, and Blue organic waves.

### Fixed
- **Gap Between Album Artwork & Visualizer:** Anchored **Silk Waves**, **Prism RGB**, **Radial Bars**, **Ambient Glow**, and **Pulse Rings** flush behind the artwork edge, removed floating gap rings, and dropped the hairline circular border seam and Prism inner shadow in `AlbumArtwork`.

### Changed
- **Additive Pure-RGB Prism Ring:** Rebuilt `drawPrismRgb` using solid filled organic shapes with exact integer-cycle motion and pure full-saturation additive **Red (`#FF0000`)**, **Green (`#00FF00`)**, and **Blue (`#0000FF`)** under `BlendMode.Plus` inside an offscreen layer — forming an unbroken pure white inner ring hugging the artwork, vivid **Yellow / Cyan / Magenta** overlap bands, and bold RGB outer lobes (with smooth light-mode fallback).

## [3.3] (versionCode 15) — 2026-12-20

Adds native Poweramp API integration, upgrades the Playlist panel into an interactive **Queue | Browse** explorer for Poweramp, Spotify, YouTube Music, and other Android Auto-compatible players, and adds a dedicated **Diagnostics** tab inside App Settings.

### Added
- **Poweramp API Integration:** Added `PowerampApiHelper` to query Poweramp's live queue, playlists, and library tracks (`content://com.maxmpz.audioplayer.data`) and launch playback directly via Poweramp API URIs, with a one-tap **Grant Access** permission request.
- **Diagnostics Tab in App Settings:** Added **App Settings → Diagnostics** (keeping the home screen clean) showing the active player, queue source, `MediaSession` vs platform queue counts, Poweramp status, discovered `MediaBrowserService` entries, root folders, visualizer capture status, **Run Check**, and **Copy Report**.

### Changed
- **Interactive Queue | Browse Playlist Panel:** Replaced the blind 2-level `MediaBrowser` auto-scan with an interactive **Queue | Browse** panel featuring full folder navigation, back-stack support, Android Auto–compatible root hints, multi-service fallback, and direct **Play All / Shuffle** inside playlists.

## [3.2] (versionCode 14) — 2026-12-20

Fixes the flicker when the idle or fallback album-art visualizer animation loops back to its starting frame.

### Fixed
- **Seamless Visualizer Loop (No Flicker):** Aligned all phase multipliers across `computeVisualizerHarmonics`, `fillBandsInto`, **Silk Waves**, and **Prism RGB** to exact integer cycles over `0..2π`, so both idle and fallback playback animations wrap back to frame 0 with matching position and velocity.

## [3.1] (versionCode 13) — 2026-12-20

Fixes invisible/crushed album-art visualizers, restores vivid colored Prism RGB waves, adds a Visualizer Size control, expands playlist loading up to 500 tracks with `MediaBrowser` library fallback, and adds a dimmed now-playing line to Night Clock.

### Added
- **Visualizer Size Control:** Added a **Visualizer Size** slider (`75%–185%`) under **App Settings → Media** to grow or shrink the visualizer frame around album artwork across all 5 styles.
- **Full Playlist Track Loading:** Increased queue limit from `25` to `500` tracks, added framework `MediaController.queue` fallback with delayed retries for lazy players, and added safe `MediaBrowserCompat` browsing so compatible 3rd-party players (Poweramp, jetAudio, etc.) populate full track lists playable via `playFromMediaId`.
- **Night Clock Now-Playing Line:** Added a glare-free dimmed **`Song Title - Artist Name`** line (with marquee scrolling and Persian/Arabic font support) across all 5 Night Clock styles.

### Fixed
- **Album-Art Visualizer Crushed Behind Artwork:** Fixed `AlbumArtwork`'s outer `Box` clamping `AlbumVisualizerBackdrop` to the artwork's exact size (limiting every style to a tiny `4 dp` sliver) so all 5 styles now render at full halo radius.
- **Prism RGB Appearing White & Tiny:** Switched dark-mode `Prism RGB` blending from additive `BlendMode.Plus` to vibrant `BlendMode.Screen`, scaled ribbon thickness and wave separation proportionally with halo size, and thinned the inner artwork border ring so RGB colors stay rich and distinct.

## [3.0] (versionCode 12) — 2026-12-20

Major head-unit upgrade: resilient audio visualizer & color controls, 3rd-party queue fallback, 5 theme-independent Night Clock styles with Shamsi date, decoupled rail placement, phone notifications, and automatic trip recording.

### Added
- **Queue Refresh & Recent Session Tracks Fallback:** Added a refresh button to the Playlist overlay and a deduplicated **Recent Session Tracks** fallback view for 3rd-party players (Poweramp, jetAudio, etc.) that do not publish a `MediaSession` queue.
- **Visualizer Intensity & Manual/Auto Colors:** Added a **Visualizer Intensity** slider (`40%–180%`), an honest capture status badge (`Live audio`, `Mic permission`, `Animated flow`, `Idle flow`), and **Auto (by artwork)** vs **Manual** color swatch selection for **Ambient Glow** and **Pulse Rings**.
- **Night Clock Overhaul & Shamsi Date:** Added 5 completely theme-independent obsidian Night Clock styles (**Digital Clean**, **Analog Chrono**, **Analog Minimal**, **Flip Retro**, **Dash HUD**), weather condition icon beside temperature, and an optional **Shamsi (Solar Hijri)** Persian date toggle.
- **Independent Rail Position & Alignment:** Decoupled sidebar placement (`Left`, `Right`, `Top`, `Bottom`) and button alignment (`Start`/`Left`/`Top`, `Center`, `End`/`Right`/`Bottom`) from cockpit themes in **App Settings → Themes**, including a new horizontal **Top Dock**.
- **System & Phone Notifications Card:** Added a **System & Phone Notifications** toggle under **App Settings → Driving → Trip & Navigation** that adds a swipeable third page to the Quick Apps card.
- **Automatic Drive Journal Recording:** Automatically logs trips ≥ 100 m when parked (~5 min stationary after driving) or when DriveDeck stops, with deduplication across manual saves and resets.
- **Top Bar Weather Refresh Icon:** Added a visible refresh icon beside weather in the top bar that spins while loading.

### Changed
- **Dark Mode Default:** Fresh installs now default to **Dark** mode (`ThemeMode.DARK`).
- **Display & Themes Tab Cleanup:** Added icons to Brightness Mode cards (`Auto`/`Light`/`Dark`), removed the duplicate Cockpit Theme spotlight and fullscreen square preview from **Display**, moved **Night Clock** to **Themes**, and removed duplicate dark/light/auto switches from the **Themes** hero preview card.
- **Driving Tab Alignment:** Added a description subtitle to **Speed Limit Alert** so Speed Unit and Speed Limit Alert cards match height side-by-side, and moved the caution-zone hint and **Quick Presets** inside the **Speed Limit Alert** card.
- **Drive Journal Visual Polish:** Matched header **Save Trip** and **Add Note** button heights (`48.dp`) and gave all filter chips (`All`, `Drives`, `Fuel`, `Service`, `Notes`) a uniform fixed width.

### Fixed
- **Audio Spectrum Capture on Head Units:** Removed premature `AudioEffect.queryEffects()` bailout, added capture-size fallbacks and session-change re-attach retries, boosted waveform/FFT sensitivity, and made the ambient glow behind album art pulse dynamically with music energy.

## [2.6] (versionCode 11) — 2026-12-19

Continuous idle visualizer flow and consistent APK update signing.

### Changed
- **Always-Flowing Idle/Paused Visualizer:** Kept the album-art visualizer animation clock running continuously across all 5 styles so waves, bars, halos, and rings flow smoothly even when nothing is playing or playback is paused (stepping up energy slightly during active playback).

### Fixed
- **APK Updates Requiring Uninstall (GitHub Workflows):** Updated both `.github/workflows/android-build.yml` and `.github/workflows/release-apk.yml` to resolve the debug signing key consistently in priority order: `DEBUG_KEYSTORE_BASE64` repository secret → committed `debug.keystore.base64` file → cached Actions keystore (`~/.drivedeck-keystore/debug.keystore`, generated once if missing). Also upgraded `release-apk.yml` to Java 21, removed obsolete Neshan API key checks, and added versioned APK filenames. *(If you previously installed an APK signed with a random key from the old workflow, uninstall once to switch to the shared key; all future updates will install cleanly in place.)*

## [2.5] (versionCode 10) — 2026-12-19

Real car head-unit refinements: fullscreen keyboard bar recovery, default EQ/DSP and Bluetooth player pickers, consolidated System Settings, and volume-independent visualizer.

### Added
- **Default Equalizer (EQ) App Picker:** Tapping the **EQ** button on the player opens your selected default equalizer/DSP app (or prompts a searchable picker with DSP/EQ detection and a **System EQ** fallback shortcut on first tap). Also configurable under **App Settings → System**.
- **Bluetooth Player Sidebar Button & Picker:** Added a **BT Player** (`RailButtonId.BLUETOOTH_PLAYER`) icon to the navigation rail/dock that opens your selected default Bluetooth music app (or opens a searchable picker on first tap). Also configurable under **App Settings → System** and reorderable/hideable in **Sidebar Buttons**.

### Changed
- **System Settings Moved Inside App Settings:** Tapping the sidebar **Settings** button now opens **App Settings** directly, and **System Settings** is accessible from **App Settings → System**.
- **Volume-Independent Visualizer:** Decoupled the album-art visualizer animations and ambient glow/border/shadow intensity from the reported device volume so animations always play at normal size on car head units that use custom MCU volume controllers (note: the sidebar **Volume** button can also be hidden under **App Settings → Display → Sidebar Buttons**).

### Fixed
- **Status Bar Re-Hiding After Keyboard Close:** Re-applies immersive fullscreen bar hiding when the on-screen keyboard closes (including a short fallback retry if a head unit leaves the status bar pinned).

## [2.4] (versionCode 9) — 2026-12-19

Head-unit performance optimizations and codebase cleanup.

### Changed
- **Visualizer Rendering Optimizations:** Reused a single `FloatArray` band buffer per frame, added precomputed radial trig lookup tables for the 44-bar visualizer, cached the **Silk Waves** `SweepGradient` shader until bounds or colors change, merged visualizer transitions into one clock, and restricted the secondary pulse animation to **Pulse Rings**.
- **Lower Runtime Overhead:** Filtered the `Settings.System` volume observer to volume-related URIs to avoid unnecessary `AudioManager` IPC, eliminated per-frame FFT intermediate allocations and redundant idle visualizer emissions, and avoided list copies during rail drag-reorder until indices actually change.

### Fixed
- **Cleanup & Compiler Warnings:** Removed leftover debug logging from navigation notification parsing and migrated deprecated `ViewSidebar` / `MenuBook` icons to `Icons.AutoMirrored.Rounded`.

## [2.3] (versionCode 8) — 2026-12-19

App Drawer visibility controls, multi-icon Quick Apps fix, and Auto-Play on Car Start.

### Added
- **Show/Hide Apps in App Drawer:** Added an inline **Hide Apps** mode (eye icon in the App Drawer header) allowing you to hide or restore individual app icons in the drawer, persisted across restarts with a hidden-count subtitle and quick recovery when all apps are hidden.
- **Auto-Play on Car Start:** Added an **Auto-Play on Car Start** toggle in **App Settings → Media → Playback Automation** (alongside **Auto-Play on Bluetooth**) that automatically starts playback once when DriveDeck launches, retrying briefly while slower car head-unit media sessions initialize.

### Fixed
- **Multi-Icon / Multi-Activity Apps in Quick Apps:** Keyed Quick Apps pinning and lookup by exact `InstalledApp.id` (`packageName/activityName`) instead of `packageName` alone (with backwards compatibility for legacy package-only entries). Apps that expose multiple launcher icons can now be selected, displayed, and launched independently in Quick Apps without selecting all related icons.

## [2.2] (versionCode 7) — 2026-12-19

Car head-unit volume compatibility (30/40-step MCUs) and overlay keyboard/status bar fix.

### Fixed
- **Car Head-Unit Volume Controller (30/40-Step Support):** Rebuilt `SystemStatusMonitor` volume handling to always read live `min`/`max` bounds from `AudioManager.STREAM_MUSIC` (including when opening the Volume popover), suppress stale MCU echo broadcasts for 500 ms during drags, filter `VOLUME_CHANGED_ACTION` to `STREAM_MUSIC`, automatically escalate from silent `setStreamVolume` → `FLAG_SHOW_UI` → bounded `adjustStreamVolume` stepping (plus `ADJUST_MUTE`/`ADJUST_UNMUTE` fallback and native OSD fallback if volume is hardware-fixed), and display the real max step scale (`/ 30`, `/ 40`, etc.) in the popover.
- **No App Squeezing on Keyboard or Status Bar:** Replaced `WindowInsets.safeDrawing` on the root layout with `WindowInsets.displayCutout` in fullscreen mode (and `WindowInsets.systemBars.union(WindowInsets.displayCutout)` when fullscreen is disabled) so the keyboard opens as a normal overlay and transient status bars never squeeze or shift the dashboard.

## [2.1] (versionCode 6) — 2026-12-19

Head-unit polish, music player picker, EQ shortcut, customizable sidebar visibility, and playback sync fixes.

### Added
- **Music Player Picker & Default Music App:** Tapping the album art when no media session is active opens a searchable Music Player picker to launch any player, star/unstar a **Default Music Player**, or jump to **App Settings**. Also configurable from **App Settings → System**.
- **System Equalizer (EQ) Button:** Added a quick **EQ** button on the media player header (beside Playlist) that opens the system equalizer (`ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL`) with fallback to Sound Settings.
- **Customizable Player Controls:** Added individual show/hide toggles in **App Settings → Media** for the **Seek Bar**, **Shuffle**, **Previous**, **Rewind 10s**, **Forward 10s**, **Next**, **Repeat**, and **EQ** button.
- **Sidebar Show/Hide Controls:** In **App Settings → Sidebar Buttons**, every item except **Settings** can now be hidden or shown while preserving order during drag-reordering.

### Changed
- **Night Clock Moved to Sidebar:** Moved the **Night Clock** (moon) button from the top status bar to the navigation rail/dock above **Apps** (`RailButtonId.NIGHT_CLOCK`).
- **Always-Visible Status Icons:** Wi-Fi and Bluetooth icons now always remain visible in the top status bar even when disconnected (muted styling for disconnected states).

### Fixed
- **Seekbar Spacing & Track-Change Sync:** Fixed misaligned elapsed/total timestamps beneath the seekbar on head-unit displays and resolved the Bluetooth/AVRCP seekbar freeze when advancing to the next track by resetting stale positions and polling when tracks reach their end.
- **Visualizer Halo Cropping:** Clamped all 5 album-art visualizer styles strictly inside their canvas bounds and fixed dark-mode `Prism RGB` `saveLayer` bounds so halos no longer clip on head-unit screens.
- **Speedometer Telemetry Truncation:** Rebalanced the speedometer dial/telemetry column weights and split the cramped bottom row into two full-width rows so trip duration, max speed, and odometer labels never truncate.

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
