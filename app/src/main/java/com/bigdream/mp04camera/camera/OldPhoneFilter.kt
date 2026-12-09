package com.bigdream.mp04camera.camera

import android.graphics.Bitmap

/**
 * Emulates a cheap early-2000s phone sensor on a frame that is already at its target size.
 * Buffers are reused between calls, so use one instance from one thread.
 */
class OldPhoneFilter {

    private var px = IntArray(0)
    private var lum = IntArray(0)
    private var out = IntArray(0)
    private var y = FloatArray(0)
    private var cb = FloatArray(0)
    private var cr = FloatArray(0)
    private var seed = 0x2F6E2B1

    fun apply(src: Bitmap, quality: ImageQuality): Bitmap {
        val w = src.width
        val h = src.height
        ensureCapacity(w * h)
        src.getPixels(px, 0, w, 0, 0, w, h)

        measureLuma(w, h)
        splitWithFringing(w, h)
        subsampleChroma(w, h)

        for (row in 0 until h) {
            val drift = nextNoise() * quality.bandNoise
            val base = row * w
            for (col in 0 until w) {
                val i = base + col
                val dark = 1f - y[i] / 255f
                val grain = nextNoise() * quality.noise * (0.4f + dark)
                val luma = BLACK_LIFT + (y[i] + grain + drift * (0.5f + dark)) * 0.95f
                val r = luma + cr[i]
                val b = luma + cb[i]
                val g = (luma - 0.299f * r - 0.114f * b) / 0.587f
                out[i] = pack(r, g, b)
            }
        }
        val result = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        result.setPixels(out, 0, w, 0, 0, w, h)
        return result
    }

    private fun ensureCapacity(count: Int) {
        if (px.size >= count) return
        px = IntArray(count)
        lum = IntArray(count)
        out = IntArray(count)
        y = FloatArray(count)
        cb = FloatArray(count)
        cr = FloatArray(count)
    }

    private fun measureLuma(w: Int, h: Int) {
        for (i in 0 until w * h) {
            val c = px[i]
            lum[i] = (77 * ((c shr 16) and 0xFF) + 150 * ((c shr 8) and 0xFF) + 29 * (c and 0xFF)) shr 8
        }
    }

    // High-contrast edges bleed purple, like cheap lenses with lateral aberration.
    private fun splitWithFringing(w: Int, h: Int) {
        for (row in 0 until h) {
            val base = row * w
            for (col in 0 until w) {
                val i = base + col
                val edge = Math.abs(lum[base + minOf(col + 1, w - 1)] - lum[base + maxOf(col - 1, 0)])
                val over = edge - FRINGE_THRESHOLD
                val fringe = if (over > 0) over * 0.3f else 0f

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
    private fun subsampleChroma(w: Int, h: Int) {
        for (by in 0 until h step 2) {
            for (bx in 0 until w step 2) {
                var sumCb = 0f
                var sumCr = 0f
                var count = 0
                for (dy in 0..1) for (dx in 0..1) {
                    if (by + dy < h && bx + dx < w) {
                        val i = (by + dy) * w + bx + dx
                        sumCb += cb[i]
                        sumCr += cr[i]
                        count++
                    }
                }
                for (dy in 0..1) for (dx in 0..1) {
                    if (by + dy < h && bx + dx < w) {
                        val i = (by + dy) * w + bx + dx
                        cb[i] = sumCb / count
                        cr[i] = sumCr / count
                    }
                }
            }
        }
    }

    // Xorshift is far cheaper per pixel than a library RNG and the noise only needs to look random.
    private fun nextNoise(): Float {
        var x = seed
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        seed = x
        return (x and 0xFFFF) / 32768f - 1f
    }

    private fun pack(r: Float, g: Float, b: Float): Int =
        (0xFF shl 24) or (clamp(r) shl 16) or (clamp(g) shl 8) or clamp(b)

    private fun clamp(v: Float): Int = v.toInt().coerceIn(0, 255)

    private companion object {
        const val FRINGE_THRESHOLD = 24
        const val BLACK_LIFT = 12f
    }
}
