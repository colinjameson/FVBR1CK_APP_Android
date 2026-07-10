package io.xtinct.fvbr1ck.scan

import org.junit.Assert.assertEquals
import org.junit.Test

class MeasurementExtractorTest {

    @Test
    fun demoReturnsSensibleAdultProfile() {
        val m = MeasurementExtractor.demo()
        assertEquals(178.0, m.heightCM, 0.0)
        assertEquals(98.0, m.chestCircumferenceCM, 0.0)
        assertEquals("M", m.derivedSize)
    }

    @Test
    fun composeFallsBackToAnthropometricWhenNoDepth() {
        val flat = DepthSnapshot.flat(640, 480)
        val empty = Landmarks(
            nose = null, leftShoulder = null, rightShoulder = null,
            leftElbow = null, rightElbow = null, leftWrist = null, rightWrist = null,
            leftHip = null, rightHip = null, leftKnee = null, rightKnee = null,
            leftAnkle = null, rightAnkle = null,
        )
        val m = MeasurementExtractor.compose(
            landmarks = empty,
            depth = flat,
            focalLen = 500f,
            confidence = 0.4,
        )
        // With no landmarks and no depth, height/shoulder should land on their
        // anthropometric defaults (178.0, 44.0) — the extractor should never
        // throw or return 0 here.
        assertEquals(178.0, m.heightCM, 0.0)
        assertEquals(44.0, m.shoulderWidthCM, 0.0)
    }
}
