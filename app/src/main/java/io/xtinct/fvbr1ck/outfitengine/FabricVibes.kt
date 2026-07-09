package io.xtinct.fvbr1ck.outfitengine

import io.xtinct.fvbr1ck.models.FabricType

/**
 * Fabric vibe scoring, ported from `OutfitEngine/fabricVibes.ts`.
 *
 * Three rules:
 *  1.0  all casual or all dressy
 *  0.6  one dressy + one casual pair
 *  0.0  otherwise (mixed categories)
 */
object FabricVibes {
    private val dressy = setOf(
        FabricType.SILK, FabricType.SATIN, FabricType.VELVET,
        FabricType.CHIFFON, FabricType.CASHMERE, FabricType.LINEN,
        FabricType.TWEED, FabricType.WOOL, FabricType.LEATHER, FabricType.SUEDE
    )
    private val casual = setOf(
        FabricType.COTTON, FabricType.DENIM, FabricType.JERSEY,
        FabricType.CANVAS, FabricType.POLYESTER
    )

    fun fabricsFor(vibe: FabricType.Vibe): List<FabricType> =
        if (vibe == FabricType.Vibe.DRESSY) dressy.toList() else casual.toList()

    fun vibeScore(fabrics: List<FabricType>): Double {
        if (fabrics.isEmpty()) return 0.0
        val allDressy = fabrics.all { it in dressy }
        val allCasual = fabrics.all { it in casual }
        if (allDressy || allCasual) return 1.0
        val dressyCount = fabrics.count { it in dressy }
        val casualCount = fabrics.count { it in casual }
        // One dressy + one casual gets a softer 0.6; mixed is 0.0.
        return if (dressyCount == 1 && casualCount == 1) 0.6 else 0.0
    }

    fun inferPreferredVibe(
        likes: List<List<String>>,
        wardrobeFabricById: Map<String, FabricType>
    ): FabricType.Vibe? {
        if (likes.isEmpty()) return null
        val tally = mutableMapOf<FabricType.Vibe, Int>()
        for (likedIds in likes) {
            for (id in likedIds) {
                val f = wardrobeFabricById[id] ?: continue
                val v = f.vibe
                tally[v] = (tally[v] ?: 0) + 1
            }
        }
        return tally.maxByOrNull { it.value }?.key
    }
}
