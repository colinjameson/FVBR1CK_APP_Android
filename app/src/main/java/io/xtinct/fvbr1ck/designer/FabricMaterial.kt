package io.xtinct.fvbr1ck.designer

import io.xtinct.fvbr1ck.models.FabricType

/**
 * PBR material factory — maps each of the 15 `FabricType`s onto a tuned
 * Filament `MaterialInstance`. Mirrors iOS `FabricMaterial.swift`.
 *
 * The full Filament pipeline isn't wired into this debug build (no
 * `Engine`, no `.filamat` binaries, no glTF). This stub keeps the
 * public surface that the iOS port uses so the Compose layer compiles
 * cleanly. Wire up a real `Engine` + `Material` once a `.glb` avatar
 * is ready to ship.
 */
object FabricMaterial {
    fun make(engine: Any?, fabric: FabricType, colorHex: String): Any? = null

    fun supportsFilament(): Boolean = false
}
