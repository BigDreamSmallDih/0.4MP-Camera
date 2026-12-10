package com.bigdream.mp04camera.camera

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorStyleTest {

    private fun run(style: ColorStyle, r: Float, g: Float, b: Float) =
        FloatArray(3).also { style.transform(r, g, b, it) }

    @Test
    fun naturalLeavesColorsAlone() {
        assertEquals(listOf(10f, 120f, 240f), run(ColorStyle.NATURAL, 10f, 120f, 240f).toList())
    }

    @Test
    fun monoGivesEqualChannels() {
        val out = run(ColorStyle.MONO, 200f, 40f, 90f)
        assertEquals(out[0], out[1], 0.001f)
        assertEquals(out[1], out[2], 0.001f)
    }

    @Test
    fun nightVisionIsGreenDominant() {
        val out = run(ColorStyle.NIGHT, 128f, 128f, 128f)
        assertTrue(out[1] > out[0] && out[1] > out[2])
    }

    @Test
    fun warmShiftsTowardRed() {
        val out = run(ColorStyle.WARM, 100f, 100f, 100f)
        assertTrue(out[0] > out[2])
    }
}
