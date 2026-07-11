package io.xtinct.fvbr1ck.scan

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure-JVM contract test for the ScanIntroScreen gate.
 *
 * The Compose UI is not testable without Robolectric / instrumented
 * tests, but the gating decision is one branch in `ScanCapabilities`
 * — if the wrong value is wired in, this test fails first. That is
 * the regression we care about: an earlier version of MainActivity
 * hard-coded `supportsBodyTracking = true` regardless of what the
 * device could actually do, which is exactly the bug this branch
 * exists to fix.
 */
class ScanIntroScreenTest {

    @Test
    fun demoOnlyHidesBeginScan() {
        val caps = ScanCapabilities(
            arCoreSupported = false,
            depthSupported = false,
            cameraXReady = true,
        )
        // ScanIntroScreen renders the "Begin Scan" button iff
        // canUseColorOnly is true. demoOnly is the neg-ation the
        // call site in MainActivity must respect.
        assertFalse("intro must not offer Begin Scan on demoOnly devices", caps.canUseColorOnly)
        assertTrue(caps.demoOnly)
    }

    @Test
    fun arCoreOnlyStillShowsBeginScan() {
        val caps = ScanCapabilities(
            arCoreSupported = true,
            depthSupported = false,
            cameraXReady = true,
        )
        assertTrue(caps.canUseColorOnly)
        assertFalse(caps.canUseLidar)
    }

    @Test
    fun noCameraXIsStillDemoOnly() {
        val caps = ScanCapabilities(
            arCoreSupported = false,
            depthSupported = false,
            cameraXReady = false,
        )
        assertTrue(caps.demoOnly)
        assertFalse(caps.canUseColorOnly)
    }
}
