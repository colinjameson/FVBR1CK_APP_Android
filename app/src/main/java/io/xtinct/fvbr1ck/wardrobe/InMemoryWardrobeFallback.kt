package io.xtinct.fvbr1ck.wardrobe

import io.xtinct.fvbr1ck.models.Garment
import io.xtinct.fvbr1ck.models.SavedLook
import io.xtinct.fvbr1ck.wardrobe.WardrobeStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Last-resort fallback when Room can't initialise (e.g. corrupt DB on
 * disk, permission denied). Mirrors the [WardrobeStore] surface so the
 * UI doesn't need to know storage is broken.
 */
class InMemoryWardrobeFallback : WardrobeStoreShim {
    private val _garments = MutableStateFlow<List<Garment>>(emptyList())
    override val garments: StateFlow<List<Garment>> = _garments.asStateFlow()
    override val savedLooks: StateFlow<List<SavedLook>> = MutableStateFlow(emptyList())

    override suspend fun load() {
        _garments.value = io.xtinct.fvbr1ck.models.Catalog.default
    }

    override suspend fun add(g: Garment) {
        _garments.value = _garments.value + g
    }

    override suspend fun remove(id: String) {
        _garments.value = _garments.value.filter { it.id != id }
    }

    override suspend fun saveLook(s: SavedLook) {
        // No-op: looks don't survive a session in the fallback path.
    }

    override suspend fun deleteLook(id: String) {
        // No-op.
    }
}
