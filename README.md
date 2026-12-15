<div align="center">

<img src="fastlane/metadata/android/en-US/images/icon.png" width="88" alt="Tazk" />

# Tazk

**Your tasks, notes, focus & habits. Zero noise.**  
A fast, 100% offline Android productivity suite built with **Kotlin + Jetpack Compose** in pure **AMOLED black (`#000000`)**.

[![Website](https://img.shields.io/badge/Website-tazk--android.vercel.app-18181B?style=for-the-badge&logo=vercel&logoColor=E8EAED)](https://tazk-android.vercel.app/)
[![Download Latest Release](https://img.shields.io/github/v/release/erickgxbriel/tazk?label=Download%20APK&color=E8EAED&style=for-the-badge&logo=github&logoColor=000000)](https://github.com/erickgxbriel/tazk/releases)
[![Get it on Obtainium](https://img.shields.io/badge/Obtainium-Add%20App-161618?style=for-the-badge&logo=android&logoColor=E8EAED)](https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fapp%2F%7B%22id%22%3A%22com.tazk.app%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Ferickgxbriel%2Ftazk%22%2C%22author%22%3A%22erickgxbriel%22%2C%22name%22%3A%22Tazk%22%7D)
[![How to Use](https://img.shields.io/badge/Guide-How%20to%20Use-18181B?style=for-the-badge)](docs/GUIA_DE_USO.md)
[![Support on Ko-fi](https://img.shields.io/badge/Ko--fi-Support%20Tazk-18181B?style=for-the-badge&logo=ko-fi&logoColor=E8EAED)](https://ko-fi.com/erickgxbriel)

![Android 13+](https://img.shields.io/badge/Android-13%2B%20(API%2033%2B)-000000?style=flat-square&logo=android&logoColor=E8EAED)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-000000?style=flat-square&logo=kotlin&logoColor=E8EAED)
![Offline First](https://img.shields.io/badge/Offline--First-No%20Internet%20Permission-000000?style=flat-square)
![License: AGPLv3](https://img.shields.io/badge/License-AGPLv3-000000?style=flat-square)

</div>

---

<p align="center">
  <img src="docs/screenshots/tazk-hero-v06.png" width="100%" alt="Tazk Overview" />
</p>

## Screenshots

<table width="100%">
  <tr>
    <th width="25%" align="center">Tasks &amp; Natural Language</th>
    <th width="25%" align="center">Built-in Rich Notes</th>
    <th width="25%" align="center">Calendar &amp; Time Blocking</th>
    <th width="25%" align="center">Habits &amp; Goals</th>
  </tr>
  <tr>
    <td width="25%" align="center"><img src="docs/screenshots/showcase-v06-tasks.png" width="100%" alt="Tasks & Natural Language" /></td>
    <td width="25%" align="center"><img src="docs/screenshots/showcase-v06-notes.png" width="100%" alt="Built-in Rich Notes" /></td>
    <td width="25%" align="center"><img src="docs/screenshots/showcase-v06-calendar.png" width="100%" alt="Calendar & Time Blocking" /></td>
    <td width="25%" align="center"><img src="docs/screenshots/showcase-v06-habits.png" width="100%" alt="Habits & Goals" /></td>
  </tr>
</table>

<details>
<summary>More screens: Pomodoro Focus &amp; Habits Overview (Week · Month · Record)</summary>
<br />
<table width="100%">
  <tr>
    <th width="50%" align="center">Pomodoro Focus</th>
    <th width="50%" align="center">Habits Overview</th>
  </tr>
  <tr>
    <td width="50%" align="center"><img src="docs/screenshots/showcase-v06-focus.png" width="60%" alt="Pomodoro Focus" /></td>
    <td width="50%" align="center"><img src="docs/screenshots/showcase-v06-habits-overview.png" width="60%" alt="Habits Overview" /></td>
  </tr>
</table>
</details>

---

## Why Tazk? (Privacy & Ownership First)

**Tazk** is built around complete respect for your data:

- **Zero Data Collection:** Tazk does **not** collect analytics, telemetry, or crash reports.
- **No Internet Permission:** The app does not even declare `android.permission.INTERNET` in `AndroidManifest.xml` — your data physically cannot leave your device.
- **No Account or Paywall:** Open the app and start immediately. Every feature is free and local-first (SQLite/Room).
- **Local & Automatic SAF Backup:** Export and restore portable JSON backups anytime, or enable daily automatic backups to any local folder via Storage Access Framework (with a 30-day reminder).
- **Lightweight & Fast:** R8-optimized **2.7 MB** APK with instant cold-start on Android 13+.

---

## Features

- **Tasks (Inbox, Today & Eisenhower Matrix):**
  - 1-tap quick capture with an offline natural-language parser (dates, times, priorities, and `#tags`), full monthly calendar picker, and automatic recurrence (*Daily, Weekdays, Weekly, Monthly*).
  - Custom lists and `#tag` filter bar, plus a **2×2 Eisenhower Matrix** view to triage urgent and important work.
  - Inline **Subtasks** checklist (full-row clickable), optional **Notes**, automatic saving when dismissing the task sheet, swipe gestures, and a collapsible **Completed** section.
- **Smart Reminders & Full-Screen Task Alarms:**
  - Direct quick actions on task reminder notifications (**Complete**, **Snooze 1h**, **Tomorrow**).
  - Optional full-screen lock-screen **Alarm mode** (`USE_FULL_SCREEN_INTENT`) for critical tasks with **Complete** and **Snooze 10 min**.
- **Unified Calendar:**
  - 7-day interactive week strip with a chronological vertical timeline combining scheduled tasks and habit reminders, plus an *All day* section.
- **Focus Mode:**
  - **Pomodoro** (15/3, 25/5, 50/10) and **Stopwatch** modes with a precision chronometer dial, optional task linking, and a silent persistent notification timer.
  - Full-screen AMOLED completion alert (including over the lock screen via `USE_FULL_SCREEN_INTENT`) with configurable alert modes (*Sound + Vibrate*, *Vibrate*, *Silent*) and optional auto-start for Break / Next Pomodoro.
  - **Quick Settings Tile** (*Tazk Focus*) to start or pause Pomodoro directly from the Android notification shade.
  - Incomplete Pomodoro sessions and accidental `< 60s` stopwatch runs are automatically discarded.
- **Habits:**
  - Flexible frequencies (*Every day*, *Specific days*, *X times/week*), 7-day weekly consistency grid, active streaks, and exact daily reminders.
- **Global Search:**
  - Accent-insensitive search across tasks, notes, subtasks, habits, and completed focus sessions from the top bar of every tab.
- **AMOLED Home Screen Widgets:**
  - **Tazk • Today:** Resizable list of today's & overdue tasks with one-tap completion (preserving recurrence) and a `+` quick-add button.
  - **Tazk • Quick Add:** Compact one-tap shortcut to capture a new task immediately.
  - **Tazk • Habits:** Today's habits with direct check-in and live streak counter.
  - **Tazk • Focus:** Live Pomodoro phase/timer widget with Play / Pause / Resume controls.
- **Statistics:**
  - Redesigned compact layout with period filter (*Day / Week / Month / All*), focus efficiency (*net vs paused*), improved focus history with manual session logging, and task focus ranking.
- **Multilingual:**
  - Instant in-app switching between **Português (BR)**, **English**, and **Español** (Android 13+ `LocaleManager`).

---

## Installation (Beta)

### Option 1: Obtainium (Recommended for auto-updates)
- Tap [**Add Tazk to Obtainium**](https://apps.obtainium.imranr.dev/redirect?r=obtainium%3A%2F%2Fapp%2F%7B%22id%22%3A%22com.tazk.app%22%2C%22url%22%3A%22https%3A%2F%2Fgithub.com%2Ferickgxbriel%2Ftazk%22%2C%22author%22%3A%22erickgxbriel%22%2C%22name%22%3A%22Tazk%22%2C%22additionalSettings%22%3A%22%7B%5C%22includePrereleases%5C%22%3Atrue%7D%22%7D) on your Android device (preconfigured with `includePrereleases: true`).

### Option 2: Direct APK
1. Go to the [**latest GitHub Release**](https://github.com/erickgxbriel/tazk/releases).
2. Download the latest `Tazk-v*.apk` (~2.7 MB).
3. Open the APK on your Android 13+ device and allow installation from your browser/file manager.

---

## Build from Source

### Requirements
- JDK 17+
- Android SDK (`compileSdk = 35`, `minSdk = 33`)

### Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build R8-optimized release APK
./gradlew assembleRelease
```

*(Optional)* To sign release builds with your own keystore, create a `keystore.properties` file in the project root (ignored by git):
```properties
storeFile=/path/to/your-release.jks
storePassword=your_store_password
keyAlias=your_alias
keyPassword=your_key_password
```

---

## Tech Stack

- **UI:** Jetpack Compose, Material 3, Haze (GPU backdrop blur), AGSL `RuntimeShader`
- **Persistence & Backup:** Room (SQLite), `SharedPreferences`, Storage Access Framework (`DocumentsContract`)
- **Concurrency:** Kotlin Coroutines & `StateFlow`
- **System Integration:** `AlarmManager`, `ForegroundService`, `TileService`, `AppWidgetProvider`, `LocaleManager`

---

## Support

Tazk is 100% free, open source, and ad-free. If it helps your daily routine, you can support development via:

- **Ko-fi:** [ko-fi.com/erickgxbriel](https://ko-fi.com/erickgxbriel)
- **USDT:** `0xc52EBedD9D9dDaEc8bF67A255a469fA30010a682` *(Polygon network only)*
- **Bitcoin (BTC):** `3HUkYALoCuX4Ue2QX66KusLcjH7FkJMHBE` *(Bitcoin network only)*
- **Binance Pay ID:** `962125055` *(Zero fees via Binance Pay)*

---

## License

Released under the [GNU Affero General Public License v3.0 (AGPLv3)](LICENSE).
