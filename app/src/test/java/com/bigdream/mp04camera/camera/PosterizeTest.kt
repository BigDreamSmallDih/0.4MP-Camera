package com.bigdream.mp04camera.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PosterizeTest {

    @Test
    fun twoLevelsSnapToBlackOrWhite() {
        assertEquals(0, posterizeChannel(100f, 2, 0f))
        assertEquals(255, posterizeChannel(200f, 2, 0f))
    }

    @Test
    fun extremesStayPut() {
        assertEquals(0, posterizeChannel(0f, 5, 0f))
        assertEquals(255, posterizeChannel(255f, 5, 0f))
    }

    @Test
    fun outOfRangeInputIsClamped() {
        assertEquals(0, posterizeChannel(-80f, 5, 0f))
        assertEquals(255, posterizeChannel(400f, 5, 0f))
    }

    @Test
    fun positiveThresholdRoundsUp() {
        assertEquals(0, posterizeChannel(100f, 2, 0f))
        assertEquals(255, posterizeChannel(100f, 2, 0.3f))
    }

    @Test
    fun outputOnlyUsesTheRequestedSteps() {
        val allowed = setOf(0, 64, 128, 191, 255)
        for (v in 0..255) assertTrue(posterizeChannel(v.toFloat(), 5, 0f) in allowed)
    }
}
