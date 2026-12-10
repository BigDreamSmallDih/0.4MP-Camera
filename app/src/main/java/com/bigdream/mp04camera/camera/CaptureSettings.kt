package com.bigdream.mp04camera.camera

import com.bigdream.mp04camera.audio.AudioMode

const val VIDEO_FPS = 15
private const val MIN_VIDEO_BITRATE = 150_000

enum class CaptureMode { PHOTO, VIDEO }

enum class ImageResolution(val width: Int, val height: Int, val label: String) {
    VGA(480, 640, "480x640"),
    QVGA(240, 320, "240x320"),
    QQVGA(120, 160, "120x160"),
}

/**
 * [noise] is per-pixel luma noise, [bandNoise] the per-row brightness drift,
 * [jpeg] the quality passed to the JPEG encoder, [videoBitsPerPixel] the video bitrate budget.
 */
enum class ImageQuality(
    val label: String,
    val noise: Float,
    val bandNoise: Float,
    val jpeg: Int,
    val videoBitsPerPixel: Float,
) {
    HIGH("High", 4f, 1.5f, 90, 0.18f),
    BASIC("Basic", 8f, 3f, 70, 0.12f),
    NORMAL("Normal", 14f, 5f, 50, 0.07f),
}

data class CaptureSettings(
    val resolution: ImageResolution = ImageResolution.VGA,
    val quality: ImageQuality = ImageQuality.BASIC,
    val audio: AudioMode = AudioMode.MIC,
    val kartel: Boolean = false,
    val colorStyle: ColorStyle = ColorStyle.NATURAL,
    val dateStamp: Boolean = false,
    val timerSeconds: Int = 0,
    val sounds: Boolean = true,
)

val TIMER_CHOICES = listOf(0, 3, 10)

private const val MIN_ENCODE_WIDTH = 240

/** Integer enlargement that brings tiny frames up to a size every H.264 encoder accepts. */
fun encodeScale(resolution: ImageResolution): Int = maxOf(1, MIN_ENCODE_WIDTH / resolution.width)

fun videoBitrate(resolution: ImageResolution, quality: ImageQuality): Int =
    (resolution.width * resolution.height * VIDEO_FPS * quality.videoBitsPerPixel)
        .toInt()
        .coerceAtLeast(MIN_VIDEO_BITRATE)
