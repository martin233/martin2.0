---
trigger: model_decision
description: Apply when bumping versionCode/versionName, updating CHANGELOG.md, building a signed release APK, tagging, or publishing a GitHub Release.
---

# Release & Publishing Workflow

- **Respect Local-Only Requests:** If the user asks for local-only changes, do **not** bump `versionCode`/`versionName`, edit `CHANGELOG.md`, run `assembleRelease`, commit, tag, or push.
- **Pre-Release Check:**
  1. Run `git status --short` to confirm no stray debug/temp files or unintended Room schema changes.
  2. Verify `keystore.properties` is present so `assembleRelease` signs with the release keystore.
- **Version & Changelog:**
  1. Increment `versionCode` by `1` and update `versionName` in `app/build.gradle.kts`.
  2. Prepend a concise Keep-a-Changelog entry in `CHANGELOG.md` dated with the current local date.
- **Verify & Build Signed APK:**
  ```powershell
  $env:JAVA_HOME = 'C:\Users\pagac\.gradle\jdks\jetbrains_s_r_o_-21-amd64-windows.2'; $env:ANDROID_HOME = 'C:\Users\pagac\AppData\Local\Android\Sdk'; .\gradlew.bat testDebugUnitTest :app:assembleRelease --no-daemon
  ```
  Confirm `0` test failures and verify `app/build/outputs/apk/release/app-release.apk` exists.
- **Commit, Tag & Publish:**
  1. Keep `git` and `gh` in **separate** commands (never chain `git` and `gh` on the same command line).
  2. Commit all changes, create annotated tag `v<versionName>`, and run `git push origin main --follow-tags`.
  3. Publish via the GitHub plugin's `gh.cmd release create v<versionName> "app\build\outputs\apk\release\app-release.apk" --title "Martin 2.0 v<versionName>" --notes-file <notes-path>`.
  4. Report the GitHub Release URL, commit hash, test pass count, and APK size.
