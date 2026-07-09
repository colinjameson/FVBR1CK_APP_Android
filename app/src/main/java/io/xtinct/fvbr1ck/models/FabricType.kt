package io.xtinct.fvbr1ck.models

/**
 * The 15 PBR fabrics supported by the designer. Mirrors `FabricType.swift`.
 *
 * Row 0 — Dressy: silk, satin, velvet, chiffon, cashmere
 * Row 1 — Everyday: cotton, linen, jersey, polyester, canvas
 * Row 2 — Structured: denim, tweed, wool, leather, suede
 */
enum class FabricType(
    val displayName: String,
    val vibe: Vibe
) {
    SILK("Silk", Vibe.DRESSY),
    SATIN("Satin", Vibe.DRESSY),
    VELVET("Velvet", Vibe.DRESSY),
    CHIFFON("Chiffon", Vibe.DRESSY),
    CASHMERE("Cashmere", Vibe.DRESSY),
    COTTON("Cotton", Vibe.CASUAL),
    LINEN("Linen", Vibe.DRESSY),
    JERSEY("Jersey", Vibe.CASUAL),
    POLYESTER("Polyester", Vibe.CASUAL),
    CANVAS("Canvas", Vibe.CASUAL),
    DENIM("Denim", Vibe.CASUAL),
    TWEED("Tweed", Vibe.DRESSY),
    WOOL("Wool", Vibe.DRESSY),
    LEATHER("Leather", Vibe.DRESSY),
    SUEDE("Suede", Vibe.DRESSY);

    enum class Vibe { DRESSY, CASUAL }

    companion object {
        fun all(): List<FabricType> = entries
    }
}

enum class GarmentCategory(val displayName: String, val shortLabel: String) {
    TOP("Top", "TOP"),
    BOTTOM("Bottom", "BOT"),
    SHOES("Shoes", "SHO"),
    OUTERWEAR("Outer", "OUT"),
    ACCESSORIES("Accessory", "ACC")
}
