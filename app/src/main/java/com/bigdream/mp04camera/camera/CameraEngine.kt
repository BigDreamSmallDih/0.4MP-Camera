package com.bigdream.mp04camera.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.util.Size
import androidx.camera.core.Camera
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
import androidx.camera.core.resolutionselector.AspectRatioStrategy
import androidx.camera.core.resolutionselector.ResolutionSelector
import androidx.camera.core.resolutionselector.ResolutionStrategy
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.core.content.ContextCompat
import androidx.lifecycle.LifecycleOwner
import com.bigdream.mp04camera.media.MediaSaver
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.concurrent.Executors

/**
 * Feeds camera frames through [OldPhoneFilter]. Preview, photos and videos all come
 * from the same filtered frame, so what you see is what gets saved.
 */
class CameraEngine(context: Context) {

    private val context = context.applicationContext
    private val executor = Executors.newSingleThreadExecutor()
    private val mainExecutor = ContextCompat.getMainExecutor(this.context)
    private val filter = OldPhoneFilter()
    private val stamp = DateStamp()

    private val _frame = MutableStateFlow<Bitmap?>(null)
    val frame: StateFlow<Bitmap?> = _frame

    private val _zoom = MutableStateFlow(1f)
    val zoom: StateFlow<Float> = _zoom

    private val _maxZoom = MutableStateFlow(1f)
    val maxZoom: StateFlow<Float> = _maxZoom

    private val _torch = MutableStateFlow(false)
    val torch: StateFlow<Boolean> = _torch

    private val _hasFlash = MutableStateFlow(false)
    val hasFlash: StateFlow<Boolean> = _hasFlash

    private val _frontFacing = MutableStateFlow(false)
    val frontFacing: StateFlow<Boolean> = _frontFacing

    val videoRecorder = VideoRecorder(this.context)
    val recording: StateFlow<Boolean> = videoRecorder.recording

    @Volatile
    var settings: CaptureSettings = CaptureSettings()

    private var lastFrameNanos = 0L
    private var provider: ProcessCameraProvider? = null
    private var analysis: ImageAnalysis? = null
    private var camera: Camera? = null
    private var owner: LifecycleOwner? = null
    private var onError: (Throwable) -> Unit = {}
    private var released = false

    fun start(owner: LifecycleOwner, onError: (Throwable) -> Unit) {
        this.owner = owner
        this.onError = onError
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                provider = future.get()
                bind()
            } catch (t: Throwable) {
                onError(t)
            }
        }, mainExecutor)
    }

    fun stop() {
        released = true
        videoRecorder.stop { }
        analysis?.clearAnalyzer()
        analysis?.let { provider?.unbind(it) }
        executor.shutdown()
    }

    /** Returns false when the device has no camera facing the other way. */
    fun switchCamera(): Boolean {
        val target = if (_frontFacing.value) CameraSelector.DEFAULT_BACK_CAMERA else CameraSelector.DEFAULT_FRONT_CAMERA
        val available = runCatching { provider?.hasCamera(target) == true }.getOrDefault(false)
        if (!available) return false
        _frontFacing.value = !_frontFacing.value
        bind()
        return true
    }

    fun toggleTorch() {
        val bound = camera ?: return
        if (!_hasFlash.value) return
        val next = !_torch.value
        bound.cameraControl.enableTorch(next)
        _torch.value = next
    }

    fun zoomBy(factor: Float) = setZoom(_zoom.value * factor)

    fun setZoom(ratio: Float) {
        val clamped = ratio.coerceIn(1f, _maxZoom.value)
        camera?.cameraControl?.setZoomRatio(clamped)
        _zoom.value = clamped
    }

    /** Returns null when recording started, otherwise a short reason. */
    fun startRecording(): String? =
        videoRecorder.start(settings.resolution, settings.quality, settings.audio)

    /** [onResult] runs on the main thread with null when the video was saved, otherwise a reason. */
    fun stopRecording(onResult: (String?) -> Unit) {
        videoRecorder.stop { error -> mainExecutor.execute { onResult(error) } }
    }

    /** Encodes and saves off the main thread; [onResult] runs on the main thread. */
    fun capture(onResult: (Boolean) -> Unit) {
        val shot = _frame.value
        if (shot == null) {
            onResult(false)
            return
        }
        val jpeg = settings.quality.jpeg
        Thread({
            val saved = MediaSaver.savePhoto(context, shot, jpeg)
            mainExecutor.execute { onResult(saved) }
        }, "photo-save").start()
    }

    private fun bind() {
        val cameraProvider = provider ?: return
        val lifecycleOwner = owner ?: return
        if (released) return
        try {
            analysis?.clearAnalyzer()
            val useCase = ImageAnalysis.Builder()
                .setResolutionSelector(
                    ResolutionSelector.Builder()
                        .setAspectRatioStrategy(AspectRatioStrategy.RATIO_4_3_FALLBACK_AUTO_STRATEGY)
                        .setResolutionStrategy(
                            ResolutionStrategy(
                                Size(ANALYSIS_WIDTH, ANALYSIS_HEIGHT),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_LOWER_THEN_HIGHER,
                            )
                        )
                        .build()
                )
                .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                .build()
            useCase.setAnalyzer(executor, ::process)

            val selector = if (_frontFacing.value) {
                CameraSelector.DEFAULT_FRONT_CAMERA
            } else {
                CameraSelector.DEFAULT_BACK_CAMERA
            }
            cameraProvider.unbindAll()
            val bound = cameraProvider.bindToLifecycle(lifecycleOwner, selector, useCase)
            analysis = useCase
            camera = bound

            _hasFlash.value = bound.cameraInfo.hasFlashUnit()
            _torch.value = false
            _maxZoom.value = minOf(bound.cameraInfo.zoomState.value?.maxZoomRatio ?: 1f, MAX_ZOOM)
            _zoom.value = 1f
        } catch (t: Throwable) {
            onError(t)
        }
    }

    private fun process(image: ImageProxy) {
        image.use {
            val s = settings
            val interval = if (s.kartel) KARTEL_FRAME_INTERVAL_NANOS else FRAME_INTERVAL_NANOS
            val now = System.nanoTime()
            if (now - lastFrameNanos < interval) return
            lastFrameNanos = now

            val scaled = it.toTargetSize(s.resolution, _frontFacing.value)
            val filtered = filter.apply(scaled, s.quality, s.kartel, s.colorStyle)
            scaled.recycle()
            if (s.dateStamp) stamp.draw(filtered)

            _frame.value = filtered
            videoRecorder.push(filtered)
        }
    }

    // Rotating, mirroring and downscaling in one matrix avoids two full-size copies per frame.
    private fun ImageProxy.toTargetSize(target: ImageResolution, mirror: Boolean): Bitmap {
        val raw = toBitmap()
        val degrees = imageInfo.rotationDegrees
        val sideways = degrees % 180 != 0
        val srcWidth = if (sideways) raw.height else raw.width
        val srcHeight = if (sideways) raw.width else raw.height
        val matrix = Matrix().apply {
            postRotate(degrees.toFloat())
            if (mirror) postScale(-1f, 1f)
            postScale(target.width / srcWidth.toFloat(), target.height / srcHeight.toFloat())
        }
        val result = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
        if (result !== raw) raw.recycle()
        return result
    }

    private companion object {
        const val ANALYSIS_WIDTH = 1280
        const val ANALYSIS_HEIGHT = 960
        const val MAX_ZOOM = 8f
        const val FRAME_INTERVAL_NANOS = 60_000_000L
        const val KARTEL_FRAME_INTERVAL_NANOS = 140_000_000L
    }
}
