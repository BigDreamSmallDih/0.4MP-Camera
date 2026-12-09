package com.bigdream.mp04camera.camera

enum class ImageResolution(val width: Int, val height: Int, val label: String) {
    VGA(480, 640, "480x640"),
    QVGA(240, 320, "240x320"),
    QQVGA(120, 160, "120x160"),
}

/**
 * [noise] is per-pixel luma noise, [bandNoise] the per-row brightness drift,
 * [jpeg] the quality passed to the JPEG encoder.
 */
enum class ImageQuality(
    val label: String,
    val noise: Float,
    val bandNoise: Float,
    val jpeg: Int,
) {
    HIGH("High", 4f, 1.5f, 90),
    BASIC("Basic", 8f, 3f, 70),
    NORMAL("Normal", 14f, 5f, 50),
}

data class CaptureSettings(
    val resolution: ImageResolution = ImageResolution.VGA,
    val quality: ImageQuality = ImageQuality.BASIC,
)
