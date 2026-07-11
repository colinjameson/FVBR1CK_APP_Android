package io.xtinct.fvbr1ck.scan

import android.content.Context
import com.google.ar.core.ArCoreApk
import io.xtinct.fvbr1ck.models.BodyMeasurements

/**
 * Scan state model — mirrors `BodyScanCoordinator.Phase` in the iOS app.
 * The state machine drives the scan UI; the actual ARCore / CameraX
 * session reports into it via `update`.
 */
sealed class BodyScanState {
    object Idle : BodyScanState()
    object Searching : BodyScanState()
    data class Capturing(val progress: Float) : BodyScanState()
    data class Done(val measurements: BodyMeasurements) : BodyScanState()
    data class Error(val message: String) : BodyScanState()
}

/**
 * Capability detection result. Android phones have wildly different
 * depth-sensing hardware; we use this to choose between ARCore, a
 * plain CameraX + anthropometric fallback, or Demo Mode.
 */
data class ScanCapabilities(
    val arCoreSupported: Boolean,
    val depthSupported: Boolean,
    val cameraXReady: Boolean
) {
    val canUseLidar: Boolean get() = arCoreSupported && depthSupported
    val canUseColorOnly: Boolean get() = arCoreSupported
    val demoOnly: Boolean get() = !arCoreSupported

    companion object {
        /**
         * Probe the running device. Safe to call from `onCreate`; does not
         * block on the ARCore install flow (the user-facing prompt lives
         * elsewhere in the scan screen).
         */
        fun fromContext(context: Context): ScanCapabilities {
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
    }
}
