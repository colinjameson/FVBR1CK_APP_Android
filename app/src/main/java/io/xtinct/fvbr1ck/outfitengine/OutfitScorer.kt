package io.xtinct.fvbr1ck.outfitengine

import io.xtinct.fvbr1ck.models.Garment
import io.xtinct.fvbr1ck.models.Outfit

/**
 * 5-star outfit scoring, ported from `OutfitScorer.swift`.
 */
data class OutfitScore(
    val score: Double,
    val stars: Int,
    val label: String,
    val colorHarmony: Double,
    val fabricVibe: Double,
    val sizeConsistency: Double
)

object OutfitScorer {
    private const val W_COLOR = 0.40
    private const val W_FABRIC = 0.35
    private const val W_SIZE = 0.25

    private val sizeGroups = mapOf(
        "xxs" to 0, "xs" to 0,
        "s" to 1,
        "m" to 2,
        "l" to 3,
        "xl" to 4, "xxl" to 4, "2xl" to 4,
        "one size" to 5, "os" to 5
    )

    private fun normSizeGroup(size: String?): Int? {
        if (size.isNullOrBlank()) return null
        val s = size.trim().lowercase()
        sizeGroups[s]?.let { return it }
        // Numeric sizes: extract first run of digits (e.g. "32x30" → 32, "us 9" → 9).
        val numRun = s.dropWhile { !it.isDigit() }.takeWhile { it.isDigit() }
        return numRun.toIntOrNull()
    }

    private fun sizeConsistencyScore(outfit: Outfit): Double {
        val groups = outfit.items.mapNotNull { normSizeGroup(it.size) }
        if (groups.size < 2) return 1.0
        val mn = groups.min()
        val mx = groups.max()
        return if (mn == mx) 1.0 else 0.5
    }

    private val colorRows = listOf(
        0.85 to "Perfect color harmony",
        0.65 to "Good color balance",
        0.40 to "Acceptable color mix",
        0.00 to "Color clash risk"
    )
    private val fabricRows = listOf(
        0.85 to "Great fabric harmony",
        0.55 to "Mixed fabric vibes",
        0.00 to "Fabric vibe mismatch"
    )
    private val sizeRows = listOf(
        0.85 to "Matched sizes",
        0.55 to "Close sizes",
        0.00 to "Size mismatch"
    )

    private fun pickLabel(rows: List<Pair<Double, String>>, value: Double): String {
        for ((t, text) in rows) if (value >= t) return text
        return rows.last().second
    }

    private fun buildLabel(color: Double, fabric: Double, size: Double): String {
        val parts = mutableListOf<String>()
        val best = maxOf(color, fabric, size)
        val worst = minOf(color, fabric, size)

        if (best == color && color >= 0.65) parts.add(pickLabel(colorRows, color))
        if (best == fabric && fabric >= 0.65) parts.add(pickLabel(fabricRows, fabric))

        if (worst < 0.50) {
            val worstLabel = when (worst) {
                color  -> pickLabel(colorRows, color)
                fabric -> pickLabel(fabricRows, fabric)
                else   -> pickLabel(sizeRows, size)
            }
            if (worstLabel !in parts) parts.add(worstLabel)
        }

        return if (parts.isEmpty()) "Balanced look" else parts.joinToString(" · ")
    }

    fun score(outfit: Outfit): OutfitScore {
        if (outfit.items.isEmpty()) {
            return OutfitScore(0.0, 1, "No items selected", 0.0, 0.0, 0.0)
        }
        val color  = ColorHarmony.harmonyScore(outfit.items.map { it.colorHex })
        val fabric = FabricVibes.vibeScore(outfit.items.map { it.fabricType })
        val size   = sizeConsistencyScore(outfit)

        val composite = color * W_COLOR + fabric * W_FABRIC + size * W_SIZE
        val stars = (composite * 5).let { (it).coerceIn(0.0, 5.0) }.let { kotlin.math.ceil(it).toInt().coerceIn(1, 5) }
        val label = buildLabel(color, fabric, size)
        return OutfitScore(composite, stars, label, color, fabric, size)
    }
}
