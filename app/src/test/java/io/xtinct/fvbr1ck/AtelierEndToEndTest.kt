package io.xtinct.fvbr1ck

import io.xtinct.fvbr1ck.models.FabricType
import io.xtinct.fvbr1ck.models.Garment
import io.xtinct.fvbr1ck.models.GarmentCategory
import io.xtinct.fvbr1ck.models.Outfit
import io.xtinct.fvbr1ck.outfitengine.OutfitEngine
import io.xtinct.fvbr1ck.outfitengine.OutfitScorer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import java.util.UUID

/**
 * Headless end-to-end smoke test that exercises the parts of the app
 * that DON'T need an Android device or a camera:
 *   AppState → OutfitEngine → OutfitScorer → ColorHarmony → FabricVibes
 *
 * This is the closest you can get to "see the app function" on a
 * plain JVM. It walks through a complete user journey:
 *   1. Build a wardrobe
 *   2. Tap "Surprise me" 20 times
 *   3. Like 5 of the generated outfits
 *   4. Generate 20 more — the engine should bias toward the liked
 *      fabric vibe
 *   5. Verify every generated outfit has TOP + BOTTOM + SHOES
 *   6. Verify scoring and scoring-derived stars are sane
 */
class AtelierEndToEndTest {

    private fun wardrobe(): List<Garment> {
        val now = Date()
        fun g(
            cat: GarmentCategory,
            fabric: FabricType,
            name: String,
            color: String,
        ) = Garment(
            id = UUID.randomUUID().toString(),
            name = name,
            category = cat,
            fabricType = fabric,
            colorHex = color,
            colorName = color,
            createdAt = now,
            updatedAt = now,
        )
        return listOf(
            g(GarmentCategory.TOP, FabricType.SILK, "Silk Blouse", "#f5f5f5"),
            g(GarmentCategory.TOP, FabricType.COTTON, "Cotton Tee", "#222222"),
            g(GarmentCategory.TOP, FabricType.LINEN, "Linen Shirt", "#dddddd"),
            g(GarmentCategory.TOP, FabricType.VELVET, "Velvet Cami", "#660044"),
            g(GarmentCategory.TOP, FabricType.JERSEY, "Jersey Long", "#111111"),

            g(GarmentCategory.BOTTOM, FabricType.WOOL, "Wool Trousers", "#222222"),
            g(GarmentCategory.BOTTOM, FabricType.DENIM, "Denim Jeans", "#3344aa"),
            g(GarmentCategory.BOTTOM, FabricType.LINEN, "Linen Pants", "#cccccc"),
            g(GarmentCategory.BOTTOM, FabricType.SATIN, "Satin Skirt", "#660044"),

            g(GarmentCategory.SHOES, FabricType.LEATHER, "Leather Loafer", "#000000"),
            g(GarmentCategory.SHOES, FabricType.SUEDE, "Suede Boot", "#553311"),
            g(GarmentCategory.SHOES, FabricType.CANVAS, "Canvas Sneaker", "#ffffff"),

            g(GarmentCategory.OUTERWEAR, FabricType.TWEED, "Tweed Jacket", "#444422"),
            g(GarmentCategory.OUTERWEAR, FabricType.CASHMERE, "Cashmere Coat", "#aaaaaa"),
        )
    }

    @Test
    fun appJourney_surpriseLikeAndRefine() {
        val wardrobe = wardrobe()
        val required = setOf(
            GarmentCategory.TOP, GarmentCategory.BOTTOM, GarmentCategory.SHOES,
        )

        // Phase 1 — generate 20 random outfits
        val seen = mutableListOf<Outfit>()
        repeat(20) {
            val o = OutfitEngine.generate(wardrobe)
            assertTrue(
                "Phase 1 outfit missing required items: $o",
                required.all { cat -> o.items.any { it.category == cat } },
            )
            val score = OutfitScorer.score(o)
            assertTrue("stars in [1,5], was ${score.stars}", score.stars in 1..5)
            seen.add(o)
        }

        // Phase 2 — like a couple of dressy outfits
        val liked = seen.filter {
            it.items.all { g -> g.fabricType.vibe == FabricType.Vibe.DRESSY }
        }.take(5).map { it.items.map { g -> g.id } }

        // Phase 3 — generate 20 more, biased toward the liked vibe
        val refined = mutableListOf<Outfit>()
        repeat(20) {
            val o = OutfitEngine.generate(
                wardrobe = wardrobe,
                history = seen.map { it.items.map { g -> g.id } },
                likes = liked,
            )
            assertTrue(
                "Phase 3 outfit missing required items: $o",
                required.all { cat -> o.items.any { it.category == cat } },
            )
            refined.add(o)
        }

        // The bias should pull refined outfits toward dressy. We
        // can't require 100% (the random tournament is, well, random),
        // but the dressy share should beat the baseline.
        val dressyShareBaseline = seen.count {
            it.items.all { g -> g.fabricType.vibe == FabricType.Vibe.DRESSY }
        }.toDouble() / seen.size
        val dressyShareRefined = refined.count {
            it.items.all { g -> g.fabricType.vibe == FabricType.Vibe.DRESSY }
        }.toDouble() / refined.size
        assertTrue(
            "refined ($dressyShareRefined) should beat baseline ($dressyShareBaseline)",
            dressyShareRefined >= dressyShareBaseline,
        )

        // Phase 4 — apply a real OutfitScorer pass; none should be empty
        // and the highest-scoring one should not be 0.
        val scores = refined.map { OutfitScorer.score(it) }
        assertTrue("every score has a label", scores.all { it.label.isNotBlank() })
        assertTrue(
            "max score > 0, was ${scores.maxOf { it.score }}",
            scores.maxOf { it.score } > 0.0,
        )
    }

    @Test
    fun applyAndRemoveUpdateOutfit() {
        val w = wardrobe()
        val top = w.first { it.category == GarmentCategory.TOP }
        val bot = w.first { it.category == GarmentCategory.BOTTOM }
        val shoe = w.first { it.category == GarmentCategory.SHOES }

        var outfit = Outfit()
        outfit = OutfitEngine.apply(top, outfit)
        outfit = OutfitEngine.apply(bot, outfit)
        outfit = OutfitEngine.apply(shoe, outfit)
        assertEquals(3, outfit.items.size)
        assertEquals(top, outfit.itemIn(GarmentCategory.TOP))

        // Replace the top — there should still be only one TOP
        val newTop = w.last { it.category == GarmentCategory.TOP }
        outfit = OutfitEngine.apply(newTop, outfit)
        assertEquals(3, outfit.items.size)
        assertEquals(newTop, outfit.itemIn(GarmentCategory.TOP))

        // Remove the top
        outfit = OutfitEngine.remove(GarmentCategory.TOP, outfit)
        assertEquals(2, outfit.items.size)
        assertNotNull(outfit.itemIn(GarmentCategory.SHOES))
    }

    @Test
    fun bodyMeasurements_demoIsStable() {
        val a = io.xtinct.fvbr1ck.models.BodyMeasurements.DEMO
        val b = io.xtinct.fvbr1ck.models.BodyMeasurements.DEMO
        assertEquals(a, b)
        assertEquals(178.0, a.heightCM, 0.0)
        assertEquals("M", a.derivedSize)
    }
}
