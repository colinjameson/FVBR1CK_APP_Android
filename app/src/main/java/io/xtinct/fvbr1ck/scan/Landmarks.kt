package io.xtinct.fvbr1ck.scan

import com.google.mlkit.vision.pose.Pose
import com.google.mlkit.vision.pose.PoseLandmark

/**
 * Normalised 2D body landmarks coming out of ML Kit's Pose model.
 * Coordinates are in the [0..1] range with origin at the top-left,
 * matching the ARCore depth image's pixel grid (which the depth
 * sampler also reads in the same normalised space).
 */
data class Landmarks(
    val nose: Point?,
    val leftShoulder: Point?,
    val rightShoulder: Point?,
    val leftElbow: Point?,
    val rightElbow: Point?,
    val leftWrist: Point?,
    val rightWrist: Point?,
    val leftHip: Point?,
    val rightHip: Point?,
    val leftKnee: Point?,
    val rightKnee: Point?,
    val leftAnkle: Point?,
    val rightAnkle: Point?,
) {
    val hasUpper: Boolean
        get() = nose != null && leftShoulder != null && rightShoulder != null

    val hasLower: Boolean
        get() = leftHip != null && rightHip != null && leftAnkle != null

    /** Midpoint of left + right shoulder, used for shoulder axis. */
    val shoulderMid: Point?
        get() = mid(leftShoulder, rightShoulder)

    /** Midpoint of left + right hip, used for hip axis. */
    val hipMid: Point?
        get() = mid(leftHip, rightHip)

    /** Midpoint of left + right ankle, used for total height. */
    val ankleMid: Point?
        get() = mid(leftAnkle, rightAnkle)

    data class Point(val x: Float, val y: Float, val confidence: Float) {
        val u: Float get() = x
        val v: Float get() = y
    }

    companion object {
        fun fromPose(pose: Pose, imageW: Int, imageH: Int): Landmarks {
            fun p(type: Int): Point? {
                val lm = pose.getPoseLandmark(type) ?: return null
                if (lm.position.z <= 0f) return null
                val inFrame = pose.getPoseLandmark(type)?.inFrameLikelihood ?: 0f
                if (inFrame < 0.5f) return null
                val x = (lm.position.x / imageW).coerceIn(0f, 1f)
                val y = (lm.position.y / imageH).coerceIn(0f, 1f)
                return Point(x, y, inFrame)
            }
            return Landmarks(
                nose          = p(PoseLandmark.NOSE),
                leftShoulder  = p(PoseLandmark.LEFT_SHOULDER),
                rightShoulder = p(PoseLandmark.RIGHT_SHOULDER),
                leftElbow     = p(PoseLandmark.LEFT_ELBOW),
                rightElbow    = p(PoseLandmark.RIGHT_ELBOW),
                leftWrist     = p(PoseLandmark.LEFT_WRIST),
                rightWrist    = p(PoseLandmark.RIGHT_WRIST),
                leftHip       = p(PoseLandmark.LEFT_HIP),
                rightHip      = p(PoseLandmark.RIGHT_HIP),
                leftKnee      = p(PoseLandmark.LEFT_KNEE),
                rightKnee     = p(PoseLandmark.RIGHT_KNEE),
                leftAnkle     = p(PoseLandmark.LEFT_ANKLE),
                rightAnkle    = p(PoseLandmark.RIGHT_ANKLE),
            )
        }

        private fun mid(a: Point?, b: Point?): Point? {
            if (a == null || b == null) return null
            return Point((a.x + b.x) / 2f, (a.y + b.y) / 2f, minOf(a.confidence, b.confidence))
        }
    }
}
