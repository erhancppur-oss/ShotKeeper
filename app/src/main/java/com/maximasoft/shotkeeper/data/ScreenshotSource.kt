package com.maximasoft.shotkeeper.data

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore

data class MediaShot(
    val id: Long,
    val uri: Uri,
    val name: String,
    val dateTaken: Long,
    val dateAddedSec: Long,
    val size: Long,
)

/** Reads screenshots from MediaStore. Trashed and pending items are excluded by Android itself. */
object ScreenshotSource {
    val collection: Uri = MediaStore.Images.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)

    fun query(context: Context, sinceAddedSec: Long = 0): List<MediaShot> {
        val projection = arrayOf(
            MediaStore.Images.Media._ID,
            MediaStore.Images.Media.DISPLAY_NAME,
            MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED,
            MediaStore.Images.Media.SIZE,
        )
        // Pixel: Pictures/Screenshots, Samsung/Xiaomi: DCIM/Screenshots, file names "Screenshot_..."
        val selection = "(${MediaStore.Images.Media.RELATIVE_PATH} LIKE ? OR " +
            "${MediaStore.Images.Media.BUCKET_DISPLAY_NAME} LIKE ? OR " +
            "${MediaStore.Images.Media.DISPLAY_NAME} LIKE ?) AND ${MediaStore.Images.Media.DATE_ADDED} > ?"
        val args = arrayOf("%screenshot%", "%screenshot%", "screenshot%", sinceAddedSec.toString())
        val out = ArrayList<MediaShot>()
        context.contentResolver.query(
            collection, projection, selection, args, "${MediaStore.Images.Media.DATE_ADDED} DESC",
        )?.use { c ->
            val idCol = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val nameCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val takenCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val addedCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val sizeCol = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            while (c.moveToNext()) {
                val id = c.getLong(idCol)
                val added = c.getLong(addedCol)
                val taken = if (c.isNull(takenCol)) added * 1000 else c.getLong(takenCol)
                out += MediaShot(
                    id = id,
                    uri = ContentUris.withAppendedId(collection, id),
                    name = c.getString(nameCol) ?: "",
                    dateTaken = taken,
                    dateAddedSec = added,
                    size = c.getLong(sizeCol),
                )
            }
        }
        return out
    }
}
