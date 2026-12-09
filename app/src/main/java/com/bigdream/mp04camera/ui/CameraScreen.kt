package com.bigdream.mp04camera.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.background
import com.bigdream.mp04camera.camera.CameraEngine
import com.bigdream.mp04camera.camera.CaptureSettings
import com.bigdream.mp04camera.camera.ImageQuality
import com.bigdream.mp04camera.camera.ImageResolution

@Composable
fun CameraScreen(onExit: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val engine = remember { CameraEngine(context) }
    var settings by remember { mutableStateOf(CaptureSettings()) }
    var showOptions by remember { mutableStateOf(false) }
    val frame by engine.frame.collectAsState()

    DisposableEffect(lifecycleOwner) {
        engine.start(lifecycleOwner) {
            Toast.makeText(context, "Camera unavailable", Toast.LENGTH_LONG).show()
        }
        onDispose { engine.stop() }
    }

    fun update(new: CaptureSettings) {
        settings = new
        engine.settings = new
    }

    AeroScreen {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            StatusBar()
            Box(Modifier.weight(1f).fillMaxSize().background(Color.Black)) {
                if (showOptions) {
                    OptionsPanel(settings, ::update)
                } else {
                    val shot = frame
                    if (shot != null) {
                        Image(
                            bitmap = shot.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.None,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    BasicText(
                        "${settings.resolution.label}  ${settings.quality.label}",
                        style = Aero.Body.copy(color = Color.White),
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    )
                }
            }
            if (showOptions) {
                SoftKeyBar(
                    left = "", center = "Done", right = "Back",
                    onLeft = {}, onCenter = { showOptions = false }, onRight = { showOptions = false },
                )
            } else {
                SoftKeyBar(
                    left = "Options", center = "Capture", right = "Exit",
                    onLeft = { showOptions = true },
                    onCenter = {
                        val ok = engine.capture()
                        Toast.makeText(context, if (ok) "Image saved" else "Save failed", Toast.LENGTH_SHORT).show()
                    },
                    onRight = onExit,
                )
            }
        }
    }
}

@Composable
private fun OptionsPanel(settings: CaptureSettings, onChange: (CaptureSettings) -> Unit) {
    Column(Modifier.fillMaxSize().aeroBackground()) {
        SectionHeader("Image resolution")
        ImageResolution.entries.forEach {
            SelectableRow(it.label, it == settings.resolution) { onChange(settings.copy(resolution = it)) }
        }
        SectionHeader("Image quality")
        ImageQuality.entries.forEach {
            SelectableRow(it.label, it == settings.quality) { onChange(settings.copy(quality = it)) }
        }
    }
}
