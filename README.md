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
- **Quick-Steppers & Fill Last Week:** Compact `-2.5 / +2.5 kg` and `-1 / +1 rep` thumb steppers paired with direct decimal/numeric fields, previous week ghost values (`Last: 100×6`), and 1-tap **Fill Last Week** per exercise.
- **Interactive Exercise History & Live `PR` Badges:** Tap any exercise title for a `ModalBottomSheet` showing all past sessions across mesocycles, Best All-Time Set, and a Compose `Canvas` 1RM trend sparkline; completed sets that beat previous best Epley 1RM automatically earn a gold **`PR`** pill.
- **Drift-Free Foreground Service Rest Timer:** Backed by a monotonic `SystemClock.elapsedRealtime()` end-timestamp and `RestTimerService` (`specialUse` foreground service) posting an ongoing `NotificationCompat` countdown chronometer on the lock screen and ColorOS status bar / Live Alerts with **`+15s`** and **`Skip`** actions, automatic teardown, and haptic vibration at `0:00`.
- **Keep Screen Awake:** Optional DataStore toggle applying `FLAG_KEEP_SCREEN_ON` strictly while viewing `Today`.

### Conditioning, Plyometrics & Analytics
- **Cardio & Plyo (`Single Source of Truth`):** Pre-scheduled Mon Sprints, Thu/Sun Zone 2 (duration, avg HR, watts/resistance, strict nasal toggle, leg fatigue `1–5`), and Wed Block A Plyo Primer with live foot-contact warnings (`>20` amber / `>25` red), tendon status, and **Landing Symmetry** (`Crisp BUM`, `Slight Drift`, **`ta-dam STOP`** triggering a prominent red termination banner + haptic alert).
- **PRs & Volume:** 5-Anchor Epley 1RM Dashboard with custom Compose `Canvas` multi-line chart (Baseline, Peak, Gain kg & %), **15-Muscle Weekly Set Audit** (`Low / Optimal / High` bars), and **12-Week Body & Recovery Log** with skip-proof weekly & cumulative weight deltas + auto-summed weekly Zone 2 minutes.
- **Offline JSON Backup & In-App Updates:** Storage Access Framework (`CreateDocument` / `OpenDocument`) transactional JSON export/import plus a built-in **GitHub Releases Auto-Updater** (supports public repos and private repos via optional Fine-Grained Read-Only PAT, live APK download progress, and Android 15 `FileProvider` install handoff).

---

## Live-Switchable UI Presets

Switch live from the top bar palette button or **Plan & Cues → Appearance** (persisted via DataStore):

| Preset | Aesthetic & Geometry |
| --- | --- |
| **ColorOS Fluid** *(default)* | **Native OPPO ColorOS System-App Aesthetic** — Neutral `#F6F6F6` light canvas with pure borderless `#FFFFFF` `22.dp` cards & `#F2F2F4` pill inputs (`#0A0B0E` / `#191B1F` dark, `#000000` / `#121214` AMOLED), Haze `1.5.1` progressive blur, wide `16.dp`-margin floating dock (`62.dp` height, filled active vs hollow outlined inactive icons, zero blue selection bubble), single merged `32.sp` header with compact `42.dp` circular top-right buttons & modal Week Picker, elastic luminous press physics, and Live Alert dark glossy rest timer capsule. |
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
