package io.xtinct.fvbr1ck.outfitengine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorHarmonyTest {

    @Test
    fun emptyInputScoresZero() {
        assertEquals(0.0, ColorHarmony.harmonyScore(emptyList()), 0.0)
    }

    @Test
    fun allMalformedInputScoresZero() {
        // Every input is junk — we can't pretend to score this.
        val score = ColorHarmony.harmonyScore(listOf("nope", "not a color", "??"))
        assertEquals(0.0, score, 0.0)
    }

    @Test
    fun malformedHexIsIgnored() {
        // One bad input + one good — only the good one contributes to hue spread.
        val score = ColorHarmony.harmonyScore(listOf("nope", "#ff0000"))
        assertTrue("expected > 0, got $score", score > 0.0)
    }

    @Test
    fun monochromeDetected() {
        // Tight lightness range, varied hue -> 1.0 monochrome bonus.
        val score = ColorHarmony.harmonyScore(listOf("#222222", "#dddddd"))
        assertTrue("monochrome, got $score", score >= 0.85)
    }

    @Test
    fun allGreysAreNeutral() {
        val score = ColorHarmony.harmonyScore(listOf("#888888", "#aaaaaa", "#cccccc"))
        assertTrue("neutral, got $score", score >= 0.85)
    }

}
