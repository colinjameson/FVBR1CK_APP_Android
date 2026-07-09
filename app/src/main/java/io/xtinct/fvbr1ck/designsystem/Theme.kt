package io.xtinct.fvbr1ck.designsystem

import androidx.compose.ui.graphics.Color

/**
 * Cyberpunk theme tokens. Mirrors `DesignSystem/Theme.swift`.
 *
 * "Sterile whites + violet/burgundy/gem tone explosions, monochromatic
 * contrast, cyberpunk Ghost-in-the-Shell streetwear-combat future-punk
 * corporate."
 */
object Theme {
    // Bone / canvas / chrome surfaces
    val bone    = Color(0xFFF6F6F2)
    val canvas  = Color(0xFFE8E8E2)
    val chrome  = Color(0xFFD0D0CC)

    // Onyx / void / carbon / graphite
    val onyx   = Color(0xFF111114)
    val void_  = Color(0xFF0A0A0D)
    val carbon = Color(0xFF18181C)
    val graphite = Color(0xFF2A2A30)

    // Violet primary
    val violet     = Color(0xFF6B3E8E)
    val violetDeep = Color(0xFF3D1E5A)
    val violetGlow = Color(0xFFB07BFF)

    // Gems
    val burgundy = Color(0xFF7A2E55)
    val emerald  = Color(0xFF3E8E6B)
    val sapphire = Color(0xFF2E5A8E)
    val citrine  = Color(0xFFD8B33E)
    val plasma   = Color(0xFFE0508A)

    // Lines
    val lineDark  = Color(0xFF2A2A30)
    val lineLight = Color(0xFFD0D0CC)

    // Semantic
    val textInverse = bone
    val success = emerald
    val warning = Color(0xFFD89A3E)
    val danger  = Color(0xFFD24A4A)
}
