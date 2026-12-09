package com.bigdream.mp04camera.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.sin

object Aero {
    val SkyTop = Color(0xFFE6F0FA)
    val SkyBottom = Color(0xFF9BB8DC)
    val BarTop = Color(0xFFEAF2FB)
    val BarBottom = Color(0xFFB7CDE8)
    val HeaderTop = Color(0xFF6BA6E8)
    val HeaderBottom = Color(0xFF2F6CB8)
    val Ink = Color(0xFF111418)
    val Selected = Color(0xFF3E78C0)

    val Body = TextStyle(fontFamily = FontFamily.SansSerif, fontSize = 18.sp, color = Ink)
    val SoftKey = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 22.sp,
        fontWeight = FontWeight.Medium,
        color = Ink,
    )
    val SoftKeyCenter = SoftKey.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold)
}

fun Modifier.aeroBackground(): Modifier = this
    .background(Brush.verticalGradient(listOf(Aero.SkyTop, Aero.SkyBottom)))
    .drawBehind {
        // Two soft diagonal sweeps, the glossy wallpaper look of Series 60 phones.
        val sweep = Path().apply {
            moveTo(0f, size.height * 0.55f)
            cubicTo(
                size.width * 0.3f, size.height * 0.45f,
                size.width * 0.6f, size.height * 0.75f,
                size.width, size.height * 0.6f,
            )
            lineTo(size.width, size.height * 0.85f)
            cubicTo(
                size.width * 0.6f, size.height * 0.95f,
                size.width * 0.3f, size.height * 0.7f,
                0f, size.height * 0.8f,
            )
            close()
        }
        drawPath(sweep, Color.White.copy(alpha = 0.22f))
        drawLine(
            Color.White.copy(alpha = 0.35f),
            Offset(0f, size.height * 0.55f),
            Offset(size.width, size.height * 0.6f),
            strokeWidth = 2f,
        )
    }

fun Modifier.aeroBar(): Modifier = this
    .background(Brush.verticalGradient(listOf(Aero.BarTop, Aero.BarBottom)))
    .drawBehind {
        drawLine(Color.White.copy(alpha = 0.9f), Offset(0f, 1f), Offset(size.width, 1f), strokeWidth = 2f)
        drawLine(Color(0x33000000), Offset(0f, size.height - 1f), Offset(size.width, size.height - 1f), strokeWidth = 2f)
    }

private class Bubble(val x: Float, val radiusDp: Float, val speed: Int, val phase: Float)

private val BUBBLES = listOf(
    Bubble(0.12f, 26f, 1, 0.05f),
    Bubble(0.78f, 40f, 1, 0.38f),
    Bubble(0.45f, 16f, 2, 0.62f),
    Bubble(0.90f, 18f, 2, 0.15f),
    Bubble(0.25f, 52f, 1, 0.71f),
    Bubble(0.62f, 12f, 2, 0.86f),
)

/** Slow drifting soap bubbles; integer speeds keep the loop seamless. */
@Composable
fun AeroBubbles(modifier: Modifier = Modifier) {
    val t by rememberInfiniteTransition(label = "bubbles").animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(26000, easing = LinearEasing), RepeatMode.Restart),
        label = "bubbles",
    )
    Canvas(modifier) {
        for (b in BUBBLES) {
            val progress = (t * b.speed + b.phase) % 1f
            val r = b.radiusDp.dp.toPx()
            val cx = size.width * b.x + sin(2.0 * PI * (t * b.speed + b.phase)).toFloat() * 16.dp.toPx()
            val cy = size.height + r - progress * (size.height + 2f * r)
            drawCircle(
                Brush.radialGradient(
                    listOf(Color.White.copy(alpha = 0.03f), Color.White.copy(alpha = 0.12f), Color.White.copy(alpha = 0.40f)),
                    center = Offset(cx, cy),
                    radius = r,
                ),
                radius = r,
                center = Offset(cx, cy),
            )
            drawCircle(Color.White.copy(alpha = 0.55f), r, Offset(cx, cy), style = Stroke(1.2f))
            drawCircle(Color.White.copy(alpha = 0.7f), r * 0.14f, Offset(cx - r * 0.38f, cy - r * 0.42f))
        }
    }
}

@Composable
fun AeroScreen(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().aeroBackground()) {
        AeroBubbles(Modifier.fillMaxSize())
        content()
    }
}
