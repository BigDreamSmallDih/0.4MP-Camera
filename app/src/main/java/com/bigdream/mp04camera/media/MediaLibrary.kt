package com.bigdream.mp04camera.media

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

const val ALBUM_NAME = "0.4MP Camera"

data class MediaItem(val uri: Uri, val isVideo: Boolean, val addedSeconds: Long)

object MediaLibrary {

    /** Photos and videos saved by this app, newest first. */
    fun load(context: Context): List<MediaItem> =
        (query(context, MediaStore.Images.Media.EXTERNAL_CONTENT_URI, false) +
            query(context, MediaStore.Video.Media.EXTERNAL_CONTENT_URI, true))
            .sortedByDescending { it.addedSeconds }

    fun delete(context: Context, item: MediaItem): Boolean =
        runCatching { context.contentResolver.delete(item.uri, null, null) > 0 }.getOrDefault(false)

    private fun query(context: Context, collection: Uri, isVideo: Boolean): List<MediaItem> {
        val projection = arrayOf(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DATE_ADDED)
        val result = mutableListOf<MediaItem>()
        context.contentResolver.query(
            collection,
            projection,
            "${MediaStore.MediaColumns.BUCKET_DISPLAY_NAME} = ?",
            arrayOf(ALBUM_NAME),
            null,
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
            val dateCol = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DATE_ADDED)
            while (cursor.moveToNext()) {
                result += MediaItem(
                    ContentUris.withAppendedId(collection, cursor.getLong(idCol)),
                    isVideo,
                    cursor.getLong(dateCol),
                )
            }
        }
        return result
    }
}
