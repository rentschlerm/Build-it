# Buildbook

Animated step-by-step DIY build guides: drum BBQ grill, dog kennels (welded and no-weld), push grass cutter, raised garden bed, rain barrel, pallet bench, floating shelf, compost bin.

**Download the APK:** https://github.com/rentschlerm/Build-it/releases/latest/download/Buildbook.apk

## How updates work

- `web/index.html` is the whole app (projects, steps, animations).
- The APK ships with a copy of it, so it works offline from the first launch.
- Each time the app opens or comes back to the foreground, it fetches the newest `web/index.html` from the `main` branch, saves it, and shows a **Refresh** banner. No reinstall needed.
- A new APK is only built (by GitHub Actions) when something in `android/` changes.

## Adding a project

Add an entry to the `P` array in `web/index.html`. Each step is `[action, object, title, text, safetyTip?]`.
Actions: measure, cut, drill, weld, bolt, screw, sand, paint, clean, assemble, fire, hinge, dig, fill, water, check.
Objects: drum, drumSide, grill, frame, mesh, kennel, plank, wframe, wkennel, deck, mower, bed, bench, wall, shelf, compost, barrel, pallet.
