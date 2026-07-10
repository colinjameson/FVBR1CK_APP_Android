package io.xtinct.fvbr1ck.designer

import io.xtinct.fvbr1ck.models.FabricType
import io.xtinct.fvbr1ck.models.GarmentCategory
import io.xtinct.fvbr1ck.models.Outfit

/**
 * Composes the Filament scene for the outfit designer: lighting,
 * background, the procedural avatar, and per-category garment overlays
 * that swap their material when the outfit changes.
 *
 * Mirrors iOS `AvatarScene.swift`.
 */
class AvatarScene(
    measurements: io.xtinct.fvbr1ck.models.BodyMeasurements? = null
) {
    val avatar: AvatarMesh = AvatarMesh(measurements ?: io.xtinct.fvbr1ck.models.BodyMeasurements.DEMO)
    private val overlays: MutableMap<GarmentCategory, Int> = mutableMapOf()
    private var currentOutfit = Outfit()

    fun update(outfit: Outfit) {
        currentOutfit = outfit
        for (cat in GarmentCategory.values()) {
            val entity = overlays[cat] ?: continue
            val item = outfit.itemIn(cat)
            if (item != null) {
                // apply Material to entity via RenderableManager
                val material = FabricMaterial.make(null, item.fabricType, item.colorHex)
                // engine.renderableManager.setMaterialInstanceAt(entity, 0, material)
            }
        }
    }

    fun setPose(pose: AvatarPose) {
        // Soft idle bob/walk via TransformManager. See AvatarAnimation.kt.
    }
}
