package io.xtinct.fvbr1ck.models

import java.util.Date

/**
 * Output of a body scan (LiDAR / ARCore / anthropometric fallback).
 * All measurements stored in centimetres; [format] converts to inches.
 */
data class BodyMeasurements(
    val heightCM: Double,
    val shoulderWidthCM: Double,
    val sleeveLengthCM: Double,
    val chestCircumferenceCM: Double,
    val waistCircumferenceCM: Double,
    val hipCircumferenceCM: Double,
    val inseamCM: Double,
    val neckCircumferenceCM: Double,
    val thighCircumferenceCM: Double,
    val capturedAt: Date = Date(),
    val confidence: Double = 0.0
) {
    /** Conservative letter-size mapping; rounds up when straddling. */
    val derivedSize: String
        get() = when {
            chestCircumferenceCM < 86 -> "XS"
            chestCircumferenceCM < 92 -> "S"
            chestCircumferenceCM < 100 -> "M"
            chestCircumferenceCM < 108 -> "L"
            chestCircumferenceCM < 118 -> "XL"
            else -> "XXL"
        }

    fun format(value: Double, unit: LengthUnit, precision: Int = 1): String {
        val v = if (unit == LengthUnit.CM) value else value / 2.54
        return String.format("%.${precision}f %s", v, unit.label)
    }

    companion object {
        /** Average adult demo profile used as simulator / non-depth fallback. */
        val DEMO = BodyMeasurements(
            heightCM = 178.0,
            shoulderWidthCM = 44.0,
            sleeveLengthCM = 63.5,
            chestCircumferenceCM = 98.0,
            waistCircumferenceCM = 81.0,
            hipCircumferenceCM = 96.0,
            inseamCM = 81.0,
            neckCircumferenceCM = 39.0,
            thighCircumferenceCM = 56.0,
            confidence = 0.0
        )
    }
}

enum class LengthUnit(val label: String) {
    CM("cm"),
    INCHES("in")
}
