---
trigger: glob
globs: app/src/main/java/com/martin/fitness/ui/**/*.kt, iris/**/*.kt
description: ColorOS 17 / Iris UI layout, overlay, motion, typography, and AMOLED contrast rules.
---

# ColorOS 17 / Iris UI Rules

## Overlay & Popup Hygiene
- **`LocalOverlayHost` Trap:** `IrisPopupHost` renders `OverlayHostLayer` outside `LocalOverlayHost`. Inside any `OverlayPortal` (such as `FocusedExerciseOverlay`), `LocalOverlayHost.current` is `null` — nested `IrisPopupMenuBox`, `AdaptiveBottomSheet`, or `AdaptiveDialog` calls will fall back to inline composition (exploding `Row`s and crashing inside `LazyColumn` with infinite height constraints).
- Always hoist `AdaptiveBottomSheet` and `AdaptiveDialog` **outside** `OverlayPortal` so they register on top with full backdrop blur.

## 120Hz Motion & Touch Discipline
- Keep animated transforms (`translation`, `scale`, `alpha`) and custom rims/paths inside `Modifier.graphicsLayer` and `Modifier.drawWithCache` (zero per-frame allocations).
- Apply `touchMotion` before drawing background/contour rims (use `colorOsInteractiveSurface` or Iris native controls; never stack duplicate `touchMotion` or double borders on Iris components that already ship rims).
- Match `ColorOsMotionMode` to container scroll direction:
  - `VERTICAL_LIST_SAFE` inside vertical `LazyColumn` / `Column` scrollers.
  - `HORIZONTAL_ROW_SAFE` inside horizontal `LazyRow` / `horizontalScroll` strips.
  - `FLOATING_2D` only for non-scrolling floating pills and bottom-sheet buttons.

## Typography, Contrast & AMOLED Pure Black
- Use `OppoSansFontFamily` everywhere (propagated into `IrisApp` typography) and `fontFeatureSettings = "tnum"` on numeric inputs, timers, sets, and 1RM readouts.
- Enforce a **`12.sp` minimum font floor** and explicit `maxLines` / `softWrap = false` / `TextOverflow.Ellipsis` guards on narrow headers, segmented tabs, and numeric pills.
- Preserve `#000000` canvas with elevated `#121214` cards and crisp `#F5F5F7` primary ink in **AMOLED Pure Black** mode; never hardcode dark-on-dark text inside bottom sheets or dialogs.
