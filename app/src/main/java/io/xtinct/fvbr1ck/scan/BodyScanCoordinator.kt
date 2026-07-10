package io.xtinct.fvbr1ck.scan

import android.app.Activity
import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.lifecycle.LifecycleOwner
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

class BodyScanCoordinator(private val context: Context) : ViewModel() {

    private val _state = MutableStateFlow<BodyScanState>(BodyScanState.Idle)
    val state: StateFlow<BodyScanState> = _state.asStateFlow()

    private val _caps = MutableStateFlow(detectCapabilities())
    val capabilities: StateFlow<ScanCapabilities> = _caps.asStateFlow()

    private var session: Session? = null
    private var scanCamera: ScanCameraController? = null

    private var lastLandmarks: Landmarks? = null
    private var lastSnapshot: DepthSnapshot? = null
    private var captureFrames = 0
    private val targetFrames = 120

    fun detectCapabilities(): ScanCapabilities {
        val arAvailable = try {
            ArCoreApk.getInstance().checkAvailability(context) ==
                ArCoreApk.Availability.SUPPORTED_INSTALLED
        } catch (_: Throwable) { false }
        val cameraX = ScanCameraController.isAvailable(context)
        return ScanCapabilities(
            arCoreSupported = arAvailable,
            depthSupported = arAvailable,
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
                } catch (_: NoClassDefFoundError) {
                    // ARCore APK is not installed on the device. The
                    // outer checkAvailability should have caught this,
                    // but if the APK was uninstalled between the probe
                    // and the Session() call, fall through to CameraX.
                    android.util.Log.w(
                        "BodyScanCoordinator",
                        "ARCore classes missing at runtime; using CameraX fallback"
                    )
                    startCameraXPath(activity)
                } catch (e: UnavailableException) {
                    _state.value = BodyScanState.Error(e.message ?: "ARCore unavailable")
                    return@launch
                }
            } else {
                startCameraXPath(activity)
            }

            lastLandmarks = null
            lastSnapshot = null
            captureFrames = 0
            _state.value = BodyScanState.Searching
        }
    }

    fun stop() {
        session?.pause()
        scanCamera?.stop()
    }

    private fun startCameraXPath(activity: Activity) {
        val owner = activity as? LifecycleOwner ?: return
        val cam = ScanCameraController(context)
        cam.start(lifecycleOwner = owner, onFrame = { _, intrinsics ->
            lastSnapshot = DepthSnapshot.flat(intrinsics.width, intrinsics.height)
            advance(lastSnapshot!!, lastLandmarks ?: return@start, focalLen = intrinsics.focalLength)
        })
        scanCamera = cam
    }

    fun commitDemoScan() {
        _state.value = BodyScanState.Done(MeasurementExtractor.demo())
    }

    fun onArFrame(arSession: Session) {
        val frame = arSession.update()
        if (frame.getCamera().trackingState != TrackingState.TRACKING) return
        val landmarks = lastLandmarks ?: return
        val snapshot = DepthSnapshot.flat(640, 480)
        lastSnapshot = snapshot
        advance(snapshot, landmarks, focalLen = 500f)
    }

    private fun advance(
        snapshot: DepthSnapshot,
        landmarks: Landmarks,
        focalLen: Float,
    ) {
        when (_state.value) {
            is BodyScanState.Idle, is BodyScanState.Searching -> {
                captureFrames = 0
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
        scanCamera?.stop()
    }
}
