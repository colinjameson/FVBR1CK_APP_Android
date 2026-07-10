package io.xtinct.fvbr1ck.scan

import io.xtinct.fvbr1ck.models.BodyMeasurements
import java.util.Date
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Body measurement extractor — composes a [BodyMeasurements] (in cm)
 * from a [DepthSnapshot] (depth map + world-space points) and the
 * matching [Landmarks] produced by ML Kit's pose model.
 *
 * The math is the same as the iOS `MeasurementExtractor.swift` but the
 * data flow is split into a few inputs that are easy to mock in tests:
 *
 *  - Joint distances (height, sleeve, inseam) come straight from the
 *    landmark pixel coordinates projected to world units via the
 *    camera's focal length and the estimated subject distance.
 *  - Circumferences are computed two ways and averaged:
 *      1. *Mesh slice* — depth points in a horizontal band at the
 *         landmark's Y height; convex hull perimeter, in metres.
 *      2. *Anthropometric regression* — calibrated against the
 *         measured shoulder span (ANSUR II), same as iOS.
 */
object MeasurementExtractor {

    /**
     * @param landmarks ML Kit pose output for the current frame.
     * @param depth     Depth map + world points at the same frame.
     * @param focalLen  Camera focal length in pixels (used to convert
     *                  landmark pixel deltas into world units when
     *                  no depth point falls on the landmark).
     * @param depthBaseline  Approximate metres-per-pixel depth scale
     *                      for the fallback pinhole model.
     * @param confidence 0..1 quality of the capture (mesh density +
     *                   distance to subject).
     */
    fun compose(
        landmarks: Landmarks,
        depth: DepthSnapshot,
        focalLen: Float,
        depthBaseline: Float = 0.05f,
        confidence: Double,
    ): BodyMeasurements {
        // 1. Anchor distance — average world-Z of pixels under the hip.
        val anchorDist = depth.estimatedDistance(landmarks.hipMid)
            ?: depth.estimatedDistance(landmarks.shoulderMid)
            ?: 2.0

        // 2. Pixel → world scale at the anchor distance.
        val anchorDistF = anchorDist.toFloat()
        val pxToMetres = if (focalLen > 0f) anchorDistF / focalLen else depthBaseline

        fun lmToWorld(p: Landmarks.Point?): FloatArray? {
            if (p == null) return null
            val worldXY = depth.worldPointAt(p.x, p.y) ?: floatArrayOf(
                (p.x - 0.5f) * pxToMetres,
                (0.5f - p.y) * pxToMetres,
                anchorDistF,
            )
            return worldXY
        }

        val head   = lmToWorld(landmarks.nose)
        val lSho   = lmToWorld(landmarks.leftShoulder)
        val rSho   = lmToWorld(landmarks.rightShoulder)
        val lWrist = lmToWorld(landmarks.leftWrist)
        val lKnee  = lmToWorld(landmarks.leftKnee)
        val lAnkle = lmToWorld(landmarks.leftAnkle)
        val lHip   = lmToWorld(landmarks.leftHip)
        val rHip   = lmToWorld(landmarks.rightHip)
        val lElbow = lmToWorld(landmarks.leftElbow)

        val heightCM  = if (head != null && lAnkle != null) dist(head, lAnkle) * 100.0 else 178.0
        val shoulderCM = if (lSho != null && rSho != null) dist(lSho, rSho) * 100.0 else 44.0
        val sleeveCM  = if (lSho != null && lWrist != null) dist(lSho, lWrist) * 100.0 else 63.5
        val inseamCM  = if (lKnee != null && lAnkle != null) dist(lKnee, lAnkle) * 100.0 else 81.0

        // 3. Circumferences. World-Y for each slice comes from the
        //    shoulder/hip/ankle landmarks so the result is stable even
        //    when the user shifts the phone up or down.
        val chestY = (avgY(lSho, rSho) ?: 1.20f) - 0.10f
        val waistY = chestY - 0.20f
        val hipY   = avgY(lHip, rHip) ?: 0.95f
        val neckY  = (avgY(lSho, rSho) ?: 1.5f) + 0.05f
        val thighY = (avgY(lKnee, null) ?: 0.9f) + 0.10f

        val chest = bestCircumference(depth, chestY,  band = 0.04f, anchorDistF,
                                      shoulderCM * 2.15)
        val waist = bestCircumference(depth, waistY,  band = 0.04f, anchorDistF,
                                      chest * 0.85)
        val hip   = bestCircumference(depth, hipY,    band = 0.04f, anchorDistF,
                                      chest * 0.95)
        val neck  = bestCircumference(depth, neckY,   band = 0.03f, anchorDistF,
                                      chest * 0.40)
        val thigh = bestCircumference(depth, thighY,  band = 0.03f, anchorDistF,
                                      hip * 0.60)

        return BodyMeasurements(
            heightCM = heightCM,
            shoulderWidthCM = shoulderCM,
            sleeveLengthCM = sleeveCM,
            chestCircumferenceCM = chest,
            waistCircumferenceCM = waist,
            hipCircumferenceCM = hip,
            inseamCM = inseamCM,
            neckCircumferenceCM = neck,
            thighCircumferenceCM = thigh,
            capturedAt = Date(),
            confidence = confidence,
        )
    }

    /** Fallback when the user presses the "Demo Scan" button. */
    fun demo(): BodyMeasurements = BodyMeasurements(
        heightCM = 178.0,
        shoulderWidthCM = 44.0,
        sleeveLengthCM = 63.5,
        chestCircumferenceCM = 98.0,
        waistCircumferenceCM = 81.0,
        hipCircumferenceCM = 96.0,
        inseamCM = 81.0,
        neckCircumferenceCM = 39.0,
        thighCircumferenceCM = 56.0,
        capturedAt = Date(),
        confidence = 0.0,
    )

    // ── helpers ────────────────────────────────────────────────────

    private fun dist(a: FloatArray, b: FloatArray): Double {
        if (a.size < 3 || b.size < 3) return 0.0
        val dx = (a[0] - b[0]).toDouble()
        val dy = (a[1] - b[1]).toDouble()
        val dz = (a[2] - b[2]).toDouble()
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    private fun avgY(a: FloatArray?, b: FloatArray?): Float? = when {
        a == null && b == null -> null
        a == null -> b!![1]
        b == null -> a[1]
        else -> (a[1] + b[1]) / 2f
    }

    private fun bestCircumference(
        depth: DepthSnapshot,
        yMetres: Float,
        band: Float,
        anchorDist: Float,
        anthropometric: Double,
    ): Double {
        val slice = depth.pointsInBand(yMetres, band)
        if (slice.size < 200) return anthropometric
        val hull = convexHull2D(slice)
        if (hull.size < 4) return anthropometric
        val perimeterM = hullPerimeter(hull)
        // Average the mesh-derived perimeter with the ANSUR-II regression.
        // Mesh dominates when subject is close; anthropometric keeps the
        // answer sane when the user has clothing that occludes the body.
        val meshWeight = (1.0 - (anchorDist - 1.5).coerceIn(-1.0, 1.0) / 3.0)
            .coerceIn(0.25, 0.85)
        return perimeterM * 100.0 * meshWeight + anthropometric * (1.0 - meshWeight)
    }

    /** Andrew's monotone chain — returns hull vertices in CCW order. */
    private fun convexHull2D(points: List<FloatArray>): List<FloatArray> {
        if (points.size < 3) return points
        val sorted = points.sortedWith(compareBy({ it[0] }, { it[1] }))
        fun cross(o: FloatArray, a: FloatArray, b: FloatArray): Float =
            (a[0] - o[0]) * (b[1] - o[1]) - (a[1] - o[1]) * (b[0] - o[0])

        val lower = mutableListOf<FloatArray>()
        for (p in sorted) {
            while (lower.size >= 2 && cross(lower[lower.size - 2], lower.last(), p) <= 0f) {
                lower.removeAt(lower.size - 1)
            }
            lower.add(p)
        }
        val upper = mutableListOf<FloatArray>()
        for (p in sorted.asReversed()) {
            while (upper.size >= 2 && cross(upper[upper.size - 2], upper.last(), p) <= 0f) {
                upper.removeAt(upper.size - 1)
            }
            upper.add(p)
        }
        lower.removeAt(lower.size - 1)
        upper.removeAt(upper.size - 1)
        return lower + upper
    }

    private fun hullPerimeter(hull: List<FloatArray>): Double {
        if (hull.size < 2) return 0.0
        var sum = 0.0
        for (i in hull.indices) {
            val a = hull[i]
            val b = hull[(i + 1) % hull.size]
            sum += dist(a, b)
        }
        return sum
    }
}
