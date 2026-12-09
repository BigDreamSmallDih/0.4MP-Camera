package com.bigdream.mp04camera.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureSettingsTest {

    @Test
    fun higherQualityGetsMoreBitrate() {
        val high = videoBitrate(ImageResolution.VGA, ImageQuality.HIGH)
        val basic = videoBitrate(ImageResolution.VGA, ImageQuality.BASIC)
        val normal = videoBitrate(ImageResolution.VGA, ImageQuality.NORMAL)
        assertTrue(high > basic && basic > normal)
    }

    @Test
    fun largerResolutionGetsMoreBitrate() {
        assertTrue(
            videoBitrate(ImageResolution.VGA, ImageQuality.BASIC) >
                videoBitrate(ImageResolution.QVGA, ImageQuality.BASIC)
        )
    }

    @Test
    fun tinyFramesStillGetUsableBitrate() {
        assertEquals(150_000, videoBitrate(ImageResolution.QQVGA, ImageQuality.NORMAL))
    }

    @Test
    fun onlyTheSmallestResolutionIsEnlargedForEncoding() {
        assertEquals(1, encodeScale(ImageResolution.VGA))
        assertEquals(1, encodeScale(ImageResolution.QVGA))
        assertEquals(2, encodeScale(ImageResolution.QQVGA))
    }
}
