package com.bigdream.mp04camera.media

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.os.Environment
import android.provider.MediaStore
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object MediaSaver {

    /** Returns true when the JPEG was written to the shared Pictures album. */
    fun savePhoto(context: Context, bitmap: Bitmap, jpegQuality: Int): Boolean =
        insert(
            context,
            MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
            "IMG_${stamp()}.jpg",
            "image/jpeg",
            Environment.DIRECTORY_PICTURES,
        ) { out -> bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out) }

    /** Copies a finished MP4 into the shared Movies album. */
    fun saveVideo(context: Context, file: File): Boolean =
        insert(
            context,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI,
            "REC_${stamp()}.mp4",
            "video/mp4",
            Environment.DIRECTORY_MOVIES,
        ) { out -> file.inputStream().use { it.copyTo(out) }; true }

    private fun insert(
        context: Context,
        collection: android.net.Uri,
        name: String,
        mime: String,
        directory: String,
        write: (java.io.OutputStream) -> Boolean,
    ): Boolean {
        val values = ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, name)
            put(MediaStore.MediaColumns.MIME_TYPE, mime)
            put(MediaStore.MediaColumns.RELATIVE_PATH, "$directory/$ALBUM_NAME")
            put(MediaStore.MediaColumns.IS_PENDING, 1)
        }
        val resolver = context.contentResolver
        val uri = resolver.insert(collection, values) ?: return false

        val written = runCatching {
            resolver.openOutputStream(uri)?.use(write) ?: false
        }.getOrDefault(false)

        if (!written) {
            resolver.delete(uri, null, null)
            return false
        }
        values.clear()
        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
        resolver.update(uri, values, null, null)
        return true
    }

    private fun stamp(): String =
        SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
}
