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
 *
 * Filament / ARCore aren't initialised in this build — the placeholders
 * here just record state so the Compose layer can render without
 * touching JNI. Once we ship the `.filamat` binary + a proper Engine
 * we can replace [update] / [setPose] with real render calls.
 */
class AvatarScene(
    measurements: io.xtinct.fvbr1ck.models.BodyMeasurements? = null
) {
    val avatar: AvatarMesh = AvatarMesh(measurements ?: io.xtinct.fvbr1ck.models.BodyMeasurements.DEMO)
    private val overlays: MutableMap<GarmentCategory, Int> = mutableMapOf()
    var currentOutfit: Outfit = Outfit()
        private set
    var currentPose: AvatarPose = AvatarPose.Standing
        private set

    fun update(outfit: Outfit) {
        currentOutfit = outfit
        for (cat in GarmentCategory.values()) {
            val entity = overlays[cat] ?: continue
            val item = outfit.itemIn(cat)
            if (item != null) {
                // Production: engine.renderableManager.setMaterialInstanceAt(entity, 0, material)
                FabricMaterial.make(null, item.fabricType, item.colorHex)
            }
        }
    }

    fun setPose(pose: AvatarPose) {
        currentPose = pose
        // Production: TransformManager animation hooks.
    }
}
