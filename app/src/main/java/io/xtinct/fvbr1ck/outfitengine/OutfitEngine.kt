package io.xtinct.fvbr1ck.outfitengine

import io.xtinct.fvbr1ck.models.FabricType
import io.xtinct.fvbr1ck.models.Garment
import io.xtinct.fvbr1ck.models.GarmentCategory
import io.xtinct.fvbr1ck.models.Outfit

/**
 * Smart outfit generator, ported from `OutfitEngine.swift`.
 * Scored tournament over random candidates, biased toward the user's
 * liked-vibe history, hard-skips any previously disliked combination.
 */
object OutfitEngine {

    private val REQUIRED = listOf(
        GarmentCategory.TOP, GarmentCategory.BOTTOM, GarmentCategory.SHOES
    )
    private val OPTIONAL = listOf(GarmentCategory.OUTERWEAR)
    private const val TOURNAMENT_SIZE = 10
    private const val EXTENDED_ATTEMPTS = 90
    private const val HISTORY_PENALTY = 0.20
    private const val HISTORY_THRESHOLD = 0.50
    private const val BIAS_STRENGTH = 0.70

    fun apply(item: Garment, to outfit: Outfit): Outfit {
        val items = outfit.items.filter { it.category != item.category } + item
        return Outfit(items)
    }

    fun remove(category: GarmentCategory, from outfit: Outfit): Outfit =
        Outfit(outfit.items.filter { it.category != category })

    private fun overlapRatio(a: List<String>, b: List<String>): Double {
        if (a.isEmpty() || b.isEmpty()) return 0.0
        val setB = b.toSet()
        val common = a.count { it in setB }
        return common.toDouble() / maxOf(a.size, b.size)
    }

    private fun pickWithVibeBias(
        pool: List<Garment>,
        preferred: FabricType.Vibe?,
        biasStrength: Double
    ): Garment {
        if (preferred == null || Math.random() > biasStrength) {
            return pool.random()
        }
        val preferredFabrics = FabricVibes.fabricsFor(preferred).toSet()
        val biased = pool.filter { it.fabricType in preferredFabrics }
        val source = if (biased.isEmpty()) pool else biased
        return source.random()
    }

    private fun naivePick(catalog: List<Garment>): Outfit {
        val items = REQUIRED.mapNotNull { cat ->
            catalog.filter { it.category == cat }.randomOrNull()
        }
        return Outfit(items)
    }

    fun generate(
        wardrobe: List<Garment>,
        history: List<List<String>> = emptyList(),
        likes: List<List<String>> = emptyList(),
        dislikes: List<List<String>> = emptyList()
    ): Outfit {
        if (wardrobe.isEmpty()) return Outfit(emptyList())

        val wardrobeFabricByID = wardrobe.associate { it.id to it.fabricType }
        val preferredVibe = FabricVibes.inferPreferredVibe(likes, wardrobeFabricByID)
        val dislikedKeys = dislikes.map { it.sorted().joinToString("|") }.toSet()

        val pools: Map<GarmentCategory, List<Garment>> =
            (REQUIRED + OPTIONAL).associateWith { cat -> wardrobe.filter { it.category == cat } }
        val outerPool = pools[GarmentCategory.OUTERWEAR] ?: emptyList()

        if (REQUIRED.any { pools[it].isNullOrEmpty() }) {
            return naivePick(wardrobe)
        }

        fun pickCandidate(): Pair<List<Garment>, String> {
            val items = REQUIRED.map { cat ->
                pickWithVibeBias(pools[cat]!!, preferredVibe, BIAS_STRENGTH)
            }.toMutableList()
            if (outerPool.isNotEmpty() && Math.random() < 0.5) {
                items.add(pickWithVibeBias(outerPool, preferredVibe, BIAS_STRENGTH))
            }
            val key = items.map { it.id }.sorted().joinToString("|")
            return items to key
        }

        // Phase 1: scored tournament
        var best: Outfit? = null
        var bestScore = Double.NEGATIVE_INFINITY
        repeat(TOURNAMENT_SIZE) {
            val (items, key) = pickCandidate()
            if (key in dislikedKeys) return@repeat
            val ids = items.map { it.id }
            val score = OutfitScorer.score(Outfit(items)).score
            val maxOverlap = history.maxOfOrNull { overlapRatio(ids, it) } ?: 0.0
            val adjusted = score - if (maxOverlap >= HISTORY_THRESHOLD) HISTORY_PENALTY else 0.0
            if (adjusted > bestScore) {
                bestScore = adjusted
                best = Outfit(items)
            }
        }
        if (best != null) return best!!

        // Phase 2: extended dislike-safe search
        repeat(EXTENDED_ATTEMPTS) {
            val (items, key) = pickCandidate()
            if (key !in dislikedKeys) return Outfit(items)
        }

        // Phase 3: absolute last resort
        return naivePick(wardrobe)
    }
}
