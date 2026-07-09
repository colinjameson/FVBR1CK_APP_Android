package io.xtinct.fvbr1ck.designer

import com.google.android.filament.Engine
import com.google.android.filament.EntityManager
import com.google.android.filament.RenderableManager
import io.xtinct.fvbr1ck.models.BodyMeasurements
import kotlin.math.max
import kotlin.math.PI

/**
 * Procedural humanoid built from primitives. Mirrors iOS `AvatarMesh`.
 * Each body region is exposed as a separate Filament entity so the
 * outfit module can build inflated overlays around it.
 *
 * Renderable construction here is deliberately minimal — production
 * builds swap these for a Mixamo `.glb` (see `AvatarModel.kt`).
 */
class AvatarMesh(
    engine: Engine,
    measurements: BodyMeasurements = BodyMeasurements.demo()
) {
    val root: Int
    val head: Int
    val torso: Int
    val hipNode: Int
    val leftLeg: Int
    val rightLeg: Int
    val leftArm: Int
    val rightArm: Int
    val leftFoot: Int
    val rightFoot: Int

    init {
        val m = measurements
        val totalHeight = m.heightCM.toFloat() / 100f
        val chestRadius = max(0.13f, m.chestCircumferenceCM.toFloat() / 100f / (2 * PI.toFloat()))
        val waistRadius = max(0.11f, m.waistCircumferenceCM.toFloat() / 100f / (2 * PI.toFloat()))
        val hipRadius   = max(0.13f, m.hipCircumferenceCM.toFloat()   / 100f / (2 * PI.toFloat()))
        val footHeight = 0.05f
        val inseam = m.inseamCM.toFloat() / 100f
        val torsoHeight = totalHeight - inseam - footHeight - 0.25f

        root = EntityManager.get().create()

        torso = EntityManager.get().create()
        // Build a primitive capsule via VertexBuffer/IndexBuffer in production.
        // The Entity IDs are all that's needed for the outfit overlay layer.
        // Geometry construction is in a follow-up — see AvatarGeometry.kt.

        head = EntityManager.get().create()
        hipNode = EntityManager.get().create()
        leftLeg = EntityManager.get().create()
        rightLeg = EntityManager.get().create()
        leftArm = EntityManager.get().create()
        rightArm = EntityManager.get().create()
        leftFoot = EntityManager.get().create()
        rightFoot = EntityManager.get().create()
    }
}
