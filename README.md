# Stride

**Stride** (`com.meatproxy.habittracker`) is a 100% free, open-source (**MIT License**), ad-free, offline-first Android **Habit Tracker + To-Do List + Focus Timer + Daily Planner** all-in-one app.

Pure streaks. Zero gamification. Zero social feeds. Zero accounts. Zero analytics. Zero telemetry. Offline-first (internet is used solely if you trigger or opt into GitHub Releases update checks).

---

## Download

Grab the latest installable APK from **[GitHub Releases](https://github.com/G4met0n/Stride/releases/latest)**:

- **`Stride-v2.4.0.apk`** — R8-minified, resource-shrunk, release-signed Android APK (`minSdk 26` / Android 8.0+, `targetSdk 35`).
- **`SHA256SUMS.txt`** — Checksum for verifying download integrity:
  ```bash
  sha256sum -c SHA256SUMS.txt
  ```

> **Signing note:** Starting with `v2.1.1`, all official GitHub releases are signed with a single permanent release keystore stored in GitHub Actions secrets so every future release updates seamlessly in-place without reinstalling—and starting with `v2.3.0`, you can download and install future updates directly from **Settings → App Updates**.

---

## What's New in v2.4.0

- **Log as Complete When Daily Value Is Set:** Under **Always ask for exact value** in the Habit Editor, toggle **"Log as complete when daily value is set"** so once-a-day measured habits (e.g., Sleep, Weight) are marked done for the day and hide in **Today** & **Home Screen Widgets** as soon as any value is logged—without distorting streak, consistency, or heatmap target evaluation.
- **Hide Completed Items on Home Screen Widgets:** **Today's Habits**, **Today's Tasks**, and **Combined Agenda** widgets now hide completed tasks and completed habits (Yes/No habits once checked off, and exact-input measured habits with **"Log as complete when daily value is set"** once logged), while keeping standard measured habits visible for ongoing daily increments and keeping header `done/total` counts accurate.

### Included from v2.3.x
- **In-App Updater & Pre-Release Channel Toggle:** Check for updates inside **Settings → App Updates**, view release notes, download the signed APK with live progress, verify its **SHA-256 checksum** against `SHA256SUMS.txt`, and launch Android's in-place installer in one tap. Strictly ignores GitHub pre-releases by default (opt in via **Include pre-releases**); automatic daily checks are **OFF by default** and indicate new releases via a **Settings gear badge only**.

### Included from v2.2.x
- **Fixed Multi-Habit / Tasks / Combined Agenda Widget Reset Bug:** Removed the single-habit "Select Habit" picker from multi-item widgets (kept strictly for 1-habit Small & Medium widgets), bound widget updates directly to each widget's manifest `BroadcastReceiver` via `AppWidgetManager`, and added R8/ProGuard keep rules for all Glance `GlanceAppWidget` and `ActionCallback` classes so multi-item widgets never turn into a single-habit widget after reloads or updates.
- **Bidirectional Sub-Checklist ↔ Habit Sync:** Toggle **"Sync checklist & habit completion"** on any habit with a sub-checklist so completing all steps marks the habit done (and unchecking a step reverts it), while completing/undoing the whole habit automatically checks/unchecks all steps.
- **Monthly Calendar Day Info / Backfill Toggle:** Switch between **Day Info** and **Backfill** right inside the Habit Detail monthly calendar. Tap any day in **Day Info** mode (or long-press in Backfill mode) to view completion status, exact logged numbers vs. targets, that day's sub-checklist items, and daily journal entries (with journal dots on calendar tiles).
- **Fixed Consistency Meter & Cross-Screen Accuracy:** Automatically reconciles a habit's start date when deleting backfilled past entries prior to creation, caps partial first week/month targets to available days, and loads full completion history across Stats, Habits, Habit Detail, and Home Screen Widgets.

### Included from v2.1.x & v2.0.0
- **Permanent Release Signing Key & Exact-Input Mode:** Signed with the permanent Stride release keystore; optional **"Always ask for exact value"** for measured habits (e.g. Sleep, Weight) hides `+1`/`-1` steppers for direct numeric logging.
- **Unified Clean Widget Style & HyperOS 2×2 Square Sizing:** All 6 Jetpack Glance widgets share the clean rounded-card layout, inherit your active App Theme across all 14 Light & Dark themes, align to HyperOS 2×2 squircle proportions (`22dp` corners, `110dp × 110dp`), and resize down to **2×2**.
- **Unified Today Command Center, Tasks & Daily Planner:** Cleanly separated Habits + Tasks on Today, full To-Do Tasks with P1–P4 priorities, Inbox, Overdue Queue (one-tap Move All to Today / Defer), nested subtasks, relative & fixed recurrence, global `#tag` / `!1` / `tomorrow 5pm` Quick-Add parser, and an hourly time-blocking Planner.
- **Integrated Focus Timer:** Pomodoro, Countdown, and Stopwatch running via foreground service, optionally enabled per habit with automatic time-unit logging (`sec` / `min` / `h`) and visible Focus Session history in Stats.
- **Upgraded Habit Evaluation & Color Phase Presets:**
  - **At Least (`≥ target`)**, **At Most (`≤ limit`)** (starts good at `0` until exceeded and stays visible all day until day-end reset), and symmetric **Ideal Target** (both too low and too high flagged bad, e.g., 8h sleep where 5h and 11h are both bad).
  - **6 Color Phase Presets** (*Classic Red → Green*, *Habit Accent*, *Main Theme Color*, *Under / Over Spectrum*, *Ocean Depth*, *Sunset Warm*) plus **Advanced Exact Custom Stops**.
  - **Smart In-Place Habit Type Conversion** (`Yes / No` ↔ `Numeric` ↔ `Quit / Abstain`) preserving historical logs and streaks.
- **14 Curated Color Themes (Light & Dark + System) & Scalable UI:** 6 Light themes, 8 Dark themes (including Pure Black OLED, Nord Frost, Midnight Ocean, Forest Pine, Plum Nebula, Amber Espresso), inline bordered Tag pills with `+N` overflow, customizable **Default Agenda Times** (Morning / Afternoon / Evening / Night), and collapsible / scrollable pickers throughout Settings, Editors, Planner, and Widget Config.
- **6 Interactive Glance Widgets, Notification Urgency & Privacy:** Today's Tasks, Combined Agenda, Quick-Add, Heatmap, and Multi-Habit widgets, notification urgency tiers (*Silent / Standard / Persistent Alarm*) with inline actions, PIN + Biometric App Lock, Discreet Lock-Screen Notifications, and CSV / Markdown / JSON / ZIP offline export & restore.

---

## Core Features

### Habits, Views & Evaluation
- **Classic Heatmap View (52-Week Canvas), 7-Day Grid View, Compact List View, and 3-Column Month Comparison View** with drag-to-reorder, tag filtering, and fast backfilling.
- **3 Streamlined Habit Types:** *Yes / No*, *Numeric* (custom units + stretch goals + At Least / At Most / Ideal Target), and *Quit / Abstain* (optional daily cap + clean streak counter).
- **Pure Strict Streaks:** Schedule-aware streaks for daily, specific weekdays, rolling X/week, X/month, and every N days—zero streak freezes or anti-guilt gimmicks.
- **32 Curated Accent Colors** + **206 searchable vector icons + emoji picker**.

### Tasks, Unified Tags & Daily Planner
- **Today Command Center & Dedicated Tasks Tab:** P1–P4 priorities, Inbox triage, collapsible Overdue Queue, swipe actions (complete / defer), smart grouping & sorting, and optional auto-collapse of completed items.
- **Unified Tags (`#tag` / `@tag`):** Shared color-coded tags displayed as inline pills on both Habit and Task cards.
- **Daily Hourly Time-Blocking Planner:** Schedule tasks and habits directly into hourly slots.
- **Customizable Default Agenda Times & Day Rollover Hour:** Configure Morning / Afternoon / Evening / Night preset times and late-night day rollover (`00:00`–`06:00`).

### Focus Timer, Stats & Journal
- **Focus Timer:** Pomodoro, Countdown, and Stopwatch linked to any habit or task with auto-logging and persistent foreground timer notification.
- **Stats Dashboard:** Combined daily consistency heatmap, streaks, completion rates, time-of-day distribution chart, and Focus Sessions history log.
- **Journey Journal:** Offline notes and zero-permission photo attachments (320px WebP thumbnails).

### Privacy, Backups & Widgets
- **App Lock & Discreet Mode:** Local salted SHA-256 PIN + Biometrics, Hide Screen in Recents (`FLAG_SECURE`), and discreet lock-screen notifications.
- **100% Offline Backups & Open Data Export:** Automatic 7-day rolling snapshots with atomic Room restore, plus manual **JSON**, **ZIP** (with photos), **CSV**, and **Markdown** exports.
- **6 Interactive Home Screen Widgets (Jetpack Glance):** Small Heatmap (2×2), Medium Heatmap (4×2), Multi-Habit List (4×3, resizable to 2×2), Today's Tasks, Combined Agenda, and Quick-Add shortcut—all supporting all 14 Light & Dark themes.

---

## Tech Stack & Architecture

- **Language & UI:** Kotlin 2.1, Jetpack Compose, Material 3, custom `Canvas` heatmaps & charts
- **State & DI:** ViewModel + `StateFlow`, Hilt (KSP)
- **Persistence:** Room (SQLite, exported schemas v1–v7, non-destructive migrations), Jetpack DataStore
- **Background & Widgets:** Jetpack Glance (`glance-appwidget`), `AlarmManager`, `WorkManager` (`HiltWorker`), Foreground Focus Timer Service
- **Security & Media:** AndroidX Biometric, salted SHA-256 PIN store, Android Photo Picker, Coil 3, `kotlinx.serialization`, `java.util.zip`

---

## Building Locally

### Prerequisites
- **JDK 17 or 21**
- **Android SDK** (`compileSdk 35`, `build-tools 35.0.0`, `minSdk 26`)

### Commands

```bash
# Run unit tests, Android Lint, and build debug APK
./gradlew testDebugUnitTest lintDebug assembleDebug --no-daemon

# Build an R8-minified, debug-signed release APK (for sideloading)
./gradlew assembleRelease -Pstride.debugSignRelease=true --no-daemon

# Build a production-signed release APK
export STRIDE_KEYSTORE_PATH=/path/to/release.jks
export STRIDE_KEYSTORE_PASSWORD=your-store-password
export STRIDE_KEY_ALIAS=your-key-alias
export STRIDE_KEY_PASSWORD=your-key-password
./gradlew assembleRelease --no-daemon
```

---

## License

MIT License — see [LICENSE](LICENSE).
