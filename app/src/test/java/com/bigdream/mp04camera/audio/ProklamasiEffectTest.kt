package com.bigdream.mp04camera.audio

import org.junit.Assert.assertTrue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random
import org.junit.Test

class ProklamasiEffectTest {

    private val sampleRate = 44100

    private fun sine(freq: Double, amplitude: Double, count: Int) =
        ShortArray(count) { (sin(2 * PI * freq * it / sampleRate) * amplitude * 32767).toInt().toShort() }

    @Test
    fun quietSpeechBecomesLoudAndClipped() {
        val buffer = sine(1000.0, 0.05, sampleRate)
        ProklamasiEffect(sampleRate, Random(1)).process(buffer, buffer.size)
        val peak = buffer.drop(sampleRate / 2).maxOf { abs(it.toInt()) }
        assertTrue("peak was $peak", peak > 0.7 * 32767)
    }

    @Test
    fun outputStaysInsideSixteenBitRange() {
        val buffer = sine(500.0, 1.0, sampleRate)
        ProklamasiEffect(sampleRate, Random(2)).process(buffer, buffer.size)
        assertTrue(buffer.all { abs(it.toInt()) <= 32767 })
    }

    @Test
    fun lowRumbleIsFilteredOut() {
        val buffer = sine(40.0, 0.05, sampleRate)
        ProklamasiEffect(sampleRate, Random(3)).process(buffer, buffer.size)
        val peak = buffer.drop(sampleRate / 2).maxOf { abs(it.toInt()) }
        assertTrue("peak was $peak", peak < 0.5 * 32767)
    }
}
