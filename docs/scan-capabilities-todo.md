# ScanCapabilities wiring — TODO map

Goal: make the scan UI reflect real device capability instead of
hard-coded booleans at the `MainActivity` call site.

## Already wired in `main`

- `scan/BodyScanState.kt` defines `ScanCapabilities(arCoreSupported,
  depthSupported, cameraXReady)` with derived `canUseLidar`,
  `canUseColorOnly`, `demoOnly`.
- `scan/BodyScanCoordinator.kt` exposes `capabilities: StateFlow<…>`
  and recomputes it in `start()` on `Dispatchers.IO`.
- `scan/BodyScanScreen.kt` already consumes `caps.depthSupported` to
  drive the "DEPTH OK / OFF" status pill.

Verified on `main` at commit `101486b`:
- `./gradlew compileDebugKotlin` — green
- `./gradlew testDebugUnitTest` — green (3 unit tests in main)

## What's still hard-coded (this branch fixes it)

- `scan/ScanIntroScreen.kt` takes `supportsBodyTracking: Boolean` and
  `supportsLiDAR: Boolean` as plain parameters — it has no way to
  learn about real capabilities.
- `MainActivity.kt:49-52` calls it with `supportsBodyTracking = true,
  supportsLiDAR = false` literally. Every device, every emulator, gets
  the same answer. The "Install ARCore" flow is unreachable from the
  intro; demo mode is only reachable via the "Use Demo Dimensions"
  button.

## This branch (commit 1 = this doc, commit 2 = the fix)

1. Refactor `ScanIntroScreen` to take a `ScanCapabilities` instead of
   two loose booleans. The intro screen is the first thing the user
   sees, so it should reflect the same `StateFlow` the scan screen
   uses, not a snapshot.
2. In `MainActivity`, create a `BodyScanCoordinator`, read its
   `capabilities` flow, and pass the latest value into
   `ScanIntroScreen`. `remember` the coordinator so it's reused across
   recompositions.
3. Add a unit test asserting the wiring: a `ScanCapabilities` with
   `demoOnly = true` propagates so that the "Begin Scan" button is
   hidden (or disabled + labelled) and the "Use Demo Dimensions"
   button is the only path forward. This catches regressions where
   someone re-introduces the hard-coded `true`.

## Out of scope (deferred to a follow-up branch)

- **Auto-skip intro on `demoOnly` devices.** A real user on a phone
  without ARCore shouldn't have to read the briefing and tap
  "Use Demo Dimensions" — the app should land in the designer
  straight away. Tracking in
  `feature/scan-demo-fallback`.
- **LiDAR-aware copy in the intro.** Right now `ScanIntroScreen`
  treats "no body tracking" the same as "no LiDAR." iOS has a real
  LiDAR sensor and shows different copy. Android doesn't (yet), so
  this is a no-op until hardware catches up.
- **Recomputing capabilities on the fly.** `ArCoreApk` install state
  can change while the intro is on screen (user installs ARCore from
  the Play Store in a separate window). For now the user has to
  re-open the app. Tracking in `feature/live-capability-probe`.

## Verification

- `./gradlew compileDebugKotlin` — must stay green
- `./gradlew testDebugUnitTest` — must add at least 1 new test
- Manual: `supportsBodyTracking = true` hard-code must be gone from
  `MainActivity.kt` (grep `git diff main` should show it replaced)
