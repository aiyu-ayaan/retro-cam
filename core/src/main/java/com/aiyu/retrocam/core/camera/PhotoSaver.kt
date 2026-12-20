package com.aiyu.retrocam.core.camera

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.location.Location
import android.net.Uri
import android.os.Environment
import android.provider.MediaStore
import androidx.exifinterface.media.ExifInterface
import java.io.ByteArrayInputStream
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** JPEG 100 into Pictures/RetroCam with the source's camera EXIF (docs/04 "Output"). */
object PhotoSaver {
    private val COPIED_TAGS = listOf(
        ExifInterface.TAG_MAKE, ExifInterface.TAG_MODEL, ExifInterface.TAG_DATETIME,
        ExifInterface.TAG_DATETIME_ORIGINAL, ExifInterface.TAG_DATETIME_DIGITIZED,
        ExifInterface.TAG_OFFSET_TIME, ExifInterface.TAG_OFFSET_TIME_ORIGINAL, ExifInterface.TAG_OFFSET_TIME_DIGITIZED,
        ExifInterface.TAG_SUBSEC_TIME_ORIGINAL, ExifInterface.TAG_EXPOSURE_TIME, ExifInterface.TAG_F_NUMBER,
        ExifInterface.TAG_PHOTOGRAPHIC_SENSITIVITY, ExifInterface.TAG_FOCAL_LENGTH,
        ExifInterface.TAG_FOCAL_LENGTH_IN_35MM_FILM, ExifInterface.TAG_WHITE_BALANCE, ExifInterface.TAG_FLASH,
        ExifInterface.TAG_EXPOSURE_BIAS_VALUE, ExifInterface.TAG_METERING_MODE, ExifInterface.TAG_LENS_MAKE,
        ExifInterface.TAG_LENS_MODEL,
    )

    fun save(context: Context, bitmap: Bitmap, sourceJpeg: ByteArray, takenAt: Date = Date(), location: Location? = null): Uri {
        val temp = File.createTempFile("capture", ".jpg", context.cacheDir)
        try {
            temp.outputStream().use { check(bitmap.compress(Bitmap.CompressFormat.JPEG, 100, it)) { "JPEG encode failed" } }
            copyExif(sourceJpeg, temp, takenAt, location)
            return insert(context, temp, takenAt)
        } finally {
            temp.delete()
        }
    }

    private fun copyExif(sourceJpeg: ByteArray, target: File, takenAt: Date, location: Location?) {
        val src = ExifInterface(ByteArrayInputStream(sourceJpeg))
        val dst = ExifInterface(target)
        // Blank tags are skipped: a blank OffsetTimeOriginal made MediaStore store datetaken = -1, which put every
        // photo at 1970 in WhatsApp and other pickers that sort by date taken.
        COPIED_TAGS.forEach { tag -> src.getAttribute(tag)?.takeIf { it.isNotBlank() }?.let { dst.setAttribute(tag, it) } }
        val offset = SimpleDateFormat("XXX", Locale.US).format(takenAt)
        listOf(ExifInterface.TAG_OFFSET_TIME, ExifInterface.TAG_OFFSET_TIME_ORIGINAL, ExifInterface.TAG_OFFSET_TIME_DIGITIZED)
            .forEach { tag -> if (dst.getAttribute(tag).isNullOrBlank()) dst.setAttribute(tag, offset) }
        dst.setAttribute(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL.toString()) // pixels are upright
        dst.setAttribute(ExifInterface.TAG_SOFTWARE, "RetroCam")
        location?.let(dst::setGpsInfo)
        dst.saveAttributes()
    }

    private fun insert(context: Context, file: File, takenAt: Date): Uri {
        val resolver = context.contentResolver
        val name = "RetroCam_" + SimpleDateFormat("yyyyMMdd_HHmmss_SSS", Locale.US).format(takenAt) + ".jpg"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, name)
            put(MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
            put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/RetroCam")
            put(MediaStore.Images.Media.DATE_TAKEN, takenAt.time)
            put(MediaStore.Images.Media.IS_PENDING, 1)
        }
        val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
            ?: throw IllegalStateException("MediaStore refused the new photo")
        try {
            resolver.openOutputStream(uri)!!.use { out -> file.inputStream().use { it.copyTo(out) } }
            resolver.update(uri, ContentValues().apply {
                put(MediaStore.Images.Media.IS_PENDING, 0)
                put(MediaStore.Images.Media.DATE_TAKEN, takenAt.time)
            }, null, null)
            return uri
        } catch (e: Exception) {
            resolver.delete(uri, null, null) // no half-written file left in the gallery
            throw e
        }
    }
}
