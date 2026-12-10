package com.bigdream.mp04camera.camera

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

private val STAMP_FORMAT = "''yy MM dd  HH:mm"

fun formatStamp(millis: Long, zone: TimeZone = TimeZone.getDefault()): String =
    SimpleDateFormat(STAMP_FORMAT, Locale.US).apply { timeZone = zone }.format(millis)

/** Burns the orange date and time into a frame, like early digital cameras did. */
class DateStamp {

    private val paint = Paint().apply {
        color = Color.rgb(255, 140, 26)
        typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        isAntiAlias = false
        setShadowLayer(1f, 1f, 1f, Color.BLACK)
    }
    private var cachedMinute = -1L
    private var cachedText = ""

    fun draw(bitmap: Bitmap) {
        val now = System.currentTimeMillis()
        val minute = now / MILLIS_PER_MINUTE
        if (minute != cachedMinute) {
            cachedMinute = minute
            cachedText = formatStamp(now)
        }
        paint.textSize = maxOf(MIN_TEXT_SIZE, bitmap.height * TEXT_HEIGHT_FRACTION)
        val margin = bitmap.width * MARGIN_FRACTION
        val x = bitmap.width - margin - paint.measureText(cachedText)
        val y = bitmap.height - margin
        Canvas(bitmap).drawText(cachedText, x, y, paint)
    }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
        const val MIN_TEXT_SIZE = 8f
        const val TEXT_HEIGHT_FRACTION = 0.045f
        const val MARGIN_FRACTION = 0.03f
    }
}
