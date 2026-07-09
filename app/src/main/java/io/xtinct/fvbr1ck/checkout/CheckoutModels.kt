package io.xtinct.fvbr1ck.checkout

import io.xtinct.fvbr1ck.models.BodyMeasurements
import io.xtinct.fvbr1ck.models.Outfit
import java.util.Date

/**
 * Multi-tender payment selection. Mirrors iOS `PaymentMethodPicker.swift`
 * and `OrderConfirmationView.swift`.
 */
enum class PaymentMethod {
    ELECTRONIC_TRANSFER,
    CASH,
    CRYPTO,
    GOLD_OR_BARTER,
    CREDIT_CARD
}

data class Order(
    val id: String,
    val outfit: Outfit,
    val measurements: BodyMeasurements,
    val photoUris: List<String>,
    val fitNotes: String,
    val paymentMethod: PaymentMethod,
    val createdAt: Date = Date()
) {
    val subtotal: Double = outfit.items.size * 249.0
    /** 110% restocking fee per the PRD — pops the moment a card is picked. */
    val restockingNotice: String
        get() = "110% return restocking fee applies."
}

fun Order.canCharge(): Boolean = paymentMethod != PaymentMethod.CASH
