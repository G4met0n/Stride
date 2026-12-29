# Stride

**Stride** (`com.meatproxy.habittracker`) is a 100% free, open-source (**MIT License**), ad-free, offline-first Android habit tracker that unifies **HabitKit**-style heatmaps with **TickOff**-style daily workflows, checklists, journaling, analytics, and native interactive home screen widgets.

Zero accounts. Zero analytics. Zero telemetry. Zero internet permission.

---

## Download

Grab the latest installable APK from **[GitHub Releases](https://github.com/G4met0n/Stride/releases/latest)**:

- **`Stride-v1.0.0.apk`** — R8-minified, resource-shrunk, non-debuggable Android APK (`minSdk 26` / Android 8.0+, `targetSdk 35`).
- **`SHA256SUMS.txt`** — Checksum for verifying download integrity:
  ```bash
  sha256sum -c SHA256SUMS.txt
  ```

> **Signing note:** Public GitHub release builds are debug-signed (`-Pstride.debugSignRelease=true`) so anyone can install directly or rebuild locally without keystore mismatches. Maintainers can produce a custom-signed release by setting `STRIDE_KEYSTORE_PATH`, `STRIDE_KEYSTORE_PASSWORD`, `STRIDE_KEY_ALIAS`, and `STRIDE_KEY_PASSWORD`.

---

## Features

### HabitKit-Style Views & Customization
- **Classic Heatmap View:** Single-pass Compose `Canvas` 52-week GitHub-style tile grid (today aligned at the right edge), category filter chips, drag-and-drop reordering, and optional quick-toggle for yesterday.
- **Compact List View:** Streamlined one-handed daily list with streak badges and circular progress rings.
- **Month Comparison View:** 3-column swipeable monthly calendar grid comparing all habits side by side.
- **32 Curated Accent Colors** with automatic Light/Dark/OLED intensity shading and **206 searchable vector icons + emoji picker** (with direct paste).
- **Light, Dark, Pure Black OLED, and System Sync** themes, configurable **First Day of Week**, and tactile haptic feedback.

### TickOff-Style Workflows
- **Chronological Agenda View:** Groups habits and ordered sub-checklists into **Morning**, **Afternoon**, **Evening**, and **Anytime** with date navigation and daily progress bar.
- **Sub-Checklists:** Ordered per-habit steps editable directly inside the habit editor with per-day completion tracking.
- **Journey Journal & Global Timeline:** Attach rich text notes, mood tags, and up to 5 photos per entry (using Android's zero-permission Photo Picker, stored offline with 320px WebP thumbnails). The Timeline merges entries with automatic streak milestone cards (7, 14, 21, 30, 50, 100, 200, 365 days).

### Flexible Habit Types & Ideal-Range Color Phases
- **Habit Types:** Boolean (Yes/No), Counted (X times/day), Measurable (numeric unit), and Quit/Abstinence (automatic clean streaks with relapse history).
- **Scheduling:** Daily, specific weekdays, X times per week/month, every N days, and Free/Rest days (marked with subtle dots; never break streaks and suppress reminders).
- **Ideal-Range Target Mode (`<` or `>` worse than target):** Perfect for habits like **Sleep**, where sleeping too little *or* too much is worse than your ideal target. Includes:
  - **Automatic 5-Phase Colors:** Red → Muted Sage → Medium Green → Bright Ideal Mint → Warm Amber/Orange with inline heatmap legend.
  - **Advanced Custom Stops:** Define exact numeric thresholds, labels, and swatch colors.

### Analytics, Habit Score & Share Cards
- **Habit Detail Screen:** 2×2 key stats (current streak, best streak, total completions, consistency % / measurable average), streak goal progress bar, interactive backfill calendar (tap to log, long-press for rest day), monthly completion bar chart, and inline journal entries.
- **Habit Score (0–100):** Exponentially weighted consistency score with 10 progression levels, 30-day trend chart, and **21-day Smart Ramp-In** so adding a new habit never drags down your overall score.
- **PNG Share Cards:** Offscreen themed exports for Habit Heatmaps, Habit Score cards, and Year-in-Review ("Wrapped") summaries via the Android Sharesheet.

### Reminders & Offline Backups
- **Timezone-, DST- & Reboot-Safe Reminders:** Unlimited reminders per habit plus a global Daily Check-In review reminder via `AlarmManager`. Automatically silenced when already completed or on Free/Rest days. Includes a non-intrusive banner if notification permissions are disabled.
- **Automatic 7-Day Rolling Local Backups:** Daily `WorkManager` snapshots stored on-device with 1-tap atomic Room transactional restore (a failed import never corrupts existing data).
- **Manual Export/Import:** Storage Access Framework **JSON** (habits + history) and **ZIP** (JSON + Journey Journal photos & thumbnails).
- Includes a clean `CloudSyncRepository` interface ready for optional future user-owned cloud sync (no cloud SDKs bundled).

### Interactive Home Screen Widgets (Jetpack Glance)
- **Small Single-Habit Widget (2×2):** Habit name, streak, mini heatmap, and tap-to-complete / quick-log button.
- **Medium Single-Habit Widget (4×2):** Header, optional description, streak, extended 24-week heatmap, and action button.
- **Multi-Habit Interactive List Widget (4×3 default, resizable down to 2×3):** Live reactive checklist of today's habits that adapts cleanly to narrow layouts.
- **Floating Quick-Log Prompt:** Tapping a Boolean habit toggles silently on the home screen; tapping a Counted, Measurable, or Quit habit opens a translucent dialog over the home screen with `-1`/`+1` steppers, exact value input, and live Ideal-Range color preview.
- **Per-Widget Configuration & Reliability:** Independent System/Light/Dark/OLED theme overrides, visibility toggles, reactive Room Flow updates, nightly `00:00:05` midnight refresh, and launcher **App Icon Quick Actions** (*Add Habit* & *Today's Habits*).

---

## Tech Stack & Architecture

- **Language & UI:** Kotlin 2.1, Jetpack Compose, Material 3, custom `Canvas` heatmaps & charts
- **State & DI:** ViewModel + `StateFlow`, Hilt (KSP)
- **Persistence:** Room (SQLite, exported schemas v1–v2, non-destructive migrations), Jetpack DataStore
- **Background & Widgets:** Jetpack Glance (`glance-appwidget`), `AlarmManager`, `WorkManager` (`HiltWorker`), `BroadcastReceiver`
- **Media & Serialization:** Android Photo Picker, private internal storage + WebP thumbnails, Coil 3, `kotlinx.serialization`, `java.util.zip`

```text
app/src/main/java/com/meatproxy/habittracker/
├── core/
│   ├── database/       # Room database, entities, DAOs, migrations, mappers
│   ├── datastore/      # UserPreferencesRepository
│   ├── designsystem/   # Light/Dark/OLED themes, 32-color palette, 206 icons, haptics
│   ├── domain/         # Pure-Kotlin models & engines (Schedule, Streak, HabitScore, ColorPhase)
│   └── media/          # Offline journal photo storage & WebP thumbnail generator
├── features/
│   ├── habits/         # CRUD, Icon/Emoji picker, Heatmap, Compact & Month Comparison views
│   ├── agenda/         # Chronological Agenda & sub-checklists
│   ├── journal/        # Journey Journal, photo attachments & Timeline milestones
│   ├── analytics/      # Habit Detail, backfill calendar, Habit Score & PNG ShareCardRenderer
│   ├── reminders/      # AlarmManager scheduler, auto-silence & boot/TZ receivers
│   ├── backup/         # 7-day rolling snapshots, JSON/ZIP SAF export/import, CloudSync interface
│   ├── widgets/        # Jetpack Glance widgets, config, quick-log dialog & midnight refresh
│   └── settings/       # Theme, OLED, first day of week, backups & archive UI
└── navigation/         # MainShellScreen bottom switcher & navigation state
```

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

Released under the **[MIT License](LICENSE)**.
