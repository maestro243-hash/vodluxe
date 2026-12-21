package com.afrixdev.vodluxe.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

object MediaStoreScanner {

    fun scanVideos(context: Context): List<Uri> {
        return scan(
            context,
            MediaStore.Video.Media.EXTERNAL_CONTENT_URI
        )
    }

    fun scanAudios(context: Context): List<Uri> {
        return scan(
            context,
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        )
    }

    private fun scan(context: Context, collection: Uri): List<Uri> {

        val result = mutableListOf<Uri>()

        val projection = arrayOf(
            MediaStore.MediaColumns._ID
        )

        val sortOrder =
            "${MediaStore.MediaColumns.DATE_ADDED} DESC"

        try {
            context.contentResolver.query(
                collection,
                projection,
                null,
                null,
                sortOrder
            )?.use { cursor ->

                val idColumn =
                    cursor.getColumnIndexOrThrow(MediaStore.MediaColumns._ID)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)

                    result.add(
                        ContentUris.withAppendedId(collection, id)
                    )
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }

        return result
    }
}
