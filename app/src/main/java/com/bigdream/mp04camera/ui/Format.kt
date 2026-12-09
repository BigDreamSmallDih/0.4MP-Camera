package com.bigdream.mp04camera.ui

import java.util.Locale

/** Minutes keep counting past 59 instead of rolling into hours. */
fun formatElapsed(millis: Long): String {
    val seconds = (millis / 1000).coerceAtLeast(0)
    return String.format(Locale.US, "%02d:%02d", seconds / 60, seconds % 60)
}

fun formatZoom(ratio: Float): String = String.format(Locale.US, "%.1fx", ratio)
