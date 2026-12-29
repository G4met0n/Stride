package com.meatproxy.habittracker.core.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.max
import kotlin.math.roundToInt

data class SavedMediaFile(
    val fileName: String,
    val thumbnailFileName: String,
)

/**
 * Offline local photo storage inside app-private filesDir/journal_media/
 * with automatic 320px WebP thumbnail generation. Zero broad storage permissions required.
 */
@Singleton
class LocalMediaStorage @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val mediaRoot: File get() = File(context.filesDir, "journal_media").apply { mkdirs() }
    private val fullDir: File get() = File(mediaRoot, "full").apply { mkdirs() }
    private val thumbDir: File get() = File(mediaRoot, "thumbs").apply { mkdirs() }

    fun fullFile(fileName: String): File = File(fullDir, fileName)
    fun thumbnailFile(fileName: String): File = File(thumbDir, fileName)

    suspend fun importFromUri(uri: Uri): SavedMediaFile? = withContext(Dispatchers.IO) {
        runCatching {
            val id = UUID.randomUUID().toString()
            val fullName = "$id.jpg"
            val thumbName = "${id}_thumb.webp"

            val fullOut = fullFile(fullName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(fullOut).use { output -> input.copyTo(output) }
            } ?: return@withContext null

            generateThumbnail(fullOut, thumbnailFile(thumbName), maxDimensionPx = 320)
            SavedMediaFile(fileName = fullName, thumbnailFileName = thumbName)
        }.getOrNull()
    }

    suspend fun deleteMedia(fileName: String, thumbnailFileName: String) = withContext(Dispatchers.IO) {
        runCatching { fullFile(fileName).delete() }
        runCatching { thumbnailFile(thumbnailFileName).delete() }
        Unit
    }

    private fun generateThumbnail(source: File, destination: File, maxDimensionPx: Int) {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(source.absolutePath, bounds)
        val longest = max(bounds.outWidth, bounds.outHeight).coerceAtLeast(1)
        val sampleSize = (longest / maxDimensionPx).coerceAtLeast(1)

        val decoded = BitmapFactory.decodeFile(
            source.absolutePath,
            BitmapFactory.Options().apply { inSampleSize = sampleSize },
        ) ?: return

        val scale = maxDimensionPx.toFloat() / max(decoded.width, decoded.height).coerceAtLeast(1)
        val finalBitmap = if (scale < 1f) {
            Bitmap.createScaledBitmap(
                decoded,
                (decoded.width * scale).roundToInt().coerceAtLeast(1),
                (decoded.height * scale).roundToInt().coerceAtLeast(1),
                true,
            )
        } else {
            decoded
        }

        val format = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Bitmap.CompressFormat.WEBP_LOSSY
        } else {
            @Suppress("DEPRECATION")
            Bitmap.CompressFormat.WEBP
        }

        FileOutputStream(destination).use { out ->
            finalBitmap.compress(format, 80, out)
        }
        if (finalBitmap !== decoded) finalBitmap.recycle()
        decoded.recycle()
    }
}
