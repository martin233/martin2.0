<div align="center">

<img src="app/src/main/res/mipmap-xxxhdpi/ic_launcher.png" width="120" height="120" alt="Heracles app icon" />

# Heracles

**Offline-first Android hypertrophy, plyometric, conditioning & supplement tracker.**  
Built with Kotlin, Jetpack Compose, and a native **ColorOS 17 / Iris UI** design system.

[![Latest Release](https://img.shields.io/github/v/release/martin233/martin2.0?label=Release&color=1A8CFF&style=flat-square)](https://github.com/martin233/martin2.0/releases/latest)
[![Android](https://img.shields.io/badge/Android-8.0%2B%20(API%2026%E2%80%9336)-3DDC84?style=flat-square&logo=android&logoColor=white)](https://github.com/martin233/martin2.0/releases/latest)
[![Kotlin](https://img.shields.io/badge/Kotlin-Jetpack%20Compose-7F52FF?style=flat-square&logo=kotlin&logoColor=white)](#tech-stack--architecture)
[![Room](https://img.shields.io/badge/Offline%20First-Room%20v7-0F172A?style=flat-square)](#data-privacy--backup)

[Download Latest APK](https://github.com/martin233/martin2.0/releases/latest) · [Changelog](CHANGELOG.md) · [Developer Guide](docs/DEVELOPMENT.md)

</div>

---

## Why Heracles?

Heracles *(formerly Martin 2.0)* is designed for fast, distraction-free, one-handed gym execution with **zero accounts, zero ads, and zero cloud lock-in**. Everything persists locally in Room (`v7`) with instant 120Hz responsiveness, while optional private Google Drive sync and GitHub Releases updates stay completely under your control.

---

## Highlights

### Two-Stage Gym Execution (`Today`)
- **Stage 1 — Workout Overview:** Scannable hero card with a **multi-path Front & Back anatomical muscle map**, timed session controls (`Start Workout`, drift-free `MM:SS` clock, `Finish`, `Resume`), integrated `⚡ Plyo Primer` / `Optional Sprints` row, and 3-state non-linear exercise rows (`Not Started`, `In Progress`, `Completed`) so you can jump around busy gym equipment effortlessly.
- **Stage 2 — Focused Single-Exercise Mode:** Smooth `HorizontalPager` with full-name auto-scrolling exercise chips, a Quick Jump Sheet (`Remaining / Completed`), elevated active-set pill with **live Epley 1RM** (`tnum`), fractional weight steppers (`±1.25 / ±2.5 / ±5 kg`), 1-tap `0..4` RIR pills, Set 1 → Sets 2..N auto-cascade, inline prior-session history, and a floating **"Next remaining"** shortcut when you finish a lift.
- **Top-Set `-15%` Back-Off & Smart Double Progression:** Entering Set 1 on any of the **5 ★ anchor lifts** calculates the `-15%` back-off target rounded to the nearest `2.5 kg` with a 1-tap **Fill Sets** pill. Completed working sets automatically evaluate against rep ceilings & weekly RIR targets to surface `+step kg next` badges and pre-fill next week's ghost load.
- **Strict Warm-Up Isolation & Metric Plate Calculator:** Expandable `W1` / `W2` ramp-up rows (`50% × 6`, `75% × 3`) stay completely isolated from working set counts, 15-muscle volume, PR detection, and 1RM trends. Includes a per-side metric plate calculator (`25` down to `1.25 kg`) with per-exercise bar/carriage presets.
- **Pre-Commit Session Wrap-Up:** Finishing a workout opens an Iris review sheet with quick duration editing (`-5m / -1m / +1m / +5m`), working-only tonnage + weekly delta, PRs hit, and Ready-to-Progress highlights.

### Offline RepDB Catalog, Smart Swap & Pose Previews
- **712 Bundled Exercises:** Offline [RepDB Free](https://repdb.co) catalog with zero-Regex instant search, movement-pattern matching, and equipment filters (`All`, `Machine`, `Smith`, `Cable`, `Dumbbell`, `Barbell`, `BW`).
- **Iris Smart Swap:** Swap a taken machine for the current session only with 1-tap **Revert**. Swapped working sets are attributed to the swapped exercise's primary muscle in the 15-Muscle Weekly Audit while preserving canonical **5-Anchor 1RM** tracking.
- **1-Tap `ⓘ` Exercise Detail:** Animated `start ↔ peak` pose preview (GPU crossfade with tap-to-pause, AMOLED brightness comfort, and Coil disk caching), offline fallback to a dual-layer primary/secondary anatomical SVG map, and step-by-step form cues.

### Conditioning, Analytics & Supplement Stack
- **Cardio & Plyo:** Pre-scheduled Monday Sprints, Thursday/Sunday Zone 2 (duration, avg HR, watts/resistance, nasal toggle, stepped `IrisSlider` leg fatigue `1–5`), and Wednesday **Plyo Primer** with live foot-contact safety thresholds (`>20` amber / `>25` red), tendon status, and **Landing Symmetry** alerts (`Crisp`, `Slight Drift`, `ta-dam STOP`).
- **PRs & Volume:** **5-Anchor Epley 1RM Dashboard** (custom multi-line Compose `Canvas` chart + **`× BW` relative strength**), **Bodyweight Tracker** with trend sparkline & 7-day delta, **15-Muscle Weekly Set Audit** (`Low / Optimal / High`), and **12-Week Body & Recovery Log** with auto-summed Zone 2 minutes.
- **7-Day Schedule Hub (`Plan`):** Interactive weekly schedule switcher, 7-week RIR wave overview, and searchable biomechanical setup cues across all 35 planned exercises.
- **Supplement Stack Manager (`💊`):** Time-slot checklists (`Morning` → `Night`), 7-day adherence streaks, `Yesterday | Today` backfill, servings/refill tracking, Deload & Rest-Day rules, and reliable `AlarmManager` reminders with `Take All` / `Snooze 30m` and post-workout triggers.

### Native ColorOS 17 System Integration
- **Pure ColorOS 17 / Iris UI (`iris/`):** Supports **System / Light / Dark / AMOLED Pure Black** (`#000000` canvas, `#121214` elevated cards), **OPPO Sans 4.0** typography with tabular numerals (`tnum`), progressive top-bar blur scrims, and a continuous touch-scrubbing `IrisBottomNavPill`.
- **Android 16/17 Fluid Cloud Live Pill & Inactivity Reminder:** Promoted ongoing live notifications (`NotificationCompat.ProgressStyle`, `POST_PROMOTED_NOTIFICATIONS`, redacted `setPublicVersion` lockscreen privacy) showing live ticking workout time (`[Start Rest, Open]`) and rest countdowns (`-15s`, `+15s`, `Skip`), plus a `WorkManager` **Unfinished Workout Reminder** (`20 / 30 / 45 / 60 min`) and `Test Live Pill (15s)` diagnostic in Settings.
- **Translucent Glass Multi-Widget (`Workout | Supps`):** Resizable Jetpack Glance (`1.1.1`) home-screen widget (`2×2`, `4×2`, `4×3+`) with per-instance segmented tabs, crisp XML hairline borders, untaken-first interactive supplement check-offs, and direct Focused-Mode deep links.

---

## Pre-Seeded 7-Week / 99-Set Split

Heracles ships ready to train on a zero-barbell hypertrophy + conditioning split structured across a **7-Week RIR Wave** (`W1` Calibration `3 RIR` → `W2–W3` Accumulation `2 RIR` → `W4–W5` Intensification `1 RIR` → `W6` Peak `0–1 RIR` → `W7` Deload `~85%` load / `3–4 RIR`, with **Lengthened Partials `+4–5`** surfaced automatically in `W5–W6`):

| Day | Focus | Lifting Sets | Conditioning / Notes |
| --- | --- | :---: | --- |
| **Mon** | Push | `18` | ★ Incline Press · Optional Sprints (`W2–W5`) |
| **Tue** | Pull | `19` | ★ Wide T-Bar Row |
| **Wed** | Legs A | `18` | ★ Hack / Pendulum · Plyo Primer + Post-Leg Flush |
| **Thu** | Rest / Recovery | — | Zone 2 Aerobic #1 |
| **Fri** | Upper | `24` | ★ Flat Press · Arm Superset |
| **Sat** | Legs B | `20` | ★ Smith Machine RDL · Post-Leg Flush |
| **Sun** | Rest / Recovery | — | Zone 2 Aerobic #2 |

---

## Data Privacy & Backup

- **100% Local-First:** Zero analytics, zero tracking, zero ads.
- **Local JSON & CSV Export:** Full database JSON backup/restore (backward-compatible with legacy `martin_*` backups) plus flat CSV set export from **Settings → Data & Backups**.
- **Optional Google Drive Cloud Sync (`appDataFolder`):** Uses Play Services `AuthorizationClient` (`https://www.googleapis.com/auth/drive.appdata`, zero OAuth tokens persisted on disk) and a lightweight OkHttp Drive REST v3 client. Supports 1-tap **Back Up Now**, automatic pruning beyond the newest 7 snapshots, transactional **Restore** picker, and daily Wi-Fi **Auto-Backup**.
- **In-App Updater:** Built-in GitHub Releases update checker with Wi-Fi auto-update support (`Settings → App Updates & About`).

---

## Tech Stack & Architecture

| Layer | Implementation |
| --- | --- |
| **UI & Design System** | Kotlin, Jetpack Compose (BOM `2025.05.00`), vendored ColorOS 17 **Iris UI** modules (`iris/*`), OPPO Sans 4.0 |
| **Architecture** | MVVM + unidirectional `StateFlow`, Hilt (`2.52`) + KSP, pure Kotlin domain calculators (`119` JUnit tests) |
| **Persistence** | Room (`2.6.1`, schema `v7`, explicit non-destructive migrations), Jetpack DataStore (`1.1.1`) |
| **System & Background** | Jetpack Glance (`1.1.1`), WorkManager (`2.10.0`), `AlarmManager`, Android 16 Promoted Ongoing FGS |
| **Networking & Media** | OkHttp (`4.12.0`), Kotlinx Serialization (`1.7.3`), Coil (`2.7.0`), Play Services Auth (`21.5.0`) |

---

## Install & Build Guide

### 1. Quick Install (Android 8.0+)
1. Download `app-release.apk` from the [Latest Release](https://github.com/martin233/martin2.0/releases/latest).
2. Enable **Install unknown apps** for your browser/file manager and install.
   - *Upgrading from Martin 2.0?* Installs cleanly **in place** — `applicationId` (`com.martin.fitness`), Room `v7`, preferences, and backups remain 100% compatible.

### 2. Build from Source
See [docs/DEVELOPMENT.md](docs/DEVELOPMENT.md) for full developer notes.

**Prerequisites:**
- **JDK 21** (Gradle `8.11.1`)
- **Android SDK** (`compileSdk 36`, `targetSdk 36`, `minSdk 26`)

```bash
git clone https://github.com/martin233/martin2.0.git
cd martin2.0
```

Create `local.properties` at the repository root (git-ignored):
```properties
# Example (Windows)
sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk
```

Optional release signing: place a git-ignored `keystore.properties` at the repo root (`storeFile`, `storePassword`, `keyAlias`, `keyPassword`). Without it, Gradle falls back to the local debug keystore.

```bash
# Run unit tests + lint + debug APK (use .\gradlew.bat on Windows PowerShell)
./gradlew testDebugUnitTest lintDebug :app:assembleDebug --no-daemon

# Build R8-minified, resource-shrunk release APK
./gradlew :app:assembleRelease --no-daemon
```

### 3. Push via ADB
```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.martin.fitness/.MainActivity
```
On Windows PowerShell, you can also run `.\scripts\push-to-phone.ps1` (pass `-CleanInstall` if switching between signing keystores).

### ColorOS / Android 15–17 Setup Tips
1. **Live Pill & Lockscreen Timer:** Allow **Notifications** and enable **Promoted Live Updates** in **Settings → Live Alerts & Notifications** (verify live with `Test Live Pill (15s)`).
2. **Background Reliability:** In Android **App Info → Battery usage**, allow background activity so rest timers, inactivity reminders, and supplement alarms fire reliably with the screen locked.
3. **Private Repo Updates (Optional):** In **Settings → App Updates & About**, you can supply a fine-grained GitHub token (`Contents: Read-only`) if checking against a private mirror.

---

## Attribution

- **Typography:** OPPO Sans
- **Exercise Catalog & Pose Illustrations:** [RepDB](https://repdb.co)
