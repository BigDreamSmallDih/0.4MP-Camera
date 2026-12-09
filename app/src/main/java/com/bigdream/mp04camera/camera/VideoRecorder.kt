package com.bigdream.mp04camera.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Rect
import android.media.MediaRecorder
import android.os.Build
import android.os.SystemClock
import android.view.Surface
import androidx.core.content.ContextCompat
import com.bigdream.mp04camera.audio.AudioCapture
import com.bigdream.mp04camera.audio.AudioMode
import com.bigdream.mp04camera.audio.Mp4Mux
import com.bigdream.mp04camera.media.MediaSaver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.io.File

/**
 * Records already filtered frames, so videos look exactly like the viewfinder.
 * Tiny frames are enlarged with nearest-neighbor before encoding, since many H.264
 * encoders reject anything below about 240x320.
 */
class VideoRecorder(private val context: Context) {

    private class Session(
        val recorder: MediaRecorder,
        val surface: Surface,
        val audio: AudioCapture?,
        val audioMode: AudioMode,
        val sourceWidth: Int,
        val sourceHeight: Int,
        scale: Int,
    ) {
        val source = Rect(0, 0, sourceWidth, sourceHeight)
        val target = Rect(0, 0, sourceWidth * scale, sourceHeight * scale)
        var useHardwareCanvas = true
        var frames = 0
        var drawError: String? = null
    }

    private val lock = Any()
    private var session: Session? = null
    private val _recording = MutableStateFlow(false)
    val recording: StateFlow<Boolean> = _recording

    // Bitmap filtering stays off so enlarged pixels keep hard edges.
    private val paint = Paint().apply {
        isFilterBitmap = false
        isAntiAlias = false
    }

    @Volatile
    var startedAtElapsed = 0L
        private set

    private val videoFile get() = File(context.cacheDir, "cam_video.mp4")
    private val audioFile get() = File(context.cacheDir, "cam_audio.m4a")
    private val mergedFile get() = File(context.cacheDir, "cam_merged.mp4")

    /** Returns null on success, otherwise a short reason. */
    fun start(resolution: ImageResolution, quality: ImageQuality, requested: AudioMode): String? {
        synchronized(lock) {
            if (session != null) return "already recording"
            cleanup()

            val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            val audioMode = if (micGranted) requested else AudioMode.OFF
            val scale = encodeScale(resolution)

            val recorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION") MediaRecorder()
            }
            try {
                recorder.apply {
                    setVideoSource(MediaRecorder.VideoSource.SURFACE)
                    setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                    setVideoEncoder(MediaRecorder.VideoEncoder.H264)
                    setVideoSize(resolution.width * scale, resolution.height * scale)
                    setVideoFrameRate(VIDEO_FPS)
                    setVideoEncodingBitRate(videoBitrate(resolution, quality))
                    setOutputFile(videoFile.path)
                    prepare()
                }
                val surface = recorder.surface
                recorder.start()
                val audio = if (audioMode == AudioMode.OFF) null else AudioCapture(audioMode, audioFile).also { it.start() }
                session = Session(recorder, surface, audio, audioMode, resolution.width, resolution.height, scale)
                startedAtElapsed = SystemClock.elapsedRealtime()
                _recording.value = true
                return null
            } catch (t: Throwable) {
                runCatching { recorder.release() }
                return describe(t)
            }
        }
    }

    /** Called from the camera thread for every filtered frame. */
    fun push(bitmap: Bitmap) {
        synchronized(lock) {
            val s = session ?: return
            if (bitmap.width != s.sourceWidth || bitmap.height != s.sourceHeight) return
            try {
                val canvas = lockCanvas(s)
                canvas.drawBitmap(bitmap, s.source, s.target, paint)
                s.surface.unlockCanvasAndPost(canvas)
                s.frames++
            } catch (t: Throwable) {
                s.drawError = describe(t)
            }
        }
    }

    // Some devices refuse a software canvas on the recorder surface and others refuse a hardware one.
    private fun lockCanvas(s: Session): Canvas {
        if (s.useHardwareCanvas) {
            try {
                return s.surface.lockHardwareCanvas()
            } catch (t: Throwable) {
                s.useHardwareCanvas = false
                s.drawError = describe(t)
            }
        }
        return s.surface.lockCanvas(null)
    }

    /**
     * Finishes and saves in the background. [onDone] runs on that background thread with
     * null on success, otherwise a short reason.
     */
    fun stop(onDone: (String?) -> Unit) {
        val finished = synchronized(lock) {
            val s = session ?: return
            session = null
            _recording.value = false
            s
        }
        Thread({
            runCatching { finished.audio?.stop() }
            val stopError = runCatching { finished.recorder.stop() }.exceptionOrNull()
            runCatching { finished.recorder.release() }
            val error = when {
                stopError != null -> {
                    val draw = finished.drawError?.let { ", draw: $it" }.orEmpty()
                    "encoder stop: ${describe(stopError)} (${finished.frames} frames$draw)"
                }
                !save(finished.audioMode) -> "could not write to the gallery"
                else -> null
            }
            cleanup()
            onDone(error)
        }, "video-finish").start()
    }

    private fun save(audioMode: AudioMode): Boolean {
        val source = if (audioMode == AudioMode.OFF) {
            videoFile
        } else {
            // A clip too short to hold audio still saves as video only.
            runCatching { Mp4Mux.merge(videoFile, audioFile, mergedFile); mergedFile }.getOrDefault(videoFile)
        }
        return MediaSaver.saveVideo(context, source)
    }

    private fun describe(t: Throwable): String =
        "${t.javaClass.simpleName}: ${t.message}".take(MAX_ERROR_CHARS)

    private fun cleanup() {
        videoFile.delete()
        audioFile.delete()
        mergedFile.delete()
    }

    private companion object {
        const val MAX_ERROR_CHARS = 90
    }
}
