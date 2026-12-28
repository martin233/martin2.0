# Martin 2.0

A native, offline-first Android hypertrophy, plyometric, and conditioning tracker built with **Kotlin**, **Jetpack Compose (Material 3)**, **Room Database**, **Hilt (KSP)**, **Jetpack DataStore**, and **MVVM + StateFlow**.

Designed for distraction-free, one-handed gym execution with zero barbell dependency, strict biomechanical cues, and instant local persistence.

---

## Core Features

### Pre-Seeded 7-Day / 7-Week Mesocycle (99 Weekly Lifting Sets)
- **7-Week RIR Wave:** W1 Calibration (`3 RIR`, skip shock plyos/sprints), W2–W3 Accumulation (`2 RIR`), W4–W5 Intensification (`1 RIR`), W6 Peak (`0–1 RIR`, skip sprints, optional `2×3` plyo), and W7 Deload (`~85%` load, `~40%` set reduction, `3–4 RIR`, easy Zone 2 only).
- **Lengthened Partials (`+4–5`):** Automatically surfaced strictly in **W5–W6** on the 8 tagged isolation movements.
- **Zero-Barbell 99-Set Split:** Mon Push (`18`), Tue Pull (`19`), Wed Legs A (`18` + Block A Plyo Primer + Post-Leg Flush), Thu Rest / Zone 2 #1, Fri Upper (`24` w/ arm superset), Sat Legs B (`20` + Post-Leg Flush), Sun Rest / Zone 2 #2.

### Fast One-Handed Gym UX (`Today`)
- **Top-Set `-15%` Back-Off Auto-Calculator:** Entering Set 1 weight on any of the 5 ★ anchors computes the `-15%` back-off load rounded to the nearest `2.5 kg` with a 1-tap **Fill Sets** apply pill.
- **Smart Double-Progression Engine:** Automatically evaluates completed unswapped working sets against rep ceilings & weekly RIR targets (with blank-RIR fallback & deload awareness), shows `+step kg next` badges, and pre-fills next week's Set 1 ghost target (`+1.25 / +2.5 / +5 kg`).
- **Explicit Timed Workout Sessions & Pre-Commit Wrap-Up:** Clean session control bar directly under the `Today` header (`Start Workout` with forgiving auto-start on first working set, live drift-free `MM:SS` clock, `Finish`, and `•••` options for `Reset Timer` / `Cancel & Clear Workout`). Tapping `Finish` (or logging the final set) opens an Iris **Finish Workout** review sheet with `-5m / -1m / numeric / +1m / +5m` duration editing, working-only tonnage + weekly delta, PRs hit, Ready-to-Progress cues, and `Save & End Workout` / `Keep Training`. Completed days display an emerald `Completed · Xm` bar supporting `Resume Workout`.
- **Collapsible Warm-Up (`W`) Sets:** Tap `+ Warm-up` on any exercise card to expand `W1` / `W2` rows with auto-suggested 50% × 6 and 75% × 3 ramp-up ghost loads (rounded to the exercise's weight step) — strictly isolated from daily set counts, 15-Muscle Weekly Volume, PRs, 5-Anchor 1RM charts, and full working-set rest timers.
- **Per-Side Plate-Load Calculator:** Built-in metric plate calculator (`25, 20, 15, 10, 5, 2.5, 1.25 kg`) with per-exercise persisted bar/carriage presets (`0, 10, 15, 20 kg`), reachable from both the Exercise `(i)` Iris sheet and the active weight stepper bar.
- **Busy-Gym "Swap for Today":** Swap a busy machine for the current session only (same-muscle preset or custom name, with 1-tap **Revert to Planned**) without mutating your 7-week plan or polluting Exercise History / PR / 1RM trends.
- **Quick-Steppers, Auto-Cascade & 1-Tap Ghost Commit:** Compact weight (`1.25 / 2.5 / 5 kg`), rep, and 1-tap `0..4` RIR pills paired with borderless rounded pill inputs, Set 1 → Sets 2..N auto-cascade, persistent 1-line machine notes, auto-collapse on completion, and Workout Complete summary banner.
- **Interactive Exercise History & Live `PR` Badges:** Tap any exercise title for an Iris bottom sheet showing all past sessions across mesocycles, Best All-Time Set, and a Compose `Canvas` 1RM trend sparkline; completed sets that beat previous best Epley 1RM automatically earn a gold **`PR`** pill.
- **Android 16 / ColorOS Live Pill, Lockscreen Notifications & Inactivity Reminder:** Unified promoted ongoing live notification (`NotificationCompat.ProgressStyle`, `setRequestPromotedOngoing(true)`, `POST_PROMOTED_NOTIFICATIONS`, DataStore toggles, and `Test Live Pill (15s)` diagnostic) rendering live ticking workout elapsed time (`<DayTitle>`, `X/18 sets`) and rest countdowns (`Rest · <Exercise>`, `-15s`, `+15s`, `Skip`) in the status bar pill & lockscreen — paired with a battery-safe `WorkManager` **Unfinished Workout Reminder** (`20m / 30m / 45m / 60m`) offering 1-tap `Still Training` snooze and smart `Finish Workout` duration handoff based on your last logged set.
- **Keep Screen Awake:** Optional DataStore toggle applying `FLAG_KEEP_SCREEN_ON` strictly while viewing `Today`.

### Conditioning, Plyometrics & Analytics
- **Cardio & Plyo (`Single Source of Truth`):** Pre-scheduled Mon Sprints, Thu/Sun Zone 2 (duration, avg HR, watts/resistance, strict nasal toggle, leg fatigue `1–5`), and Wed Block A Plyo Primer with live foot-contact warnings (`>20` amber / `>25` red), tendon status, and **Landing Symmetry** (`Crisp BUM`, `Slight Drift`, **`ta-dam STOP`** triggering a prominent red termination banner + haptic alert).
- **PRs & Volume:** 5-Anchor Epley 1RM Dashboard with custom Compose `Canvas` multi-line chart (Baseline, Peak, Gain kg & %, plus **`× BW` relative strength badges**), **Bodyweight & Relative Strength** quick-logger with `Canvas` trend sparkline & 7-day delta, **15-Muscle Weekly Set Audit** (`Low / Optimal / High` bars), and **12-Week Body & Recovery Log** with skip-proof weekly & cumulative weight deltas + auto-summed weekly Zone 2 minutes.
- **ColorOS Home-Screen Widget (Jetpack Glance):** Resizable `4×1` / `4×2` ColorOS widget displaying today's scheduled workout, `W# · RIR` pill, working set progress bar, and weekly Zone 2 minutes, auto-refreshing on every logged set or Zone 2 update.
- **7-Day Schedule Hub (`Plan`), Supplement Stack Manager & Reworked ColorOS `Settings`:** All 4 bottom tabs (`Today`, `Cardio`, `PRs`, `Plan`) stay purely training-focused — `Today` defaults automatically to the current calendar day, `Plan` hosts the interactive 7-day schedule hub, 7-week wave overview, and biomechanical setup cues, the top-bar capsule button (`💊`) opens the full-screen **Supplements** stack manager (7-day adherence streaks, `Yesterday | Today` backfill, servings/refill tracking, Deload/Rest-Day awareness, and daily `AlarmManager` stack reminders with `Take All` / `Snooze 30m` & smart post-workout trigger), and the Settings gear (`⚙️`) opens the 5-group ColorOS `Settings` hub.

---

## Live-Switchable UI Presets

Switch live from **Settings (`⚙️`) → Appearance & Display** (persisted via DataStore):

| Preset | Aesthetic & Geometry |
| --- | --- |
| **ColorOS Fluid** *(default)* | **Native ColorOS 17 Iris UI Kit (`iris/`)** — Neutral light / `#0A0B0E` dark / `#000000` AMOLED Pure Black canvas with borderless `IrisCard` surfaces & soft-filled rounded pill inputs, native `RenderEffect` progressive blur & `IrisBottomNavPill`, single merged `32.sp` collapsing Large Title with circular glass `W#` + palette actions, `IrisOverscrollFactory` bounce physics, native Iris sheets/switches/segmented tabs, and a frosted single-row Live Alert rest timer capsule. |
| **Material You** | Android 12+ (`API 31+`) dynamic wallpaper color scheme with M3 fallback, `16.dp` tonal cards (`0.dp` border), standard M3 `NavigationBar`. |
| **Stealth Gym** | Deep obsidian `#0F172A` canvas, `#1E293B` cards, `12.dp` corners, `1.dp` borders, emerald `#145346` accent, compact bottom bar. |

All presets support **System / Dark / Light** brightness mode and an **AMOLED Pure Black** override (`#000000` background / `#121214` cards in Dark Mode), while preserving locked contrast-safe semantic colors (`topSetAmber`, `plyoViolet`, `zone2Cyan`, `sprintRose`, `supersetIndigo`, `optimalGreen`).

---

## Build, Second-PC Setup & Sideload Guide

See **[docs/DEVELOPMENT.md](docs/DEVELOPMENT.md)** for the full architecture map, pinned dependency versions, and release publishing checklist.

### Prerequisites
- **JDK 17 or 21** (e.g., Eclipse Temurin 17/21). *Note: Gradle `8.10.2` does not support JDK 24/25 (such as newer Android Studio bundled JBRs); point `JAVA_HOME` to JDK 17 or 21.*
- **Android SDK** with `platforms;android-35`, `build-tools;34.0.0`, and `platform-tools`

### Clone & Configure
```bash
git clone https://github.com/martin233/martin2.0.git
cd martin2.0
```

Create `local.properties` at the repo root (git-ignored, machine-specific):
- **Linux:** `sdk.dir=/home/<user>/Android/Sdk`
- **macOS:** `sdk.dir=/Users/<user>/Library/Android/sdk`
- **Windows:** `sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk`

### Headless Verification & Build
```bash
# Run all JUnit unit tests
./gradlew testDebugUnitTest

# Assemble debug APK
./gradlew assembleDebug

# Assemble R8-minified, resource-shrunk release APK (debug-keystore signed for personal sideloading)
./gradlew assembleRelease
```
On Windows PowerShell, use `.\gradlew.bat`.
- **Minified Release APK:** `app/build/outputs/apk/release/app-release.apk`
- **Debug APK:** `app/build/outputs/apk/debug/app-debug.apk`

### Push Directly via ADB (USB Debugging)
With **USB debugging** enabled on your phone (on Windows, `adb.exe` is in `%LOCALAPPDATA%\Android\Sdk\platform-tools\`):
```bash
# 1. Verify connection (tap "Allow USB debugging" on your phone if it shows "unauthorized")
adb devices -l

# 2. Install or update the APK
adb install -r app/build/outputs/apk/debug/app-debug.apk

# 3. Launch the app
adb shell am start -n com.martin.fitness/.MainActivity
```
> **Switching PCs / `INSTALL_FAILED_UPDATE_INCOMPATIBLE`:** Because both debug and personal release builds currently sign with your machine's local `~/.android/debug.keystore`, installing from a different PC fails with a signature mismatch. Either copy the same keystore to both PCs, or export a backup in **Plan & Cues → Export Backup**, run `adb uninstall com.martin.fitness`, install the new APK, and re-import your backup.

### OPPO / ColorOS & Android 15 Sideload Notes
1. **Allow Sideloading:** Enable **Install unknown apps** for your file manager/browser (and for **Martin 2.0** if using the built-in GitHub Releases Auto-Updater).
2. **Lock-Screen & Live Alert Rest Timer:** Grant the **Notifications** permission on first launch (`POST_NOTIFICATIONS`) so `RestTimerService` can display the live countdown chronometer on the lock screen and ColorOS status bar.
3. **Prevent Aggressive Battery Killing:** On OPPO/ColorOS devices, go to **App Info → Battery usage → Allow background activity** so the rest timer foreground service and completion haptic alert run reliably while the screen is locked.
4. **Private Repo Auto-Updates:** In **Plan & Cues → App Updates**, optionally paste a GitHub Fine-Grained Personal Access Token scoped strictly to **Contents: Read-only** on this repository.
