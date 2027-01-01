# Martin 2.0 — Workspace Agent Guide

Android fitness tracker (`com.martin.fitness`) built with Kotlin, Jetpack Compose, Hilt, Room (`v7`), DataStore, Jetpack Glance, and a vendored **ColorOS 17 / Iris UI** kit (`iris/`).

## Build & Local Verification (Windows PowerShell 5.1)
- **JDK 21:** `C:\Users\pagac\.gradle\jdks\jetbrains_s_r_o_-21-amd64-windows.2`
- **Android SDK:** `C:\Users\pagac\AppData\Local\Android\Sdk`
- **Local tests + debug APK:**
  ```powershell
  $env:JAVA_HOME = 'C:\Users\pagac\.gradle\jdks\jetbrains_s_r_o_-21-amd64-windows.2'; $env:ANDROID_HOME = 'C:\Users\pagac\AppData\Local\Android\Sdk'; .\gradlew.bat testDebugUnitTest :app:assembleDebug --no-daemon
  ```
- **Push to phone via ADB:** `.\scripts\push-to-phone.ps1` (add `-CleanInstall` if signatures differ).
- Do not use bash `&&`/`||` chaining in PowerShell 5.1; use `;` and check `$LASTEXITCODE`.

## Core Architecture Invariants
- **Database (`MartinDatabase`, Room `v7`):** Prefer zero-schema-change solutions (DataStore or existing columns) when possible. Any schema change **must** bump the version, add an explicit non-destructive `Migration(old, new)`, and keep JSON backup DTOs backward-compatible (`ignoreUnknownKeys = true` + safe defaults).
- **Domain Isolation:** Warm-up sets (`isWarmup == true` / negative `setNumber`) and session-swapped exercises (`SessionExerciseSwapEntity`) must remain excluded from daily working set counts, 15-muscle weekly volume audit, PR detection, 5-anchor Epley 1RM trends, and double-progression bumps.
- **Single Design System:** **ColorOS 17 / Iris UI** (`iris/`) is the sole UI system (with `System / Light / Dark / AMOLED Pure Black`). Never reintroduce `Haze`, `MATERIAL_YOU`, or `STEALTH_GYM`.
- **Signing & Secrets:** Both `debug` and `release` read gitignored `keystore.properties` (`keystore/martin2-release.jks`). Never commit keystores, credentials, or `.properties` secrets.

## Scoped Rules & Skills
- **UI & Iris rules (glob-scoped):** `.agents/rules/coloros-iris-ui.md`
- **Release & GitHub rules (on-demand):** `.agents/rules/release-workflow.md`
- **Launcher icon workflow:** `/update-icon` (`.agents/skills/update-icon/SKILL.md`)
