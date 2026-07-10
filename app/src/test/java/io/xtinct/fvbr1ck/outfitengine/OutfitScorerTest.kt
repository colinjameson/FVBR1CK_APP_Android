package io.xtinct.fvbr1ck.outfitengine

import io.xtinct.fvbr1ck.models.FabricType
import io.xtinct.fvbr1ck.models.Garment
import io.xtinct.fvbr1ck.models.GarmentCategory
import io.xtinct.fvbr1ck.models.Outfit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date

class OutfitScorerTest {

    private fun garment(
        id: String,
        category: GarmentCategory,
        fabric: FabricType,
        colorHex: String,
        size: String? = null,
    ) = Garment(
        id = id,
        name = id,
        category = category,
        fabricType = fabric,
        colorHex = colorHex,
        colorName = "x",
        size = size,
        createdAt = Date(),
        updatedAt = Date(),
    )

    @Test
    fun emptyOutfitScoresOneStar() {
        val score = OutfitScorer.score(Outfit())
        assertEquals(0.0, score.score, 0.0)
        assertEquals(1, score.stars)
    }

    @Test
    fun monochromaticAnalogousHuesScoreNearOne() {
        val items = listOf(
            garment("top", GarmentCategory.TOP, FabricType.COTTON, "#3366cc"),
            garment("bot", GarmentCategory.BOTTOM, FabricType.DENIM, "#4477dd"),
        )
        val s = OutfitScorer.score(Outfit(items))
        assertTrue("monochrome should score >= 0.85, was ${s.colorHarmony}", s.colorHarmony >= 0.85)
    }

    @Test
    fun complementaryColorsScoreAboveZero() {
        val items = listOf(
            garment("top", GarmentCategory.TOP, FabricType.COTTON, "#ff0000"),
            garment("bot", GarmentCategory.BOTTOM, FabricType.DENIM, "#00ff00"),
        )
        val s = OutfitScorer.score(Outfit(items))
        // Red + green sit near the complementaryMatch window (90-150° apart).
        assertTrue("complementary should score >= 0.4, was ${s.colorHarmony}", s.colorHarmony >= 0.4)
    }

    @Test
    fun matchingVibesScoreOne() {
        val items = listOf(
            garment("top", GarmentCategory.TOP, FabricType.SILK, "#000000"),
            garment("bot", GarmentCategory.BOTTOM, FabricType.VELVET, "#000000"),
        )
        val s = OutfitScorer.score(Outfit(items))
        assertEquals(1.0, s.fabricVibe, 0.0)
    }

    @Test
    fun mixedVibesScoreZero() {
        val items = listOf(
            garment("top", GarmentCategory.TOP, FabricType.SILK, "#000000"),
            garment("bot", GarmentCategory.BOTTOM, FabricType.COTTON, "#ffffff"),
            garment("shoe", GarmentCategory.SHOES, FabricType.DENIM, "#cccccc"),
        )
        val s = OutfitScorer.score(Outfit(items))
        assertEquals(0.0, s.fabricVibe, 0.0)
    }

    @Test
    fun identicalSizesScoreOne() {
        val items = listOf(
            garment("top", GarmentCategory.TOP, FabricType.COTTON, "#000000", size = "M"),
            garment("bot", GarmentCategory.BOTTOM, FabricType.DENIM, "#111111", size = "M"),
        )
        val s = OutfitScorer.score(Outfit(items))
        assertEquals(1.0, s.sizeConsistency, 0.0)
    }

    @Test
    fun starsAreClampedToOneThroughFive() {
        val items = listOf(
            garment("top", GarmentCategory.TOP, FabricType.SILK, "#000000"),
        )
        val s = OutfitScorer.score(Outfit(items))
        assertTrue("stars in [1,5], was ${s.stars}", s.stars in 1..5)
    }
}
