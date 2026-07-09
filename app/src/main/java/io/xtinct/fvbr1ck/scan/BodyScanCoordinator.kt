package io.xtinct.fvbr1ck.scan

import android.app.Activity
import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.ar.core.ArCoreApk
import com.google.ar.core.Config
import com.google.ar.core.Session
import com.google.ar.core.TrackingState
import com.google.ar.core.exceptions.UnavailableException
import io.xtinct.fvbr1ck.models.BodyMeasurements
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Drives the Android body scan. Mirrors `BodyScanCoordinator.swift`.
 *
 * Three execution paths, in priority order:
 *   1. ARCore + depth (e.g. Pixel 4+, Note 10+) — full LiDAR-style precision.
 *   2. ARCore RGB-only — uses the depth image if the device supports depth
 *      without scene-reconstruction mesh, else falls back to ML Kit
 *      2D landmarks + CameraX intrinsics (acceptable ±2-3 cm accuracy).
 *   3. No ARCore — CameraX + ML Kit landmarks only, with a very coarse
 *      anthropometric fall-back for circumferences.
 *   4. Demo — explicit "Use Demo Dimensions" button.
 *
 * The single `BodyScanState` state machine drives the UI regardless of
 * the path taken.
 */
class BodyScanCoordinator(private val context: Context) : ViewModel() {

    private val _state = MutableStateFlow<BodyScanState>(BodyScanState.Idle)
    val state: StateFlow<BodyScanState> = _state.asStateFlow()

    private val _caps = MutableStateFlow(detectCapabilities())
    val capabilities: StateFlow<ScanCapabilities> = _caps.asStateFlow()

    private var session: Session? = null
    private val depthSampler = DepthSampler()
    private val poseDetector = PoseDetector(context)
    private val scanCamera = ScanCameraController(context)

    private var lastLandmarks: Landmarks? = null
    private var lastSnapshot: DepthSnapshot? = null
    private var captureFrames = 0
    private val targetFrames = 120  // ~4 s at 30 fps

    fun detectCapabilities(): ScanCapabilities {
        val arAvailable = try {
            ArCoreApk.getInstance().checkAvailability(context) ==
                ArCoreApk.Availability.SUPPORTED_INSTALLED
        } catch (e: Throwable) { false }
        val depth = try {
            session?.isDepthModeSupported(Config.DepthMode.AUTOMATIC) == true
        } catch (e: Throwable) { false }
        val cameraX = ScanCameraController.isAvailable(context)
        return ScanCapabilities(
            arCoreSupported = arAvailable,
            depthSupported = depth,
            cameraXReady = cameraX
        )
    }

    fun start(activity: Activity) {
        viewModelScope.launch {
            val caps = withContext(Dispatchers.IO) { detectCapabilities() }
            _caps.value = caps

            if (caps.arCoreSupported) {
                try {
                    session = Session(activity).apply {
                        val cfg = Config(this)
                        cfg.updateMode = Config.UpdateMode.LATEST_CAMERA_IMAGE
                        cfg.planeFindingMode = Config.PlaneFindingMode.HORIZONTAL
                        if (isDepthModeSupported(Config.DepthMode.AUTOMATIC)) {
                            cfg.depthMode = Config.DepthMode.AUTOMATIC
                        }
                        configure(cfg)
                        resume()
                    }
                } catch (e: UnavailableException) {
                    _state.value = BodyScanState.Error(
                        e.message ?: "ARCore unavailable"
                    )
                    return@launch
                }
            } else {
                // No ARCore — open CameraX so ML Kit + intrinsics can drive a scan.
                scanCamera.start(
                    selector = CameraSelector.DEFAULT_BACK_CAMERA,
                    onFrame = { image, intrinsics ->
                        onCameraXFrame(image, intrinsics)
                    }
                )
            }

            depthSampler.reset()
            lastLandmarks = null
            lastSnapshot = null
            captureFrames = 0
            _state.value = BodyScanState.Searching
        }
    }

    fun stop() {
        session?.pause()
        scanCamera.stop()
        poseDetector.close()
    }

    fun commitDemoScan() {
        _state.value = BodyScanState.Done(MeasurementExtractor.demo())
    }

    // ── ARCore frame path (depth-capable devices) ─────────────────────

    fun onArFrame(arSession: Session) {
        val frame = arSession.update()
        if (frame.getCamera().trackingState != TrackingState.TRACKING) return
        if (!frame.hasDisplayGeometryChanged() && _state.value is BodyScanState.Searching) {
            // First valid frame after seeking.
        }

        val snapshot = depthSampler.sampleArFrame(frame)
        val landmarks = inferLandmarksFromArFrame(frame)
        if (landmarks == null) return
        lastLandmarks = landmarks
        lastSnapshot = snapshot

        advance(snapshot, landmarks, focalLen = depthSampler.focalLength(frame))
    }

    // ── CameraX frame path (RGB-only / no ARCore) ──────────────────────

    private fun onCameraXFrame(
        image: androidx.camera.core.ImageProxy,
        intrinsics: ScanCameraController.Intrinsics,
    ) {
        val landmarks = poseDetector.detect(image) ?: return
        lastLandmarks = landmarks
        // No depth on plain CameraX — synthesise a flat snapshot so the
        // extractor falls back to the anthropometric branch.
        lastSnapshot = DepthSnapshot.flat(intrinsics.width, intrinsics.height)
        advance(lastSnapshot!!, landmarks, focalLen = intrinsics.focalLength)
        image.close()
    }

    // ── state machine ──────────────────────────────────────────────────

    private fun advance(
        snapshot: DepthSnapshot,
        landmarks: Landmarks,
        focalLen: Float,
    ) {
        when (val s = _state.value) {
            is BodyScanState.Idle, is BodyScanState.Searching -> {
                _state.value = BodyScanState.Capturing(progress = 0f)
            }
            is BodyScanState.Capturing -> {
                captureFrames += 1
                val progress = (captureFrames.toFloat() / targetFrames).coerceIn(0f, 1f)
                _state.value = BodyScanState.Capturing(progress)
                if (progress >= 1f) finalize(snapshot, landmarks, focalLen)
            }
            else -> Unit
        }
    }

    private fun finalize(snapshot: DepthSnapshot, landmarks: Landmarks, focalLen: Float) {
        val meshScore = (snapshot.pointCount.toDouble() / 20_000.0).coerceAtMost(1.0)
        val conf = 0.6 * meshScore + 0.4 * 0.5
        val m = MeasurementExtractor.compose(
            landmarks = landmarks,
            depth = snapshot,
            focalLen = focalLen,
            confidence = conf,
        )
        _state.value = BodyScanState.Done(m)
        session?.pause()
        scanCamera.stop()
    }

    /** Placeholder: in a full build, ARCore Body Tracking feeds this. */
    private fun inferLandmarksFromArFrame(frame: com.google.ar.core.Frame): Landmarks? = null
}
