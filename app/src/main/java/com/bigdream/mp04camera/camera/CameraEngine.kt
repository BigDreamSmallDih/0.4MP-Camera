package com.bigdream.mp04camera.camera

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.ImageProxy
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
 * Feeds camera frames through [OldPhoneFilter]. Preview and saved photos both
 * come from the same filtered frame, so what you see is what gets saved.
 */
class CameraEngine(private val context: Context) {

    private val executor = Executors.newSingleThreadExecutor()
    private val _frame = MutableStateFlow<Bitmap?>(null)
    val frame: StateFlow<Bitmap?> = _frame

    @Volatile
    var settings: CaptureSettings = CaptureSettings()

    private var lastFrameNanos = 0L
    private var provider: ProcessCameraProvider? = null
    private var analysis: ImageAnalysis? = null

    fun start(owner: LifecycleOwner, onError: (Throwable) -> Unit) {
        val future = ProcessCameraProvider.getInstance(context)
        future.addListener({
            try {
                val cameraProvider = future.get()
                val useCase = ImageAnalysis.Builder()
                    .setResolutionSelector(
                        ResolutionSelector.Builder()
                            .setResolutionStrategy(ResolutionStrategy.HIGHEST_AVAILABLE_STRATEGY)
                            .build()
                    )
                    .setOutputImageFormat(ImageAnalysis.OUTPUT_IMAGE_FORMAT_RGBA_8888)
                    .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                    .build()
                useCase.setAnalyzer(executor, ::process)

                cameraProvider.unbindAll()
                cameraProvider.bindToLifecycle(owner, CameraSelector.DEFAULT_BACK_CAMERA, useCase)
                provider = cameraProvider
                analysis = useCase
            } catch (t: Throwable) {
                onError(t)
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun stop() {
        analysis?.clearAnalyzer()
        analysis?.let { provider?.unbind(it) }
        executor.shutdown()
    }

    fun capture(): Boolean {
        val shot = _frame.value ?: return false
        return MediaSaver.savePhoto(context, shot, settings.quality.jpeg)
    }

    private fun process(image: ImageProxy) {
        image.use {
            val now = System.nanoTime()
            if (now - lastFrameNanos < FRAME_INTERVAL_NANOS) return
            lastFrameNanos = now

            val raw = it.toBitmap()
            val upright = raw.rotated(it.imageInfo.rotationDegrees)
            val s = settings
            _frame.value = OldPhoneFilter.apply(upright, s.resolution, s.quality)
            if (upright !== raw) upright.recycle()
            raw.recycle()
        }
    }

    private fun Bitmap.rotated(degrees: Int): Bitmap {
        if (degrees == 0) return this
        val m = Matrix().apply { postRotate(degrees.toFloat()) }
        return Bitmap.createBitmap(this, 0, 0, width, height, m, true)
    }

    private companion object {
        const val FRAME_INTERVAL_NANOS = 83_000_000L
    }
}
