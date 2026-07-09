package io.xtinct.fvbr1ck

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.xtinct.fvbr1ck.models.BodyMeasurements
import io.xtinct.fvbr1ck.models.Catalog
import io.xtinct.fvbr1ck.models.FabricType
import io.xtinct.fvbr1ck.models.Garment
import io.xtinct.fvbr1ck.models.GarmentCategory
import io.xtinct.fvbr1ck.models.Outfit
import io.xtinct.fvbr1ck.models.SavedLook
import io.xtinct.fvbr1ck.outfitengine.OutfitEngine
import io.xtinct.fvbr1ck.outfitengine.OutfitScorer
import io.xtinct.fvbr1ck.wardrobe.WardrobeStore

/**
 * Single source of truth for the Android app — mirrors the iOS `AppState`.
 * State is held in plain Compose state holders (not `ViewModel`) so this
 * file stays a 1:1 port and is easy to read alongside the Swift code.
 */
class AppState(wardrobeStore: WardrobeStore) {
    val wardrobe: WardrobeStore = wardrobeStore
    var measurements by mutableStateOf<BodyMeasurements?>(null)
        private set
    var currentOutfit by mutableStateOf(Outfit())
        private set

    val history = mutableStateListOf<List<String>>()
    val likes   = mutableStateListOf<List<String>>()
    val dislikes = mutableStateListOf<List<String>>()

    fun setMeasurements(m: BodyMeasurements) { measurements = m }

    fun applyItem(item: Garment) {
        currentOutfit = OutfitEngine.apply(item, to = currentOutfit)
    }

    fun removeItem(category: GarmentCategory) {
        currentOutfit = OutfitEngine.remove(category, from = currentOutfit)
    }

    fun applyFabric(fabric: FabricType, colorHex: String, to category: GarmentCategory) {
        val existing = currentOutfit.item(category) ?: return
        val next = existing.copy(fabricType = fabric, colorHex = colorHex)
        currentOutfit = OutfitEngine.apply(next, to = currentOutfit)
    }

    fun surpriseMe() {
        val pool = if (wardrobe.garments.isEmpty()) Catalog.default else wardrobe.garments
        val next = OutfitEngine.generate(
            wardrobe = pool,
            history = history.toList(),
            likes = likes.toList(),
            dislikes = dislikes.toList()
        )
        currentOutfit = next
    }

    fun like(outfit: Outfit) {
        likes.add(outfit.items.map { it.id })
    }

    fun dislike(outfit: Outfit) {
        dislikes.add(outfit.items.map { it.id })
    }

    fun saveLook(name: String) {
        wardrobe.saveLook(SavedLook(name = name, outfit = currentOutfit))
    }
}

fun outfitScoreForDisplay(outfit: Outfit) = OutfitScorer.score(outfit)
