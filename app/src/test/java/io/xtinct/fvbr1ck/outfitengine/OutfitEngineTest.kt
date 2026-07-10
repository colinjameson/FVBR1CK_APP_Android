package io.xtinct.fvbr1ck.outfitengine

import io.xtinct.fvbr1ck.models.FabricType
import io.xtinct.fvbr1ck.models.Garment
import io.xtinct.fvbr1ck.models.GarmentCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

/**
 * Engine-level unit tests. The end-to-end journey test in
 * [io.xtinct.fvbr1ck.AtelierEndToEndTest] is broader and probabilistic;
 * these target specific behaviour that must hold deterministically.
 */
class OutfitEngineTest {

    private fun garment(
        id: String,
        category: GarmentCategory,
        fabric: FabricType,
        colorHex: String = "#000000",
    ) = Garment(
        id = id,
        name = id,
        category = category,
        fabricType = fabric,
        colorHex = colorHex,
        colorName = "x",
        createdAt = Date(),
        updatedAt = Date(),
    )

    private fun fullWardrobe(): List<Garment> = listOf(
        garment("t1", GarmentCategory.TOP, FabricType.SILK),
        garment("t2", GarmentCategory.TOP, FabricType.COTTON),
        garment("b1", GarmentCategory.BOTTOM, FabricType.DENIM),
        garment("b2", GarmentCategory.BOTTOM, FabricType.SATIN),
        garment("s1", GarmentCategory.SHOES, FabricType.LEATHER),
        garment("o1", GarmentCategory.OUTERWEAR, FabricType.TWEED),
    )

    @Test
    fun emptyWardrobeProducesEmptyOutfit() {
        val outfit = OutfitEngine.generate(emptyList())
        assertTrue("expected empty items, got ${outfit.items}", outfit.items.isEmpty())
    }

    @Test
    fun applyReplacesItemInSameCategory() {
        val t1 = garment("t1", GarmentCategory.TOP, FabricType.SILK)
        val t2 = garment("t2", GarmentCategory.TOP, FabricType.COTTON)
        val bot = garment("b1", GarmentCategory.BOTTOM, FabricType.DENIM)
        val first = OutfitEngine.apply(t1, io.xtinct.fvbr1ck.models.Outfit())
        val second = OutfitEngine.apply(t2, first)
        val third = OutfitEngine.apply(bot, second)
        assertEquals(2, third.items.size)
        assertEquals(t2, third.itemIn(GarmentCategory.TOP))
    }

    @Test
    fun generateRespectsDislikes() {
        val wardrobe = fullWardrobe()
        // Pin down a deterministic dislike: a specific combo of t1+b1+s1.
        val disliked = listOf("t1", "b1", "s1")
        // 50 attempts: we should never see that exact combo.
        repeat(50) {
            val outfit = OutfitEngine.generate(
                wardrobe = wardrobe,
                dislikes = listOf(disliked),
            )
            val key = outfit.items.map { it.id }.sorted()
            assertFalse(
                "disliked combo produced: $key",
                key == disliked.sorted(),
            )
        }
    }

    @Test
    fun removeDropsCategory() {
        val t1 = garment("t1", GarmentCategory.TOP, FabricType.SILK)
        val b1 = garment("b1", GarmentCategory.BOTTOM, FabricType.DENIM)
        var outfit = io.xtinct.fvbr1ck.models.Outfit()
        outfit = OutfitEngine.apply(t1, outfit)
        outfit = OutfitEngine.apply(b1, outfit)
        outfit = OutfitEngine.remove(GarmentCategory.TOP, outfit)
        assertEquals(1, outfit.items.size)
        assertNotEquals(t1, outfit.itemIn(GarmentCategory.TOP))
    }
}
