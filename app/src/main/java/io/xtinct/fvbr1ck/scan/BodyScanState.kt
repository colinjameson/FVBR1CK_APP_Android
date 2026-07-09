package io.xtinct.fvbr1ck.scan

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
}
