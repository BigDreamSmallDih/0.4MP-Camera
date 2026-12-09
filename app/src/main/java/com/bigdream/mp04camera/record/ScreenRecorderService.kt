package com.bigdream.mp04camera.record

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.MediaRecorder
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import com.bigdream.mp04camera.audio.AudioCapture
import com.bigdream.mp04camera.audio.AudioMode
import com.bigdream.mp04camera.audio.Mp4Mux
import com.bigdream.mp04camera.media.MediaSaver
import kotlinx.coroutines.flow.MutableStateFlow
import java.io.File

enum class RecorderPhase { IDLE, RECORDING, SAVING }

/** [serial] increases after every finished recording so the UI can show one result each. */
data class RecorderState(
    val phase: RecorderPhase = RecorderPhase.IDLE,
    val serial: Int = 0,
    val saved: Boolean = false,
)

class ScreenRecorderService : Service() {

    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var recorder: MediaRecorder? = null
    private var audio: AudioCapture? = null
    private var mode = AudioMode.OFF

    private val videoFile by lazy { File(cacheDir, "rec_video.mp4") }
    private val audioFile by lazy { File(cacheDir, "rec_audio.m4a") }
    private val mergedFile by lazy { File(cacheDir, "rec_merged.mp4") }

    @Volatile
    private var finishing = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start(intent)
            ACTION_STOP -> finish()
        }
        return START_NOT_STICKY
    }

    private fun start(intent: Intent) {
        mode = runCatching { AudioMode.valueOf(intent.getStringExtra(EXTRA_AUDIO_MODE).orEmpty()) }
            .getOrDefault(AudioMode.OFF)
        promoteToForeground()

        val resultCode = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val data = IntentCompat.getParcelableExtra(intent, EXTRA_DATA, Intent::class.java)
        if (data == null || resultCode != Activity.RESULT_OK) {
            abort()
            return
        }
        runCatching { begin(resultCode, data) }.onFailure { abort() }
    }

    private fun begin(resultCode: Int, data: Intent) {
        val metrics = resources.displayMetrics
        val width = VIDEO_WIDTH
        val height = (width * metrics.heightPixels / metrics.widthPixels) and 1.inv()

        videoFile.delete()
        audioFile.delete()
        mergedFile.delete()

        val mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(this)
        } else {
            @Suppress("DEPRECATION") MediaRecorder()
        }
        mediaRecorder.apply {
            setVideoSource(MediaRecorder.VideoSource.SURFACE)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setVideoEncoder(MediaRecorder.VideoEncoder.H264)
            setVideoSize(width, height)
            setVideoFrameRate(VIDEO_FPS)
            setVideoEncodingBitRate(VIDEO_BITRATE)
            setOutputFile(videoFile.path)
            prepare()
        }
        recorder = mediaRecorder

        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val mediaProjection = manager.getMediaProjection(resultCode, data)
        // Android 14 requires a callback before the first virtual display.
        mediaProjection.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() = finish()
        }, Handler(Looper.getMainLooper()))
        projection = mediaProjection

        display = mediaProjection.createVirtualDisplay(
            "0.4MP", width, height, metrics.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            mediaRecorder.surface, null, null,
        )
        mediaRecorder.start()

        if (mode != AudioMode.OFF) {
            audio = AudioCapture(mode, audioFile).also { it.start() }
        }
        RecorderStatus.state.value = RecorderStatus.state.value.copy(phase = RecorderPhase.RECORDING)
    }

    private fun finish() {
        if (finishing) return
        finishing = true
        if (RecorderStatus.state.value.phase != RecorderPhase.RECORDING) {
            stopSelf()
            return
        }
        RecorderStatus.state.value = RecorderStatus.state.value.copy(phase = RecorderPhase.SAVING)

        Thread {
            runCatching { audio?.stop() }
            runCatching { recorder?.stop() }
            recorder?.release()
            display?.release()
            projection?.stop()

            val saved = runCatching {
                val source = if (mode == AudioMode.OFF) {
                    videoFile
                } else {
                    // A clip too short to hold audio still saves as video only.
                    runCatching { Mp4Mux.merge(videoFile, audioFile, mergedFile); mergedFile }
                        .getOrDefault(videoFile)
                }
                MediaSaver.saveVideo(this, source)
            }.getOrDefault(false)

            videoFile.delete()
            audioFile.delete()
            mergedFile.delete()
            publishDone(saved)
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
            stopSelf()
        }.start()
    }

    private fun abort() {
        runCatching { recorder?.release() }
        display?.release()
        projection?.stop()
        publishDone(false)
        finishing = true
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun publishDone(saved: Boolean) {
        val current = RecorderStatus.state.value
        RecorderStatus.state.value = RecorderState(RecorderPhase.IDLE, current.serial + 1, saved)
    }

    private fun promoteToForeground() {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL_ID, "Screen recording", NotificationManager.IMPORTANCE_LOW)
        )
        val stop = PendingIntent.getService(
            this, 0,
            Intent(this, ScreenRecorderService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE,
        )
        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.presence_video_busy)
            .setContentTitle("0.4MP Camera")
            .setContentText("Recording screen")
            .setOngoing(true)
            .addAction(0, "Stop", stop)
            .build()

        var type = ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION
        if (mode != AudioMode.OFF) type = type or ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
        ServiceCompat.startForeground(this, NOTIFICATION_ID, notification, type)
    }

    companion object {
        private const val ACTION_START = "com.bigdream.mp04camera.START_RECORDING"
        private const val ACTION_STOP = "com.bigdream.mp04camera.STOP_RECORDING"
        private const val EXTRA_RESULT_CODE = "result_code"
        private const val EXTRA_DATA = "projection_data"
        private const val EXTRA_AUDIO_MODE = "audio_mode"
        private const val CHANNEL_ID = "screen_recording"
        private const val NOTIFICATION_ID = 4
        private const val VIDEO_WIDTH = 480
        private const val VIDEO_FPS = 24
        private const val VIDEO_BITRATE = 1_500_000

        fun start(context: Context, resultCode: Int, data: Intent, mode: AudioMode) {
            val intent = Intent(context, ScreenRecorderService::class.java)
                .setAction(ACTION_START)
                .putExtra(EXTRA_RESULT_CODE, resultCode)
                .putExtra(EXTRA_DATA, data)
                .putExtra(EXTRA_AUDIO_MODE, mode.name)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.startService(
                Intent(context, ScreenRecorderService::class.java).setAction(ACTION_STOP)
            )
        }
    }
}

object RecorderStatus {
    val state = MutableStateFlow(RecorderState())
}
