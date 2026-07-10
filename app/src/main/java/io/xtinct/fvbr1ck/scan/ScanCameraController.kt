package io.xtinct.fvbr1ck.scan

import android.annotation.SuppressLint
import android.content.Context
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.lifecycle.LifecycleOwner
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions
import java.util.concurrent.Executors

/**
 * CameraX bridge used by [BodyScanCoordinator] when the device has no
 * depth-capable ARCore session — opens a back-camera preview, runs
 * ML Kit BlazePose on each frame, and invokes [onFrame] with the
 * pose landmarks plus the camera intrinsics the scan pipeline needs
 * to project 2D landmarks into world units.
 */
class ScanCameraController(
    private val context: Context,
) {
    data class Intrinsics(
        val width: Int,
        val height: Int,
        val focalLength: Float,
    )

    private var provider: ProcessCameraProvider? = null
    private var executor: java.util.concurrent.ExecutorService? = null
    private var lifecycleOwner: LifecycleOwner? = null
    private var intrinsics: Intrinsics = Intrinsics(640, 480, 500f)

    @SuppressLint("UnsafeOptInUsageError")
    fun start(
        lifecycleOwner: LifecycleOwner,
        selector: CameraSelector = CameraSelector.DEFAULT_BACK_CAMERA,
        onFrame: (ImageProxy, Intrinsics) -> Unit,
    ) {
        this.lifecycleOwner = lifecycleOwner
        val pool = Executors.newSingleThreadExecutor()
        executor = pool
        val options = AccuratePoseDetectorOptions.Builder()
            .setDetectorMode(AccuratePoseDetectorOptions.STREAM_MODE)
            .build()
        val detector = PoseDetection.getClient(options)
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            val cp = future.get()
            provider = cp
            val preview = Preview.Builder().build()
            val analysis = ImageAnalysis.Builder()
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            analysis.setAnalyzer(pool) { image ->
                val media = image.image
                if (media != null) {
                    val input = InputImage.fromMediaImage(media, image.imageInfo.rotationDegrees)
                    val w = input.width
                    val h = input.height
                    intrinsics = Intrinsics(
                        width = w,
                        height = h,
                        focalLength = w * 0.7f, // ~70° horizontal FOV, default
                    )
                    detector.process(input)
                        .addOnSuccessListener { _ -> onFrame(image, intrinsics) }
                        .addOnFailureListener { image.close() }
                        .addOnCompleteListener { /* close handled in success/failure */ }
                } else {
                    image.close()
                }
            }
            try {
                cp.unbindAll()
                cp.bindToLifecycle(lifecycleOwner, selector, preview, analysis)
            } catch (_: Throwable) {
                // Camera unavailable — the HUD still works for demo mode.
            }
        }, androidx.core.content.ContextCompat.getMainExecutor(context))
    }

    fun stop() {
        provider?.unbindAll()
        provider = null
        executor?.shutdown()
        executor = null
    }

    companion object {
        fun isAvailable(context: Context): Boolean =
            try {
                ProcessCameraProvider.getInstance(context).get() != null
            } catch (_: Throwable) { false }
    }
}
