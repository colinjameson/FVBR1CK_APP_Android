package io.xtinct.fvbr1ck.models

import java.util.Date

/**
 * Catalog garment record. Mirrors `Garment.swift`.
 */
data class Garment(
    val id: String,
    val name: String,
    val category: GarmentCategory,
    val fabricType: FabricType,
    val colorHex: String,
    val colorName: String,
    val size: String? = null,
    val tags: List<String> = emptyList(),
    val createdAt: Date = Date(),
    val updatedAt: Date = Date()
) {
    /** Parse #RRGGBB into a packed ARGB int, fallback to gray. */
    fun argb(): Int {
        val hex = colorHex.removePrefix("#")
        if (hex.length != 6) return 0xFF888888.toInt()
        return try {
            val v = hex.toLong(16)
            val r = ((v shr 16) and 0xFF).toInt()
            val g = ((v shr 8) and 0xFF).toInt()
            val b = (v and 0xFF).toInt()
            (0xFF shl 24) or (r shl 16) or (g shl 8) or b
        } catch (_: NumberFormatException) {
            0xFF888888.toInt()
        }
    }
}

data class Outfit(val items: List<Garment> = emptyList()) {
    /** Stable fingerprint — used for like/dislike sets. */
    val key: String
        get() = items.map { it.id }.sorted().joinToString("|")

    fun itemIn(category: GarmentCategory): Garment? =
        items.firstOrNull { it.category == category }
}

data class SavedLook(
    val name: String,
    val outfit: Outfit,
    val savedAt: Date = Date()
)

data class Order(
    val id: String,
    val items: List<Garment>,
    val total: Double,
    val paymentMethod: String,
    val placedAt: Date = Date()
)
