---
name: update-icon
description: >-
  Use this skill when the user invokes /update-icon or asks to replace the Martin 2.0
  app launcher icon from art/ic_launcher_source.* or update adaptive/monochrome launcher
  drawables and mipmaps.
---

# Update Launcher Icon (`/update-icon`)

Regenerate or update the Martin 2.0 Android adaptive launcher icon (foreground, background, Android 13–16 themed monochrome, and splash background) cleanly inside the `66dp` safe zone of the `108dp` adaptive canvas.

## Steps

1. **Inspect Source Artwork & Current Icon Files:**
   - Check `art/` for `ic_launcher_source.png`, `ic_launcher_source.jpg`, `ic_launcher_source.webp`, or `ic_launcher_source.svg` (or any newly uploaded reference image).
   - Inspect `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` and the existing layers:
     - `app/src/main/res/drawable/ic_launcher_background.xml`
     - `app/src/main/res/drawable/ic_launcher_foreground.xml`
     - `app/src/main/res/drawable/ic_launcher_monochrome.xml`
     - `app/src/main/res/values/themes.xml` (`windowSplashScreenBackground`)

2. **Regenerate Adaptive & Monochrome Assets:**
   - **If using raster artwork (`art/ic_launcher_source.{png,jpg,webp}`):**
     - Crop/pad the artwork to a centered square with generous adaptive safe-zone padding (~18% inset per side so the focal emblem sits cleanly inside the `66/108` circular/squircle mask).
     - Generate density-scaled foreground PNGs into `app/src/main/res/mipmap-{mdpi,hdpi,xhdpi,xxhdpi,xxxhdpi}/ic_launcher_foreground.png` (`108px`, `162px`, `216px`, `324px`, `432px`), plus a matching solid/gradient `ic_launcher_background.xml` and a clean single-color vector `ic_launcher_monochrome.xml` (no overlapping muddy silhouettes).
     - Update `app/src/main/res/mipmap-anydpi-v26/ic_launcher.xml` to reference `@mipmap/ic_launcher_foreground` (and remove stale `drawable/ic_launcher_foreground.xml` if replaced by mipmaps).
   - **If using vector artwork (`.svg` or pure Android VectorDrawable):**
     - Keep `mipmap-anydpi-v26/ic_launcher.xml` pointing to `@drawable/ic_launcher_background`, `@drawable/ic_launcher_foreground`, and `@drawable/ic_launcher_monochrome` on a `108×108` viewport with all critical details inside `(21..87, 21..87)`.

3. **Sync Splash Screen Background:**
   - Match `windowSplashScreenBackground` in `app/src/main/res/values/themes.xml` to the icon background's base hex color for a seamless cold-start transition.

4. **Verify Locally (No Release / No Git Push Unless Requested):**
   - Run:
     ```powershell
     $env:JAVA_HOME = 'C:\Users\pagac\.gradle\jdks\jetbrains_s_r_o_-21-amd64-windows.2'; $env:ANDROID_HOME = 'C:\Users\pagac\AppData\Local\Android\Sdk'; .\gradlew.bat :app:assembleDebug --no-daemon
     ```
   - Confirm zero AAPT2 / vector resource errors and report all updated icon files.
