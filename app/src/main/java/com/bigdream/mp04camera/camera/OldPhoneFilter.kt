package com.bigdream.mp04camera.camera

import android.graphics.Bitmap
import kotlin.math.abs
import kotlin.random.Random

/** Emulates a cheap early-2000s phone sensor on an already upright frame. */
object OldPhoneFilter {

    private const val FRINGE_THRESHOLD = 24f
    private const val BLACK_LIFT = 12f

    fun apply(
        src: Bitmap,
        resolution: ImageResolution,
        quality: ImageQuality,
        random: Random = Random.Default,
    ): Bitmap {
        val w = resolution.width
        val h = resolution.height
        val scaled = Bitmap.createScaledBitmap(src, w, h, true)
        val px = IntArray(w * h)
        scaled.getPixels(px, 0, w, 0, 0, w, h)
        if (scaled !== src) scaled.recycle()

        val y = FloatArray(w * h)
        val cb = FloatArray(w * h)
        val cr = FloatArray(w * h)
        splitWithFringing(px, w, h, y, cb, cr)
        subsampleChroma(cb, cr, w, h)

        val rowDrift = FloatArray(h) { (random.nextFloat() * 2f - 1f) * quality.bandNoise }
        val out = IntArray(w * h)
        for (row in 0 until h) {
            for (col in 0 until w) {
                val i = row * w + col
                val dark = 1f - y[i] / 255f
                val grain = (random.nextFloat() * 2f - 1f) * quality.noise * (0.4f + dark)
                val luma = BLACK_LIFT + (y[i] + grain + rowDrift[row] * (0.5f + dark)) * 0.95f
                val r = luma + cr[i]
                val b = luma + cb[i]
                val g = (luma - 0.299f * r - 0.114f * b) / 0.587f
                out[i] = pack(r, g, b)
            }
        }
        return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
    }

    // High-contrast edges bleed purple, like cheap lenses with lateral aberration.
    private fun splitWithFringing(
        px: IntArray, w: Int, h: Int,
        y: FloatArray, cb: FloatArray, cr: FloatArray,
    ) {
        for (row in 0 until h) {
            for (col in 0 until w) {
                val i = row * w + col
                val left = px[row * w + (col - 1).coerceAtLeast(0)]
                val right = px[row * w + (col + 1).coerceAtMost(w - 1)]
                val fringe = (abs(luma(right) - luma(left)) - FRINGE_THRESHOLD).coerceAtLeast(0f) * 0.3f

                val c = px[i]
                val r = ((c shr 16) and 0xFF) + fringe * 0.8f
                val g = ((c shr 8) and 0xFF).toFloat()
                val b = (c and 0xFF) + fringe
                val luma = 0.299f * r + 0.587f * g + 0.114f * b
                y[i] = luma
                cb[i] = b - luma
                cr[i] = r - luma
            }
        }
    }

    // Color resolution is half of luma resolution on a Bayer sensor after demosaicing.
    private fun subsampleChroma(cb: FloatArray, cr: FloatArray, w: Int, h: Int) {
        for (by in 0 until h step 2) {
            for (bx in 0 until w step 2) {
                var sumCb = 0f
                var sumCr = 0f
                var count = 0
                for (dy in 0..1) for (dx in 0..1) {
                    val yy = by + dy
                    val xx = bx + dx
                    if (yy < h && xx < w) {
                        sumCb += cb[yy * w + xx]
                        sumCr += cr[yy * w + xx]
                        count++
                    }
                }
                for (dy in 0..1) for (dx in 0..1) {
                    val yy = by + dy
                    val xx = bx + dx
                    if (yy < h && xx < w) {
                        cb[yy * w + xx] = sumCb / count
                        cr[yy * w + xx] = sumCr / count
                    }
                }
            }
        }
    }

    private fun luma(c: Int): Float =
        0.299f * ((c shr 16) and 0xFF) + 0.587f * ((c shr 8) and 0xFF) + 0.114f * (c and 0xFF)

    private fun pack(r: Float, g: Float, b: Float): Int =
        (0xFF shl 24) or (clamp(r) shl 16) or (clamp(g) shl 8) or clamp(b)

    private fun clamp(v: Float): Int = v.toInt().coerceIn(0, 255)
}
