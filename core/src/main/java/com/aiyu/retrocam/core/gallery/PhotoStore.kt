package com.aiyu.retrocam.core.gallery

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore

/** One photo RetroCam saved, as MediaStore knows it. */
data class Photo(
    val id: Long,
    val uri: Uri,
    val name: String,
    val takenAt: Long,
    val width: Int,
    val height: Int,
    val bytes: Long,
)

/**
 * The app's own photos in Pictures/RetroCam, newest first. Scoped storage lets an app read the media it created
 * without a storage permission (minSdk 29), so the gallery needs none.
 */
object PhotoStore {
    private val FOLDER = Environment.DIRECTORY_PICTURES + "/RetroCam"

    fun list(context: Context): List<Photo> {
        val projection = arrayOf(
            MediaStore.Images.Media._ID, MediaStore.Images.Media.DISPLAY_NAME, MediaStore.Images.Media.DATE_TAKEN,
            MediaStore.Images.Media.DATE_ADDED, MediaStore.Images.Media.WIDTH, MediaStore.Images.Media.HEIGHT,
            MediaStore.Images.Media.SIZE,
        )
        // RELATIVE_PATH ends with a slash; LIKE also catches sub-folders some file managers create.
        val selection = "${MediaStore.Images.Media.RELATIVE_PATH} LIKE ?"
        val args = arrayOf("$FOLDER/%")
        val order = "${MediaStore.Images.Media.DATE_TAKEN} DESC, ${MediaStore.Images.Media._ID} DESC"
        val out = ArrayList<Photo>()
        context.contentResolver.query(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, projection, selection, args, order)?.use { c ->
            val id = c.getColumnIndexOrThrow(MediaStore.Images.Media._ID)
            val name = c.getColumnIndexOrThrow(MediaStore.Images.Media.DISPLAY_NAME)
            val taken = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_TAKEN)
            val added = c.getColumnIndexOrThrow(MediaStore.Images.Media.DATE_ADDED)
            val w = c.getColumnIndexOrThrow(MediaStore.Images.Media.WIDTH)
            val h = c.getColumnIndexOrThrow(MediaStore.Images.Media.HEIGHT)
            val size = c.getColumnIndexOrThrow(MediaStore.Images.Media.SIZE)
            while (c.moveToNext()) {
                val pid = c.getLong(id)
                out += Photo(
                    id = pid,
                    uri = ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, pid),
                    name = c.getString(name).orEmpty(),
                    // DATE_TAKEN can be missing on files other apps wrote; DATE_ADDED is in seconds.
                    takenAt = c.getLong(taken).takeIf { it > 0 } ?: (c.getLong(added) * 1000),
                    width = c.getInt(w),
                    height = c.getInt(h),
                    bytes = c.getLong(size),
                )
            }
        }
        return out
    }

    /**
     * Deletes [uri] if this install owns it. Returns false when MediaStore needs the user's consent instead (a photo
     * left by an earlier install); the caller then asks with [MediaStore.createDeleteRequest].
     */
    fun delete(context: Context, uri: Uri): Boolean = try {
        context.contentResolver.delete(uri, null, null) > 0
    } catch (_: SecurityException) {
        false
    }
}
