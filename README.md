# Pulse Widgets — Free Native Android Widgets (Music, GPS Salah Times & Bento Dashboard)

[![License: MIT](https://img.shields.io/badge/License-MIT-emerald.svg)](LICENSE)
[![Android](https://img.shields.io/badge/Android-10%2B%20(API%2029--36)-3DDC84?logo=android&logoColor=white)](AndroidManifest.xml)
[![APK Size](https://img.shields.io/badge/APK%20Size-~76%20KB-blue)](#build-from-source)
[![Zero Dependencies](https://img.shields.io/badge/Dependencies-Zero%20(Pure%20Android%20SDK)-informational)](#architecture)

**Pulse Widgets** is an ultra-lightweight (~76 KB), 100% free, ad-free, open-source **KWGT alternative** for Android. Built with pure Android Framework APIs (zero third-party runtime libraries), it delivers modern **Material You / Wallpaper Monet**, **Nothing OS**, and **Minimal Glass** home screen widgets for **universal music control**, **offline GPS Islamic prayer times (Jadwal Sholat Kemenag RI)**, and **GPS weather + system telemetry Bento dashboards**.

---

## Key Features

### 1. Universal Music Controller Widgets (4×2 & 4×1)
- Works with **Spotify**, local music players, YouTube, podcasts, and any Android `MediaSession` player.
- **Dynamic Album-Art Color Extraction** (Material You palette harmonized from the active track's artwork).
- Live playback progress bar with timestamps, play/pause/next/previous controls, and active player badge.
- Tap artwork or track info to jump straight into the active player.

### 2. Standalone GPS Salah Times / Jadwal Sholat Widget (4×2)
- **100% offline astronomical calculation** using the **Kemenag RI** standard (Fajr 20°, Isha 18°, Shafi'i Asr, +2 min ihtiyat).
- Automatic **GPS location & city resolution**, **Hijri calendar date**, **Qibla bearing**, live countdown to the next prayer, and **all 5 daily prayer times** (`Subuh`, `Dzuhur`, `Ashar`, `Maghrib`, `Isya`) clearly displayed.
- Rich **Islamic Emerald & Gold** aesthetic with crescent icon, plus Wallpaper Monet, Nothing OS, and Minimal Glass modes.

### 3. Bento Dashboard Widgets (Clean V2 & Full V1 — 4×2)
- **Clean Dashboard V2 (2×2 Paired Pure Dark):** Two symmetric matte `#171717` floating 2×2 cards — bold **Live Clock** hero + compact date (`Mon 07 Dec`) on the left, **GPS Weather** (powered by free [Open-Meteo](https://open-meteo.com/), no API key) + **Storage, RAM & Device Temp** ring row on the right.
- **Full Bento Dashboard V1:** Adds a glowing **Network Speedometer gauge** (`KB/s` / `Mbps`) and **Battery charging pill**.
- **In-place Version Switching:** Switch existing Dashboard widgets between V1 and V2 right from the app without deleting or re-placing on your Home Screen.

### 4. Structured 4-Tab Companion App & Unified Themes
- Clean Bottom Navigation (**Dashboard · Salah · Music · Style**) so every widget has its own space.
- **4 Built-in Global Themes:**
  - **Wallpaper Monet (Auto):** Pure matte dark `#171717` cards synced to Android 12–16 system wallpaper accents.
  - **Material You / Islamic Emerald:** Dynamic album colors & emerald-gold Islamic palette.
  - **Nothing OS:** Deep matte `#111111` with signature `#D71921` red accents and circular album art.
  - **Minimal Glass:** Frosted translucent dark cards that blend into your wallpaper.
- Smart pin verification toasts & duplicate-widget confirmation dialogs (works cleanly on HyperOS / MIUI, One UI, and Pixel Launcher).

---

## Build from Source

No Gradle or Android Studio required — compiles in ~2 seconds directly with Android SDK `build-tools` and JDK 21:

### Prerequisites
- JDK 11+ (e.g., Temurin JDK 21)
- Android SDK `platforms;android-35` and `build-tools;35.0.0` in `~/Android/Sdk`
- `adb` (for direct install to your Android device)

### Compile & Install via ADB
```bash
git clone https://github.com/MaedaKenji/pulse-android-widgets.git
cd pulse-android-widgets
chmod +x build.sh
./build.sh

# Install onto your connected Android device
adb install -r build/pulse-music-widget.apk

# (Optional) Grant Notification Listener & GPS permissions via ADB
adb shell cmd notification allow_listener com.agus.pulsewidget/com.agus.pulsewidget.MediaListenerService
adb shell pm grant com.agus.pulsewidget android.permission.ACCESS_FINE_LOCATION
adb shell pm grant com.agus.pulsewidget android.permission.ACCESS_COARSE_LOCATION
```

---

## Architecture

| Component | Purpose |
| --- | --- |
| `MediaListenerService.java` | `NotificationListenerService` + `MediaSessionManager` bridge for zero-latency music updates |
| `ColorExtractor.java` / `MonetColors.java` | Offline album-art dominant color extraction & Android 12+ Wallpaper Monet tokens |
| `PrayerTimeCalculator.java` | Offline NOAA/Meeus solar calculation (Kemenag RI), Hijri date & Qibla bearing |
| `LocationHelper.java` | GPS / network location reader + reverse geocoding city resolver |
| `DashboardHelper.java` | Open-Meteo GPS weather fetcher + `StatFs`, `ActivityManager`, `BatteryManager`, `TrafficStats` telemetry |
| `WidgetRenderer.java` / `PrayerWidgetRenderer.java` / `DashboardWidgetRenderer.java` | Pure `RemoteViews` + custom anti-aliased `Canvas` gauges & rounded bitmaps |
| `MainActivity.java` | 4-tab standalone companion UI with live previews, theme switcher & verified widget pinning |

---

## License

Released under the [MIT License](LICENSE).
