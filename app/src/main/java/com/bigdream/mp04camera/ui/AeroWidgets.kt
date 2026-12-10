package com.bigdream.mp04camera.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

/** Click handler with a springy press-down scale. */
fun Modifier.pressable(
    enabled: Boolean = true,
    pressedScale: Float = 0.92f,
    onClick: () -> Unit,
): Modifier = composed {
    val source = remember { MutableInteractionSource() }
    val pressed by source.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) pressedScale else 1f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "press",
    )
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }.clickable(interactionSource = source, indication = null, enabled = enabled, onClick = onClick)
}

val HudText = TextStyle(
    color = Color.White,
    fontSize = 16.sp,
    shadow = Shadow(Color.Black, Offset(1f, 1f), 3f),
)

@Composable
fun GlassChip(text: String, modifier: Modifier = Modifier) {
    BasicText(
        text,
        style = HudText,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color(0x88000000))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
}

/** Round glossy button. Fades between its idle glass look and the [activeTop]/[activeBottom] colors. */
@Composable
fun GlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
    activeTop: Color = Color(0xFF8CCBFF),
    activeBottom: Color = Color(0xFF1F6FD0),
    activeIcon: Color = Color.White,
    icon: DrawScope.(Color) -> Unit,
) {
    val glow by animateFloatAsState(if (active) 1f else 0f, tween(240), label = "glow")
    Box(
        modifier
            .size(46.dp)
            .graphicsLayer { alpha = if (enabled) 1f else 0.4f }
            .pressable(enabled = enabled, onClick = onClick),
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val top = lerp(Color(0xAAFFFFFF), activeTop, glow)
            val bottom = lerp(Color(0x44FFFFFF), activeBottom, glow)
            val ring = 1.5.dp.toPx()
            drawCircle(Brush.verticalGradient(listOf(top, bottom)))
            drawCircle(Color.White.copy(alpha = 0.85f), radius = size.minDimension / 2f - ring / 2f, style = Stroke(ring))
            drawOval(
                brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.75f), Color.White.copy(alpha = 0.04f))),
                topLeft = Offset(size.width * 0.14f, size.height * 0.06f),
                size = Size(size.width * 0.72f, size.height * 0.44f),
            )
            icon(this, lerp(Color.White, activeIcon, glow))
        }
    }
}

val TorchIcon: DrawScope.(Color) -> Unit = { color ->
    val s = size.minDimension / 24f * 0.6f
    val ox = (size.width - 24f * s) / 2f
    val oy = (size.height - 24f * s) / 2f
    val bolt = Path().apply {
        moveTo(ox + 13f * s, oy + 2f * s)
        lineTo(ox + 5f * s, oy + 13.5f * s)
        lineTo(ox + 11f * s, oy + 13.5f * s)
        lineTo(ox + 10f * s, oy + 22f * s)
        lineTo(ox + 19f * s, oy + 10f * s)
        lineTo(ox + 13f * s, oy + 10f * s)
        close()
    }
    drawPath(bolt, color)
}

/** Pill button with the glossy Aero gradient; [primary] uses the blue accent. */
@Composable
fun AeroButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, primary: Boolean = false) {
    val shape = RoundedCornerShape(50)
    val top = if (primary) Color(0xFF8CCBFF) else Color(0xFFF4F8FD)
    val bottom = if (primary) Color(0xFF2D7AD6) else Color(0xFFB7CDE8)
    Box(
        modifier
            .height(44.dp)
            .pressable(onClick = onClick)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(top, bottom)))
            .border(1.5.dp, Color.White.copy(alpha = 0.9f), shape),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(
            text,
            style = Aero.SoftKey.copy(fontSize = 20.sp, color = if (primary) Color.White else Aero.Ink),
            modifier = Modifier.padding(horizontal = 22.dp),
        )
    }
}

val PixelIcon: DrawScope.(Color) -> Unit = { color ->
    val cell = size.minDimension * 0.15f
    val origin = Offset(center.x - cell * 1.5f, center.y - cell * 1.5f)
    for (gy in 0 until 3) for (gx in 0 until 3) {
        if ((gx + gy) % 2 == 0) {
            drawRect(color, Offset(origin.x + gx * cell, origin.y + gy * cell), Size(cell, cell))
        }
    }
}

val FlipIcon: DrawScope.(Color) -> Unit = { color ->
    val r = size.minDimension * 0.24f
    val stroke = size.minDimension * 0.07f
    val head = size.minDimension * 0.13f
    for (start in listOf(205f, 25f)) {
        drawArc(
            color,
            startAngle = start,
            sweepAngle = 130f,
            useCenter = false,
            topLeft = Offset(center.x - r, center.y - r),
            size = Size(r * 2f, r * 2f),
            style = Stroke(stroke, cap = StrokeCap.Round),
        )
        val end = Math.toRadians((start + 130f).toDouble())
        val nx = cos(end).toFloat()
        val ny = sin(end).toFloat()
        val tip = Offset(center.x + r * nx - ny * head, center.y + r * ny + nx * head)
        val a = Offset(center.x + (r + head * 0.7f) * nx, center.y + (r + head * 0.7f) * ny)
        val b = Offset(center.x + (r - head * 0.7f) * nx, center.y + (r - head * 0.7f) * ny)
        drawPath(
            Path().apply {
                moveTo(tip.x, tip.y)
                lineTo(a.x, a.y)
                lineTo(b.x, b.y)
                close()
            },
            color,
        )
    }
}
