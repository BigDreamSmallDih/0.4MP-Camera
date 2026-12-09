package com.bigdream.mp04camera.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object Aero {
    val SkyTop = Color(0xFFE6F0FA)
    val SkyBottom = Color(0xFF9BB8DC)
    val BarTop = Color(0xFFEAF2FB)
    val BarBottom = Color(0xFFB7CDE8)
    val Ink = Color(0xFF111418)
    val Selected = Color(0xFF3E78C0)
    val Divider = Color(0x33000000)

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

fun Modifier.aeroBar(): Modifier =
    background(Brush.verticalGradient(listOf(Aero.BarTop, Aero.BarBottom)))

@Composable
fun AeroScreen(content: @Composable BoxScope.() -> Unit) {
    Box(Modifier.fillMaxSize().aeroBackground(), content = content)
}
