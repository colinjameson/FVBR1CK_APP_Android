package io.xtinct.fvbr1ck.scan

import io.xtinct.fvbr1ck.models.BodyMeasurements
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Measurement extractor — mirrors `MeasurementExtractor.swift`.
 *
 * Two input paths:
 *   1. ARCore joint positions → direct lengths (height, sleeve, etc.)
 *   2. Either ARCore depth points or a projected CameraX point cloud →
 *      horizontal-slice circumferences via convex-hull perimeter.
 *
 * Output is always a `BodyMeasurements` in centimetres, same schema as
 * iOS so the rest of the app (designer, wardrobe) is portable.
 */
object MeasurementExtractor {

    data class Joints(
        val headTop: FloatArray, val neck: FloatArray, val chest: FloatArray,
        val waist: FloatArray, val hips: FloatArray,
        val leftShoulder: FloatArray, val rightShoulder: FloatArray,
        val leftWrist: FloatArray, val rightWrist: FloatArray,
        val leftKnee: FloatArray, val leftAnkle: FloatArray
    )

    /** World-space point cloud. Subsampled to keep memory sane. */
    class PointCloud(val maxPoints: Int = 40_000) {
        val points: MutableList<FloatArray> = mutableListOf()
        fun add(p: FloatArray) {
            if (points.size < maxPoints && p.size == 3) points.add(p.copyOf())
        }
        fun appendAll(seq: List<FloatArray>) {
            val budget = max(0, maxPoints - points.size)
            for (i in 0 until min(budget, seq.size)) points.add(seq[i].copyOf())
        }
    }

    /**
     * Composes a `BodyMeasurements` from a captured joint set + point
     * cloud + confidence score. Matches the iOS `compose(joints:cloud:confidence:)`.
     */
    fun compose(
        joints: Joints,
        cloud: PointCloud,
        confidence: Double
    ): BodyMeasurements {
        val heightCM = (dist(joints.headTop, joints.leftAnkle) * 100.0).toDouble()
        val shoulderCM = (dist(joints.leftShoulder, joints.rightShoulder) * 100.0).toDouble()
        val sleeveCM = (dist(joints.leftShoulder, joints.leftWrist) * 100.0).toDouble()
        val inseamCM = (dist(joints.leftKnee, joints.leftAnkle) * 100.0).toDouble()

        // Circumference estimation. Per-slice convex hull if mesh is dense,
        // anthropometric regression otherwise. The chosen value is whichever
        // is more confident.
        val chest = bestCircumference(
            slice = slicePoints(cloud, joints.chest[1], band = 0.03f),
            anthropometric = shoulderCM * 2.15,
            meshBudget = 200
        )
        val waist = bestCircumference(
            slice = slicePoints(cloud, joints.waist[1], band = 0.03f),
            anthropometric = chest * 0.85,
            meshBudget = 200
        )
        val hip = bestCircumference(
            slice = slicePoints(cloud, joints.hips[1], band = 0.03f),
            anthropometric = chest * 0.95,
            meshBudget = 200
        )
        val neck = bestCircumference(
            slice = slicePoints(cloud, joints.neck[1], band = 0.02f),
            anthropometric = chest * 0.40,
            meshBudget = 120
        )
        val thigh = bestCircumference(
            slice = slicePoints(cloud, joints.leftKnee[1] + 0.10f, band = 0.02f),
            anthropometric = hip * 0.60,
            meshBudget = 120
        )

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
            capturedAt = System.currentTimeMillis(),
            confidence = confidence
        )
    }

    /** Demo / no-ARCore fallback. Same numbers as iOS `BodyMeasurements.demo`. */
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
        capturedAt = System.currentTimeMillis(),
        confidence = 0.0
    )

    // ── Helpers ────────────────────────────────────────────────────────

    private fun dist(a: FloatArray, b: FloatArray): Double {
        val dx = (a[0] - b[0]).toDouble()
        val dy = (a[1] - b[1]).toDouble()
        val dz = (a[2] - b[2]).toDouble()
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    private fun slicePoints(cloud: PointCloud, y: Float, band: Float): List<FloatArray> =
        cloud.points.filter { abs(it[1] - y) <= band }

    private fun bestCircumference(
        slice: List<FloatArray>,
        anthropometric: Double,
        meshBudget: Int
    ): Double {
        if (slice.size < meshBudget) return anthropometric
        val hull = convexHull2D(slice)
        val perimeter = hullPerimeter(hull)
        // Average the two estimates. Anthropometric regression is calibrated
        // to ANSUR II — averaging smooths the per-frame noise from the hull.
        return (perimeter * 100.0 + anthropometric) / 2.0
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
