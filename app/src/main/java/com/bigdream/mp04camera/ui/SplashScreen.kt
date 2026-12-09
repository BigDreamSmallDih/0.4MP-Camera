package com.bigdream.mp04camera.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.bigdream.mp04camera.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val SplashBackground = Color(0xFFF0F8FF)
private const val LOAD_MILLIS = 2400

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val finished = rememberUpdatedState(onFinished)
    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.82f) }
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            launch { logoAlpha.animateTo(1f, tween(600)) }
            launch {
                logoScale.animateTo(
                    1f,
                    spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
                )
            }
            launch { progress.animateTo(1f, tween(LOAD_MILLIS, easing = LinearEasing)) }
        }
        finished.value()
    }

    Box(Modifier.fillMaxSize().background(SplashBackground).systemBarsPadding()) {
        Image(
            painter = painterResource(R.drawable.logo_04mp),
            contentDescription = null,
            contentScale = ContentScale.FillWidth,
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .scale(logoScale.value)
                .alpha(logoAlpha.value),
        )
        Column(
            Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 48.dp, vertical = 72.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            GlossyProgressBar(progress.value, Modifier.fillMaxWidth().height(22.dp))
            BasicText(
                "Loading...",
                style = Aero.Body.copy(color = Aero.Selected),
                modifier = Modifier.padding(top = 12.dp).alpha(logoAlpha.value),
            )
        }
    }
}

@Composable
private fun GlossyProgressBar(progress: Float, modifier: Modifier = Modifier) {
    val shine by rememberInfiniteTransition(label = "shine").animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
        label = "shine",
    )
    Canvas(modifier) {
        val radius = CornerRadius(size.height / 2f)
        drawRoundRect(Color(0x33000000), size = size, cornerRadius = radius)

        val fillWidth = size.width * progress.coerceIn(0f, 1f)
        if (fillWidth > size.height) {
            drawRoundRect(
                Brush.verticalGradient(
                    listOf(Color(0xFF8FD3FF), Color(0xFF2D8CE0), Color(0xFF1B6BC2)),
                ),
                size = Size(fillWidth, size.height),
                cornerRadius = radius,
            )
            drawRoundRect(
                Color.White.copy(alpha = 0.45f),
                topLeft = Offset(size.height / 4f, 2f),
                size = Size(fillWidth - size.height / 2f, size.height * 0.4f),
                cornerRadius = CornerRadius(size.height / 5f),
            )
            val sweepX = fillWidth * shine
            drawRoundRect(
                Brush.horizontalGradient(
                    listOf(Color.Transparent, Color.White.copy(alpha = 0.55f), Color.Transparent),
                    startX = sweepX - 40f,
                    endX = sweepX + 40f,
                ),
                size = Size(fillWidth, size.height),
                cornerRadius = radius,
            )
        }
    }
}
