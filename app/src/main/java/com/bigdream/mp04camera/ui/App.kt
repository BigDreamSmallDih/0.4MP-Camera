package com.bigdream.mp04camera.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.bigdream.mp04camera.media.MediaItem

private sealed interface Screen {
    data object Splash : Screen
    data object Camera : Screen
    data object Recorder : Screen
    data class Gallery(val origin: Screen) : Screen
    data class Viewer(val item: MediaItem) : Screen
}

@Composable
fun App(cameraGranted: Boolean, onExit: () -> Unit) {
    var screen by remember { mutableStateOf<Screen>(Screen.Splash) }
    var galleryRefresh by remember { mutableIntStateOf(0) }

    BackHandler(enabled = screen != Screen.Splash) {
        screen = when (val s = screen) {
            is Screen.Viewer -> Screen.Gallery(Screen.Camera)
            is Screen.Gallery -> s.origin
            Screen.Recorder -> Screen.Camera
            else -> { onExit(); screen }
        }
    }

    when (val s = screen) {
        Screen.Splash -> SplashScreen(onFinished = { screen = Screen.Camera })

        Screen.Camera -> if (cameraGranted) {
            CameraScreen(
                onGallery = { screen = Screen.Gallery(Screen.Camera) },
                onRecorder = { screen = Screen.Recorder },
                onExit = onExit,
            )
        } else {
            AeroScreen {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    BasicText("Camera permission is required.", style = Aero.Body)
                }
            }
        }

        Screen.Recorder -> RecorderScreen(
            onGallery = { screen = Screen.Gallery(Screen.Recorder) },
            onBack = { screen = Screen.Camera },
        )

        is Screen.Gallery -> GalleryScreen(
            refreshKey = galleryRefresh,
            onOpen = { screen = Screen.Viewer(it) },
            onBack = { screen = s.origin },
        )

        is Screen.Viewer -> ViewerScreen(
            item = s.item,
            onDeleted = {
                galleryRefresh++
                screen = Screen.Gallery(Screen.Camera)
            },
            onBack = { screen = Screen.Gallery(Screen.Camera) },
        )
    }
}
