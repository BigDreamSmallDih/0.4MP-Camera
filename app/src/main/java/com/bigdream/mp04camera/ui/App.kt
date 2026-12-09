package com.bigdream.mp04camera.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.ui.unit.IntOffset
import com.bigdream.mp04camera.media.MediaItem

private sealed interface Screen {
    data object Splash : Screen
    data object Camera : Screen
    data object Recorder : Screen
    data class Gallery(val origin: Screen) : Screen
    data class Viewer(val item: MediaItem, val origin: Screen) : Screen
}

private fun depth(screen: Screen): Int = when (screen) {
    Screen.Splash -> 0
    Screen.Camera -> 1
    Screen.Recorder, is Screen.Gallery -> 2
    is Screen.Viewer -> 3
}

private const val SLIDE_MILLIS = 320

private fun transition(from: Screen, to: Screen): ContentTransform {
    if (from == Screen.Splash) return fadeIn(tween(400)) togetherWith fadeOut(tween(400))
    val direction = if (depth(to) > depth(from)) 1 else -1
    val slide = tween<IntOffset>(SLIDE_MILLIS, easing = FastOutSlowInEasing)
    return (slideInHorizontally(slide) { it * direction / 3 } + fadeIn(tween(SLIDE_MILLIS))) togetherWith
        (slideOutHorizontally(slide) { -it * direction / 3 } + fadeOut(tween(200)))
}

@Composable
fun App(cameraGranted: Boolean, onExit: () -> Unit) {
    var screen by remember { mutableStateOf<Screen>(Screen.Splash) }
    var galleryRefresh by remember { mutableIntStateOf(0) }

    BackHandler(enabled = screen != Screen.Splash) {
        when (val s = screen) {
            is Screen.Viewer -> screen = Screen.Gallery(s.origin)
            is Screen.Gallery -> screen = s.origin
            Screen.Recorder -> screen = Screen.Camera
            else -> onExit()
        }
    }

    AnimatedContent(
        targetState = screen,
        contentKey = { it::class },
        transitionSpec = { transition(initialState, targetState) },
        label = "screens",
    ) { current ->
        when (current) {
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
                onOpen = { screen = Screen.Viewer(it, current.origin) },
                onBack = { screen = current.origin },
            )

            is Screen.Viewer -> ViewerScreen(
                item = current.item,
                onDeleted = {
                    galleryRefresh++
                    screen = Screen.Gallery(current.origin)
                },
                onBack = { screen = Screen.Gallery(current.origin) },
            )
        }
    }
}
