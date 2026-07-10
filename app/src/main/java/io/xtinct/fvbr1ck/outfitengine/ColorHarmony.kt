package io.xtinct.fvbr1ck.outfitengine

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min

/**
 * Color harmony scoring, ported from `OutfitEngine/colorHarmony.ts`.
 *
 * Uses HSL distance on the color wheel. Lower spread → higher score.
 * Three-tier scoring:
 *   1.0  all hues within 30° (analogous)
 *   0.7  all hues within 60° or complementary pairs (120° ± 30°)
 *   0.4  otherwise
 * Bonuses for monochrome and neutral matches.
 */
object ColorHarmony {
    fun harmonyScore(hexColors: List<String>): Double {
        if (hexColors.isEmpty()) return 0.0
        // Parse each color once; reuse the result for hue/lightness/saturation.
        val parsed = hexColors.map { parse(it) }
        if (parsed.all { it == null }) return 0.0

        val saturations = parsed.map { it?.saturation ?: 0.0 }
        if (saturations.average() < 0.10) return 0.95

        val hues = parsed.mapNotNull { it?.hue }
        if (hues.isEmpty()) return 0.95

        val lightnesses = parsed.map { it?.lightness ?: 0.5 }
        val lightnessSpread = lightnesses.max() - lightnesses.min()
        if (lightnessSpread < 0.08) return 1.0

        val hueSpread = circularSpread(hues)
        return when {
            hueSpread <= 30.0 -> 1.0
            hueSpread <= 60.0 -> 0.85
            complementaryMatch(hues) -> 0.7
            else -> max(0.4, 1.0 - (hueSpread - 60.0) / 200.0)
        }
    }

    private data class Hsl(val hue: Double?, val lightness: Double, val saturation: Double)

    private fun parse(hex: String): Hsl? {
        val rgb = hexToRgb(hex) ?: return null
        val (r, g, b) = rgb
        val maxV = max(r, max(g, b))
        val minV = min(r, min(g, b))
        val d = maxV - minV
        val hue = if (d == 0.0) null else {
            val raw = when (maxV) {
                r -> ((g - b) / d) % 6.0
                g -> ((b - r) / d) + 2.0
                else -> ((r - g) / d) + 4.0
            }
            val deg = raw * 60.0
            if (deg < 0) deg + 360.0 else deg
        }
        val lightness = (maxV + minV) / 2.0
        val saturation = when {
            maxV == minV -> 0.0
            lightness > 0.5 -> d / (2.0 - maxV - minV)
            else -> d / (maxV + minV)
        }
        return Hsl(hue, lightness, saturation)
    }

    private fun complementaryMatch(hues: List<Double>): Boolean {
        if (hues.size < 2) return false
        for (i in hues.indices) {
            for (j in i + 1 until hues.size) {
                val diff = abs(hues[i] - hues[j])
                val wrapped = min(diff, 360.0 - diff)
                if (wrapped in 90.0..150.0) return true
            }
        }
        return false
    }

    private fun circularSpread(values: List<Double>): Double {
        if (values.size < 2) return 0.0
        // Largest gap on the circle = "unoccupied" arc. Spread = 360 - that.
        val sorted = values.sorted()
        var maxGap = (360.0 - sorted.last()) + sorted.first()
        for (i in 1 until sorted.size) {
            val gap = sorted[i] - sorted[i - 1]
            if (gap > maxGap) maxGap = gap
        }
        return 360.0 - maxGap
    }

    private fun hexToRgb(hex: String): Triple<Double, Double, Double>? {
        val s = hex.removePrefix("#")
        if (s.length != 6) return null
        return try {
            val v = s.toLong(16)
            val r = ((v shr 16) and 0xFF) / 255.0
            val g = ((v shr 8) and 0xFF) / 255.0
            val b = (v and 0xFF) / 255.0
            Triple(r, g, b)
        } catch (_: NumberFormatException) { null }
    }
}
