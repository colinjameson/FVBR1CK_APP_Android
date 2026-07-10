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
import io.xtinct.fvbr1ck.wardrobe.WardrobeStoreShim
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import java.util.Date
import java.util.UUID

/**
 * Single source of truth for the Android app — mirrors the iOS `AppState`.
 * State is held in plain Compose state holders (not `ViewModel`) so this
 * file stays a 1:1 port and is easy to read alongside the Swift code.
 *
 * `scope` is a host-supplied lifecycle scope (typically a
 * `rememberCoroutineScope` in the root composable). It's used to bridge
 * suspend storage calls into fire-and-forget Compose callbacks.
 */
class AppState(
    val wardrobe: WardrobeStoreShim,
    private val scope: CoroutineScope
) {
    var measurements by mutableStateOf<BodyMeasurements?>(null)
        private set
    var currentOutfit by mutableStateOf(Outfit())
        private set

    // Bounded to keep the O(history × candidate) overlap scan in
    // OutfitEngine.generate from regressing as the user plays.
    private val maxHistory = 50

    val history = mutableStateListOf<List<String>>()
    val likes   = mutableStateListOf<List<String>>()
    val dislikes = mutableStateListOf<List<String>>()

    fun setMeasurementsIfAbsent(m: BodyMeasurements?) { measurements = m }

    fun applyItem(item: Garment) {
        currentOutfit = OutfitEngine.apply(item, target = currentOutfit)
    }

    fun removeItem(category: GarmentCategory) {
        currentOutfit = OutfitEngine.remove(category, source = currentOutfit)
    }

    fun applyFabric(fabric: FabricType, colorHex: String, category: GarmentCategory) {
        val existing = currentOutfit.itemIn(category) ?: return
        val next = existing.copy(fabricType = fabric, colorHex = colorHex)
        currentOutfit = OutfitEngine.apply(next, target = currentOutfit)
    }

    fun surpriseMe() {
        val pool = if (wardrobe.garments.value.isEmpty()) Catalog.default else wardrobe.garments.value
        val next = OutfitEngine.generate(
            wardrobe = pool,
            history = history.toList(),
            likes = likes.toList(),
            dislikes = dislikes.toList()
        )
        currentOutfit = next
        appendBounded(history, next.items.map { it.id })
    }

    fun like(outfit: Outfit)    = appendBounded(likes,    outfit.items.map { it.id })
    fun dislike(outfit: Outfit) = appendBounded(dislikes, outfit.items.map { it.id })

    private fun <T> appendBounded(list: androidx.compose.runtime.snapshots.SnapshotStateList<T>, item: T) {
        list.add(item)
        while (list.size > maxHistory) list.removeAt(0)
    }

    fun saveLook(name: String) {
        if (currentOutfit.items.isEmpty()) return
        scope.launch {
            wardrobe.saveLook(SavedLook(name = name, outfit = currentOutfit))
        }
    }

    fun addGarment(
        name: String,
        category: GarmentCategory,
        fabric: FabricType,
        colorHex: String,
        colorName: String,
        size: String? = null,
        tags: List<String> = emptyList()
    ) {
        val now = Date()
        val g = Garment(
            id = UUID.randomUUID().toString(),
            name = name,
            category = category,
            fabricType = fabric,
            colorHex = colorHex,
            colorName = colorName,
            size = size,
            tags = tags,
            createdAt = now,
            updatedAt = now
        )
        scope.launch { wardrobe.add(g) }
    }

    fun deleteGarment(id: String) {
        scope.launch { wardrobe.remove(id) }
    }

    fun deleteLook(id: String) {
        scope.launch { wardrobe.deleteLook(id) }
    }
}
