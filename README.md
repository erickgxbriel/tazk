<div align="center">

# Tazk

**A minimalist, privacy-first Android task, agenda, focus, and habit tracker.**  
Built with **Kotlin + Jetpack Compose** on pure **AMOLED black (`#000000`)** with **Liquid Glass** surfaces.

![Android 13+](https://img.shields.io/badge/Android-13%2B%20(API%2033%2B)-000000?style=flat-square&logo=android&logoColor=F5F5F7)
![Kotlin](https://img.shields.io/badge/Kotlin-2.1-000000?style=flat-square&logo=kotlin&logoColor=F5F5F7)
![Offline First](https://img.shields.io/badge/Offline--First-No%20Internet%20Permission-000000?style=flat-square)
![License: AGPLv3](https://img.shields.io/badge/License-AGPLv3-000000?style=flat-square)

</div>

---

## Privacy & Ownership First

Like [Super Productivity](https://github.com/super-productivity/super-productivity), **Tazk** is built around complete respect for your data:

- **Zero Data Collection:** Tazk does **not** collect analytics, telemetry, or crash reports.
- **No Internet Permission:** The app does not even declare `android.permission.INTERNET` in `AndroidManifest.xml` — your data physically cannot leave your device.
- **No Account or Paywall:** Open the app and start immediately. Every feature is free and local-first (SQLite/Room).
- **Local JSON Backup:** Export and restore your tasks, focus sessions, and habits anytime as a portable JSON file.

---

## Features

- **Tasks (Inbox & Today):**
  - TickTick-inspired 1-tap quick capture with full monthly calendar picker, time reminders, priority levels, and automatic recurrence (*Daily, Weekdays, Weekly, Monthly*).
  - Swipe gestures to complete or postpone to tomorrow, plus a collapsible **Completed** section.
- **Unified Agenda:**
  - 7-day interactive week strip with a chronological vertical timeline combining scheduled tasks and habit reminders, plus an *All day* section.
- **Focus Mode:**
  - **Pomodoro** (15/3, 25/5, 50/10) and **Stopwatch** modes with a precision chronometer dial, optional task linking, and a silent persistent notification timer.
  - Incomplete Pomodoro sessions and accidental `< 60s` stopwatch runs are automatically discarded.
- **Habits:**
  - Flexible frequencies (*Every day*, *Specific days*, *X times/week*), 7-day weekly consistency grid, active streaks, and exact daily reminders.
- **Statistics:**
  - Period filter (*Day / Week / Month / All*), focus efficiency (*net vs paused*), focus history with manual session logging, and task focus ranking.
- **Multilingual:**
  - Instant in-app switching between **Português (BR)**, **English**, and **Español** (Android 13+ `LocaleManager`).

---

## Installation (Beta)

1. Go to the **Releases** page on GitHub.
2. Download the latest `app-release.apk` (~2.5 MB).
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
- **Persistence:** Room (SQLite) + `SharedPreferences`
- **Concurrency:** Kotlin Coroutines & `StateFlow`
- **System Integration:** `AlarmManager`, `ForegroundService`, `LocaleManager`

---

## License

Released under the [GNU Affero General Public License v3.0 (AGPLv3)](LICENSE).
