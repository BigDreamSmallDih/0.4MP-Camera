package com.bigdream.mp04camera.camera

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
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

/** Records already filtered frames, so videos look exactly like the viewfinder. */
class VideoRecorder(private val context: Context) {

    private class Session(
        val recorder: MediaRecorder,
        val surface: Surface,
        val audio: AudioCapture?,
        val audioMode: AudioMode,
        val width: Int,
        val height: Int,
    )

    private val lock = Any()
    private var session: Session? = null
    private val _recording = MutableStateFlow(false)
    val recording: StateFlow<Boolean> = _recording

    @Volatile
    var startedAtElapsed = 0L
        private set

    private val videoFile get() = File(context.cacheDir, "cam_video.mp4")
    private val audioFile get() = File(context.cacheDir, "cam_audio.m4a")
    private val mergedFile get() = File(context.cacheDir, "cam_merged.mp4")

    fun start(resolution: ImageResolution, quality: ImageQuality, requested: AudioMode): Boolean {
        synchronized(lock) {
            if (session != null) return false
            cleanup()

            val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
            val audioMode = if (micGranted) requested else AudioMode.OFF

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
                    setVideoSize(resolution.width, resolution.height)
                    setVideoFrameRate(VIDEO_FPS)
                    setVideoEncodingBitRate(videoBitrate(resolution, quality))
                    setOutputFile(videoFile.path)
                    prepare()
                }
                val surface = recorder.surface
                recorder.start()
                val audio = if (audioMode == AudioMode.OFF) null else AudioCapture(audioMode, audioFile).also { it.start() }
                session = Session(recorder, surface, audio, audioMode, resolution.width, resolution.height)
                startedAtElapsed = SystemClock.elapsedRealtime()
                _recording.value = true
                return true
            } catch (t: Throwable) {
                runCatching { recorder.release() }
                return false
            }
        }
    }

    /** Called from the camera thread for every filtered frame. */
    fun push(bitmap: Bitmap) {
        synchronized(lock) {
            val s = session ?: return
            if (bitmap.width != s.width || bitmap.height != s.height) return
            runCatching {
                val canvas = s.surface.lockCanvas(null)
                canvas.drawBitmap(bitmap, 0f, 0f, null)
                s.surface.unlockCanvasAndPost(canvas)
            }
        }
    }

    /** Finishes and saves in the background; [onDone] runs on that background thread. */
    fun stop(onDone: (Boolean) -> Unit) {
        val finished = synchronized(lock) {
            val s = session ?: return
            session = null
            _recording.value = false
            s
        }
        Thread({
            runCatching { finished.audio?.stop() }
            val stopped = runCatching { finished.recorder.stop() }.isSuccess
            runCatching { finished.recorder.release() }
            val saved = stopped && save(finished.audioMode)
            cleanup()
            onDone(saved)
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

    private fun cleanup() {
        videoFile.delete()
        audioFile.delete()
        mergedFile.delete()
    }
}
