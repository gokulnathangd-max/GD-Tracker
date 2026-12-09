# GD Tracker

Privacy-first open-source Android app blocker, screen-time tracker, and focus companion.

All monitoring, rules, streaks, and usage statistics run locally on your device with no accounts, analytics, or external servers.

---

## Features

- **Per-App Daily Limits & Hard Block Overlay** — Set daily screen-time limits per installed app enforced in real time by a foreground monitoring service.
- **Time-to-Time Floating Pill & Milestone Alerts** — Non-intrusive floating pill reminders (`Gentle`, `Accountability`, and `Urgent` tones) at configurable intervals, plus 50% and 90% usage notifications.
- **Pre-Launch "Pause & Breathe" Delay** — Optional mindful breathing overlay when opening a restricted app to curb impulsive launches.
- **Friction-Based Emergency Unlock** — Optional once-per-day 5-minute grace window earned only by solving 3 generated arithmetic problems or typing a 24+ word mindfulness statement.
- **Scheduled Blocking Windows** — Recurring time-of-day and day-of-week schedules, including overnight windows (such as sleep hours).
- **Strict Focus Mode** — Timed lockdown sessions across tracked apps.
- **Focus Companion & Rollover Bank** — An animated plant companion that grows with your daily compliance streak, plus a Rollover Minutes Bank that saves 25% of unused daily limits (up to 300 minutes, redeemable in 15-minute increments).
- **Focus PIN & Device Admin Protection** — Optional SHA-256 salted Focus PIN for guarding rule/monitoring changes and optional Android Device Administrator protection to prevent impulsive uninstallation.

---

## Tech Stack

- **Language:** Kotlin `2.0.21`
- **UI:** Jetpack Compose + Material 3 (Compose BOM `2024.12.01`), Navigation Compose `2.8.5`
- **Persistence:** Room `2.6.1` (KSP) + DataStore Preferences `1.1.1`
- **Concurrency:** Kotlin Coroutines `1.9.0`
- **Build System:** Android Gradle Plugin `8.11.1`, Gradle `8.13`, JDK `17`
- **Android SDK:** `minSdk 26` (Android 8.0+), `compileSdk 35`, `targetSdk 35`

---

## Permissions

GD Tracker requests only the device permissions needed for local tracking and overlays:

- `PACKAGE_USAGE_STATS` — Read foreground app usage durations via `UsageStatsManager`
- `SYSTEM_ALERT_WINDOW` — Display floating reminder pills, breathing delays, and blocking overlays
- `POST_NOTIFICATIONS` — Show the persistent monitoring indicator and 50%/90% usage alerts
- `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` — Keep the real-time monitoring service active
- `RECEIVE_BOOT_COMPLETED` — Restore monitoring automatically after device reboot
- `QUERY_ALL_PACKAGES` — List installed launcher apps when configuring rules
- `BIND_DEVICE_ADMIN` *(optional)* — Prevent impulsive uninstallation while active limits or schedules run

---

## Building from Source

### Prerequisites

- JDK 17
- Android SDK (Platform 35)
- Android Studio (or Gradle CLI via the included wrapper)

### Build & Test

1. Clone the repository:
   ```bash
   git clone https://github.com/gokulnathangd-max/GD-Tracker.git
   cd GD-Tracker
   ```
2. Open the project in Android Studio (which will create `local.properties` automatically), or set `ANDROID_HOME` / `sdk.dir` in `local.properties`.
3. Run unit tests:
   ```bash
   ./gradlew testDebugUnitTest
   ```
   On Windows PowerShell / CMD:
   ```bat
   gradlew.bat testDebugUnitTest
   ```
4. Build a debug APK:
   ```bash
   ./gradlew assembleDebug
   ```

Prebuilt APK binaries are available in [GitHub Releases](https://github.com/gokulnathangd-max/GD-Tracker/releases).

---

## License

This project is licensed under the **GNU General Public License v3.0** — see [LICENSE](LICENSE) for details.
