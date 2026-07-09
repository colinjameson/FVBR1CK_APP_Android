# Atelier · Fabric Designer — Android (Kotlin + Compose)

A native Android implementation of the FVBR1CK fashion-app concept that
mirrors the iOS demo: body scan, 3D outfit designer, wardrobe, photos,
multi-tender checkout.

**Stack**
- Kotlin 1.9 + Jetpack Compose
- **ARCore + ML Kit Pose Detection** for body scan — ARCore Depth API when
  the device has a ToF sensor (raw depth + intrinsics), ML Kit landmark
  regression (33-point BlazePose) as the universal fallback
- SceneView / Filament for the 3D avatar + PBR materials
- CameraX for the pose-detection feed
- Room for wardrobe / saved-looks persistence
- DataStore for preferences
- Kotlin Serialization for fixtures
- Min SDK 26, target SDK 34

**Body scan — the two-mode pipeline**

The `BodyScanCoordinator` picks the best available measurement source at
runtime, so the same UI works on a Pixel 8 Pro and a $150 A-series phone.

| Mode | Trigger | Source | Confidence |
|---|---|---|---|
| **ARCore Depth** | `Session.isDepthModeSupported(AUTOMATIC)` | `Frame.acquireDepthImage16Bits()` + `CameraIntrinsics` → real cm/pixel | High (0.7–1.0) |
| **ML Kit Pose** | Always-on fallback | 33-point landmark model → pixel→cm via calibrated subject height | Medium (0.4–0.7) |
| **Demo** | User taps "Use Demo Dimensions" | `BodyMeasurements.demo` static profile | 0.0 |

Depth-mode flow (ToF phones):
1. `Session` is configured with `Config.DepthMode.AUTOMATIC` and
   `Config.PlaneFindingMode.HORIZONTAL_AND_VERTICAL` after
   `ArCoreApk.checkAvailability(context)` resolves.
2. Each frame, read `frame.acquireDepthImage16Bits()` (16-bit mm), read
   the 33-point pose, then look up depth at each landmark X/Y from the
   depth image and project to world cm using `CameraIntrinsics`.
3. `MeasurementExtractor.compose(...)` runs the same convex-hull slice
   it does on iOS, plus anthropometric fallbacks calibrated against the
   subject's measured height.

ML-Kit-only flow (no ToF):
1. `PoseDetector` is built with `AccuratePoseDetectorOptions` in
   `STREAM_MODE` and fed CameraX `ImageProxy` frames (YUV_420_888).
2. The subject stands at a known reference distance (we use the ARCore
   session's first hit-test against a detected floor plane — same
   approach as Google's Measure app — or the user-input height for a
   pure-2D fallback).
3. Each landmark's 2D pixel position is unprojected through the camera
   intrinsics; the resulting ray is intersected with a vertical plane
   at the reference distance, giving world-space cm. Circumferences
   come from ANSUR II regressions (chest ≈ 2.15× shoulder, etc.).

**Run**
```sh
./gradlew :app:installDebug
adb shell am start -n io.xtinct.fvbr1ck/.MainActivity
```

**Module map**

| Package | Purpose |
|---|---|
| `models/` | Pure value types — `FabricType`, `Garment`, `Outfit`, `BodyMeasurements`, `Catalog` |
| `outfitengine/` | `ColorHarmony` (HSL), `FabricVibes` (vibe groups), `OutfitScorer` (5★), `OutfitEngine` (tournament) |
| `designsystem/` | Theme tokens, monospaced HUD font, `StatusPill`, `HUDButton`, `GridBackground` |
| `scan/` | `BodyScanState`, `MeasurementExtractor` (ANSUR II regression + convex-hull mesh slice + depth-image sampling), `ArCoreSession`, `BodyScanCoordinator`, `ScanIntroScreen`, `BodyScanScreen` |
| `designer/` | Procedural `AvatarMesh`, `AvatarScene`, `FabricMaterial` (PBR), `AvatarPose`, `DesignerScreen` |
| `wardrobe/` | Room DB, `WardrobeStore`, `WardrobeScreen` |
| `photos/` | PhotoPicker (ActivityResultContracts) + capture via CameraX |
| `checkout/` | Multi-tender picker, 110% restocking notice, order summary |

**Notes**
- The 3D viewport uses **SceneView** (Compose-native wrapper around
  Sceneform/Filament). On ARCore-capable devices you can opt into the
  AR path; the rest of the app is fully usable without AR.
- The depth path requires a device on Google's
  [ARCore Depth-supported list](https://developers.google.com/ar/devices).
  Anything else gets the ML-Kit path. Either way, the user can always
  hit "Use Demo Dimensions" and continue.
- The data layer is intentionally thin — no network calls. Order
  submissions write a JSON file under the app's private dir that a
  future backend can ingest.

**File count**
```
~30 Kotlin sources
1 AndroidManifest, 1 themes.xml, 1 colors.xml, 1 strings.xml, 1 file_paths.xml
2 Gradle build files (project + app), 1 settings, 1 properties
```
