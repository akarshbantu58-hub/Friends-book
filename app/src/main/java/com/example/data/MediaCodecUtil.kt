package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.util.Base64
import android.util.LruCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * Cross-device image encoder/decoder for Firestore-backed sharing.
 * Resizes and compresses picked gallery photos into compact JPEG data URLs
 * (`data:image/jpeg;base64,...`) well below Firestore's 1 MB document limit so
 * images sent in posts, stories, avatars, and live DM chats display on every device.
 */
object MediaCodecUtil {
    const val DATA_URL_PREFIX = "data:image/jpeg;base64,"
    const val MAX_FIRESTORE_MEDIA_CHARS = 240_000

    private val bitmapCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(
        ((Runtime.getRuntime().maxMemory() / 1024L).toInt() / 10).coerceIn(4_096, 24_576)
    ) {
        override fun sizeOf(key: String, value: Bitmap): Int = (value.byteCount / 1024).coerceAtLeast(1)
    }

    fun isDataImageUrl(value: String?): Boolean =
        value != null && value.startsWith("data:image/") && value.contains(";base64,")

    fun safeDenormalizedAvatar(avatarUrl: String): String =
        if (isDataImageUrl(avatarUrl)) "" else avatarUrl.take(500)

    suspend fun encodeUriToDataUrl(
        context: Context,
        uri: Uri,
        maxDimension: Int = 720,
        maxRawBytes: Int = 100_000
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.applicationContext.contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, bounds)
            } ?: return@withContext Result.failure(IllegalArgumentException("Unable to read selected image."))

            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) {
                return@withContext Result.failure(IllegalArgumentException("Selected file is not a valid image."))
            }

            val sampleSize = computeInSampleSize(bounds.outWidth, bounds.outHeight, maxDimension)
            val decodeOpts = BitmapFactory.Options().apply {
                inSampleSize = sampleSize
                inPreferredConfig = Bitmap.Config.RGB_565
            }
            val rawBitmap = resolver.openInputStream(uri)?.use { stream ->
                BitmapFactory.decodeStream(stream, null, decodeOpts)
            } ?: return@withContext Result.failure(IllegalStateException("Couldn't decode selected image."))

            val rotationDegrees = runCatching {
                resolver.openInputStream(uri)?.use { stream ->
                    when (
                        ExifInterface(stream).getAttributeInt(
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
            }.getOrDefault(0f)

            val oriented = if (rotationDegrees != 0f) {
                val matrix = Matrix().apply { postRotate(rotationDegrees) }
                Bitmap.createBitmap(rawBitmap, 0, 0, rawBitmap.width, rawBitmap.height, matrix, true).also {
                    if (it !== rawBitmap) rawBitmap.recycle()
                }
            } else {
                rawBitmap
            }

            val compressed = compressToTargetBytes(oriented, maxDimension, maxRawBytes)
            val base64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
            val dataUrl = "$DATA_URL_PREFIX$base64"
            if (dataUrl.length > MAX_FIRESTORE_MEDIA_CHARS) {
                Result.failure(IllegalArgumentException("Image is too large even after compression. Pick a smaller photo."))
            } else {
                Result.success(dataUrl)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun encodeBitmapToDataUrl(
        bitmap: Bitmap,
        maxDimension: Int = 640,
        maxRawBytes: Int = 90_000
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val safeCopy = bitmap.copy(Bitmap.Config.RGB_565, false)
                ?: return@withContext Result.failure(IllegalStateException("Couldn't process captured photo."))
            val compressed = compressToTargetBytes(safeCopy, maxDimension, maxRawBytes)
            val base64 = Base64.encodeToString(compressed, Base64.NO_WRAP)
            val dataUrl = "$DATA_URL_PREFIX$base64"
            if (dataUrl.length > MAX_FIRESTORE_MEDIA_CHARS) {
                Result.failure(IllegalArgumentException("Captured photo is too large. Try again."))
            } else {
                Result.success(dataUrl)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun decodeDataUrlToBitmap(dataUrl: String): Bitmap? {
        if (!isDataImageUrl(dataUrl)) return null
        val cacheKey = "${dataUrl.length}_${dataUrl.hashCode()}_${dataUrl.takeLast(16)}"
        bitmapCache.get(cacheKey)?.let { if (!it.isRecycled) return it }
        return try {
            val base64Part = dataUrl.substringAfter(";base64,")
            val bytes = Base64.decode(base64Part, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size) ?: return null
            bitmapCache.put(cacheKey, bitmap)
            bitmap
        } catch (_: Exception) {
            null
        }
    }

    private fun computeInSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = max(width, height)
        while (largest / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }

    private fun compressToTargetBytes(
        source: Bitmap,
        initialMaxDim: Int,
        maxRawBytes: Int
    ): ByteArray {
        var working = scaleDownIfNeeded(source, initialMaxDim)
        val qualities = listOf(82, 68, 55, 44, 34)
        val out = ByteArrayOutputStream()

        repeat(4) { attempt ->
            for (q in qualities) {
                out.reset()
                working.compress(Bitmap.CompressFormat.JPEG, q, out)
                if (out.size() <= maxRawBytes) {
                    if (working !== source) working.recycle()
                    source.recycle()
                    return out.toByteArray()
                }
            }
            val nextDim = (max(working.width, working.height) * 0.78f).roundToInt().coerceAtLeast(240)
            if (attempt < 3 && nextDim < max(working.width, working.height)) {
                val smaller = scaleDownIfNeeded(working, nextDim)
                if (working !== source && working !== smaller) working.recycle()
                working = smaller
            }
        }
        out.reset()
        working.compress(Bitmap.CompressFormat.JPEG, 28, out)
        val finalBytes = out.toByteArray()
        if (working !== source) working.recycle()
        source.recycle()
        return finalBytes
    }

    private fun scaleDownIfNeeded(bitmap: Bitmap, maxDim: Int): Bitmap {
        val largest = max(bitmap.width, bitmap.height)
        if (largest <= maxDim || largest <= 0) return bitmap
        val ratio = maxDim.toFloat() / largest.toFloat()
        val w = (bitmap.width * ratio).roundToInt().coerceAtLeast(1)
        val h = (bitmap.height * ratio).roundToInt().coerceAtLeast(1)
        return Bitmap.createScaledBitmap(bitmap, w, h, true)
    }
}
