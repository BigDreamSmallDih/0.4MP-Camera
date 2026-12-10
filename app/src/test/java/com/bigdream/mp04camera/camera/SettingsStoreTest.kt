package com.bigdream.mp04camera.camera

import org.junit.Assert.assertEquals
import org.junit.Test

class SettingsStoreTest {

    @Test
    fun missingNameFallsBack() {
        assertEquals(ImageQuality.NORMAL, enumOrDefault(null, ImageQuality.NORMAL))
    }

    @Test
    fun validNameIsParsed() {
        assertEquals(ImageQuality.HIGH, enumOrDefault("HIGH", ImageQuality.NORMAL))
    }

    @Test
    fun unknownNameFallsBack() {
        assertEquals(ImageQuality.BASIC, enumOrDefault("GONE", ImageQuality.BASIC))
    }
}
