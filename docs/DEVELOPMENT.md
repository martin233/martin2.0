# Martin 2.0 — Development & Architecture Guide

This guide is designed so you (or a coding agent) can clone `martin233/martin2.0` on a **second PC** (Linux, macOS, or Windows), build and test within minutes, and immediately understand every layer of the codebase.

---

## 1. Second-PC Setup Checklist

### Prerequisites
- **Git** (`git --version`)
- **JDK 17 or 21** (Eclipse Temurin 17/21 recommended; `JAVA_HOME` pointing to JDK 17 or 21).
  - *Warning:* Gradle `8.10.2` does **not** support JDK 24/25 (for example, newer Android Studio bundled JBRs will fail with `What went wrong: 25.0.3`). If needed, override `JAVA_HOME` per shell:
    - **Windows PowerShell:** `$env:JAVA_HOME = 'C:\path\to\jdk-17-or-21'`
    - **Linux / macOS:** `export JAVA_HOME=/path/to/jdk-17-or-21`
- **Android SDK** (`platforms;android-35`, `build-tools;34.0.0`, `platform-tools`)
  - Installed automatically by Gradle / **Android Studio**, or headlessly via `sdkmanager`.
- **Optional:** GitHub CLI (`gh`) authenticated with `gh auth login` for publishing releases.

### Clone & Configure
```bash
git clone https://github.com/martin233/martin2.0.git
cd martin2.0
```

Create `local.properties` at the repo root (git-ignored, machine-specific):
- **Linux:** `sdk.dir=/home/<user>/Android/Sdk`
- **macOS:** `sdk.dir=/Users/<user>/Library/Android/sdk`
- **Windows:** `sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk`

### Verify Build & Unit Tests Headlessly
```bash
# Run all 14 JVM unit tests (no device or emulator required)
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug

# Build R8-minified, resource-shrunk release APK (signed with debug keystore for sideloading)
./gradlew assembleRelease
```
On Windows PowerShell, replace `./gradlew` with `.\gradlew.bat`.

### Push & Launch via ADB (USB Debugging)
On Windows, `adb.exe` is typically located at `%LOCALAPPDATA%\Android\Sdk\platform-tools\adb.exe`.
```bash
adb devices -l
adb install -r app/build/outputs/apk/debug/app-debug.apk
adb shell am start -n com.martin.fitness/.MainActivity
```
- If `adb devices -l` shows `unauthorized`, unlock the phone and tap **Allow** on the **Allow USB debugging?** prompt.
- **Signing key mismatch across PCs (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`):** `app/build.gradle.kts` currently signs both `debug` and `release` builds with the machine-local `~/.android/debug.keystore`. Installing or auto-updating an APK built on a different PC will fail unless both PCs share the same keystore. To switch signing keys without losing workout history: export a JSON backup in **Plan & Cues → Export Backup**, run `adb uninstall com.martin.fitness`, install the new APK, and import your backup.

---

## 2. Pinned Tech Stack & Build Matrix

| Component | Version |
| --- | --- |
| Gradle Wrapper | `8.10.2` (`gradle/wrapper/` committed) |
| Android Gradle Plugin (AGP) | `8.7.3` |
| Kotlin + Compose Compiler + Serialization | `2.0.21` |
| KSP (Room + Hilt annotation processing) | `2.0.21-1.0.28` (`ksp.useKSP2=false`) |
| `minSdk` / `compileSdk` / `targetSdk` | `26` / `35` / `35` |
| Compose BOM | `2024.12.01` (`material3`, `material-icons-extended`) |
| Haze Glass Blur | `dev.chrisbanes.haze:haze:1.5.1` + `haze-materials:1.5.1` |
| Room Database | `2.6.1` |
| Hilt DI | `2.52` + `hilt-navigation-compose:1.2.0` |
| Jetpack DataStore (Preferences) | `1.1.1` |
| Splash Screen | `androidx.core:core-splashscreen:1.0.1` |
| Kotlinx Serialization JSON | `1.7.3` |

`app/build.gradle.kts` automatically extracts `GITHUB_REPO_OWNER` and `GITHUB_REPO_NAME` from `git remote get-url origin` (falling back to `martin233` / `martin2.0`) and exposes them on `BuildConfig`.

---

## 3. Codebase Map (`app/src/main/java/com/martin/fitness/`)

```text
com.martin.fitness
├── MainActivity.kt                  # Edge-to-edge, installSplashScreen(), Android 13+ POST_NOTIFICATIONS, timer clock sync
├── MartinApplication.kt             # @HiltAndroidApp entrypoint
├── di/
│   └── AppModule.kt                 # Hilt singletons: Room DB, Repository, ThemePreferences, BackupManager, RestTimerController, AppUpdater
├── domain/
│   ├── DomainModels.kt              # MuscleGroup (15 muscles w/ Min/Max), CardioSessionType, LandingSymmetry, TendonStatus, HistoricalSetPoint
│   ├── TrainingCalculators.kt       # Pure Kotlin: -15% back-off (2.5 kg), Epley 1RM, isNewPr, skip-proof weight deltas, 15-muscle audit, plyo contacts, W1-W7 wave
│   └── DefaultProgramSeed.kt        # Pre-seeded 7-day / 99-set zero-barbell split, 5 ★ anchors, 8 [Partials W5–6], setup cues & swap alternatives
├── data/
│   ├── local/
│   │   ├── Entities.kt              # 6 Room tables (mesocycles, exercise_plans, workout_set_logs, cardio_plyo_logs, body_recovery_logs, post_leg_flush_logs)
│   │   ├── Converters.kt            # Enum Room TypeConverters
│   │   ├── Daos.kt                  # Reactive Flow DAOs + snapshot/reset/cross-mesocycle history queries
│   │   └── MartinDatabase.kt        # RoomDatabase v1
│   ├── repository/
│   │   └── FitnessRepository.kt     # Single source of truth, Mutex-guarded first-launch seeding, atomic resets
│   ├── backup/
│   │   ├── BackupModels.kt          # @Serializable MartinBackupSnapshot DTO
│   │   └── BackupManager.kt         # SAF JSON Export / transactional Import (excludes GitHub PAT for security)
│   └── update/
│       ├── UpdatePreferences.kt     # DataStore for optional GitHub Read-Only PAT + 12h silent check timestamp
│       ├── GitHubReleaseModels.kt   # @Serializable GitHubReleaseDto/AssetDto, DownloadState, GitHubReleaseParser
│       ├── VersionComparator.kt     # Pure SemVer comparator (strips leading 'v', handles 2 vs 3 segments & numeric ordering)
│       ├── AppUpdater.kt            # HttpURLConnection client, private/public asset download w/ cross-host S3 Auth stripping
│       └── ApkInstaller.kt          # Android 15 FileProvider URI + ACTION_MANAGE_UNKNOWN_APP_SOURCES permission handoff
└── ui/
    ├── MainViewModel.kt             # Seeds DB, observes theme/week, runs 12h-throttled silent update check
    ├── MartinApp.kt                 # 4-tab NavHost; ColorOS compact frosted top utility bar vs untouched M3/Stealth TopAppBar
    ├── theme/
    │   ├── ThemePreferences.kt      # DataStore: UiStyle, DarkMode, amoledBlack, keepScreenAwake
    │   ├── AppStyleTokens.kt        # LocalAppStyle, LocalSemanticColors (locked hues), LocalIsDarkTheme, LocalHazeState
    │   ├── Theme.kt                 # ColorOS neutral #F6F6F6/#FFFFFF & #0A0B0E/#191B1F, Material You dynamic API 31+, Stealth Gym, AMOLED override
    │   ├── ColorOsEffects.kt        # colorOsElasticPress, ColorOsAdaptiveSwitch, ColorOsAdaptiveSetCheck, ColorOsBorderlessNumberField, ColorOsCircularIconButton
    │   └── Type.kt                  # Typography scale with tabular numerals (`tnum`)
    ├── timer/
    │   ├── RestTimerController.kt   # Drift-free SystemClock.elapsedRealtime() end-timestamp countdown + haptic vibration
    │   └── RestTimerService.kt      # specialUse Foreground Service w/ NotificationCompat chronometer (+15s / Skip actions)
    ├── components/
    │   ├── StyledComponents.kt      # MartinCard, SemanticBadge, WeekWaveBanner, WeekPickerBottomSheet, AdaptiveBottomBar (native ColorOS dock)
    │   ├── ReleaseNotesMarkdown.kt  # Lightweight Markdown -> AnnotatedString renderer for GitHub Release notes
    │   └── UpdateModalSheet.kt      # Themed Update Available modal w/ formatted changelog, progress bar & install handoff
    └── screens/
        ├── today/                   # TodayViewModel + TodayScreen (single merged header, borderless inputs, focused steppers, History sheet, PR pills, Live Alert timer)
        ├── cardio/                  # CardioPlyoViewModel + CardioPlyoScreen (Sprints, Wed Plyo w/ ta-dam STOP banner, Thu/Sun Zone 2)
        ├── prs/                     # PrsVolumeViewModel + PrsVolumeScreen (5-Anchor Canvas chart, 15-Muscle bars, 12-week skip-proof body log)
        └── plan/                    # PlanCuesViewModel + PlanCuesScreen (Appearance, App Updates, Mesocycle/Backup, Setup Cues & Exercise Editor)
```

### Persistence, Schema & Backup Notes
- **Room Schema (`MartinDatabase`):** Currently `version = 1` with `exportSchema = false` and no destructive fallback. Before modifying any `@Entity` table, increment `version`, add an explicit Room `Migration`, and evaluate whether `MartinBackupSnapshot.schemaVersion` needs a corresponding migration path.
- **Backup & Restore (`BackupManager`):** `exportToUri` serializes all 6 Room tables + `ThemeSettings` (intentionally excluding the GitHub PAT). `importFromUri` performs a **full transactional destructive replace** (`deleteAll()` then `insertAll()` across all 6 tables) and overwrites `ThemeSettings`.

---

## 4. Unit Test Suite (`app/src/test/java/com/martin/fitness/`)

All tests run on the pure JVM (no emulator needed):
- `TrainingCalculatorsTest.kt` (8 tests): `-15%` nearest-`2.5 kg` back-off, Epley 1RM (`reps == 1` edge case), skip-proof weight deltas, plyo contact thresholds & W5–W6 partials window, drift-free `RestTimerClockMath` + chronometer wall-clock conversion, quick-steppers, `isNewPr` (first-time baselines, ties, rep-PRs), and `AppStyleTokens` preset isolation.
- `DefaultProgramSeedAuditTest.kt` (1 test): verifies exactly `99` weekly sets, exact daily totals (`18/19/18/0/24/20/0`), all `15` muscles `OPTIMAL`, `5` ★ anchors, and `8` partials isolations.
- `BackupSerializationTest.kt` (1 test): JSON round-trip of `MartinBackupSnapshot` across all 6 Room entities + `ThemeSettings`.
- `VersionComparatorTest.kt` (4 tests): SemVer edge cases, GitHub Release JSON parsing (with/without `.apk`), and Markdown release-notes rendering.

---

## 5. Publishing a New Release (Triggers In-App Auto-Updater)

1. Bump `versionCode` (+1) and `versionName` (e.g. `"1.2.0"`) in `app/build.gradle.kts`.
2. Add release notes under the new version in `CHANGELOG.md`.
3. Verify tests and build the minified release APK:
   ```bash
   ./gradlew testDebugUnitTest assembleRelease
   ```
4. Review staged changes, commit, tag, and push (avoid `git add -A` if you have untracked scratch files or local keystores in the workspace):
   ```bash
   git status
   git add app/build.gradle.kts CHANGELOG.md <other changed files>
   git commit -m "Release v1.2.0: <summary>"
   git tag -a v1.2.0 -m "Martin 2.0 v1.2.0"
   git push origin main --tags
   ```
5. Publish the GitHub Release with `app-release.apk` attached:
   ```bash
   gh release create v1.2.0 app/build/outputs/apk/release/app-release.apk \
     --title "Martin 2.0 v1.2.0" \
     --notes "Your Markdown release notes here"
   ```
   - `AppUpdater` queries GitHub's `/releases/latest` endpoint (so **drafts** and **pre-releases** are ignored), compares `tag_name` numerically against `BuildConfig.VERSION_NAME`, and downloads the first `.apk` asset.
   - Make sure `app-release.apk` is signed with the **same keystore** as the APK installed on your phone, or Android's package installer will reject the in-place update with a signature conflict.
