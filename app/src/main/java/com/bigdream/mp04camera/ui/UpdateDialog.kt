package com.bigdream.mp04camera.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.bigdream.mp04camera.update.ReleaseInfo

private const val NOTES_MAX_LINES = 6
private const val NOTES_MAX_CHARS = 280

@Composable
fun UpdateDialog(
    release: ReleaseInfo,
    currentVersion: String,
    onDownload: () -> Unit,
    onLater: () -> Unit,
) {
    val shape = RoundedCornerShape(14.dp)
    val notes = release.notes.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .take(NOTES_MAX_LINES)
        .joinToString("\n")
        .take(NOTES_MAX_CHARS)

    Box(
        Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .pointerInput(Unit) { detectTapGestures { } },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            Modifier
                .padding(24.dp)
                .fillMaxWidth()
                .clip(shape)
                .background(Brush.verticalGradient(listOf(Aero.SkyTop, Aero.SkyBottom)))
                .border(1.5.dp, Color.White.copy(alpha = 0.9f), shape),
        ) {
            SectionHeader("Update available")
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                BasicText("Version ${release.version} is out. You have $currentVersion.", style = Aero.Body)
                if (notes.isNotEmpty()) {
                    BasicText(notes, style = Aero.Body.copy(fontSize = 15.sp, color = Color(0xFF2B3440)))
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                ) {
                    AeroButton("Later", onLater)
                    AeroButton("Download", onDownload, primary = true)
                }
            }
        }
    }
}
