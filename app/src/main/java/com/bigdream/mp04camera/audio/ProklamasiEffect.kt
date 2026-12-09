package com.bigdream.mp04camera.audio

import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Turns mono 16-bit PCM into the harsh, blown-out sound of an overdriven
 * loudspeaker: band-limited, heavily clipped, crushed and hissy.
 * Keeps filter state between calls, so feed it consecutive buffers.
 */
class ProklamasiEffect(sampleRate: Int, private val random: Random = Random.Default) {

    private val highPassCoeff: Float
    private val lowPassCoeff: Float

    private var hpPrevIn = 0f
    private var hpPrevOut = 0f
    private var lpOut = 0f
    private var held = 0f
    private var holdCount = 0

    init {
        val dt = 1f / sampleRate
        val hpRc = 1f / (2f * PI.toFloat() * HIGH_PASS_HZ)
        val lpRc = 1f / (2f * PI.toFloat() * LOW_PASS_HZ)
        highPassCoeff = hpRc / (hpRc + dt)
        lowPassCoeff = dt / (lpRc + dt)
    }

    fun process(buffer: ShortArray, count: Int) {
        for (i in 0 until count) {
            val x = buffer[i] / 32768f

            val hp = highPassCoeff * (hpPrevOut + x - hpPrevIn)
            hpPrevIn = x
            hpPrevOut = hp
            lpOut += lowPassCoeff * (hp - lpOut)

            val driven = (lpOut * DRIVE).coerceIn(-CLIP_LEVEL, CLIP_LEVEL) / CLIP_LEVEL

            // Sample-and-hold drops the effective sample rate and adds the gritty edge.
            if (holdCount == 0) {
                held = (driven * CRUSH_LEVELS).roundToInt() / CRUSH_LEVELS.toFloat()
            }
            holdCount = (holdCount + 1) % HOLD_SAMPLES

            val hiss = (random.nextFloat() * 2f - 1f) * HISS
            val y = ((held + hiss) * OUTPUT_GAIN).coerceIn(-1f, 1f)
            buffer[i] = (y * 32767f).roundToInt().toShort()
        }
    }

    private companion object {
        const val HIGH_PASS_HZ = 400f
        const val LOW_PASS_HZ = 3000f
        const val DRIVE = 18f
        const val CLIP_LEVEL = 0.6f
        const val CRUSH_LEVELS = 16
        const val HOLD_SAMPLES = 3
        const val HISS = 0.03f
        const val OUTPUT_GAIN = 0.9f
    }
}
