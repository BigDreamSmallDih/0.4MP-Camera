package com.bigdream.mp04camera.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.SystemClock
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.bigdream.mp04camera.audio.AudioMode
import com.bigdream.mp04camera.camera.CameraEngine
import com.bigdream.mp04camera.camera.CameraSounds
import com.bigdream.mp04camera.camera.ColorStyle
import com.bigdream.mp04camera.camera.SettingsStore
import com.bigdream.mp04camera.camera.TIMER_CHOICES
import com.bigdream.mp04camera.camera.CaptureMode
import com.bigdream.mp04camera.camera.CaptureSettings
import com.bigdream.mp04camera.camera.ImageQuality
import com.bigdream.mp04camera.camera.ImageResolution
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val START_SOUND_MILLIS = 450L

@Composable
fun CameraScreen(
    appVersion: String,
    onGallery: () -> Unit,
    onRecorder: () -> Unit,
    onCheckUpdate: () -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val store = remember { SettingsStore(context) }
    val sounds = remember { CameraSounds() }
    val engine = remember { CameraEngine(context).also { it.settings = store.load() } }

    var settings by remember { mutableStateOf(engine.settings) }
    var countdown by remember { mutableIntStateOf(0) }
    var timerRunning by remember { mutableStateOf(false) }
    var mode by remember { mutableStateOf(CaptureMode.PHOTO) }
    var showOptions by remember { mutableStateOf(false) }
    var shutterCount by remember { mutableIntStateOf(0) }
    var zoomTick by remember { mutableIntStateOf(0) }
    var showHint by remember { mutableStateOf(true) }
    var elapsed by remember { mutableLongStateOf(0L) }

    val recording by engine.recording.collectAsState()
    val zoom by engine.zoom.collectAsState()
    val maxZoom by engine.maxZoom.collectAsState()
    val torch by engine.torch.collectAsState()
    val hasFlash by engine.hasFlash.collectAsState()

    fun toast(text: String) = Toast.makeText(context, text, Toast.LENGTH_SHORT).show()

    fun toastLong(text: String) = Toast.makeText(context, text, Toast.LENGTH_LONG).show()

    fun update(new: CaptureSettings) {
        settings = new
        engine.settings = new
        store.save(new)
    }

    fun finishRecording() = engine.stopRecording { error ->
        if (settings.sounds) sounds.recordingStopped()
        if (error == null) toast("Video saved") else toastLong("Recording failed: $error")
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_STOP) finishRecording()
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        engine.start(lifecycleOwner) { toast("Camera unavailable") }
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            engine.stop()
            sounds.release()
        }
    }

    DisposableEffect(view) {
        view.keepScreenOn = true
        onDispose { view.keepScreenOn = false }
    }

    BackHandler(enabled = showOptions) { showOptions = false }

    LaunchedEffect(Unit) {
        delay(3500)
        showHint = false
    }

    LaunchedEffect(recording) {
        if (!recording) {
            elapsed = 0L
            return@LaunchedEffect
        }
        while (true) {
            elapsed = SystemClock.elapsedRealtime() - engine.videoRecorder.startedAtElapsed
            delay(250)
        }
    }

    var zoomVisible by remember { mutableStateOf(false) }
    LaunchedEffect(zoomTick) {
        if (zoomTick == 0) return@LaunchedEffect
        zoomVisible = true
        delay(1400)
        zoomVisible = false
    }

    val flash = remember { Animatable(0f) }
    LaunchedEffect(shutterCount) {
        if (shutterCount == 0) return@LaunchedEffect
        flash.snapTo(0.85f)
        flash.animateTo(0f, tween(280))
    }

    fun beginRecording() {
        engine.startRecording()?.let { toastLong("Cannot start recording: $it") }
    }

    // The start beep plays first so the microphone does not record it.
    fun startRecordingWithSound() {
        scope.launch {
            if (settings.sounds) {
                sounds.recordingStarted()
                delay(START_SOUND_MILLIS)
            }
            beginRecording()
        }
    }

    val micPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            update(settings.copy(audio = AudioMode.OFF))
            toast("Recording without sound")
        }
        startRecordingWithSound()
    }

    fun performAction() {
        when {
            mode == CaptureMode.PHOTO -> {
                shutterCount++
                if (settings.sounds) sounds.shutter()
                engine.capture { saved -> toast(if (saved) "Image saved" else "Save failed") }
            }
            recording -> finishRecording()
            else -> {
                val micGranted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                    PackageManager.PERMISSION_GRANTED
                if (settings.audio != AudioMode.OFF && !micGranted) {
                    micPermission.launch(Manifest.permission.RECORD_AUDIO)
                } else {
                    startRecordingWithSound()
                }
            }
        }
    }

    fun onCenterKey() {
        when {
            countdown > 0 -> {
                timerRunning = false
                countdown = 0
            }
            recording -> performAction()
            settings.timerSeconds > 0 -> {
                countdown = settings.timerSeconds
                timerRunning = true
            }
            else -> performAction()
        }
    }

    LaunchedEffect(timerRunning) {
        if (!timerRunning) return@LaunchedEffect
        var left = settings.timerSeconds
        while (left > 0) {
            countdown = left
            delay(1000)
            left--
        }
        countdown = 0
        timerRunning = false
        performAction()
    }

    val centerLabel = when {
        showOptions -> "Done"
        countdown > 0 -> "Cancel"
        mode == CaptureMode.PHOTO -> "Capture"
        recording -> "Stop"
        else -> "Record"
    }

    AeroScreen {
        Column(Modifier.fillMaxSize().systemBarsPadding()) {
            StatusBar()
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .background(Color.Black)
                    .clipToBounds(),
            ) {
                Box(
                    Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectTransformGestures { _, _, zoomChange, _ ->
                                if (zoomChange != 1f) {
                                    engine.zoomBy(zoomChange)
                                    zoomTick++
                                    showHint = false
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = {
                                if (!engine.switchCamera()) toast("No front camera")
                            })
                        },
                ) {
                    Viewfinder(engine)
                }

                FocusBrackets(recording)

                Box(Modifier.align(Alignment.TopStart).padding(10.dp)) {
                    AnimatedContent(
                        targetState = recording,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
                        label = "hud",
                    ) { isRecording ->
                        if (isRecording) {
                            RecPill(elapsed)
                        } else {
                            GlassChip(
                                buildList {
                                    add(settings.resolution.label)
                                    add(settings.quality.label)
                                    if (settings.kartel) add("KARTEL")
                                    if (settings.timerSeconds > 0) add("${settings.timerSeconds}s")
                                }.joinToString("  "),
                            )
                        }
                    }
                }

                Row(
                    Modifier.align(Alignment.TopEnd).padding(10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    GlassButton(
                        onClick = { update(settings.copy(kartel = !settings.kartel)) },
                        active = settings.kartel,
                        activeTop = Color(0xFFFF9A5A),
                        activeBottom = Color(0xFFD13A1E),
                        icon = PixelIcon,
                    )
                    GlassButton(
                        onClick = { engine.toggleTorch() },
                        active = torch,
                        enabled = hasFlash,
                        activeTop = Color(0xFFFFE27A),
                        activeBottom = Color(0xFFF0A500),
                        activeIcon = Color(0xFF5A3A00),
                        icon = TorchIcon,
                    )
                    GlassButton(
                        onClick = { if (!engine.switchCamera()) toast("No front camera") },
                        icon = FlipIcon,
                    )
                }

                Column(
                    Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(zoomVisible, enter = fadeIn(tween(150)), exit = fadeOut(tween(400))) {
                        ZoomIndicator(zoom, maxZoom)
                    }
                    AnimatedVisibility(showHint && !showOptions, enter = fadeIn(), exit = fadeOut(tween(500))) {
                        GlassChip("Pinch to zoom  -  Double-tap to flip", Modifier.padding(bottom = 8.dp))
                    }
                    ModeTabs(mode, enabled = !recording, onSelect = { mode = it })
                }

                AnimatedContent(
                    targetState = countdown,
                    transitionSpec = {
                        (fadeIn(tween(150)) + scaleIn(tween(250), initialScale = 1.6f)) togetherWith fadeOut(tween(250))
                    },
                    modifier = Modifier.align(Alignment.Center),
                    label = "countdown",
                ) { number ->
                    if (number > 0) {
                        BasicText("$number", style = HudText.copy(fontSize = 120.sp, fontWeight = FontWeight.Bold))
                    }
                }

                Box(
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = flash.value }
                        .background(Color.White),
                )

                OptionsOverlay(
                    visible = showOptions,
                    settings = settings,
                    onChange = ::update,
                    onRecorder = {
                        showOptions = false
                        onRecorder()
                    },
                    appVersion = appVersion,
                    onCheckUpdate = onCheckUpdate,
                    onExit = onExit,
                )
            }
            SoftKeyBar(
                left = if (showOptions) "" else "Gallery",
                center = centerLabel,
                right = if (showOptions) "Back" else if (recording) "" else "Options",
                onLeft = onGallery,
                onCenter = { if (showOptions) showOptions = false else onCenterKey() },
                onRight = { showOptions = !showOptions },
            )
        }
    }
}

@Composable
private fun Viewfinder(engine: CameraEngine) {
    val frame by engine.frame.collectAsState()
    val bitmap = remember(frame) { frame?.asImageBitmap() }
    if (bitmap != null) {
        Image(
            bitmap = bitmap,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            filterQuality = FilterQuality.None,
            modifier = Modifier.fillMaxSize(),
        )
    }
}

@Composable
private fun FocusBrackets(recording: Boolean) {
    val color by animateColorAsState(
        targetValue = if (recording) Color(0xCCFF3B30) else Color(0x99FFFFFF),
        animationSpec = tween(300),
        label = "brackets",
    )
    Canvas(Modifier.fillMaxSize()) {
        val inset = 36.dp.toPx()
        val len = 24.dp.toPx()
        val w = 2.dp.toPx()
        val l = inset
        val t = inset + 36.dp.toPx()
        val r = size.width - inset
        val b = size.height - inset - 56.dp.toPx()
        for ((cx, dx) in listOf(l to 1f, r to -1f)) {
            for ((cy, dy) in listOf(t to 1f, b to -1f)) {
                drawLine(color, Offset(cx, cy), Offset(cx + dx * len, cy), w, StrokeCap.Round)
                drawLine(color, Offset(cx, cy), Offset(cx, cy + dy * len), w, StrokeCap.Round)
            }
        }
    }
}

@Composable
private fun RecPill(elapsedMillis: Long) {
    val blink by rememberInfiniteTransition(label = "rec").animateFloat(
        initialValue = 1f,
        targetValue = 0.2f,
        animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),
        label = "rec",
    )
    Row(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x99000000))
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(10.dp)) { drawCircle(Color(0xFFFF3B30).copy(alpha = blink)) }
        BasicText(formatElapsed(elapsedMillis), style = HudText, modifier = Modifier.padding(start = 8.dp))
    }
}

@Composable
private fun ZoomIndicator(zoom: Float, maxZoom: Float) {
    Column(Modifier.padding(bottom = 10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        BasicText(formatZoom(zoom), style = HudText.copy(fontSize = 20.sp))
        Canvas(Modifier.padding(top = 4.dp).size(width = 120.dp, height = 6.dp)) {
            val fraction = if (maxZoom > 1f) ((zoom - 1f) / (maxZoom - 1f)).coerceIn(0f, 1f) else 0f
            drawLine(Color(0x66FFFFFF), Offset(3.dp.toPx(), size.height / 2), Offset(size.width - 3.dp.toPx(), size.height / 2), size.height, StrokeCap.Round)
            drawLine(
                Color.White,
                Offset(3.dp.toPx(), size.height / 2),
                Offset(3.dp.toPx() + (size.width - 6.dp.toPx()) * fraction, size.height / 2),
                size.height,
                StrokeCap.Round,
            )
        }
    }
}

private val TabWidth: Dp = 84.dp

@Composable
private fun ModeTabs(mode: CaptureMode, enabled: Boolean, onSelect: (CaptureMode) -> Unit) {
    val offset by animateDpAsState(
        targetValue = if (mode == CaptureMode.PHOTO) 0.dp else TabWidth,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMediumLow),
        label = "tab",
    )
    Box(
        Modifier
            .width(TabWidth * 2)
            .height(34.dp)
            .clip(RoundedCornerShape(50))
            .background(Color(0x88000000)),
    ) {
        Box(
            Modifier
                .offset(x = offset)
                .width(TabWidth)
                .fillMaxHeight()
                .padding(2.dp)
                .clip(RoundedCornerShape(50))
                .background(Brush.verticalGradient(listOf(Color(0xFF8CCBFF), Color(0xFF2D7AD6)))),
        )
        Row(Modifier.fillMaxSize()) {
            for (tab in CaptureMode.entries) {
                Box(
                    Modifier
                        .width(TabWidth)
                        .fillMaxHeight()
                        .pressable(enabled = enabled && tab != mode, pressedScale = 0.95f) { onSelect(tab) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(if (tab == CaptureMode.PHOTO) "Photo" else "Video", style = HudText)
                }
            }
        }
    }
}

// Kept out of the screen's Column scope, whose AnimatedVisibility overload would otherwise win.
@Composable
private fun OptionsOverlay(
    visible: Boolean,
    settings: CaptureSettings,
    onChange: (CaptureSettings) -> Unit,
    onRecorder: () -> Unit,
    appVersion: String,
    onCheckUpdate: () -> Unit,
    onExit: () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(tween(320, easing = FastOutSlowInEasing)) { it } + fadeIn(tween(240)),
        exit = slideOutVertically(tween(260, easing = FastOutSlowInEasing)) { it } + fadeOut(tween(200)),
        modifier = Modifier.fillMaxSize(),
    ) {
        OptionsSheet(settings, onChange, onRecorder, appVersion, onCheckUpdate, onExit)
    }
}

@Composable
private fun OptionsSheet(
    settings: CaptureSettings,
    onChange: (CaptureSettings) -> Unit,
    onRecorder: () -> Unit,
    appVersion: String,
    onCheckUpdate: () -> Unit,
    onExit: () -> Unit,
) {
    Box(Modifier.fillMaxSize().aeroBackground()) {
        AeroBubbles(Modifier.fillMaxSize())
        Column(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { } }
                .verticalScroll(rememberScrollState()),
        ) {
            SectionHeader("Image resolution")
            ImageResolution.entries.forEach {
                SelectableRow(it.label, it == settings.resolution) { onChange(settings.copy(resolution = it)) }
            }
            SectionHeader("Image quality")
            ImageQuality.entries.forEach {
                SelectableRow(it.label, it == settings.quality) { onChange(settings.copy(quality = it)) }
            }
            SectionHeader("Color")
            ColorStyle.entries.forEach {
                SelectableRow(it.label, it == settings.colorStyle) { onChange(settings.copy(colorStyle = it)) }
            }
            SectionHeader("Graphics")
            SelectableRow("Standard", !settings.kartel) { onChange(settings.copy(kartel = false)) }
            SelectableRow("Kartel (super ugly)", settings.kartel) { onChange(settings.copy(kartel = true)) }
            SectionHeader("Extras")
            ToggleRow("Date stamp", settings.dateStamp) { onChange(settings.copy(dateStamp = !settings.dateStamp)) }
            ToggleRow("Camera sounds", settings.sounds) { onChange(settings.copy(sounds = !settings.sounds)) }
            SectionHeader("Self-timer")
            TIMER_CHOICES.forEach {
                SelectableRow(if (it == 0) "Off" else "$it seconds", it == settings.timerSeconds) {
                    onChange(settings.copy(timerSeconds = it))
                }
            }
            SectionHeader("Video audio")
            AudioMode.entries.forEach {
                SelectableRow(it.label, it == settings.audio) { onChange(settings.copy(audio = it)) }
            }
            SectionHeader("More")
            MenuRow("Screen recorder", onRecorder)
            MenuRow("Check for updates  (v$appVersion)", onCheckUpdate)
            MenuRow("Exit", onExit)
        }
    }
}
