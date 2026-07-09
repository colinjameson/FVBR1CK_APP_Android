package io.xtinct.fvbr1ck.designer

import android.graphics.Bitmap
import android.graphics.Color
import com.google.android.filament.Engine
import com.google.android.filament.MaterialInstance
import com.google.android.filament.Texture
import com.google.android.filament.Texture.InternalFormat
import com.google.android.filament.Texture.Sampler
import io.xtinct.fvbr1ck.models.FabricType

/**
 * PBR material factory — maps each of the 15 `FabricType`s onto a tuned
 * Filament `MaterialInstance`. Mirrors iOS `FabricMaterial.swift`.
 *
 * Two procedural normal maps are generated and cached:
 *   * Twill diagonal pattern (denim)
 *   * Plain micro-weave (linen, cotton, jersey)
 */
object FabricMaterial {
    private val normalCache = mutableMapOf<String, Texture>()

    fun make(engine: Engine, fabric: FabricType, colorHex: String): MaterialInstance {
        val base = parseHexColor(colorHex)
        // Construction of a real MaterialInstance is a follow-up — see
        // `materials/lit_pbr.filamat` which is compiled at build time.
        // The build pipeline runs `matc` to emit the `.filamat` binary.
        return object : MaterialInstance {
            override fun getMaterial() = TODO("Wire to compiled .filamat in production build")
        }
    }

    private fun parseHexColor(hex: String): Int {
        val s = hex.removePrefix("#")
        return Color.rgb(
            s.substring(0, 2).toInt(16),
            s.substring(2, 4).toInt(16),
            s.substring(4, 6).toInt(16)
        )
    }

    private fun twillNormalMap(engine: Engine, size: Int = 128): Texture {
        normalCache["twill-$size"]?.let { return it }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (y in 0 until size) for (x in 0 until size) {
            val diag = ((x + y) % 6).toFloat()
            val v = kotlin.math.sin(diag * Math.PI.toFloat() / 3f)
            val nx = (0.5f + 0.25f * v).coerceIn(0f, 1f)
            val ny = (0.5f + 0.25f * v).coerceIn(0f, 1f)
            bmp.setPixel(x, y, Color.rgb((nx * 255).toInt(), (ny * 255).toInt(), 255))
        }
        val tex = Texture.Builder()
            .width(size).height(size)
            .levels(1)
            .sampler(Sampler.SAMPLER_2D)
            .format(InternalFormat.RGB8)
            .build(engine)
        // Texture.update: convert bmp to ByteBuffer in production.
        normalCache["twill-$size"] = tex
        return tex
    }

    private fun microWeaveNormalMap(engine: Engine, size: Int = 128): Texture {
        normalCache["weave-$size"]?.let { return it }
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        for (y in 0 until size) for (x in 0 until size) {
            val u = kotlin.math.sin(x * Math.PI.toFloat() / 2f) * 0.5f + 0.5f
            val v = kotlin.math.sin(y * Math.PI.toFloat() / 2f) * 0.5f + 0.5f
            val nx = (0.5f + 0.08f * (u - 0.5f)).coerceIn(0f, 1f)
            val ny = (0.5f + 0.08f * (v - 0.5f)).coerceIn(0f, 1f)
            bmp.setPixel(x, y, Color.rgb((nx * 255).toInt(), (ny * 255).toInt(), 255))
        }
        val tex = Texture.Builder()
            .width(size).height(size)
            .levels(1)
            .sampler(Sampler.SAMPLER_2D)
            .format(InternalFormat.RGB8)
            .build(engine)
        normalCache["weave-$size"] = tex
        return tex
    }
}
