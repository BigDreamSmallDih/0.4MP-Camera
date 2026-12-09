package com.bigdream.mp04camera.ui

import android.Manifest
import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.media.projection.MediaProjectionManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.bigdream.mp04camera.audio.AudioMode
import com.bigdream.mp04camera.record.RecorderPhase
import com.bigdream.mp04camera.record.RecorderStatus
import com.bigdream.mp04camera.record.ScreenRecorderService

@Composable
fun RecorderScreen(onGallery: () -> Unit, onBack: () -> Unit) {
    val context = LocalContext.current
    val state by RecorderStatus.state.collectAsState()
    var audioMode by remember { mutableStateOf(AudioMode.MIC) }

    val projectionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        if (result.resultCode == Activity.RESULT_OK && data != null) {
            ScreenRecorderService.start(context, result.resultCode, data, audioMode)
        }
    }

    fun requestProjection() {
        val manager = context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        projectionLauncher.launch(manager.createScreenCaptureIntent())
    }

    val micPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) requestProjection()
        else Toast.makeText(context, "Microphone permission denied", Toast.LENGTH_SHORT).show()
    }

    fun begin() {
        val needsMic = audioMode != AudioMode.OFF
        val hasMic = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
        if (needsMic && !hasMic) micPermission.launch(Manifest.permission.RECORD_AUDIO) else requestProjection()
    }

    LaunchedEffect(state.serial) {
        if (state.serial > 0) {
            val text = if (state.saved) "Video saved" else "Recording failed"
            Toast.makeText(context, text, Toast.LENGTH_SHORT).show()
        }
    }

    val recording = state.phase == RecorderPhase.RECORDING
    val saving = state.phase == RecorderPhase.SAVING

    AeroScreen {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            StatusBar()
            SectionHeader("Screen recorder")
            StatusLine(state.phase)
            SectionHeader("Audio")
            AudioMode.entries.forEach {
                SelectableRow(it.label, it == audioMode) { if (state.phase == RecorderPhase.IDLE) audioMode = it }
            }
            Column(Modifier.weight(1f)) {}
            SoftKeyBar(
                left = "Gallery",
                center = when {
                    recording -> "Stop"
                    saving -> "..."
                    else -> "Record"
                },
                right = "Back",
                onLeft = onGallery,
                onCenter = {
                    when {
                        recording -> ScreenRecorderService.stop(context)
                        saving -> Unit
                        else -> begin()
                    }
                },
                onRight = onBack,
            )
        }
    }
}

@Composable
private fun StatusLine(phase: RecorderPhase) {
    val blink by rememberInfiniteTransition(label = "blink").animateFloat(
        initialValue = 1f,
        targetValue = 0.15f,
        animationSpec = infiniteRepeatable(tween(600, easing = LinearEasing), RepeatMode.Reverse),
        label = "blink",
    )
    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
        Canvas(Modifier.size(14.dp)) {
            val color = when (phase) {
                RecorderPhase.RECORDING -> Color(0xFFD62828).copy(alpha = blink)
                RecorderPhase.SAVING -> Color(0xFFE0A100)
                RecorderPhase.IDLE -> Color(0x55000000)
            }
            drawCircle(color)
        }
        BasicText(
            when (phase) {
                RecorderPhase.IDLE -> "Ready"
                RecorderPhase.RECORDING -> "Recording..."
                RecorderPhase.SAVING -> "Saving..."
            },
            style = Aero.Body,
            modifier = Modifier.padding(start = 10.dp),
        )
    }
}
