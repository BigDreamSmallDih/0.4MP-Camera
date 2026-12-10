package com.bigdream.mp04camera.camera

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.TimeZone

class DateStampTest {

    @Test
    fun formatsTwoDigitYearAndClock() {
        // 2026-12-10 08:05 UTC
        val millis = 1_796_889_900_000L
        assertEquals("'26 12 10  08:05", formatStamp(millis, TimeZone.getTimeZone("UTC")))
    }

    @Test
    fun followsTheGivenZone() {
        val millis = 1_796_889_900_000L
        assertEquals("'26 12 10  15:05", formatStamp(millis, TimeZone.getTimeZone("Asia/Jakarta")))
    }
}
