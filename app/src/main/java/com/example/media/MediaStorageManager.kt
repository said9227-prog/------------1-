package com.example.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

data class SavedImageResult(
    val imagePath: String,
    val thumbnailPath: String,
    val fileName: String,
    val sizeBytes: Long
)

data class SavedAudioResult(
    val audioPath: String,
    val fileName: String,
    val mimeType: String,
    val sizeBytes: Long,
    val durationMs: Long
)

sealed class MediaOpResult<out T> {
    data class Success<T>(val data: T) : MediaOpResult<T>()
    data class Error(val messageAr: String) : MediaOpResult<Nothing>()
}

/**
 * Handles permanent, memory-safe internal storage of compressed product images,
 * thumbnails, and copied/recorded audio files.
 *
 * Uses zero broad storage permissions — works exclusively with Photo Picker,
 * Camera FileProvider, and Storage Access Framework URIs.
 */
class MediaStorageManager(private val context: Context) {

    private val imagesDir: File get() = File(context.filesDir, "product_images").apply { mkdirs() }
    private val audioDir: File get() = File(context.filesDir, "product_audio").apply { mkdirs() }
    private val cameraTempDir: File get() = File(context.cacheDir, "camera_temp").apply { mkdirs() }

    companion object {
        private const val MAX_IMAGE_DIM = 1280
        private const val THUMB_DIM = 256
        private val ALLOWED_AUDIO_EXTENSIONS = setOf("mp3", "wav", "m4a", "aac", "ogg", "flac")
    }

    fun createTempCameraUri(): Pair<Uri, File> {
        val tempFile = File(cameraTempDir, "cam_${UUID.randomUUID()}.jpg")
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            tempFile
        )
        return uri to tempFile
    }

    suspend fun saveCompressedImageFromUri(uri: Uri): MediaOpResult<SavedImageResult> =
        withContext(Dispatchers.IO) {
            try {
                // First pass: decode bounds only to prevent OOM on high-res photos
                val boundsOpts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, boundsOpts)
                } ?: return@withContext MediaOpResult.Error("تعذر قراءة الصورة المختارة.")

                if (boundsOpts.outWidth <= 0 || boundsOpts.outHeight <= 0) {
                    return@withContext MediaOpResult.Error("الملف المختار ليس صورة صالحة.")
                }

                // Read EXIF orientation
                val rotationDegrees = try {
                    context.contentResolver.openInputStream(uri)?.use { stream ->
                        val exif = ExifInterface(stream)
                        when (
                            exif.getAttributeInt(
                                ExifInterface.TAG_ORIENTATION,
                                ExifInterface.ORIENTATION_NORMAL
                            )
                        ) {
                            ExifInterface.ORIENTATION_ROTATE_90 -> 90f
                            ExifInterface.ORIENTATION_ROTATE_180 -> 180f
                            ExifInterface.ORIENTATION_ROTATE_270 -> 270f
                            else -> 0f
                        }
                    } ?: 0f
                } catch (_: Exception) {
                    0f
                }

                val sampleSize = calculateInSampleSize(boundsOpts.outWidth, boundsOpts.outHeight, MAX_IMAGE_DIM)
                val decodeOpts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                val rawBitmap = context.contentResolver.openInputStream(uri)?.use { stream ->
                    BitmapFactory.decodeStream(stream, null, decodeOpts)
                } ?: return@withContext MediaOpResult.Error("تعذر فك ترميز الصورة.")

                val oriented = rotateIfNeeded(rawBitmap, rotationDegrees)
                if (oriented !== rawBitmap) rawBitmap.recycle()

                val resized = scaleDownToMax(oriented, MAX_IMAGE_DIM)
                if (resized !== oriented) oriented.recycle()

                val thumb = scaleDownToMax(resized, THUMB_DIM)

                val baseId = UUID.randomUUID().toString()
                val fullFile = File(imagesDir, "img_${baseId}.jpg")
                val thumbFile = File(imagesDir, "thumb_${baseId}.jpg")

                FileOutputStream(fullFile).use { out ->
                    resized.compress(Bitmap.CompressFormat.JPEG, 82, out)
                }
                FileOutputStream(thumbFile).use { out ->
                    thumb.compress(Bitmap.CompressFormat.JPEG, 78, out)
                }

                if (thumb !== resized) thumb.recycle()
                resized.recycle()

                MediaOpResult.Success(
                    SavedImageResult(
                        imagePath = fullFile.absolutePath,
                        thumbnailPath = thumbFile.absolutePath,
                        fileName = fullFile.name,
                        sizeBytes = fullFile.length()
                    )
                )
            } catch (e: OutOfMemoryError) {
                MediaOpResult.Error("الذاكرة غير كافية لمعالجة هذه الصورة. اختر صورة أصغر.")
            } catch (e: Exception) {
                MediaOpResult.Error("تعذر حفظ الصورة: يرجى المحاولة مرة أخرى.")
            }
        }

    suspend fun copyAudioFromUri(uri: Uri, maxSizeMb: Int): MediaOpResult<SavedAudioResult> =
        withContext(Dispatchers.IO) {
            try {
                val resolver = context.contentResolver
                val mimeType = resolver.getType(uri).orEmpty()
                val displayName = queryDisplayName(uri) ?: "audio_${System.currentTimeMillis()}"
                val ext = resolveAudioExtension(displayName, mimeType)

                if (ext !in ALLOWED_AUDIO_EXTENSIONS) {
                    return@withContext MediaOpResult.Error(
                        "صيغة الملف الصوتي غير مدعومة. الصيغ المدعومة: MP3, WAV, M4A, AAC, OGG, FLAC."
                    )
                }

                val maxBytes = maxSizeMb.coerceAtLeast(1).toLong() * 1024L * 1024L
                val reportedSize = queryFileSize(uri)
                if (reportedSize != null && reportedSize > maxBytes) {
                    return@withContext MediaOpResult.Error(
                        "حجم الملف الصوتي يتجاوز الحد الأقصى المسموح ($maxSizeMb ميجابايت)."
                    )
                }

                val targetFile = File(audioDir, "aud_${UUID.randomUUID()}.$ext")
                var totalBytes = 0L
                resolver.openInputStream(uri)?.use { input ->
                    FileOutputStream(targetFile).use { output ->
                        val buffer = ByteArray(16 * 1024)
                        while (true) {
                            val read = input.read(buffer)
                            if (read <= 0) break
                            totalBytes += read
                            if (totalBytes > maxBytes) {
                                targetFile.delete()
                                return@withContext MediaOpResult.Error(
                                    "حجم الملف الصوتي يتجاوز الحد الأقصى المسموح ($maxSizeMb ميجابايت)."
                                )
                            }
                            output.write(buffer, 0, read)
                        }
                    }
                } ?: return@withContext MediaOpResult.Error("تعذر قراءة الملف الصوتي المختار.")

                if (totalBytes == 0L) {
                    targetFile.delete()
                    return@withContext MediaOpResult.Error("الملف الصوتي فارغ أو غير صالح.")
                }

                val durationMs = extractAudioDurationMs(targetFile.absolutePath)
                val finalMime = mimeType.ifBlank { mimeForExtension(ext) }

                MediaOpResult.Success(
                    SavedAudioResult(
                        audioPath = targetFile.absolutePath,
                        fileName = displayName,
                        mimeType = finalMime,
                        sizeBytes = totalBytes,
                        durationMs = durationMs
                    )
                )
            } catch (e: Exception) {
                MediaOpResult.Error("تعذر نسخ الملف الصوتي إلى التخزين الداخلي.")
            }
        }

    fun createNewRecordingFile(): File {
        return File(audioDir, "rec_${UUID.randomUUID()}.m4a")
    }

    suspend fun inspectSavedAudioFile(file: File, displayName: String? = null): SavedAudioResult =
        withContext(Dispatchers.IO) {
            val durationMs = extractAudioDurationMs(file.absolutePath)
            SavedAudioResult(
                audioPath = file.absolutePath,
                fileName = displayName ?: file.name,
                mimeType = mimeForExtension(file.extension.lowercase()),
                sizeBytes = file.length(),
                durationMs = durationMs
            )
        }

    fun deleteFileQuietly(path: String?) {
        if (path.isNullOrBlank()) return
        try {
            val file = File(path)
            // Only delete files managed inside our app private directories
            val canonical = file.canonicalPath
            val filesRoot = context.filesDir.canonicalPath
            val cacheRoot = context.cacheDir.canonicalPath
            if ((canonical.startsWith(filesRoot) || canonical.startsWith(cacheRoot)) && file.exists()) {
                file.delete()
            }
        } catch (_: Exception) {
            // Safe ignore
        }
    }

    private fun extractAudioDurationMs(path: String): Long {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(path)
            retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
        } catch (_: Exception) {
            0L
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    private fun queryDisplayName(uri: Uri): String? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun queryFileSize(uri: Uri): Long? {
        return try {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.SIZE), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst() && !cursor.isNull(0)) cursor.getLong(0) else null
                }
        } catch (_: Exception) {
            null
        }
    }

    private fun resolveAudioExtension(fileName: String, mimeType: String): String {
        val fromName = fileName.substringAfterLast('.', "").lowercase()
        if (fromName in ALLOWED_AUDIO_EXTENSIONS) return fromName
        return when (mimeType.lowercase()) {
            "audio/mpeg", "audio/mp3" -> "mp3"
            "audio/wav", "audio/x-wav", "audio/wave" -> "wav"
            "audio/mp4", "audio/x-m4a", "audio/m4a" -> "m4a"
            "audio/aac", "audio/aacp" -> "aac"
            "audio/ogg", "audio/opus", "application/ogg" -> "ogg"
            "audio/flac", "audio/x-flac" -> "flac"
            else -> fromName
        }
    }

    private fun mimeForExtension(ext: String): String = when (ext.lowercase()) {
        "mp3" -> "audio/mpeg"
        "wav" -> "audio/wav"
        "m4a" -> "audio/mp4"
        "aac" -> "audio/aac"
        "ogg" -> "audio/ogg"
        "flac" -> "audio/flac"
        else -> "audio/*"
    }

    private fun calculateInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var inSampleSize = 1
        while ((width / inSampleSize) > maxDim * 2 || (height / inSampleSize) > maxDim * 2) {
            inSampleSize *= 2
        }
        return inSampleSize
    }

    private fun rotateIfNeeded(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    private fun scaleDownToMax(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = maxOf(bitmap.width, bitmap.height)
        if (largest <= maxDim) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val w = (bitmap.width * ratio).toInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).toInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}
