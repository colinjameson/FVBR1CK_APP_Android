package io.xtinct.fvbr1ck.scan

import android.annotation.SuppressLint
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseDetection
import com.google.mlkit.vision.pose.defaults.PoseDetectorOptions
import com.google.mlkit.vision.pose.accurate.AccuratePoseDetectorOptions

/**
 * Wraps ML Kit's BlazePose detector in an [ImageAnalysis.Analyzer].
 *
 * The detector is built from `AccuratePoseDetectorOptions` with
 * `STREAM_MODE` so we can process the live CameraX frame stream without
 * re-allocating a model. Pose results are delivered on the main thread
 * via [onPose] for the scan UI to draw and the measurement extractor
 * to consume.
 */
class PoseDetector(
    private val onPose: (Pose, Int, Int) -> Unit,
    private val onEmpty: (Int, Int) -> Unit = { _, _ -> },
) : ImageAnalysis.Analyzer {

    private val options: AccuratePoseDetectorOptions = AccuratePoseDetectorOptions.Builder()
        .setDetectorMode(AccuratePoseDetectorOptions.STREAM_MODE)
        .build()

    private val detector = PoseDetection.getClient(options)

    @SuppressLint("UnsafeOptInUsageError")
    override fun analyze(imageProxy: ImageProxy) {
        val media = imageProxy.image
        if (media == null) {
            imageProxy.close()
            return
        }
        val input = InputImage.fromMediaImage(
            media, imageProxy.imageInfo.rotationDegrees
        )
        detector.process(input)
            .addOnSuccessListener { pose -> onPose(pose, input.width, input.height) }
            .addOnFailureListener { onEmpty(input.width, input.height) }
            .addOnCompleteListener { imageProxy.close() }
    }

    fun close() {
        runCatching { detector.close() }
    }
}

/** Lazy single-shot convenience for the intro/preview screens. */
class StaticPoseDetector {
    private val options: PoseDetectorOptions = PoseDetectorOptions.Builder()
        .setDetectorMode(PoseDetectorOptions.SINGLE_IMAGE_MODE)
        .build()
    private val detector = PoseDetection.getClient(options)

    fun detect(input: InputImage, onResult: (Pose?) -> Unit) {
        detector.process(input)
            .addOnSuccessListener(onResult)
            .addOnFailureListener { onResult(null) }
    }
}
