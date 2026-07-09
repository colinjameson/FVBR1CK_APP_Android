package io.xtinct.fvbr1ck.scan

import kotlin.math.abs

/**
 * One frame's worth of depth data, agnostic to where it came from
 * (ARCore depth image, ML Kit scene-3d estimation, or a 2D pinhole
 * fallback). All coordinates are world-space metres relative to the
 * camera at capture time.
 *
 * Two representations are stored so the measurement extractor can
 * pick the one that fits:
 *   - [points]   — full 3D world points, used for horizontal-slice
 *                  circumferences.
 *   - [lookup]   — a 2D image map of metres-per-pixel depth, used to
 *                  resolve the world coordinate of a landmark.
 */
class DepthSnapshot(
    val width: Int,
    val height: Int,
    private val points: List<FloatArray>,
    private val depthMap: FloatArray?,  // row-major, in metres
    private val rowStride: Int,
) {
    fun isUsable(): Boolean = points.isNotEmpty() || (depthMap != null)

    /** Returns world points whose Y is within `band` metres of [yMeters]. */
    fun pointsInBand(yMeters: Float, band: Float): List<FloatArray> =
        if (points.isNotEmpty()) {
            points.filter { abs(it[1] - yMeters) <= band }
        } else {
            // Fall back to synthesised points from the 2D depth map.
            val out = ArrayList<FloatArray>(1024)
            val stride = rowStride
            for (y in 0 until height step 4) {
                for (x in 0 until width step 4) {
                    val d = depthMap!![y * stride + x]
                    if (d <= 0f || !d.isFinite()) continue
                    val wx = (x - width / 2f) * 0.01f
                    val wy = (height / 2f - y) * 0.01f
                    if (abs(wy - yMeters) <= band) out.add(floatArrayOf(wx, wy, d))
                }
            }
            out
        }

    /** World coordinate of a pixel — or null if no depth sample exists. */
    fun worldPointAt(px: Float, py: Float): FloatArray? {
        val map = depthMap ?: return null
        val ix = px.toInt().coerceIn(0, width - 1)
        val iy = py.toInt().coerceIn(0, height - 1)
        val d = map[iy * rowStride + ix]
        if (d <= 0f || !d.isFinite()) return null
        val wx = (ix - width / 2f) * 0.01f
        val wy = (height / 2f - iy) * 0.01f
        return floatArrayOf(wx, wy, d)
    }

    /** Approximate metres to the subject (median world-Z of all points). */
    fun estimatedDistance(landmark: Landmarks.Point?): Double? {
        if (landmark == null) return null
        worldPointAt(landmark.x, landmark.y)?.let { return it[2].toDouble() }
        if (points.isEmpty()) return null
        val zs = points.map { it[2] }.sorted()
        return zs[zs.size / 2].toDouble()
    }

    companion object {
        /** Empty placeholder; measurement extractor will fall back to
         *  anthropometric regression only. */
        fun empty(): DepthSnapshot = DepthSnapshot(0, 0, emptyList(), null, 0)
    }
}
