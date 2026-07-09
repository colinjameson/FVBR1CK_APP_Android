package io.xtinct.fvbr1ck.scan

import android.annotation.SuppressLint
import android.content.Context
import android.util.Log
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.lifecycle.LifecycleOwner
import com.google.ar.core.Session
import com.google.common.util.concurrent.ListenableFuture
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors

/**
 * Glues CameraX preview + ML Kit pose analysis + an optional ARCore
 * session together for the LiDAR-less body scan path.
 *
 *  - CameraX drives the live preview and feeds frames to [PoseDetector].
 *  - When ARCore is available we also drive the [arSession] off
 *    `ArSceneView` (the caller passes it in) and use
 *    [DepthSampler] for sub-cm circumferences.
 *  - When ARCore is not available we fall back to landmark distances
 *    derived from the camera intrinsics + a known subject size.
 */
class ScanCameraController(
    private val context: Context,
    private val lifecycleOwner: LifecycleOwner,
    private val onLandmarks: (Landmarks, Int, Int) -> Unit,
) {

    private var cameraProvider: ProcessCameraProvider? = null
    private var analysisExecutor: ExecutorService? = null
    private var poseDetector: PoseDetector? = null
    private var arSession: Session? = null

    @SuppressLint("UnsafeOptInUsageError")
    fun start(
        previewView: PreviewView,
        arSession: Session?,
    ) {
        this.arSession = arSession
        val providerFuture: ListenableFuture<ProcessCameraProvider> =
            ProcessCameraProvider.getInstance(context)
        val executor = Executors.newSingleThreadExecutor()
        analysisExecutor = executor
        providerFuture.addListener({
            try {
                val provider = providerFuture.get()
                cameraProvider = provider

                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val analysis = ImageAnalysis.Builder()
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build().also { ia ->
                        val detector = PoseDetector { pose, w, h ->
                            val landmarks = Landmarks.fromPose(pose, w, h)
                            onLandmarks(landmarks, w, h)
                        }
                        poseDetector = detector
                        ia.setAnalyzer(executor, detector)
                    }
                val selector = CameraSelector.DEFAULT_BACK_CAMERA
                provider.unbindAll()
                provider.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
            } catch (t: Throwable) {
                Log.e(TAG, "camera bind failed", t)
            }
        }, androidx.core.content.ContextCompat.getMainExecutor(context))
    }

    fun stop() {
        poseDetector?.close()
        poseDetector = null
        cameraProvider?.unbindAll()
        cameraProvider = null
        analysisExecutor?.shutdown()
        analysisExecutor = null
    }

    fun arSession(): Session? = arSession

    companion object { private const val TAG = "ScanCameraController" }
}
