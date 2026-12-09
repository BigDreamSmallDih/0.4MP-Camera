package com.bigdream.mp04camera.camera

import kotlin.math.roundToInt

/**
 * Snaps [value] (0..255) to one of [levels] evenly spaced steps. [threshold], in -0.5..0.5,
 * nudges the rounding so a dither pattern can break up the banding.
 */
internal fun posterizeChannel(value: Float, levels: Int, threshold: Float): Int {
    val step = 255f / (levels - 1)
    return ((value / step + threshold).roundToInt() * step).roundToInt().coerceIn(0, 255)
}
