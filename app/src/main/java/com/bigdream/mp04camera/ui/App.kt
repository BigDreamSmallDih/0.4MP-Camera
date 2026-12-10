package com.bigdream.mp04camera.ui

import android.widget.Toast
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import com.bigdream.mp04camera.media.MediaItem
import com.bigdream.mp04camera.update.ReleaseInfo
import com.bigdream.mp04camera.update.UpdateChecker
import com.bigdream.mp04camera.update.UpdateInstaller
import com.bigdream.mp04camera.update.UpdateResult
import kotlinx.coroutines.launch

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
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val appVersion = remember { UpdateChecker.installedVersion(context) }

    var screen by remember { mutableStateOf<Screen>(Screen.Splash) }
    var galleryRefresh by remember { mutableIntStateOf(0) }
    var update by remember { mutableStateOf<ReleaseInfo?>(null) }

    fun checkForUpdate(manual: Boolean) {
        scope.launch {
            when (val result = UpdateChecker.check(appVersion)) {
                is UpdateResult.Available -> update = result.release
                UpdateResult.UpToDate ->
                    if (manual) Toast.makeText(context, "You are on the latest version", Toast.LENGTH_SHORT).show()
                is UpdateResult.Failed ->
                    if (manual) Toast.makeText(context, "Update check failed: ${result.reason}", Toast.LENGTH_LONG).show()
            }
        }
    }

    LaunchedEffect(Unit) { checkForUpdate(manual = false) }

    BackHandler(enabled = screen != Screen.Splash) {
        when (val s = screen) {
            is Screen.Viewer -> screen = Screen.Gallery(s.origin)
            is Screen.Gallery -> screen = s.origin
            Screen.Recorder -> screen = Screen.Camera
            else -> onExit()
        }
    }

    val visibleUpdate = update.takeIf { screen != Screen.Splash }
    BackHandler(enabled = visibleUpdate != null) { update = null }

    Box(Modifier.fillMaxSize()) {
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
                        appVersion = appVersion,
                        onGallery = { screen = Screen.Gallery(Screen.Camera) },
                        onRecorder = { screen = Screen.Recorder },
                        onCheckUpdate = { checkForUpdate(manual = true) },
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

        AnimatedContent(
            targetState = visibleUpdate,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(160)) },
            label = "update",
        ) { release ->
            if (release != null) {
                UpdateDialog(
                    release = release,
                    currentVersion = appVersion,
                    onDownload = {
                        val started = UpdateInstaller.download(context, release)
                        val text = if (started) "Downloading update. Open the notification when it finishes." else "Could not start the download"
                        Toast.makeText(context, text, Toast.LENGTH_LONG).show()
                        update = null
                    },
                    onLater = { update = null },
                )
            }
        }
    }
}
