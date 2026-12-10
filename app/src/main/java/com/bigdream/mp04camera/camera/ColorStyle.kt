package com.bigdream.mp04camera.camera

enum class ColorStyle(val label: String) {
    NATURAL("Natural"),
    MONO("Black & white"),
    SEPIA("Sepia"),
    NIGHT("Night vision"),
    WARM("Warm");

    /** Writes the restyled channels, each 0..255 before clamping, into [out] as r, g, b. */
    fun transform(r: Float, g: Float, b: Float, out: FloatArray) {
        val luma = 0.299f * r + 0.587f * g + 0.114f * b
        when (this) {
            NATURAL -> {
                out[0] = r
                out[1] = g
                out[2] = b
            }
            MONO -> {
                out[0] = luma
                out[1] = luma
                out[2] = luma
            }
            SEPIA -> {
                out[0] = luma * 1.07f + 14f
                out[1] = luma * 0.92f + 6f
                out[2] = luma * 0.70f
            }
            NIGHT -> {
                out[0] = luma * 0.15f
                out[1] = luma * 1.15f + 20f
                out[2] = luma * 0.20f
            }
            WARM -> {
                out[0] = r * 1.08f + 6f
                out[1] = g
                out[2] = b * 0.86f
            }
        }
    }
}
