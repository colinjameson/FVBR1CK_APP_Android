package io.xtinct.fvbr1ck.checkout

import io.xtinct.fvbr1ck.models.BodyMeasurements
import io.xtinct.fvbr1ck.models.Outfit
import java.util.Date

/**
 * Multi-tender payment selection. Mirrors iOS `PaymentMethodPicker.swift`
 * and `OrderConfirmationView.swift`.
 */
enum class PaymentMethod(val displayName: String) {
    ELECTRONIC_TRANSFER("Electronic Transfer"),
    CASH("Cash"),
    CRYPTO("Crypto"),
    GOLD_OR_BARTER("Gold / Barter"),
    CREDIT_CARD("Credit Card")
}

data class Order(
    val id: String = java.util.UUID.randomUUID().toString(),
    val outfit: Outfit,
    val measurements: BodyMeasurements? = null,
    val photoUris: List<String> = emptyList(),
    val fitNotes: String = "",
    val paymentMethod: PaymentMethod,
    val createdAt: Date = Date()
) {
    val subtotal: Double = outfit.items.size * 249.0
    /** 110% restocking fee per the PRD — pops the moment a card is picked. */
    val restockingNotice: String
        get() = "110% return restocking fee applies."
}

fun Order.canCharge(): Boolean = paymentMethod != PaymentMethod.CASH
