package com.bigdream.mp04camera.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun StatusBar(modifier: Modifier = Modifier) {
    val clock = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
    Row(
        modifier.fillMaxWidth().height(30.dp).aeroBar().padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        SignalBars()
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
fun SoftKeyBar(
    left: String,
    center: String,
    right: String,
    onLeft: () -> Unit,
    onCenter: () -> Unit,
    onRight: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().height(54.dp).aeroBar().padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(left, style = Aero.SoftKey, modifier = Modifier.weight(1f).clickable(onClick = onLeft))
        BasicText(center, style = Aero.SoftKeyCenter, modifier = Modifier.clickable(onClick = onCenter))
        Box(Modifier.weight(1f), contentAlignment = Alignment.CenterEnd) {
            BasicText(right, style = Aero.SoftKey, modifier = Modifier.clickable(onClick = onRight))
        }
    }
}

@Composable
fun SelectableRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(18.dp)) {
            drawCircle(Aero.Ink, style = Stroke(2f))
            if (selected) drawCircle(Aero.Selected, radius = size.minDimension / 4f)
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
            .background(Aero.Selected)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    )
}

@Composable
fun MenuRow(label: String, onClick: () -> Unit) {
    BasicText(
        label,
        style = Aero.Body,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    )
}
