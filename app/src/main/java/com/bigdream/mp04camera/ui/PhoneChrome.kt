package com.bigdream.mp04camera.ui

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.animation.animateColorAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun clockText(): String = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())

private fun batteryFraction(context: Context): Float {
    val intent: Intent? = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
    return if (level < 0 || scale <= 0) 1f else level / scale.toFloat()
}

@Composable
fun StatusBar(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val clock by produceState(clockText()) {
        while (true) {
            delay(15_000)
            value = clockText()
        }
    }
    val battery by produceState(batteryFraction(context)) {
        while (true) {
            delay(30_000)
            value = batteryFraction(context)
        }
    }
    Row(
        modifier.fillMaxWidth().height(30.dp).aeroBar().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SignalBars()
        BatteryIcon(battery, Modifier.padding(start = 10.dp))
        Box(Modifier.weight(1f))
        BasicText(clock, style = Aero.SoftKey.copy(fontSize = 20.sp))
    }
}

@Composable
private fun SignalBars() {
    Canvas(Modifier.size(width = 26.dp, height = 18.dp)) {
        val barW = size.width / 9f
        for (i in 0 until 4) {
            val h = size.height * (0.3f + 0.2f * i)
            drawRect(
                Aero.Ink,
                topLeft = Offset(i * barW * 2.2f, size.height - h),
                size = Size(barW, h),
            )
        }
    }
}

@Composable
private fun BatteryIcon(fraction: Float, modifier: Modifier = Modifier) {
    Canvas(modifier.size(width = 30.dp, height = 16.dp)) {
        val capW = 3.dp.toPx()
        val bodyW = size.width - capW
        val corner = CornerRadius(2.dp.toPx())
        drawRoundRect(Aero.Ink, size = Size(bodyW, size.height), cornerRadius = corner, style = Stroke(1.5.dp.toPx()))
        drawRect(Aero.Ink, Offset(bodyW, size.height * 0.3f), Size(capW, size.height * 0.4f))
        val pad = 3.dp.toPx()
        val fill = (bodyW - pad * 2f) * fraction.coerceIn(0f, 1f)
        val color = if (fraction < 0.2f) Color(0xFFD62828) else Color(0xFF3FAE2A)
        drawRoundRect(
            Brush.verticalGradient(listOf(color.copy(alpha = 0.7f), color)),
            topLeft = Offset(pad, pad),
            size = Size(fill, size.height - pad * 2f),
            cornerRadius = CornerRadius(1.dp.toPx()),
        )
    }
}

@Composable
fun SoftKeyBar(
    left: String,
    center: String,
    right: String,
    onLeft: () -> Unit,
    onCenter: () -> Unit,
    onRight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(modifier.fillMaxWidth().height(54.dp).aeroBar()) {
        SoftKey(left, Aero.SoftKey, Alignment.CenterStart, onLeft, Modifier.weight(1f))
        SoftKey(center, Aero.SoftKeyCenter, Alignment.Center, onCenter, Modifier.weight(1f))
        SoftKey(right, Aero.SoftKey, Alignment.CenterEnd, onRight, Modifier.weight(1f))
    }
}

@Composable
private fun SoftKey(
    label: String,
    style: TextStyle,
    alignment: Alignment,
    onClick: () -> Unit,
    modifier: Modifier,
) {
    Box(
        modifier
            .fillMaxHeight()
            .pressable(enabled = label.isNotEmpty(), onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = alignment,
    ) {
        AnimatedContent(
            targetState = label,
            transitionSpec = { fadeIn(tween(160)) togetherWith fadeOut(tween(110)) },
            label = "softkey",
        ) { text ->
            BasicText(text, style = style)
        }
    }
}

@Composable
fun SelectableRow(label: String, selected: Boolean, onClick: () -> Unit) {
    val dot by animateFloatAsState(
        targetValue = if (selected) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
        label = "dot",
    )
    val highlight by animateColorAsState(
        targetValue = if (selected) Color(0x40FFFFFF) else Color.Transparent,
        animationSpec = tween(220),
        label = "rowbg",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .background(highlight)
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(20.dp)) {
            drawCircle(Aero.Ink, radius = size.minDimension / 2f - 1f, style = Stroke(2f))
            if (dot > 0f) {
                drawCircle(
                    Brush.verticalGradient(listOf(Color(0xFF8CCBFF), Aero.Selected)),
                    radius = size.minDimension / 4f * dot,
                )
            }
        }
        BasicText(label, style = Aero.Body, modifier = Modifier.padding(start = 12.dp))
    }
}

@Composable
fun SectionHeader(title: String) {
    BasicText(
        title,
        style = Aero.Body.copy(color = Color.White),
        modifier = Modifier
            .fillMaxWidth()
            .background(Brush.verticalGradient(listOf(Aero.HeaderTop, Aero.HeaderBottom)))
            .padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

@Composable
fun MenuRow(label: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .pressable(pressedScale = 0.98f, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(label, style = Aero.Body, modifier = Modifier.weight(1f))
        BasicText(">", style = Aero.Body.copy(color = Aero.Selected))
    }
}

@Composable
fun ToggleRow(label: String, checked: Boolean, onToggle: () -> Unit) {
    val knob by animateFloatAsState(
        targetValue = if (checked) 1f else 0f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "knob",
    )
    val track by animateColorAsState(
        targetValue = if (checked) Aero.Selected else Color(0x55000000),
        animationSpec = tween(200),
        label = "track",
    )
    Row(
        Modifier
            .fillMaxWidth()
            .pressable(pressedScale = 0.98f, onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(label, style = Aero.Body, modifier = Modifier.weight(1f))
        Canvas(Modifier.size(width = 46.dp, height = 26.dp)) {
            drawRoundRect(track, cornerRadius = CornerRadius(size.height / 2f))
            val radius = size.height / 2f - 3.dp.toPx()
            val centerX = size.height / 2f + (size.width - size.height) * knob
            drawCircle(
                Brush.verticalGradient(listOf(Color.White, Color(0xFFD5E2F2))),
                radius = radius,
                center = Offset(centerX, size.height / 2f),
            )
        }
    }
}
