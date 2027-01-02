# Changelog

All notable changes to **Heracles** (formerly **Martin 2.0**, `com.martin.fitness`) are documented in this file.
The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [2.0.2] - 2027-01-02

### UI & ColorOS 17 Glass
- **Full-Pill Translucent `IrisRestTimerPill`:** Replaced the separate slim bottom progress track with a draw-phase-only horizontal translucent 3-phase liquid fill (`Iris Blue` → `Amber` → `Emerald`) plus a `1.5.dp` leading-edge sheen inside a slimmer, symmetrically centered capsule with clean `12.dp` spacing between the countdown and `−15s` / pause / `+15s` / `×` controls.
- **Scoped Live Backdrop Blur & Edge `ProgressiveBlur`:** Added a dedicated `focusedBackdrop` inside Focused Mode with full-bleed scroll-under beneath live `.glass()` top/bottom chrome, added GPU `ColorMatrixColorFilter` vibrancy saturation (`1.20f–1.22f`) and `24.dp–26.dp` Gaussian blur in `iris-effects`, and upgraded `Scaffold` top/bottom edges to bidirectional `ProgressiveBlur`.
- **Light / Dark / AMOLED Parity & Ergonomics:** Restored border-only translucent Light Mode frosted glass (zero drop shadows), improved Light Mode secondary text and amber-badge contrast, standardized single-line auto-fitting Today exercise rows, unified `RoundedCornerShape(12.dp)` checkmarks and vertical set-table column rails, tightened `+ Warm-up` to Set Card spacing, and fixed `360dp` / `fontScale` / IME overlap issues with `FlowRow` and clean bottom-sheet inset ordering.

### Lifting Loop & Math
- **Input Integrity & Atomic Set Check-Off:** Keyed Focused Mode and body-recovery inputs strictly by row key with `!isFocused`-only Room sync so fast typing and decimals are never eaten; decoupled field-only writes (`isCompleted: Boolean? = null`) via `SetLogUpsertPolicy.merge(...)` and suppressed trailing post-check focus-loss flushes so checked-off sets never intermittently revert to gray `false`.
- **Domain Safety & Accuracy:** Added empty/zero-rep check-off rejection, preserved completed sets during back-off fills, wired custom `weightStepKg`, surfaced inline prior-session warm-up history, and clamped floating-point edge cases across Epley 1RM / progression calculators.

### 120Hz Performance
- **Recomposition Isolation & Stable Core Tokens:** Annotated `IrisColors` with `@Immutable` and structural `equals`/`hashCode`, isolated 1-second workout clocks and rest timer state inside leaf composables (outside `backdropSource`), migrated charts and sparklines to `Modifier.drawWithCache`, converted `SmartSwapSheet` to `LazyColumn`, added `HorizontalPager` keys / `LazyColumn` `contentType`, and removed dead legacy composables.

### Reliability, Cloud & Privacy
- **Google Drive Live Online Backup Status Sync:** Added `syncMutex`-guarded `refreshRemoteBackupStatus()` querying `appDataFolder` (`orderBy=modifiedTime desc`) after Connect/Reconnect, on Settings open, and after list/restore—displaying `"Checking Drive..."` while checking, backfilling the newest cloud snapshot's `modifiedTime` even on a fresh install, showing `"No backup yet"` only when verified empty, showing `"Drive status unavailable"` if unverified offline, and preserving cached timestamps across transient errors.
- **Process-Death / Doze Rest Timer & Zero Pocket IPC:** Persisted active/paused rest snapshots in DataStore with mutation-guarded rehydration, added an internal `RestTimerAlarmReceiver` Doze wakeup (never calling `startForegroundService()` from background), gated `ProgressStyle` repushes on `isScreenInteractive()` with instant `ACTION_SCREEN_ON` snap/resume, bounded `workoutProgressBadgeCache` to 4 LRU entries, and preserved `focusedExerciseIndex` / `activeSetNumber` / `manualDayOverride` across process death.
- **Bluetooth-Safe Alerts, Restore Hygiene & Midnight Widget Sync:** Switched rest completion alerts to silent `CATEGORY_STATUS` + single `VibrationAttributes.USAGE_ALARM` vibration, enforced a 10 MB backup stream cap and single-active-mesocycle validation, serialized local restores with `DriveBackupManager.syncMutex`, added shared post-restore cleanup, and refreshed Glance widgets on `DATE_CHANGED` / `TIMEZONE_CHANGED` / `TIME_SET` / `BOOT_COMPLETED`.
- **Privacy, Self-Updater & Security Hardening:** Added `VISIBILITY_PRIVATE` + redacted `publicVersion` lockscreen privacy for supplement reminders, switched `enqueueOneTapInstall` to `ExistingWorkPolicy.KEEP`, made OkHttp APK downloads cooperatively cancellable while honoring `silentInstallEnabled`, always posted the tap-to-finish notification on `STATUS_PENDING_USER_ACTION`, cleaned stale cached APKs on boot, surfaced offline update errors outside Settings, added `data_extraction_rules.xml` / `backup_rules.xml` (excluding DataStore secrets and Room DB/WAL), removed `.fallbackToDestructiveMigration()` and unused `FileProvider`, and added explicit `CoroutineWorker` R8 keep rules.
- **Release Metadata:** Bumped to `versionCode = 41` and `versionName = "2.0.2"` (zero Room schema changes — Room `v7`; `142` unit tests passing).

## [2.0.1] - 2027-01-02

### Added & Upgraded (Dynamic 3-Phase Rest Timer Icon — Zero Room Schema Changes)
- **3-Phase Rest Timer Color Policy & Exact Boundary Scheduling (`LiveNotificationContentCalculator`, `RestTimerController`, `RestTimerService`):**
  - Shifted rest countdown visuals dynamically across 3 phases: **Iris Blue (`#1A8CFF`)** for `> 30s` (or `> 50%` on short rests), **Amber (`#FF9F0A`)** for `≤ 30s` and `> 10s`, and **Emerald (`#30D158`)** for `≤ 10s` (plus Slate `#8E8E93` when paused).
  - Replaced periodic notification bar polling with exact phase-boundary repushes at the Amber and Emerald transitions (rescheduled cleanly on `start`, `resume`, and `-15s` / `+15s` adjustments), keeping native chronometer ticking completely smooth.
- **Fluid Cloud / Promoted Notification Styling (`LiveNotificationTemplateBuilder`):**
  - Applied `.setColor(phaseColor)` with explicit `.setColorized(false)`, preserved monochrome white `setSmallIcon(R.drawable.ic_stat_timer)` for strict `FLAG_PROMOTED_ONGOING` compliance, tinted the API 36+ `ProgressStyle` segment, and added cached full-color circular timer icon bitmaps for `setLargeIcon(...)` and `ProgressStyle.setProgressTrackerIcon(...)`.
- **In-App `IrisRestTimerPill` Parity (`FloatingRestTimer`):**
  - Mirrored the exact 3-phase color transitions with smooth `animateColorAsState`, circular tinted timer badge, pause/play button accent, and bottom `IrisProgressBar` tinting.
- Expanded `LiveNotificationContentCalculatorTest` (`120` unit tests total) and bumped version metadata to `versionCode = 40` and `versionName = "2.0.1"`.

## [2.0.0] - 2027-01-02 — Heracles

### Major Rebrand & Cloud / System Upgrades (Zero Room Schema Changes — Room `v7`)
- **Heracles Rebrand, Adaptive Launcher Icon & Synced Splash Screen (`strings.xml`, `themes.xml`, `mipmap-*`, `ic_launcher_monochrome.xml`):**
  - Rebranded **Martin 2.0 → Heracles** across launcher label, Settings, notifications, updater dialogs, and backup filenames (`heracles_backup_*`, `heracles_sets_*`) while preserving `com.martin.fitness`, Room `v7`, DataStore keys, notification channels, and legacy `martin_*` JSON backup import compatibility for a seamless in-place upgrade.
  - Shipped a full-bleed matte dark-graphite & electric-blue Heracles bust adaptive icon (`ic_launcher`, `ic_launcher_round`, Android 13+ monochrome layer) framed cleanly inside the 66dp safe zone with a matching `#16191E` Android 12+ splash background.
- **Private Google Drive `appDataFolder` Backup & Restore (`data/backup/drive/`, `BackupManager`, `SettingsScreen`, `SettingsViewModel`):**
  - Added optional Google Drive cloud backup via Play Services `AuthorizationClient` (`https://www.googleapis.com/auth/drive.appdata`, zero OAuth tokens persisted) and a lightweight OkHttp Drive REST v3 client.
  - Supports 1-tap **Back Up Now**, automatic retention pruning beyond the newest 7 snapshots, a ColorOS 17 **Restore** snapshot picker sheet with pre-import transactional JSON validation, **Auto-Backup on Wi-Fi** (daily `WorkManager` job when on unmetered network and battery not low), clean **Disconnect** (`revokeAccess`), and a clean two-row connected header so email and timestamps never wrap awkwardly.
- **ColorOS 17 Translucent Glass Multi-Widget (`MartinGlanceWidget`, `WidgetSnapshotBuilder`, `widget_bg_*.xml`):**
  - Upgraded the home-screen Jetpack Glance (`1.1.1`) widget into a translucent ColorOS 17 glass Segmented-Tab multi-widget (**Workout | Supps**) with per-instance tab state, XML hairline borders across Light/Dark/AMOLED, responsive `2×2` / `4×2` / `4×3+` layouts, untaken-first interactive supplement check-offs, unique exercise Focused-Mode deep links, and debounced live refresh hooks.
- **Android 16/17 & ColorOS 17 Fluid Cloud Live Pill Overhaul (`LiveNotificationTemplateBuilder`, `LivePillActionReceiver`, `RestTimerService`, `LiveNotificationContentCalculator`):**
  - Extracted a tiered notification template builder with promotable redacted `setPublicVersion(...)` lockscreen privacy, replaced trampoline service actions with an internal background-safe `LivePillActionReceiver`, streamlined Active Workout actions to `[Start Rest, Open]`, replaced 1s foreground polling with 5s coarse `ProgressStyle` sync alongside native chronometer ticking, and added 250ms-delayed `FLAG_PROMOTED_ONGOING` telemetry in `Test Live Pill (15s)`.
- **RepDB Free, Iris Smart Swap, Focused Mode & Pre-Release Polish (`TrainingCalculators`, `FocusedExerciseOverlay`, `ExerciseDetailSheet`, `SmartSwapSheet`, `PlanCuesScreen`, `TodayScreen`):**
  - Centralized `TrainingCalculators.cleanExerciseDisplayName()` across every screen, sheet, notification, and widget (eliminating raw `(Alt: DB RDL)` leaks), removed the redundant legacy swap section from `ExerciseToolsBottomSheet`, fixed fractional `1.25 kg` stepper formatting (`±1.25` instead of `±1.3`), restored the `Full History` drag handle, fixed the `Plan & Schedule` `All (35)` exercise count, and ensured `imePadding()` + Light/Dark/AMOLED contrast parity across all input sheets and RepDB `start ↔ peak` previews.
- Added `GoogleDriveBackupTest`, `WidgetSnapshotBuilderTest`, and `ReleaseSafetyEdgeCaseTest` (`119` unit tests total), and bumped version metadata to `versionCode = 39` and `versionName = "2.0.0"`.

## [1.11.1] - 2027-01-01

### Fixed & Polished (UI Bug Sweep & ColorOS 17 `iris/` Audit — Zero Room Schema Changes)
- **Unified Rest Timer Pill & Scroll Clearance (`FloatingRestTimer`, `FocusedExerciseOverlay`, `StyledComponents`):**
  - Consolidated global and Focused Mode active/done rest timers into a single shared `IrisRestTimerPill` glass capsule with consistent `×` dismiss and an `IrisProgressBar` inset cleanly inside the pill's rounded bottom edge.
  - Added smoothly animated bottom `contentPadding` clearance (`extraTimerBottom`) across `Today`, `Cardio`, `PRs`, and `Plan` plus dynamic bottom clearance in Focused Mode so bottom cards always scroll cleanly above the timer.
- **Focused Mode Polish (`FocusedExerciseOverlay`, `ProgressPrimitives`):**
  - Clamped top horizontal exercise strip auto-scroll to `scrollOffset <= 0` so active exercise chips never clip off the left edge.
  - Refined `• X/Y done >` pill padding and chevron contrast (`15.dp`, full alpha) and standardized completed set checkmarks to rounded-square squircles (`10.dp`) matching `IrisSetCheckButton`.
- **Supplements, Cardio & Session Wrap-Up (`SupplementsScreen`, `CardioPlyoScreen`, `Slider`, `TodayScreen`, `AdaptiveControls`):**
  - Replaced the custom supplement check circle with native `IrisCheckbox` and enforced uniform `TextDecoration.LineThrough` + dimmed alpha across all taken supplements.
  - Wrapped `Cardio & Plyo` Sprints, Plyos, and Zone 2 icons in tinted rounded-square `CardioIconTile`s and replaced the 5 floating `Leg Fatigue` pills with a stepped ColorOS `IrisSlider` (`1..5`, haptic ticks, dimmed unset track, `"Clear"` pill, release-only DB commit, and vertical-scroll cancellation guard).
  - Equalized `SessionWrapUpSheet` `Working Tonnage` & `Sets Completed` card widths/heights (`IntrinsicSize.Min` + 1-line captions), matched the center duration input to capsule `pillShape`, and updated the green trophy badge to a `12.dp` rounded square.
- **Smart Swap, Exercise Detail, Today & Settings (`SmartSwapSheet`, `ExerciseDetailSheet`, `DefaultProgramSeed`, `TodayViewModel`, `WorkoutOverviewComponents`, `SettingsScreen`):**
  - Removed the leading `⇄` icon on Smart Swap rows, shortened Exercise Detail muscle legends to `Upper/Mid Back, Lats`, removed `(Alt: DB RDL)` from `Smith Machine RDL` (zero Room migration), kept `★` anchor badges consistently amber in-progress, and shortened the `Live Pill` subtitle to `"System status"`.
- Bumped version metadata to `versionCode = 38` and `versionName = "1.11.1"`.

## [1.11] - 2027-01-01

### Added & Upgraded (RepDB Catalog, Iris Smart Swap & Exercise Detail — Zero Room Schema Changes)
- **Offline RepDB Free Exercise Catalog (`assets/exercises_catalog.json`, `scripts/build_exercise_catalog.py`, `ExerciseCatalogRepository`):**
  - Bundled 712 normalized exercises (708 RepDB Free + 4 Martin 2.0 split-parity entries, ~115.5 KB compressed) with 100% split-seed parity, biomechanical prime-mover mapping across all 15 `MuscleGroup`s, lazy `Dispatchers.IO` loading, and zero-Regex precomputed instant search.
  - Updated the **15-Muscle Weekly Set Audit** (`PrsVolumeViewModel`) to attribute swapped working sets to the swapped catalog exercise's primary muscle by `(dayOfWeek, exercisePlanId)` while preserving canonical `5-Anchor Epley 1RM` tracking.
- **Iris UI-First Smart Swap (`SmartSwapSheet`, `SmartSwapRanker`, `IrisTagPill`):**
  - Replaced basic swap input with a hoisted ColorOS 17 **Smart Swap** sheet featuring native `IrisSearchBar`, `IrisChipRow` equipment filters (`All`, `Machine`, `Smith`, `Cable`, `Dumbbell`, `Barbell`, `BW`), ranked **Best Matches** (movement pattern + equipment affinity + curated alternatives), AMOLED-clean `IrisTagPill` rows, custom fallback, 1-tap `Revert`, and per-row `ⓘ` inspection that preserves search & filter state on return.
- **Exercise Detail ("How-To") Previews (`ExerciseDetailSheet`, `DualMuscleSilhouette`, Coil 64 MB disk cache):**
  - Added a hoisted **Exercise Detail** sheet with a clipped `16.dp`-rounded `start ↔ peak` animated pose preview (1100 ms GPU-only crossfade starting only once both poses load, lifecycle-aware auto-pause, tap-to-pause pill inside the artwork frame, and `0.80×` AMOLED dimming), offline/loading fallback to a dual-layer primary + secondary anatomical SVG silhouette, step-by-step form cues, a pinned bottom **`Swap to <Exercise>`** CTA when opened from Smart Swap, and `"Exercise data by RepDB (repdb.co)"` attribution in `Settings → About`.
- **Focused Mode & Settings Polish (`FocusedExerciseOverlay`, `SettingsScreen`, `BottomSheet`, `Scaffold`):**
  - Uncapped top exercise chooser chip names so long exercise names render in full on one line with smooth auto-scroll; added a 1-tap circular `ⓘ` button directly beside `...` in the Focused Mode header, compacted the active workout header back button (`←`), and cleaned up `FocusedExerciseActionsSheet` drag-handle spacing and subtitles.
  - Merged `Auto-download updates on Wi-Fi` and `Silent install mode (Android 12+)` into a single **`Auto-Update on Wi-Fi`** toggle (`"Checks every 12h & installs when permitted"`) driving both preferences together, and fixed AMOLED `Settings` collapsed top-bar contrast.
- Added `ExerciseCatalogAndSwapTest` (98 unit tests total) and bumped version metadata to `versionCode = 37` and `versionName = "1.11"`.

## [1.10.6] - 2027-01-01

### Added & Polished (120Hz Iris Motion & Pre-Wave-2 Polish — Zero Room Schema Changes)
- **Iris 120Hz Motion Primitives (`iris-content/RollingText.kt`, `ProgressPrimitives.kt`, `AdaptiveControls.kt`):**
  - Added reusable `IrisRollingText` (`tnum` vertical slide + fade counter driven by `IrisEasing.Decelerate`) powering progress pills (`0/7 done`, `1/3`, `3/3 ✓`) and live Epley `1RM` readouts without horizontal jitter.
  - Added GPU-only `graphicsLayer` spring pop (`IrisTheme.motion.press`) on set checkmarks (`IrisSetCheckButton`) and completed exercise badges (`IrisProgressStatusBadge`), smooth `IrisTheme.motion.soft` row dimming, smooth `IrisTheme.motion.fade()` chip state transitions, and a smooth ColorOS 17 `pageSpec()` entrance on `FocusedExerciseOverlay`.
- **Targeted UI & Copy Polish (`TodayScreen`, `PrsVolumeScreen`, `AnchorProgressionCalculatorTest`):**
  - Smoothly faded the `Viewing <Day> · Reset to Today` override pill in the draw phase (`graphicsLayer`, `0..36.dp` scroll) alongside `LargeTitle` so it never sits half-submerged in the top scrim.
  - Updated `Bodyweight & Relative Strength` subtitle to `"1RM ÷ BW strength ratios on your 5 ★ anchors."` and added an explicit Pull anchor (`Wide T-Bar Row`, `202L`) unit test.
- Bumped version metadata to `versionCode = 36` and `versionName = "1.10.6"`.

## [1.10.5] - 2027-01-01

### Added & Polished (Iris UI-First Non-Linear Gym Flow — Zero Room Schema Changes)
- **Reusable 3-State Iris Progress Primitives (`iris-content/ProgressPrimitives.kt`):**
  - Added `IrisProgressState` (`NOT_STARTED`, `IN_PROGRESS`, `COMPLETED`), `IrisProgressStatusBadge`, `IrisProgressCounterPill`, and `IrisFloatingNextPill` with Light, Dark, and AMOLED Pure Black parity.
- **Non-Linear Workout Progress Clarity (`WorkoutOverviewComponents`, `FocusedExerciseOverlay`):**
  - **`Today` Overview Rows:** 3-state leading squircle badges (emerald `✓` completed, active accent ring in-progress, neutral/amber not started), matching trailing counter pills (`1/3`, `3/3 ✓`), and subtle `0.56f` text dimming on completed rows so remaining lifts immediately stand out.
  - **`Focused Mode` 3-State Strip & Jump Sheet:** Upgraded top exercise switcher pills with emerald `✓` (completed) and active accent dots (in progress); added a tappable `X/Y done` header pill opening a hoisted scrollable **`Remaining / Completed`** Iris Jump Sheet (`OverlayPortal`-safe) to hop directly to any lift.
  - **"Next Remaining" Smart Pill:** Surfaces a dismissible frosted-glass `"Next remaining: <Exercise> →"` pill above the floating rest timer right after completing a lift's final working set when other lifts remain.
- Bumped version metadata to `versionCode = 35` and `versionName = "1.10.5"`.

## [1.10.4] - 2027-01-01

### Changed (Zero Room Schema Changes)
- **Clean Competition Plate App Icon (`ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`):**
  - Removed the crossed barbells behind the matte gunmetal & brushed-silver Olympic 25 kg plate (`M`, `25 KG`, `2.0`, ColorOS Blue center collar ring) and gently scaled the plate (`1.10×`) inside the `66dp` adaptive safe zone across both standard and Android 13–16 monochrome layers.
- Bumped version metadata to `versionCode = 34` and `versionName = "1.10.4"`.

## [1.10.3] - 2027-01-01

### Fixed & Polished (Wave 2 — Zero Room Schema Changes)
- **5-Anchor Epley 1RM Dashboard (`AnchorProgressionCalculator`, `Daos`, `PrsVolumeViewModel`):**
  - Resolved anchor progression strictly by canonical anchor `exerciseId` so session-swapped anchors (e.g., `Hack / Pendulum` swapped to `Smith machine squat`) still plot under their canonical slot, while continuing to exclude warm-up sets (`isWarmup == true` / `setNumber <= 0`) and selecting the first completed working set per week. Added `AnchorProgressionCalculatorTest`.
- **`PRs & Volume` Row Typography (`PrsVolumeScreen`):**
  - Shortened anchor progression subtitles to compact tabular-numeral `"117.2 → 117.2 kg"` (`tnum`, `maxLines = 1`) so values never clip beside delta or relative-strength badges.
- **Top-Bar Scrim & Lowered Bottom Dock (`ProgressiveBlur`, `Scaffold`):**
  - Strengthened the top-bar dissolve scrim (`tintAlpha = 1.0f`, solid backing through `64%` + `18.dp` tail) so scrolled headers never bleed behind collapsed titles in Light, Dark, or AMOLED Pure Black.
  - Lowered the floating bottom tab bar (`16.dp` → `4.dp` above `navigationBarsPadding()`) so the dock and floating rest timer sit cleanly above Android's gesture bar.
- **`Mesocycle Week` Sheet, `Today` Overview & Copy Polish (`StyledComponents`, `WorkoutOverviewComponents`, `TrainingCalculators`, `DefaultProgramSeed`, `DomainModels`):**
  - Made `WeekPickerBottomSheet` vertically scrollable with `navigationBarsPadding()` + `28.dp` bottom padding so `Week 7 · Deload` never clips, and swept all remaining `"Block A"` copy to `"Plyo Primer"`.
  - Shortened the completed `Today` Hero CTA to `"18/18 · Review"` and allowed `maxLines = 2` on Warm-Up row subtitles across all 5 lifting days.
- Bumped version metadata to `versionCode = 33` and `versionName = "1.10.3"`.

## [1.10.2] - 2026-12-30

### Fixed (Zero Room Schema Changes)
- **Focused Mode `...` Overflow Menus & Crash Fix (`FocusedExerciseOverlay`, `TodayScreen`):**
  - Replaced all three inline `IrisPopupMenuBox` menus inside `FocusedExerciseOverlay` (which fell back to inline composition when `LocalOverlayHost` was `null` inside `OverlayPortal`, exploding the top bar `Row` and crashing inside `LazyColumn` due to nested infinite-height `.verticalScroll(...)`):
    - Top session `...` now opens the shared ColorOS 17 **`Workout Session`** bottom sheet.
    - Exercise `...` now opens a hoisted ColorOS 17 **`FocusedExerciseActionsSheet`** (`Form Cues & Notes`, `Plate Calculator`, `Swap Exercise`, `Full History`, `Fill Deload / Last Week`, `Reset Sets`) outside `OverlayPortal` with safe null/empty guards.
    - Bottom rest pill `...` now opens a hoisted **`FocusedRestPresetsSheet`** (`60s / 90s / 120s / 150s / 180s`), and `Reset Sets?` dialog is hoisted cleanly outside `OverlayPortal`.
- Bumped version metadata to `versionCode = 32` and `versionName = "1.10.2"`.

## [1.10.1] - 2026-12-30

### Added (Zero Room Schema Changes)
- **Day-Specific Pre-Workout Warm-Up Checklist (`DayWarmupProtocol`, `WarmupChecklistPreferences`, `WorkoutOverviewComponents`):**
  - Added a compact, collapsed-by-default **Warm-Up** row at the top of `Today`'s unified exercise card for all 5 lifting days (**Mon · Push**, **Tue · Pull**, **Wed · Legs A**, **Fri · Upper**, **Sat · Legs B**; hidden on Rest Days) with 4 tailored 3–5 minute mobility/activation drills per day.
  - Persists check-offs in DataStore scoped to `(mesocycle, week, day)` (auto-resets each week and on `Cancel & Clear Workout`), flipping the amber flame badge to an emerald `✓ Done` when complete.
- Added `DayWarmupProtocolTest` and bumped version metadata to `versionCode = 31` and `versionName = "1.10.1"`.

## [1.10.0] - 2026-12-30

### Added & Redesigned (Wave 1 — Pure ColorOS 17 / Iris UI & Two-Stage Today Flow, Zero Room Schema Changes)
- **Pure ColorOS 17 / Iris UI Architecture:**
  - Removed legacy `MATERIAL_YOU` and `STEALTH_GYM` theme styles, `Adaptive*` Material fallbacks, and dead conditional branches across all 6 screens, sheets, and dialogs so **ColorOS 17 / Iris UI** is the sole design system.
  - Preserved **System / Light / Dark / AMOLED Pure Black** appearance modes with safe DataStore preference fallback and backward-compatible JSON backup restore (`ignoreUnknownKeys = true`).
- **Two-Stage `Today` Workout Flow (`WorkoutOverviewComponents`, `FocusedExerciseOverlay`, `MuscleSilhouette`):**
  - **Stage 1 — Workout Overview:** Scannable hero summary card with session controls (`Start Workout` / `Resume` / `Finish` / completed banner) paired with a sculpted multi-path **Front & Back Anatomical Muscle Map** (`PathParser` + `drawWithCache` at 120Hz) and a unified exercise list card with an integrated `⚡ Plyo Primer` / `Optional Sprints` row.
  - **Stage 2 — Focused Single-Exercise Mode:** Full-screen ColorOS lifting overlay with top exercise switcher pills synced to a `HorizontalPager`, elevated active-set pill with quick weight/rep/RIR steppers, live Epley **`1RM`** (`Estimated1RmCalculator`, tabular numerals), inline prior-session history card, and a dedicated floating bottom rest controller.
- **ColorOS 17 Polish & Competition Plate Launcher Icon:**
  - Strengthened Light-mode `ProgressiveBlur` top scrim, polished `Today`, `Cardio`, `PRs`, `Plan`, `Settings`, and `Supplements` layouts/copy across Light, Dark, and AMOLED Pure Black (including singularized supplement dosage formatting and zero-truncation headers), and upgraded the adaptive + monochrome launcher icon to the matte gunmetal & brushed-silver **Competition Plate (`25 KG` / `M 2.0`)** design.
- Bumped version metadata to `versionCode = 30` and `versionName = "1.10.0"`.

## [1.9.6] - 2026-12-29

### Added & Polished (Wave 1 — ColorOS 17 Feel Lock-In, Zero Room Schema Changes)
- **Liquid Glass `IrisBottomNavPill` Continuous Touch-Scrubbing (`iris/iris-navigation/`):**
  - Replaced isolated tap/drag-commit handling with a unified container-level `awaitEachGesture` tracker and per-tab `Role.Tab` accessibility semantics.
  - Added instant touch-down lens lift (`1.0f → 1.07f`) with boosted specular rim brightness, smooth catch-up glide when scrubbing from an unselected tab, continuous horizontal tracking even if the thumb drifts vertically, `VelocityTracker`-driven liquid stretch (`+6%` `scaleX` / `-4%` `scaleY`), soft-capped `±4.dp` edge rubber-band overscroll on both the lens and outer floating dock, `IrisHaptic.Selection` ticks on tab crossings, and an under-damped snap (`dampingRatio = 0.64f`, `stiffness = 460f`) with single tab commit on release.
  - Executed all drag/scale/rim/overscroll transforms strictly in `graphicsLayer` and `drawWithContent` for zero drag-frame scaffold recompositions; added `BottomNavPillMathTest`.
- **Layered Frosted Glass `M` Adaptive App Icon (`ic_launcher_*.xml`, `themes.xml`):**
  - Redesigned the Android adaptive launcher icon (background, foreground, and Android 13–16 monochrome) into a ColorOS 17 obsidian + frosted-white & ColorOS Blue (`#0A84FF`) overlapping glass ribbon `M`, aligned with `#090C14` splash screen background.
- **Wave 1 UI & Copy Polish (`TodayScreen`, `PlanCuesScreen`, `CardioPlyoScreen`, `PrsVolumeScreen`, `SupplementsScreen`):**
  - `TodayScreen`: shortened completed workout banner subtitle to `"Tap to review"`, tightened Back-Off Target card to `"Back-Off Target: X\u00A0kg"` + `"Nearest 2.5 kg · Sets 2–3"`, and restyled `"Fill Sets"` into a compact translucent amber pill button with Iris `buttonRim`.
  - `PlanCuesScreen` / `PlanCuesViewModel`: stripped verbose parentheticals and deduplicated muscle groups on lifting day subtitles (`maxLines = 2`), and removed the redundant `"Rest Day · "` prefix from Rest Day subtitles.
  - `CardioPlyoScreen`: shortened `Monday · Sprints` subtitle to `"W2–W5 · Uphill or Spin Bike (full recovery)"`.
  - `PrsVolumeScreen` & `SupplementsScreen`: tightened row badge spacing and single-line overflow guards across Light, Dark, and AMOLED Pure Black modes.
- **Shared Keystore Signing & ADB Helper (`app/build.gradle.kts`, `scripts/push-to-phone.ps1`):**
  - Aligned `debug` signing with `keystore.properties` when present so local ADB test installs and GitHub Releases share the same signature, and added `-CleanInstall` guidance in `push-to-phone.ps1`.
- Bumped version metadata to `versionCode = 29` and `versionName = "1.9.6"`.

## [1.9.5] - 2026-12-29

### Polished & Aligned (True ColorOS 17 / Iris `0.1.2-alpha` Pass — Zero Room Schema Changes)
- **Native ColorOS 17 Segmented Controls (`IrisSegmentedTabs.kt`, `SettingsScreen.kt`):**
  - Replaced flat dark-gray Light-mode active pills with elevated crisp white pills (`colors.surface` + subtle elevation shadow & rim) on a soft recessed track in Light mode, and crisp elevated dark pills (`colors.surfaceElevated`) on `colors.field` in Dark/AMOLED mode across `Spin / Assault Bike`, `Box Jump / Depth → Box`, `Yesterday / Today`, `Planned / Completed`, and `System / Dark / Light`.
  - Replaced the 4 loose `20m / 30m / 45m / 60m` inactivity timeout chips in `SettingsScreen` with native `AdaptiveSegmentedTabs`.
- **Borderless Tactile Set Checkmarks & Tighter Card Rhythm (`AdaptiveControls.kt`, `TodayScreen.kt`, `AppStyleTokens.kt`):**
  - Removed the harsh `1.dp` dark wireframe border on unchecked `IrisSetCheckButton`, switching to a `44.dp` borderless filled squircle with native Iris `buttonRim` + non-consuming `touchGlow`, high-contrast `contentSecondary` unchecked icon tint across Light/Dark/AMOLED, and emerald transition + selection haptic on check-off.
  - Tightened `SetInputRow` spacing (`4.dp` internal / `8.dp` row gap) and `CompactNumberPillField` height (`44.dp`) so more of the next exercise fits cleanly above the dock.
  - Softened Light-mode `★ TOP` badge to a translucent warm-amber tint (`12%` alpha) with crisp dark-amber ink and removed redundant `★ TOP` repetition on Set 1's row label.
- **Top-Bar Bleed-Through, Bottom Dock Fade Mist & 120Hz Caching (`ProgressiveBlur.kt`, `Scaffold.kt`, `Chips.kt`, `ColorOsSurface.kt`):**
  - Strengthened `ProgressiveBlur` with a cached 4-stop dissolve (`+12.dp` height, `alpha = 0f` at scroll offset 0 so the expanded large title is never obscured) so saturated controls like `Start Workout` dissolve smoothly behind `[ 💊 ] [ W1 ] [ ⚙️ ]`.
  - Added a conditional bottom canvas fade mist in `Scaffold.kt` (`navBottom + 104.dp` behind `IrisBottomNavPill` vs compact `navBottom + 36.dp` on dock-less `Settings` / `Supplements`), removed duplicate manual scrims, and increased bottom `LazyColumn` clearance so scrolled rows never slice mid-line.
  - Migrated `IrisChip` and `colorOsContour` outline drawing to `drawWithCache` / `Modifier.buttonRim` for zero per-frame allocations at 120Hz.
- **Zero-Truncation Copy & Iris Dialog/Field Alignment (`TodayScreen.kt`, `CardioPlyoScreen.kt`, `SettingsScreen.kt`, `PrsVolumeScreen.kt`, `PlanCuesScreen.kt`):**
  - Tightened copy to eliminate `...` truncation: `"Ready · 0/19 sets"`, `"Monday · Sprints"`, `"Wednesday · Plyos"` (`"Box Jump or Depth → Box"`), `"Live Pill"` (`"System promotion"`), and `"Inactivity Reminder"`.
  - Upgraded `PrsVolumeScreen` (`BodyRecoveryWeekCard`) and `PlanCuesScreen` (`EditExerciseDialog`) to native `LabeledPillField` and `IrisChip` controls in `COLOR_OS_FLUID`.
- Bumped version metadata to `versionCode = 28` and `versionName = "1.9.5"`.

## [1.9.4] - 2026-12-29

### Added
- **Pre-Workout & Post-Workout Notification Actions (`Start Workout`, `Open`, `Finish Workout`) with Zero Room Schema Changes:**
  - Added pure Kotlin `WorkoutNotificationActionPolicy` resolving workout-lifecycle-aware notification actions (strictly capped at Android's 3-action limit):
    - **Pre-Workout (`PRE_WORKOUT`):** shows **`Start Workout` · `Take All` · `Snooze 30m`** when no workout is active, and swaps **`Start Workout`** for **`Open`** when a workout is already in progress.
    - **Post-Workout (`POST_WORKOUT`):** shows **`Finish Workout` · `Take All` · `Dismiss`** when an active, uncompleted workout is open in Room, and omits `Finish Workout` once completed (`Take All` · `Snooze 30m`).
  - Wired Android 12–16 trampoline-free `PendingIntent.getActivity` handoffs with distinct request codes (`FLAG_UPDATE_CURRENT | FLAG_IMMUTABLE`), `Mutex`-guarded `handleStartWorkoutFromNotification()` (rest-day/missing-template safe, records inactivity anchor, arms Active Workout Live Pill, and opens `Today`), active-session `(weekNumber, dayOfWeek)` forwarding on `Finish Workout` into `SessionWrapUpSheet`'s wait-for-load guard, and automatic cancellation of both the slot notification and its pending 45m follow-up alarm.
- Added unit tests in `WorkoutNotificationActionPolicyTest.kt` covering all slot/phase combinations and Android's 3-action cap.
- Bumped version metadata to `versionCode = 27` and `versionName = "1.9.4"`.

## [1.9.3] - 2026-12-29

### Added & Upgraded
- **Background Wi-Fi Auto-Download & `PackageInstaller.Session` Auto-Updater (Zero Room Schema Changes):**
  - Added periodic `WorkManager` job (`AutoUpdateCheckWorker` + `AutoUpdateScheduler`, every 12h on `NetworkType.UNMETERED` with `setRequiresBatteryNotLow(true)`) that checks GitHub Releases, pre-downloads new APKs into version-keyed `cacheDir/updates/`, and cleans up stale APKs.
  - Replaced legacy `ACTION_VIEW` install intent with Android's **`PackageInstaller.Session`** API using `USER_ACTION_NOT_REQUIRED` on Android 12+ (API 31+) and an explicit `FLAG_MUTABLE` `PendingIntent` targeting **`UpdateInstallReceiver`**.
  - Added strict pre-session APK verification (`ApkInstaller.verifyApk`) checking `packageName`, strictly newer `versionCode`, and API 28+ signing certificate SHA-256 digests (`GET_SIGNING_CERTIFICATES`) before opening a session.
  - Added `UpdateInstallReceiver` + `AutoUpdateNotificationHelper` (`martin_app_update_channel`): preserves cached APKs on `STATUS_PENDING_USER_ACTION` for instant retry if canceled, guards foreground confirmation launches with `try/catch` + automatic notification fallback (`Update vX.Y.Z Ready — Tap to Install`), and wipes cached APKs on `STATUS_SUCCESS` / `MY_PACKAGE_REPLACED` (`UpdateCleanupBootReceiver`).
  - Added **`Auto-download updates on Wi-Fi`** and **`Silent install mode (Android 12+)`** DataStore toggles plus a 1-tap **`Allow "Install unknown apps"`** shortcut in `SettingsScreen` → **App Updates & About**, while keeping manual `Check for Updates` and downloads working on metered connections with instant cached-APK reuse.
- Added unit tests in `AutoUpdaterPolicyTest.kt` covering cache reuse/cleanup, strict package/version/signer validation, state transitions, and silent-install policy.
- Bumped version metadata to `versionCode = 26` and `versionName = "1.9.3"`.

## [1.9.2] - 2026-12-28

### Changed
- **Redesigned Adaptive App Icon (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_launcher_monochrome.xml`):**
  - Replaced the launcher icon with a layered **3D faceted platinum "M"** in the foreground, a rising **luminous gradient stock-green trendline arrow** behind it, and a slanted **`V2`** emblem nestled in the chamfered lower-right pocket with an emerald accent bar.
  - Updated the obsidian background with subtle linear/radial emerald lighting and matched the Android 13–16 **Themed Monochrome** icon layer with zero overlap inside the 66dp circular safe zone.
- Bumped version metadata to `versionCode = 25` and `versionName = "1.9.2"`.

## [1.9.1] - 2026-12-28

### Fixed
- **Horizontal Chip Scrolling in `SupplementsScreen` Editor Sheet:** Switched `SheetOptionPill` (`Time Slot`, `Schedule`, `Context Tag`) from `ColorOsMotionMode.FLOATING_2D` to `ColorOsMotionMode.HORIZONTAL_ROW_SAFE` so horizontal chip rows scroll freely without ColorOS `touchMotion` hijacking horizontal drags, and switched Custom Days (`M–S`) & quick refill (`+30 / +60 / +90`) chips to `VERTICAL_LIST_SAFE`.
- Bumped version metadata to `versionCode = 24` and `versionName = "1.9.1"`.

## [1.9.0] - 2026-12-28

### Added
- **Supplement Stack Manager, Refill & 7-Day Streak Tracking (`SupplementsScreen`, Room `MIGRATION_6_7`):**
  - Added non-destructive Room **`v6 → v7`** migration (`supplement_items` + `supplement_logs` with composite PK `(dateIso, supplementId)` and exact indices) preserving all existing workout, cardio, bodyweight, and mesocycle logs, seeded with a customizable 7-item starter stack (Morning, Lunch, Pre-Workout, Post-Workout, Night).
  - Added monochrome capsule glass button (`[ 💊 ]`) next to `[ W1 ]` and `[ ⚙️ ]` across all 4 tabs (leaving the 4-tab Iris bottom dock untouched) with a `7.dp` ambient status dot (Blue when due today, Amber on low stock/overdue, hidden once complete) and tightened top-bar action spacing (`8.dp`) to protect collapsed titles.
  - Built full-screen ColorOS 17 `SupplementsScreen` with `Yesterday | Today` backfill switcher, compact adherence & 7-day streak card (`M T W T F S S` strip + low-stock pills), grouped time-slot cards (hiding empty slots) with 1-tap `Take All`, automatic servings decrement/restore on toggle, Rest-Day & Week 7 Deload awareness, collapsible `Paused (N)` section, and native Iris Add/Edit Supplement (`+30 / +60 / +90` quick refills, `Custom Days` M–S chips, `Pause on Deload`) & Slot Reminder Time sheets.
- **Reliable `AlarmManager` Stack Reminders & Smart Post-Workout Trigger (`SupplementAlarmScheduler`, Receivers):**
  - Dedicated `martin_supplement_reminder_channel` (`IMPORTANCE_HIGH`, isolated from Live Pill and Workout Inactivity Reminder channels) using exact-or-fallback `AlarmManager` daily alarms, silent skip when already taken or off-schedule, zero-open **`Take All`** and **`Snooze 30m`** notification actions, optional one-shot 45m quiet follow-up nudge, smart immediate `POST_WORKOUT` stack trigger on `Save & End Workout`, auto-arming when adding an item to an empty slot, and boot/update re-arming (`SupplementBootReceiver`).
- **Backward-Compatible JSON Backups (`schemaVersion = 5`):** Exports and restores `supplementItems` + `supplementLogs` while importing legacy `v1.2.x`–`v1.8.x` backups with zero errors.
- Bumped version metadata to `versionCode = 23` and `versionName = "1.9.0"`.

## [1.8.1] - 2026-12-28

### Improved & Polished
- **Smooth, Synced Live Pill Countdown Bar (`RestTimerController.kt`, `RestTimerService.kt`, `LiveNotificationContentCalculator.kt`):**
  - Switched rest & test countdown bars to high-resolution `NotificationCompat.ProgressStyle` (`Segment(1000)`, `setStyledByProgress(true)`) on API 36+ (with `builder.setProgress` fallback strictly for API `< 36`) updated every **1 second while the screen is awake** (`PowerManager.isInteractive`) and paused when the screen sleeps, re-syncing immediately on `ACTION_SCREEN_ON` (dynamically registered only while resting, safely guarded against duplicate unregister) with spec deduplication to skip redundant `notify()` calls.
  - Stored a fixed `endWallClockMs` on start/resume/`-15s`/`+15s` so periodic progress ticks never stutter Android's native chronometer, and recalibrated `totalDurationMs` whenever `+15s` pushes remaining time above total so the bar never pins at `100%`.
- **Dynamic Promotion-Safe Accent Colors & Distinct Mode Icons (`ic_stat_workout.xml`, `LiveNotificationContentCalculator.kt`):**
  - Active Workout (count-up) uses ColorOS Blue (`#0A84FF`) + monochrome dumbbell icon (`ic_stat_workout`); Rest Countdown & 15s Test Live Pill use monochrome stopwatch icon (`ic_stat_timer`) with smooth Green (`>50%`) → Amber (`20%–50%`) → Red (`<=20%` or `<=10s` on real rests) and Paused Slate (`#8E8E93`), keeping `setColorized(false)` for 100% Android 16 promotion compliance.
- **Actionable Expanded Live Pill Content & Actions (`TodayViewModel.kt`, `RestTimerService.kt`):**
  - Rest opened card displays `<ExerciseName>` cleanly as title, `Rest · Next: Set X/Y` as `subText`, and `Next: Set X/Y · <kg> × <reps>` target as `contentText` alongside `-15s / +15s / Skip` (all 3 preview actions also wired directly to `TestLivePillState` when previewing).
  - Active Workout opened card displays `<DayTitle>`, `Live · X/18 sets` as `subText`, `Next: <Exercise> (Set X/Y)` (or `All X/X sets logged · Tap Finish`), and **`Open`** + **`Finish`** (unique `PendingIntent` `requestCode` opening `SessionWrapUpSheet` directly with live duration).
- **`SettingsScreen` ColorOS 17 Layout & Inset Fixes (`SettingsScreen.kt`):**
  - Added `WindowInsets.navigationBars` + `36.dp` bottom clearance & gesture-bar fade scrim so `Typography: OPPO Sans` clears the gesture pill, added a collapsed top-bar clearance scrim strictly behind `← Settings`, renamed `Advanced: GitHub Token (Optional)` → `GitHub Token` (`Optional · private repo updates`), removed duplicate version prefix from `App Version` subtitle, and standardized `0.6.dp` indented hairlines (`start = 68.dp`) with balanced `14.dp` vertical row padding.
- Zero Room database schema changes (stays on Room `v6`).
- Bumped version metadata to `versionCode = 22` and `versionName = "1.8.1"`.

## [1.8.0] - 2026-12-28

### Added
- **Unfinished Workout Inactivity Reminder (`WorkManager`, Zero Room Schema Changes):**
  - Added DataStore preferences (`unfinishedWorkoutReminderEnabled = true`, `unfinishedWorkoutTimeoutMinutes = 30` with `20m / 30m / 45m / 60m` pills) and separated `lastSetLoggedEpochMs` from `reminderAnchorEpochMs` so tapping **`Still Training (+Xm)`** pushes out the next reminder without inflating suggested finish duration.
  - Added battery-safe `UnfinishedWorkoutReminderWorker` (standard `CoroutineWorker` with Hilt `@EntryPoint`) and `UnfinishedWorkoutReminderScheduler` (`ExistingWorkPolicy.REPLACE`, unique work `"martin_unfinished_workout_reminder"`) posting high-priority alert notifications on a dedicated `martin_workout_reminder_channel` (separate from the silent Live Pill channel) while suppressing only for an actively ticking rest timer.
  - **Smart Finish Review Handoff:** Tapping the reminder or **`Finish Workout`** opens `Today` (waiting on cold start until the matching week/day exercises load so tonnage/sets are never `0/0`) and launches `SessionWrapUpSheet` pre-filled with the suggested duration from your last logged set (`"Suggested from last logged set"`, still fully editable via `-5m / -1m / numeric / +1m / +5m`).
  - **`Still Training (+Xm)` Action (`WorkoutReminderActionReceiver`):** Dismisses the reminder, updates the snooze anchor, and reschedules `WorkManager` cleanly with `pendingResult.finish()` inside `finally`.
  - **Settings Controls:** Added `Unfinished Workout Reminder` switch + `20m · 30m · 45m · 60m` single-line ColorOS pill selector inside `Settings` → **Live Pill & Notifications** (rescheduling active workouts using exact remaining inactivity time).
- Zero Room database schema changes (remains on Room `v6`).
- Bumped version metadata to `versionCode = 21` and `versionName = "1.8.0"`.

## [1.7.0] - 2026-12-28

### Added & Changed
- **Android 16 / ColorOS Live Pill & Lockscreen Notifications (`compileSdk = 36`, `targetSdk = 36`, `androidx.core:core-ktx:1.17.0`):**
  - Added `POST_PROMOTED_NOTIFICATIONS` permission and a dedicated `IMPORTANCE_DEFAULT` silent live channel (`martin_live_workout_channel`) meeting every Android 16 promoted ongoing requirement (`setOngoing(true)`, `setRequestPromotedOngoing(true)` + `"android.requestPromotedOngoing"`, `NotificationCompat.ProgressStyle`, `VISIBILITY_PUBLIC` / `VISIBILITY_PRIVATE`, zero `RemoteViews`/`colorized`/`groupSummary`, and `setDeleteIntent` dismissal respect).
  - Coordinated **Resting Mode** (`Rest · <Exercise>`, live countdown chronometer with `-15s`, `+15s`, `Skip` actions & coarse ~5s `ProgressStyle` updates) and **Active Workout Mode** (`<DayTitle>`, live elapsed chronometer, `X/18 sets · Next: <Exercise>`, `ProgressStyle` completion bar & `Open` action) through one unified live pill with zero competing notifications.
  - Omitted `setShortCriticalText` whenever `setUsesChronometer(true)` is actively ticking so status-bar and lockscreen pills show the live ticking clock (falling back to `"Paused"` only when paused), guarded `startForeground(..., FOREGROUND_SERVICE_TYPE_SPECIAL_USE)` against `ForegroundServiceStartNotAllowedException` with direct `notify()` fallback, and wired clean teardown on `Save & End Workout` and `Cancel & Clear Workout`.
  - Added **`Test Live Pill (15s)`** with live API 36+ `hasPromotableCharacteristics()` + `canPostPromotedNotifications()` diagnostics.
- **Reworked ColorOS 17 `SettingsScreen` (5 Grouped Preference Sections):**
  - Replaced bulky stacked cards with 5 scannable ColorOS-contoured preference groups (`Live Pill & Notifications` with DataStore toggles & auto-refreshing permission/promotion status, `Appearance & Display`, `Training & Mesocycle`, `Backup & Export`, and `App Updates & About` with an expandable `Advanced: GitHub Token` row) and edge-to-edge inset safety under `targetSdk = 36`.
- **Verified Sheet Contrast, Update UI & Simplified Plyo Mapper:**
  - Extracted pure Kotlin `PlyoSimplifiedMapper` for `Box Jump` (`dropCm = 0`) vs `Depth → Box` and `Landing & Feel` (`Crisp` · `Sloppy` · `Stop / Sore`) mapping with full unit test coverage alongside `LiveNotificationContentCalculatorTest`.
  - Zero Room database schema changes (stays on Room `v6`).
- Bumped version metadata to `versionCode = 20` and `versionName = "1.7.0"`.

## [1.6.1] - 2026-12-28

### Fixed & Polished
- **Fixed Floating Sheet Contour & Dark-on-Dark Text Across All Iris Bottom Sheets (`Theme.kt`, `AdaptiveControls.kt`, `TodayScreen.kt`):**
  - Removed the outer `colorOsContour` modifier from `AdaptiveBottomSheet`'s `IrisBottomSheet` wrapper (which drew a ghost rounded border floating above the sheet drag handle prior to `statusBarsPadding` + `translationY`) and relied on Iris's native inner glass rim.
  - Wrapped `MaterialTheme` + `LocalContentColor` **outside** `IrisApp` (`IrisPopupHost` / `OverlayHostLayer`) and reinforced `LocalContentColor` inside `AdaptiveBottomSheet` so every bottom sheet (`Workout Session`, `SessionWrapUpSheet`, `ExerciseHistorySheet`, `ExerciseToolsBottomSheet`, `WeekPickerSheet`, `UpdateAvailableSheet`) and dialog inherits the active dark/AMOLED/light theme, OPPO Sans typography, and crisp `#F5F5F7` high-contrast ink.
- **Simplified `Wednesday · Plyo Primer` Card (`CardioPlyoScreen.kt`):**
  - Streamlined into a compact gym-fast card (`Wednesday · Plyo Primer` + toggle switch, 1-line subtitle, non-truncating `W1 Calibration · Skip plyos` / `Skip sprints` pills), added a clean 2-option **`Box Jump`** vs **`Depth → Box`** segmented toggle (hiding `Drop cm` and storing `0` in Box Jump mode; showing all 4 inputs in Depth → Box mode), replaced the full-width contacts banner with a compact inline `X / 20 contacts` status pill, and replaced the separate symmetry audit / tendon chips / oversized STOP block with a single 3-option **`Landing & Feel`** row (`Crisp` · `Sloppy` · `Stop / Sore`) showing a compact 1-line red warning pill (`Stop jumping — move to Seated Leg Curl`) only when `Stop / Sore` is active. Zero Room schema changes (stays on Room `v6`).
- **Audited & Polished Update UI (`SettingsScreen.kt`, `UpdateModalSheet.kt`, `AppUpdater.kt`, `MartinApp.kt`):**
  - Added version transition header (`v1.6.0 → v1.6.1`), strictly constrained the scrollable release notes box (`heightIn(max = 240.dp)`) so `Download & Install` / `Later` buttons never get pushed off-screen, enforced single-line `maxLines = 1, softWrap = false` ColorOS pills across all update actions and status badges, added jitter-free tabular (`tnum`) `Downloading · X%` progress with duplicate-tap locking (`tryLock`), retained the sheet open with an inline error banner & `Retry` button on download failure, auto-resumed install upon returning from Android's `ACTION_MANAGE_UNKNOWN_APP_SOURCES` permission screen, and upgraded the optional GitHub PAT input in `Settings` to a masked ColorOS recessed pill field with `Save` / `Clear` feedback.
- Bumped version metadata to `versionCode = 19` and `versionName = "1.6.1"`.

## [1.6.0] - 2026-12-28

### Added & Changed
- **Dedicated `SettingsScreen` & Clean Top-Right Settings Action:** Replaced the top-right palette/theme button across all 4 tabs with a circular glass Settings gear button (`⚙️`) opening a full-screen `SettingsScreen` (native Iris large-title back navigation, hiding the bottom floating dock while open). Moved **Appearance & Display** (UI Style, Brightness Mode, AMOLED Pure Black, Keep Screen Awake), **Mesocycle & Data** (`New 7-Wk`, `Reset Logs`, `Restore Default 99-Set Split`, `Export JSON`, `Import JSON`, `Export CSV`), **App Updates & About**, and the `Typography: OPPO Sans` footer cleanly into `Settings`.
- **7-Day Schedule Hub on `Plan` & Cleaner `Today` Header:** Changed the 4th bottom dock tab icon from a gear to a calendar (`CalendarMonth`) so all 4 bottom tabs (`Today`, `Cardio`, `PRs`, `Plan`) are purely training-focused. Removed the horizontal day-chip strip from `Today` (defaulting automatically to the current calendar day, with a `Viewing <Day> · Reset to Today` chip shown only when viewing a manually selected day) and upgraded `Plan` into a 7-day interactive schedule hub displaying live completion status (`Today`, `0/18 sets`, `Active`, `Done`, `Rest Day`) where tapping any day jumps straight to `Today`.
- **Explicit Timed Workout Session Lifecycle (`WorkoutSessionLifecycle` + Zero Room Schema Changes):**
  - **Idle:** ColorOS-contoured session control bar below the `Today` header (hidden on 0-exercise rest days) with a primary **`Start Workout`** CTA and forgiving auto-start if you check off a working set directly.
  - **Active:** Live pulsing indicator, drift-free tabular `MM:SS` / `H:MM:SS` elapsed clock, primary **`Finish`** button, and **`•••`** overflow sheet (**`Reset Timer`** keeping logged sets, or confirmation-guarded **`Cancel & Clear Workout`** clearing day sets, session, and active rest timer).
  - **Pre-Commit Finish Review (`SessionWrapUpSheet`):** Tapping **`Finish`** (or completing the final working set) opens the Iris Wrap-Up sheet **before** committing so you can tweak final duration (`-5m`, `-1m`, tappable numeric minutes, `+1m`, `+5m`), inspect tonnage/PRs/progression, and choose **`Save & End Workout`** (persisting edited duration + stopping any active rest timer) or **`Keep Training`**.
  - **Completed:** Emerald-contoured **`Completed · Xm`** summary bar (tappable to review/edit duration, plus **`•••`** options to **`Resume Workout`** with back-calculated start time or **`Reset Workout`**).
- **Anchor Card Typography Polish (`TodayScreen`):** Positioned `★ TOP` cleanly above the subtitle, compacted rest interval text (`150–180s`, `maxLines = 3`), and tuned exercise title sizing (`17.sp`) + trailing spacing so anchor rest durations never clip and titles like `Incline Converging Chest Press 30°` wrap cleanly.
- Zero Room database schema changes (remains on Room `v6`; all existing W1–W7 logs, warm-ups, swaps, sessions, bodyweight logs, and backups stay intact).
- Bumped version metadata to `versionCode = 18` and `versionName = "1.6.0"`.

## [1.5.2] - 2026-12-28

### Improved & Polished
- **ColorOS 17 Reactive `touchMotion` Physics & Optical Specular Contours (`ColorOsSurface.kt`):**
  - Added a unified `colorOsContour` / `colorOsInteractiveSurface` helper strictly for `COLOR_OS_FLUID` (zero Room schema changes; `MATERIAL_YOU` and `STEALTH_GYM` untouched) built directly on vendored Iris `touchMotion`, `TouchMotionState`, `touchGlow`, `irisClickable`, and `IrisHaptic`.
  - Applied exact non-ghosting modifier order (`zIndex` → `touchMotion` → `clip` → `background` → `touchGlow` → `colorOsContour` → `irisClickable`) with cached `Brush.verticalGradient` directional rims (`0.9.dp` primary cards, `0.65.dp` recessed inputs/chips/pills, top-lit emerald completed cards, subtle white specular active/CTA edges, and delicate top-edge sheet contours) and 120Hz zero-recomposition press-lift reactivity.
  - Wired full 2D elastic follow (`FLOATING_2D`) on Rest Timer capsule controls & Iris bottom-sheet CTAs, scroll-safe horizontal follow (`VERTICAL_LIST_SAFE`) across interactive controls inside all 4 `LazyColumn` tabs (collapsed cards, `(i)` buttons, warm-up chips, quick-steppers, RIR pills, `1–5` fatigue pills, `PRs` anchor rows & `Log`, `Plan` theme cards & backup buttons), non-blocking `HORIZONTAL_ROW_SAFE` glow/contour on `IrisChip` day pills, and system-respecting ColorOS micro-haptics (`Tap` / `Tick` / `Selection` / `Confirm`).
- Bumped version metadata to `versionCode = 17` and `versionName = "1.5.2"`.

## [1.5.1] - 2026-12-28

### Improved & Polished
- **OPPO Sans 4.0 Typography & Tabular Numerals (`Type.kt`, `Theme.kt`, `IrisTypography.kt`):** Added `OppoSansFontFamily` (loading ColorOS system OPPO Sans with variable-font weight axes `400/500/600/700` across `/system/fonts/SysSans-En-Regular.ttf`, `OPlusSans3-Regular.ttf`, and `OPPOSans-Regular.ttf`, safely falling back to `FontFamily.Default`), wired it into both Material 3 `COLOR_OS_FLUID` and Iris theme typography tokens so headers, sheets, dialogs, and segmented tabs share one unified typeface, enabled tabular numerals (`tnum`) on numeric inputs, timers, and 1RM readouts, and added a quiet `Typography: OPPO Sans` attribution at the bottom of `Plan & Cues`.
- **Gym-Readability Type Scale Bump & `12.sp` Floor:** Bumped exercise/card titles to `18.sp` SemiBold, workout numeric inputs to `16.sp`–`17.sp` inside `46.dp` pills (matching `46.dp` `IrisSetCheckButton`), set labels/subtitles to `14.sp`, and enforced a strict `12.sp` minimum floor across all column headers, field captions, badges, and bottom dock labels.
- **Strict Anti-Wrapping & Overflow Guards:** Enforced `maxLines = 1`, `softWrap = false`, and `TextOverflow.Ellipsis` across collapsing top-bar titles, day chips, 2- and 3-segment Iris tabs, 4-column Plyo captions/inputs, collapsed exercise summaries & progression badges, Rest Timer capsule, bottom dock labels, anchor `× BW` pills, and `Plan & Cues` action buttons.
- Bumped version metadata to `versionCode = 16` and `versionName = "1.5.1"`.

## [1.5.0] - 2026-12-28

### Added
- **Bodyweight Tracking & Relative Strength (`PRs & Volume` + Room `MIGRATION_5_6`):** Added `BodyweightLogEntity` (`bodyweight_logs`, keyed by `dateIso` `"YYYY-MM-DD"`) and `RelativeStrengthCalculator`. Added an Iris-styled **Bodyweight & Relative Strength** card on `PRs & Volume` with a borderless quick-log pill (`Log`), 7-day trend delta badge, and Compose `Canvas` bodyweight sparkline — and surfaced `× BW` relative strength badges alongside peak Epley 1RM on every 5-Anchor row.
- **1-Tap RFC 4180 CSV Export (`Plan & Cues`):** Added pure Kotlin `CsvExporter` with full RFC 4180 escaping (commas, quotes, newlines) exporting all active-mesocycle sets (`Date,Mesocycle,Week,Day,Exercise,PlannedExercise,Swapped,IsWarmup,SetNumber,WeightKg,Reps,RIR,Epley1RM,VolumeKg,SetupNote`) via Android SAF (`Export CSV` → `martin2-logs-YYYY-MM-DD.csv`).
- **ColorOS-Styled Jetpack Glance Home-Screen Widget (`4×1` / `4×2`):** Added `MartinGlanceWidget` + `MartinGlanceWidgetReceiver` with a `24.dp` rounded ColorOS dark (`#14161A`) / light (`#FFFFFF`) card showing today's scheduled workout, `W# · RIR` pill, working set progress bar, and weekly Zone 2 minutes. Refreshes automatically when working sets, active week, or Zone 2 logs update, and taps directly into `MainActivity` (`Today`).
- **Subtle Bottom Gesture-Bar Scrim:** Added a soft vertical fade scrim along the bottom `navigationBarsPadding()` strip beneath the floating Iris dock across all 4 tabs so scrolled cards never collide visually with Android's system gesture pill.
- **Non-Destructive Room `v5 → v6` Migration & Backward-Compatible Backups:** Preserves all W1–W7 sets, warm-ups, swaps, setup notes, and workout sessions, and exports/imports `bodyweightLogs` (`schemaVersion = 4`) while staying 100% compatible with legacy `v1.2.x`–`v1.4.x` JSON backups.
- Bumped version metadata to `versionCode = 15` and `versionName = "1.5.0"`.

## [1.4.0] - 2026-12-28

### Added
- **Smart Double-Progression Engine (`ProgressionCalculator`):** Evaluates completed working sets (`isWarmup == false`) on unswapped exercises against each movement's rep-range ceiling (Set 1 ceiling for Top-Set Anchors; all working sets for straight-set exercises) with RIR gating (`loggedRir >= weekTargetRir`, with blank-RIR fallback) and Deload awareness. Qualifying completed exercises display an emerald `+step kg next` badge on the collapsed card and inside the Exercise `(i)` sheet, and automatically pre-fill the next non-deload week's Set 1 ghost target (`prevWeight + weightStepKg` × lower rep bound) with a `+step kg` progression chip.
- **Auto Session Timer & Iris Workout Wrap-Up (`SessionWrapUpSheet` + Room `MIGRATION_4_5`):** Silently records `startedAtEpochMs` on the first completed working set, appends live elapsed duration (`· 38m`) quietly to the `Today` header subtitle with zero extra header height, and automatically records `completedAtEpochMs`, `durationSeconds`, and working-only `totalTonnageKg` when the final working set finishes — auto-opening an Iris **Session Wrap-Up** sheet once on completion (and reopenable anytime via the completed subtitle or `Wrap-Up` button) with editable duration (`-5m / +5m`), total working tonnage + weekly delta (`+620 kg (+4.5%)`), sets completed, PRs hit today, and Ready-to-Progress exercises.
- **Non-Destructive Room `v4 → v5` Migration & Backward-Compatible Backups:** Added `workout_sessions` (`WorkoutSessionEntity`) via `MIGRATION_4_5` preserving all existing W1–W7 sets, warm-ups, swaps, and setup notes, and included `workoutSessions` in JSON backups (`schemaVersion = 3`) with safe defaults for legacy `v1.2.x` and `v1.3.x` imports.
- Bumped version metadata to `versionCode = 14` and `versionName = "1.4.0"`.

## [1.3.0] - 2026-12-28

### Added
- **Collapsible Warm-Up (`W`) Sets (`Today` + Room `MIGRATION_3_4`):** Added a subtle `+ Warm-up` toggle on every exercise card that expands compact `W1`, `W2` rows with auto-suggested 50% × 6 and 75% × 3 ramp-up ghost weights (rounded to the exercise's weight step), `+ Add W`, and 1-tap delete (`×`). Warm-up sets (`isWarmup = true`, stored with negative `setNumber`) are strictly excluded from daily set counts, auto-collapse checks, 15-Muscle Weekly Volume, PR detection, 5-Anchor Epley 1RM trends, and the full working-set rest timer.
- **Per-Side Plate-Load Calculator (`PlateCalculator`):** Added a pure Kotlin metric plate-load calculator (`25, 20, 15, 10, 5, 2.5, 1.25 kg`) with per-exercise persisted bar/carriage weight presets (`0, 10, 15, 20 kg`; defaults to `20 kg` for Smith/Barbell and `0 kg` for plate-loaded machines) and remainder/below-carriage warnings. Accessible both in the Exercise `(i)` Iris bottom sheet and via a compact plate-icon button on the active weight quick-stepper bar.
- **Busy-Gym "Swap for Today" (Session-Only Substitute):** Added `SessionExerciseSwapEntity` (`session_exercise_swaps`) and a **"Swap for Today"** section inside the Exercise `(i)` Iris bottom sheet to pick a same-muscle substitute or type a custom machine for the current session only (with 1-tap **Revert to Planned**). Leaves the 7-week template untouched, displays a subtle `Swapped` badge on `Today`, and isolates swapped-session sets from Exercise History, PR detection, and 5-Anchor 1RM charts.
- **Non-Destructive Room `v3 → v4` Migration & Backward-Compatible JSON Backups:** Preserves all existing W1–W7 logs on upgrade, exports/imports `sessionExerciseSwaps`, `isWarmup`, and `carriageWeightKg`, and imports legacy `v1.2.x` JSON backups cleanly.
- Bumped version metadata to `versionCode = 13` and `versionName = "1.3.0"`.

## [1.2.7] - 2026-12-28

### Fixed & Polished
- **Workout Complete Banner & Auto-Dismiss Rest Timer (`Today`):** Added a celebratory Iris **Workout Complete** summary banner when all sets for the day are checked off (volume lifted, sets, PRs, 1-tap Next Day / Start Week X+1), auto-dismissed the rest timer on completing the final set, hid `-15s` / `Pause` in the `✓ Rest Done` capsule with a 6-second auto-dismiss, and added `84.dp` extra bottom clearance across all 4 tabs while the timer is visible.
- **No Duplicate Set Counts or Truncated Rest Time (`Today`):** Stopped prepending `${sets}×` when the rep-scheme string already includes `×` (e.g., `1×5–7 Top + 2×8–10 Back-Off`) and allowed up to 2 subtitle lines so rest durations never clip on anchor or straight-set cards.
- **Dark/AMOLED Contrast & Borderless Pill Inputs (`Cardio & Plyo`, `PRs & Volume`, `Today`):** Provided `LocalContentColor` (`#F5F5F7`) in `MartinTheme` and explicit `onSurface` ink across `Cardio & Plyo` and `PRs & Volume`, brightened translucent emerald completed cards (`#22C55E` + `1.dp` emerald border) on AMOLED black, and replaced boxy `OutlinedTextField` / `FilterChip` controls on `Cardio & Plyo` with borderless rounded pill inputs and chips.
- **Clean `IrisSegmentedTabs` Alignment & Switch Spacing (`Cardio & Plyo`, `Plan & Cues`):** Increased `IrisSegmentedTabs` height to `44.dp` with centered, ellipsized 3-option labels and safe thumb bounds so `Crisp BUM` / `Slight Drift` / `ta-dam STOP` never clip or overlap, added extra bottom clearance on `Cardio & Plyo`, and added `14.dp` spacing between switch descriptions and tracks on `Plan & Cues`.
- Bumped version metadata to `versionCode = 12` and `versionName = "1.2.7"`.

## [1.2.6] - 2026-12-28

### Changed & Polished
- **Program Swaps (`DefaultProgramSeed` + Room `MIGRATION_2_3`):**
  - Switched `High-Incline Shoulder Press 65° (Machine)` → **`65° Smith Machine Shoulder Press`** (Mon Push).
  - Switched `Pec Deck Fly (Machine)` → **`Dual-Cable Chest Fly`** (Mon Push) and `Reverse Pec Deck Neutral Grip` → **`Cross-Body Dual-Cable Rear Delt Fly`** (Tue Pull).
  - Added Room `version = 3` (`MIGRATION_2_3`) so existing installs update those 3 slots automatically without losing any logged sets.
- **Translucent Green Completed Cards (`Today`):** Completed exercise cards now tint smoothly with translucent `optimalGreen` (`18%` alpha in dark / `13%` in light) matching Iris's surface transparency instead of displaying a small green check icon.
- **Tactile `40.dp` Iris Set-Check Button (`Today`):** Replaced the small checkbox on set rows with a `40.dp × 40.dp` `IrisSetCheckButton` squircle matching the exact height & corner radius of the `kg / Reps / RIR` pills, with Iris `touchMotion`, `touchGlow`, `IrisHaptic.Selection`, and a smooth spring transition to `optimalGreen` when checked.
- Bumped version metadata to `versionCode = 11` and `versionName = "1.2.6"`.

## [1.2.5] - 2026-12-28

### Added & Improved
- **Auto-Cascade & 1-Tap Ghost Commit (`Today`):** Straight-set exercises automatically cascade Set 1's weight and reps as muted ghost placeholders on uncompleted Sets `2..N`; tapping the checkbox on any uncompleted set commits its ghost values and checks the set off in 1 tap.
- **Auto-Advance Focus & Keyboard Dismiss:** Checking off a set dismisses the software keyboard and immediately shifts the subtle Iris focus ring and quick-stepper bar to the next uncompleted set (or hides the bar once all sets are complete).
- **Cleaner Card & Column Hierarchy:** Moved `sets×repRange` once into the card subtitle (`Triceps · 3×10–12 · 75s rest`), simplified straight-set labels to `Set 1 / Set 2 / Set 3` (keeping `★ TOP` / `Back-Off` on anchors), and added a subtle fixed `KG / REPS / RIR` mini-header above Set 1.
- **Compact Single-Row Iris Rest Timer Capsule:** Redesigned the active timer into a `50.dp` frosted Iris pill (`⏱ 0:42`, `-15s`, `Pause/Play`, `+15s`, `×`) with a slim `3.dp` `IrisProgressBar` along its bottom edge so it doesn't obscure the next exercise.
- **Quick RIR Pills, Per-Exercise Weight Step & Persistent Machine Note:** Focusing `RIR` switches the stepper bar to 1-tap `0 / 1 / 2 / 3 / 4` pills; added persistent per-exercise `weightStepKg` (`1.25 / 2.5 / 5 kg`) and 1-line `machineNote` backed by Room `version = 2` (`MIGRATION_1_2` preserving all existing workout data).
- **Auto-Collapse Completed Exercises:** Checking off the final set smoothly collapses the card into a 1-row summary (`✓ Exercise Name · 3/3 · Best: 20×12`) that expands on tap.
- Bumped version metadata to `versionCode = 10` and `versionName = "1.2.5"`.

## [1.2.4] - 2026-12-28

### Polished
- **Pixel-Aligned `Today` Page & `16.dp` Iris Grid Across All 4 Tabs:** Fixed the double `16.dp` left indent on `LargeTitle()` so the collapsing header, subtitle, first day chip, and every card edge lock onto the exact same `16.dp` vertical axis.
- **Native `IrisChipRow` Day Switcher:** Switched `Today`'s Mon–Sun day switcher to `IrisChipRow` (`16.dp` start/end padding) for smooth edge-to-edge scrolling with Iris's built-in right-edge fade.
- **Exercise Card Header & Set-Grid Rhythm (`Today`):** Gave exercise titles full width beside `(i)` with `★ TOP` tucked cleanly onto the subtitle row, added `IrisDivider` separation before set rows, showed target rep ranges on regular set labels (`Set 1 · 8–10`), balanced `kg / Reps / RIR` pill proportions, and aligned the `32.dp` `IrisCheckbox` column flush with the `(i)` button above it.
- Bumped version metadata to `versionCode = 9` and `versionName = "1.2.4"`.

## [1.2.3] - 2026-12-28

### Changed
- **Full Iris UI Kit Migration (`COLOR_OS_FLUID`) & Complete Removal of `Haze`:**
  - Vendored all 8 **Iris UI Kit** (`Markus-Q/ColorOS-17-Jetpack-Compose`, Apache 2.0) modules directly under `iris/` (zero git submodules, zero external paths) and removed `dev.chrisbanes.haze` (`haze` / `haze-materials`) and legacy hand-rolled `ColorOsEffects.kt` so only one native blur/motion engine runs.
  - Upgraded Compose BOM to `2025.05.00` (for Compose Foundation 1.8's `OverscrollFactory` / `LocalOverscrollFactory`) while keeping `minSdk = 26` and `compileSdk = 35`.
  - Wrapped `COLOR_OS_FLUID` in `IrisApp` at the root (native `IrisTheme`, `LocalColorOSHaptics`, ColorOS bounce `IrisOverscrollFactory`, and `IrisPopupHost` — never nested inside a Material 3 `Scaffold`), preserving `AMOLED Pure Black` (`#000000` / `#121214`), locked semantic colors, and untouched `MATERIAL_YOU` / `STEALTH_GYM` presets.
  - Migrated all 4 tabs (`Today`, `Cardio & Plyo`, `PRs & Volume`, `Plan & Cues`) to a shared `AdaptiveTabScaffold` (`IrisLargeTitleScaffold` with collapsing `LargeTitle`, `ProgressiveBlur` top bar, unified circular glass `W#` + palette actions, and tap/slide `IrisBottomNavPill` with live `RenderEffect` blur).
  - Migrated the floating Rest Timer to Iris glass (`GlassDefaults.bottomBar()`), `IrisProgressBar`, and `touchMotion`/`touchGlow` action pills docked above `IrisBottomNavPill`.
  - Adopted native Iris controls across every screen: `IrisCheckbox`, `IrisChip`, `IrisCard`, `IrisSwitch`, `IrisSegmentedTabs`, `IrisProgressBar`, `IrisDialog`, and `IrisBottomSheet` (Exercise History, Week Picker, Theme Quick Switcher, and GitHub Update Available sheet with formatted Markdown release notes).
- Bumped version metadata to `versionCode = 8` and `versionName = "1.2.3"`.

## [1.2.1] - 2026-12-28

### Fixed
- **In-App Updater Modal Cut-Off (`UpdateAvailableSheet`):** Configured `ModalBottomSheet` with `rememberModalBottomSheetState(skipPartiallyExpanded = true)` and added `navigationBarsPadding()` so the update sheet always opens fully expanded with the **Later** and **Download & Install** buttons cleanly above the Android 15 navigation bar instead of clipped at the half-sheet height.
- **ColorOS 17 Update Sheet Surface Polish:** Matched `UpdateAvailableSheet` to the native borderless ColorOS 17 sheet surface (`surfaceContainer` sheet + `surfaceContainerHigh` `20.dp` scrollable release notes container) and increased release-notes scroll height to `260.dp`.
- Bumped version metadata to `versionCode = 7` and `versionName = "1.2.1"`.

## [1.2.0] - 2026-12-28

### Added
- **Sticky ColorOS 17 Live Alert Rest Timer:** Moved the active rest timer out of the top of the `Today` list into a persistent floating dark-glossy ColorOS 17 Live Alert capsule (`FloatingRestTimerOverlay`) docked smoothly above the floating bottom bar, keeping countdown controls (`-15s`, `Pause/Resume`, `+15s`, `Dismiss`) reachable from any scroll position or tab.
- **Lock-Screen Rest Timer Pause & Completion Alert:** Added a `Pause/Resume` action to `RestTimerService`'s ongoing lock-screen notification and a dedicated high-priority **"Rest Complete"** alert notification channel (`IMPORTANCE_HIGH` with vibration) when the countdown reaches `0:00`.
- **1-Tap Machine Swap Chips (`Today`):** Surfaced each exercise's `swapAlternatives` as ColorOS elastic pill chips inside the expandable `(i)` cue card so you can swap a busy machine in place without leaving your workout (preserving the original exercise in the swap list).
- **1-Tap Week 7 Deload Fill (`-15%`):** Added a 1-tap **`-15%`** (`Fill Deload`) action on `Today` exercises during Week 7 that atomically fills uncompleted sets with `-15%` deload weights rounded to the nearest `2.5 kg`.
- **Planned vs. Completed Volume Audit Toggle (`PRs & Volume`):** Added a ColorOS segmented pill toggle (**Planned Split** | **Completed (W#)**) inside the 15-Muscle Weekly Set Audit card to inspect actual completed sets for the active week against optimal bounds.
- **Optional Multi-PC Release Keystore:** Added git-ignored `keystore.properties` support in `app/build.gradle.kts` (with automatic `debug` keystore fallback) for consistent release signing across multiple PCs.

### Improved
- **Targeted History Queries & Atomic Batch Writes:** Replaced full-table `observeAllLoggedSets()` on `Today` with `observeHistoryForExercises(exerciseIds)` and batched multi-set fills (`Fill Sets`, `Last Wk`, `Deload -15%`) inside a single Room `withTransaction`.
- **Developer & ADB Documentation:** Consolidated `README.md`, added ADB USB debugging and multi-PC keystore notes to `docs/DEVELOPMENT.md`, updated JDK (`17/21`) and SDK build-tools (`34.0.0`) prerequisites, and added Keep a Changelog comparison links.
- Bumped version metadata to `versionCode = 6` and `versionName = "1.2.0"`.

## [1.1.3] - 2026-12-28

### Polished
- **Merged Single-Title ColorOS Header (`COLOR_OS_FLUID`):** Eliminated the double `Today` + `Monday — Push` header dead space by rendering the active day name (e.g., `Monday — Push`, `32.sp` SemiBold `#191919`/`#F5F5F7`) directly beneath compact `42.dp` circular top-right buttons (`8.dp` below status bar), with `Week X of 7 · RIR · sets` tucked `4.dp` underneath in `#8A8A8E` and smooth compact-title crossfade on scroll across all 4 tabs.
- **Exercise Card Ink & Subtle Info Icon:** Set exercise titles to crisp primary ink (`#191919` light / `#FFFFFF` dark, `SemiBold`) with muted `#8A8A8E` subtitles, and replaced the solid `(i)` circle with a subtle `#F2F2F4` circular `Icons.Outlined.Info` button (`#666666`).
- **Neutral OPPO Light Canvas:** Shifted `COLOR_OS_FLUID` light canvas to neutral `#F6F6F6` with borderless `#FFFFFF` `22.dp` cards and `#F2F2F4` pill inputs.
- **Floating Bottom Dock Proportions & Strict Outlined Inactive Icons:** Widened `FLOATING_PILL` (`16.dp` horizontal margin, `62.dp` height, `12.dp` ambient shadow) and enforced strict filled active (`#111111`/`#FFFFFF`) vs hollow outlined inactive (`#6E6E73`) icons across all 4 tabs (`FactCheck`, `LocalFireDepartment`, `Leaderboard`, `Settings`).
- **Second-PC Developer Documentation:** Added `docs/DEVELOPMENT.md` (architecture map, second-PC setup for Linux/macOS/Windows, test suite, and release workflow) and updated `README.md`.
- Bumped version metadata to `versionCode = 5` and `versionName = "1.1.3"`.

## [1.1.2] - 2026-12-28

### Fixed & Polished
- **Zero-Gap Collapsing Header (`COLOR_OS_FLUID`):** Switched the ColorOS shell in `MartinApp` to `Scaffold` live top-bar inset tracking (and reset header collapse offset cleanly on tab switches) so scrolling down collapses the large title smoothly in lockstep with zero blank whitespace gap above `Monday — Push`.
- **Formatted Markdown Release Notes (`UpdateAvailableSheet`):** Added `formatReleaseNotesMarkdown(...)` (`AnnotatedString`) to render `##`/`###` subheadings in bold, `- ` lists as clean `•` bullets, `**bold**` spans, simplified Markdown links, and stripped inline backticks inside the in-app updater modal.
- **Unified Top-Bar Buttons Across All 4 Tabs:** Standardized the circular white shadowed `W1` and monochrome palette buttons across `Today`, `Cardio & Plyo`, `PRs & Volume`, and `Plan & Cues` in `COLOR_OS_FLUID`, and removed the redundant inline `WeekWaveBanner` on `Cardio & Plyo` in `COLOR_OS_FLUID`.
- Bumped version metadata to `versionCode = 4` and `versionName = "1.1.2"`.

## [1.1.1] - 2026-12-28

### Changed
- **Native OPPO ColorOS System-App UI Refinement (`COLOR_OS_FLUID` preset):**
  - Updated the floating bottom dock to a pure `#FFFFFF` pill in light mode (frosted `#1C1E22` in dark mode) with soft `10.dp` ambient shadow, `0.5.dp` whisper hairline, and **no blue selection bubble**—active tabs now display filled icons + crisp `#111111` / `#FFFFFF` labels, while inactive tabs use outlined icons + muted `#6E737D` / `#8A909B` labels.
  - Switched `COLOR_OS_FLUID` cards to pure borderless `24.dp` surfaces (`0.dp` border width, zero amber outlines on Top-Set cards) using `#FFFFFF` on `#F5F6F8` light canvas and `#191B1F` on `#0A0B0E` dark canvas (`#121214` on `#000000` in AMOLED Pure Black).
  - Decluttered the `TodayScreen` header: removed the `MARTIN 2.0` eyebrow text, replaced pill actions with circular floating icon buttons (`ColorOsCircularIconButton`), and moved `W1–W7` week selection into `WeekPickerBottomSheet` triggered from the circular `W1` button or muted subtitle so the exercise list starts higher on screen.
  - Replaced thick `OutlinedTextField` boxes in `COLOR_OS_FLUID` with borderless `14.dp` soft-grey (`#F2F4F7` light / `#252830` dark) pill fields (`ColorOsBorderlessNumberField`) that show a subtle `#007AFF` focus ring only while focused, paired with clean circular check toggles (`ColorOsAdaptiveSetCheck`) and a compact segmented `-2.5/+2.5 kg` & `-1/+1 rep` bar revealed only for the focused set row.
  - Preserved `MATERIAL_YOU` and `STEALTH_GYM` presets untouched.
- Bumped Android version metadata to `versionCode = 3` and `versionName = "1.1.1"`.

## [1.1.0] - 2026-12-28

### Added
- **OPPO ColorOS 17 "Living Flow" / Liquid Acrylic UI Overhaul (`COLOR_OS_FLUID` preset):**
  - Integrated `dev.chrisbanes.haze:haze:1.5.1` and `haze-materials:1.5.1` with `Modifier.hazeSource` across all 4 tabs and `HazeProgressive.verticalGradient` progressive blur on the top header and bottom scrim.
  - Rebuilt the floating bottom bar into a **ColorOS 17 Global Floating Island** with frosted glass blur (`28.dp`), 1.dp **Contour Glow** gradient rim, spring-animated sliding inner glass capsule (`dampingRatio = 0.72f`, `stiffness = 380f`), and horizontal swipe gesture to switch tabs.
  - Added `Modifier.colorOsElasticPress()` (`0.965f` press compression with `Spring.DampingRatioMediumBouncy` rebound and touch-centered **Luminous Touch** radial glow burst) and Contour Glow top-rim highlights across cards, active timer, and bottom sheets.
  - Replaced the fixed top bar in `COLOR_OS_FLUID` with a **Collapsing Large-Title Header** (`30.sp` bold shrinking smoothly into a frosted top bar with glass pill Week and Theme actions).
  - Upgraded the active Rest Timer in `COLOR_OS_FLUID` into a **ColorOS Live Alert-style dark glossy capsule** with a luminous progress glow bar.
  - Refined Liquid Acrylic surfaces (`#FFFFFF` on `#F2F4F7` light; `#1A1C20` on `#0A0B0E` dark; `#121214` on `#000000` in AMOLED Pure Black), `26.dp` card corners, `18.dp` inner padding, `14.dp` spacing, oversized ColorOS pill switches, luminous rounded set check-offs, capsule steppers, and rounded progress bars (leaving `MATERIAL_YOU` and `STEALTH_GYM` untouched).
- **In-App GitHub Releases Auto-Updater:**
  - Added `AppUpdater`, `VersionComparator` (SemVer parser/comparator), `GitHubReleaseParser`, `UpdatePreferences`, and `ApkInstaller` with `FileProvider` (`res/xml/file_paths.xml`) and `INTERNET` / `REQUEST_INSTALL_PACKAGES` permissions.
  - Supports both public and private GitHub repositories via an optional masked **GitHub Read-Only Token** stored in DataStore, explicitly stripping `Authorization` headers across cross-host S3 redirects.
  - Added `UpdateAvailableSheet` modal with release notes, APK size, live download progress bar, and Android 15 `ACTION_MANAGE_UNKNOWN_APP_SOURCES` permission handoff, plus an **App Updates** card in `Plan & Cues` and a 12-hour-throttled silent launch check.
- **Expanded Unit Tests & R8 Rules:**
  - Added `VersionComparatorTest` (SemVer edge cases + GitHub Release JSON parsing) and `appStyleTokens_applyColorOs17LivingFlowWithoutTouchingOtherPresets` in `TrainingCalculatorsTest` (`13 / 13` passing JUnit tests).
  - Added R8 keep rules for `com.martin.fitness.data.update.**` `@Serializable` DTOs.

### Changed
- Bumped Android version metadata to `versionCode = 2` and `versionName = "1.1.0"`, with `GITHUB_REPO_OWNER` and `GITHUB_REPO_NAME` injected into `BuildConfig`.
- Added comprehensive project documentation in `README.md` and release history in `CHANGELOG.md`.

## [1.0.0] - 2026-12-28

### Added
- Initial native offline-first **Martin 2.0** Android app (`com.martin.fitness`) with Kotlin, Jetpack Compose (Material 3), Room Database, Hilt (KSP), Jetpack DataStore, and MVVM + StateFlow.
- Live-switchable 3-preset theme engine (`ColorOS Fluid`, `Material You`, `Stealth Gym`) with `System / Dark / Light` mode, `AMOLED Pure Black` override, and locked contrast-safe semantic colors.
- Pre-seeded 7-day / 7-week hypertrophy & conditioning mesocycle (**99 weekly lifting sets**, 15 muscle groups all within optimal Min/Max bounds, 5 ★ Top-Set anchors with `-15%` nearest-`2.5 kg` back-off auto-calculator, 8 `[Partials W5–6]` isolations, and W7 deload scaling).
- 4-tab gym UX (`Today`, `Cardio & Plyo`, `PRs & Volume`, `Plan & Cues`) featuring one-handed `-2.5/+2.5 kg` and `-1/+1 rep` quick-steppers, 1-tap **Fill Last Week**, Exercise History bottom sheet with 1RM trend sparkline, automatic Epley 1RM `PR` badges, Wed Plyo `ta-dam STOP` red alert gate, drift-free foreground chronometer `RestTimerService`, 5-Anchor Compose `Canvas` chart, 15-Muscle audit, 12-week skip-proof body log, `Keep Screen Awake` toggle, and SAF JSON Backup Export/Import.
- Athletic obsidian/emerald Adaptive Icon (with monochrome themed layer), Android 12+ `core-splashscreen`, and R8-minified release packaging.

[1.2.6]: https://github.com/martin233/martin2.0/compare/v1.2.5...v1.2.6
[1.2.5]: https://github.com/martin233/martin2.0/compare/v1.2.4...v1.2.5
[1.2.4]: https://github.com/martin233/martin2.0/compare/v1.2.3...v1.2.4
[1.2.3]: https://github.com/martin233/martin2.0/compare/v1.2.1...v1.2.3
[1.2.1]: https://github.com/martin233/martin2.0/compare/v1.2.0...v1.2.1
[1.2.0]: https://github.com/martin233/martin2.0/compare/v1.1.3...v1.2.0
[1.1.3]: https://github.com/martin233/martin2.0/compare/v1.1.2...v1.1.3
[1.1.2]: https://github.com/martin233/martin2.0/compare/v1.1.1...v1.1.2
[1.1.1]: https://github.com/martin233/martin2.0/compare/v1.1.0...v1.1.1
[1.1.0]: https://github.com/martin233/martin2.0/compare/v1.0.0...v1.1.0
[1.0.0]: https://github.com/martin233/martin2.0/releases/tag/v1.0.0
