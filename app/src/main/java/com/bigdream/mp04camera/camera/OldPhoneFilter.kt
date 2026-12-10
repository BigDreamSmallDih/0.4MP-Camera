package com.bigdream.mp04camera.camera

import android.graphics.Bitmap

/**
 * Emulates a cheap early-2000s phone sensor on a frame that is already at its target size.
 * With [apply]'s kartel flag it goes much further and makes the picture deliberately awful.
 * Buffers are reused between calls, so use one instance from one thread.
 */
class OldPhoneFilter {

    private var px = IntArray(0)
    private var lum = IntArray(0)
    private var out = IntArray(0)
    private var y = FloatArray(0)
    private var cb = FloatArray(0)
    private var cr = FloatArray(0)
    private var prevY = FloatArray(0)
    private var columnStripe = FloatArray(0)
    private var blockOffset = FloatArray(0)
    private var prevWidth = 0
    private var prevHeight = 0
    private var seed = 0x2F6E2B1
    private val rgb = FloatArray(3)

    fun apply(
        src: Bitmap,
        quality: ImageQuality,
        kartel: Boolean = false,
        style: ColorStyle = ColorStyle.NATURAL,
    ): Bitmap {
        val w = src.width
        val h = src.height
        val count = w * h
        ensureCapacity(count)
        src.getPixels(px, 0, w, 0, 0, w, h)

        if (kartel) pixelate(w, h, maxOf(KARTEL_MIN_BLOCK, w / 100)) else prevWidth = 0
        measureLuma(count)
        splitWithFringing(w, h)
        subsampleChroma(w, h)
        if (kartel) {
            smear(w, h)
            boostChroma(count)
        }

        val noiseAmount = if (kartel) quality.noise * 2.6f + 10f else quality.noise
        val bandAmount = if (kartel) quality.bandNoise * 2.5f + 4f else quality.bandNoise
        val blocksPerRow = (w + 7) / 8
        if (kartel) rollKartelNoise(w, blocksPerRow * ((h + 7) / 8))

        for (row in 0 until h) {
            val drift = nextNoise() * bandAmount
            val base = row * w
            for (col in 0 until w) {
                val i = base + col
                val dark = 1f - y[i] / 255f
                val grain = nextNoise() * noiseAmount * (0.4f + dark)
                var luma = BLACK_LIFT + (y[i] + grain + drift * (0.5f + dark)) * 0.95f
                if (kartel) {
                    luma = (luma - 128f) * KARTEL_CONTRAST + 128f +
                        columnStripe[col] + blockOffset[(row shr 3) * blocksPerRow + (col shr 3)]
                }
                val r = luma + cr[i]
                val b = luma + cb[i]
                val g = (luma - 0.299f * r - 0.114f * b) / 0.587f
                style.transform(r, g, b, rgb)
                out[i] = if (kartel) packPosterized(rgb[0], rgb[1], rgb[2], row, col) else pack(rgb[0], rgb[1], rgb[2])
            }
        }
        if (kartel) addHotPixels(count)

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
        prevY = FloatArray(count)
        prevWidth = 0
    }

    private fun measureLuma(count: Int) {
        for (i in 0 until count) {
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

    // Averages each block into one flat square, the chunky mosaic look.
    private fun pixelate(w: Int, h: Int, block: Int) {
        for (by in 0 until h step block) {
            val yEnd = minOf(by + block, h)
            for (bx in 0 until w step block) {
                val xEnd = minOf(bx + block, w)
                var r = 0
                var g = 0
                var b = 0
                var n = 0
                for (yy in by until yEnd) for (xx in bx until xEnd) {
                    val c = px[yy * w + xx]
                    r += (c shr 16) and 0xFF
                    g += (c shr 8) and 0xFF
                    b += c and 0xFF
                    n++
                }
                val flat = (0xFF shl 24) or ((r / n) shl 16) or ((g / n) shl 8) or (b / n)
                for (yy in by until yEnd) for (xx in bx until xEnd) px[yy * w + xx] = flat
            }
        }
    }

    // Blends in the previous frame so moving things leave a mushy trail.
    private fun smear(w: Int, h: Int) {
        val count = w * h
        if (prevWidth == w && prevHeight == h) {
            for (i in 0 until count) y[i] = y[i] * (1f - GHOST) + prevY[i] * GHOST
        }
        System.arraycopy(y, 0, prevY, 0, count)
        prevWidth = w
        prevHeight = h
    }

    private fun boostChroma(count: Int) {
        for (i in 0 until count) {
            cb[i] *= KARTEL_SATURATION
            cr[i] *= KARTEL_SATURATION
        }
    }

    // Vertical stripes and 8x8 blocks that drift in brightness, like a badly compressed sensor feed.
    private fun rollKartelNoise(width: Int, blocks: Int) {
        if (columnStripe.size < width) columnStripe = FloatArray(width)
        if (blockOffset.size < blocks) blockOffset = FloatArray(blocks)
        for (i in 0 until width) columnStripe[i] = nextNoise() * STRIPE_AMOUNT
        for (i in 0 until blocks) blockOffset[i] = nextNoise() * BLOCK_AMOUNT
    }

    private fun addHotPixels(count: Int) {
        repeat(count / HOT_PIXEL_DIVISOR) {
            out[nextBits() % count] = HOT_COLORS[nextBits() % HOT_COLORS.size]
        }
    }

    // Xorshift is far cheaper per pixel than a library RNG and the noise only needs to look random.
    private fun nextBits(): Int {
        var x = seed
        x = x xor (x shl 13)
        x = x xor (x ushr 17)
        x = x xor (x shl 5)
        seed = x
        return x ushr 1
    }

    private fun nextNoise(): Float = (nextBits() and 0xFFFF) / 32768f - 1f

    private fun pack(r: Float, g: Float, b: Float): Int =
        (0xFF shl 24) or (clamp(r) shl 16) or (clamp(g) shl 8) or clamp(b)

    private fun packPosterized(r: Float, g: Float, b: Float, row: Int, col: Int): Int {
        val threshold = BAYER[((row and 3) shl 2) or (col and 3)] / 16f - 0.5f
        return (0xFF shl 24) or
            (posterizeChannel(r, KARTEL_LEVELS, threshold) shl 16) or
            (posterizeChannel(g, KARTEL_LEVELS, threshold) shl 8) or
            posterizeChannel(b, KARTEL_LEVELS, threshold)
    }

    private fun clamp(v: Float): Int = v.toInt().coerceIn(0, 255)

    private companion object {
        const val FRINGE_THRESHOLD = 24
        const val BLACK_LIFT = 12f

        const val KARTEL_MIN_BLOCK = 3
        const val KARTEL_LEVELS = 5
        const val KARTEL_CONTRAST = 1.3f
        const val KARTEL_SATURATION = 1.8f
        const val GHOST = 0.45f
        const val STRIPE_AMOUNT = 6f
        const val BLOCK_AMOUNT = 7f
        const val HOT_PIXEL_DIVISOR = 600

        val BAYER = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)
        val HOT_COLORS = intArrayOf(
            0xFFFFFFFF.toInt(), 0xFFFF00FF.toInt(), 0xFF00FFFF.toInt(), 0xFFFF2020.toInt(),
        )
    }
}
