package com.bigdream.mp04camera.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {

    @Test
    fun elapsedUnderAMinute() {
        assertEquals("00:00", formatElapsed(0))
        assertEquals("00:59", formatElapsed(59_999))
    }

    @Test
    fun elapsedKeepsCountingMinutes() {
        assertEquals("01:05", formatElapsed(65_000))
        assertEquals("62:05", formatElapsed(3_725_000))
    }

    @Test
    fun negativeElapsedClampsToZero() {
        assertEquals("00:00", formatElapsed(-500))
    }

    @Test
    fun zoomUsesOneDecimalAndDot() {
        assertEquals("1.0x", formatZoom(1f))
        assertEquals("2.5x", formatZoom(2.46f))
    }
}
