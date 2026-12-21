package com.afrixdev.vodluxe.data

import android.content.ContentUris
import android.content.Context
import android.provider.MediaStore
import java.util.Locale

data class ScannedMedia(
    val uri: android.net.Uri,
    val title: String,
    val size: Long,
    val extension: String,
    val duration: Long,
    val isVideo: Boolean
)

object MediaRepository {

    fun scanVideos(context: Context): List<ScannedMedia> =
        scan(context, true)

    fun scanAudios(context: Context): List<ScannedMedia> =
        scan(context, false)

    private fun scan(context: Context, video: Boolean): List<ScannedMedia> {
        val collection = if (video)
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        else
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI

        val projection = arrayOf(
            MediaStore.MediaColumns._ID,
            MediaStore.MediaColumns.DISPLAY_NAME,
            MediaStore.MediaColumns.SIZE,
            MediaStore.MediaColumns.DURATION,
            MediaStore.MediaColumns.MIME_TYPE
        )

        val result = mutableListOf<ScannedMedia>()

        try {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                "${MediaStore.MediaColumns.DATE_ADDED} DESC"
            )?.use { cursor ->

                val idIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)
                val nameIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.DISPLAY_NAME)
                val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.SIZE)
                val durationIndex = cursor.getColumnIndex(MediaStore.MediaColumns.DURATION)
                val mimeIndex = cursor.getColumnIndex(MediaStore.MediaColumns.MIME_TYPE)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idIndex)
                    val name = cursor.getString(nameIndex) ?: "Média sans titre"
                    val size = cursor.getLong(sizeIndex)
                    val duration = if (durationIndex >= 0) cursor.getLong(durationIndex) else 0L
                    val mime = if (mimeIndex >= 0) cursor.getString(mimeIndex) else null

                    val extension = name.substringAfterLast('.', "")
                        .uppercase(Locale.ROOT)

                    result.add(
                        ScannedMedia(
                            uri = ContentUris.withAppendedId(collection, id),
                            title = name.substringBeforeLast('.', name),
                            size = size,
                            extension = extension,
                            duration = duration,
                            isVideo = video
                        )
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return result
    }
}
