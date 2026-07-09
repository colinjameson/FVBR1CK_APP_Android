package io.xtinct.fvbr1ck.scan

import android.media.Image
import com.google.ar.core.Frame
import kotlin.math.max
import kotlin.math.min

/**
 * Pulls a world-space depth sample at a 2D normalized [u,v] point
 * (0..1, with origin bottom-left) from an ARCore [Frame].
 *
 * On devices without the Depth API the function returns `null` and the
 * caller falls back to landmark distances derived from the camera
 * intrinsics + a known body proportion.
 */
object DepthSampler {

    fun sampleMeters(frame: Frame, u: Double, v: Double): Float? {
        val image: Image = try {
            frame.acquireDepthImage16Bits()
        } catch (_: Throwable) {
            return null
        }
        try {
            val w = image.width
            val h = image.height
            val x = (u.coerceIn(0.0, 1.0) * (w - 1)).toInt()
            val y = (v.coerceIn(0.0, 1.0) * (h - 1)).toInt()
            val plane = image.planes[0]
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val buffer = plane.buffer
            val offset = y * rowStride + x * pixelStride
            if (offset + 2 > buffer.limit()) return null
            val lo = buffer.get(offset).toInt() and 0xFF
            val hi = buffer.get(offset + 1).toInt() and 0xFF
            val raw = (hi shl 8) or lo
            // ARCore returns millimetres for DEPTH16.
            return if (raw <= 0) null else raw / 1000f
        } finally {
            image.close()
        }
    }

    /** Average depth over a small box, useful for the body axis samples. */
    fun sampleBoxMeters(frame: Frame, cu: Double, cv: Double, radiusPx: Int = 8): Float? {
        val image: Image = try {
            frame.acquireDepthImage16Bits()
        } catch (_: Throwable) {
            return null
        }
        try {
            val w = image.width
            val h = image.height
            val cx = (cu.coerceIn(0.0, 1.0) * (w - 1)).toInt()
            val cy = (cv.coerceIn(0.0, 1.0) * (h - 1)).toInt()
            val plane = image.planes[0]
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val buffer = plane.buffer
            var sum = 0L
            var n = 0
            for (dy in -radiusPx..radiusPx) {
                for (dx in -radiusPx..radiusPx) {
                    val x = cx + dx
                    val y = cy + dy
                    if (x < 0 || x >= w || y < 0 || y >= h) continue
                    val off = y * rowStride + x * pixelStride
                    if (off + 2 > buffer.limit()) continue
                    val lo = buffer.get(off).toInt() and 0xFF
                    val hi = buffer.get(off + 1).toInt() and 0xFF
                    val raw = (hi shl 8) or lo
                    if (raw > 0) {
                        sum += raw
                        n++
                    }
                }
            }
            if (n == 0) return null
            return sum.toFloat() / (n * 1000f)
        } finally {
            image.close()
        }
    }

    /** Bounding box of valid depth pixels (in image coords) — used to
     *  scale the silhouette into a real-world width. */
    fun silhouetteBounds(frame: Frame, near: Float = 0.4f, far: Float = 4.0f): SilhouetteBounds? {
        val image: Image = try {
            frame.acquireDepthImage16Bits()
        } catch (_: Throwable) {
            return null
        }
        try {
            val w = image.width
            val h = image.height
            val plane = image.planes[0]
            val rowStride = plane.rowStride
            val pixelStride = plane.pixelStride
            val buffer = plane.buffer
            var minX = w; var maxX = -1; var minY = h; var maxY = -1
            for (y in 0 until h step 4) {
                for (x in 0 until w step 4) {
                    val off = y * rowStride + x * pixelStride
                    if (off + 2 > buffer.limit()) continue
                    val lo = buffer.get(off).toInt() and 0xFF
                    val hi = buffer.get(off + 1).toInt() and 0xFF
                    val raw = (hi shl 8) or lo
                    if (raw <= 0) continue
                    val meters = raw / 1000f
                    if (meters !in near..far) continue
                    minX = min(minX, x); maxX = max(maxX, x)
                    minY = min(minY, y); maxY = max(maxY, y)
                }
            }
            if (maxX < 0) return null
            return SilhouetteBounds(minX, minY, maxX, maxY, w, h)
        } finally {
            image.close()
        }
    }

    data class SilhouetteBounds(
        val minX: Int, val minY: Int, val maxX: Int, val maxY: Int,
        val imageW: Int, val imageH: Int,
    ) {
        val widthPx: Int get() = maxX - minX
        val heightPx: Int get() = maxY - minY
    }
}
