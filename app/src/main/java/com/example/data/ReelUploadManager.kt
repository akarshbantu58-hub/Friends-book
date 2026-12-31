package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.google.firebase.storage.FirebaseStorage
import com.google.firebase.storage.StorageException
import com.google.firebase.storage.StorageMetadata
import com.google.firebase.storage.UploadTask
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

data class ExtractedVideoMetadata(
    val durationMs: Long,
    val width: Int,
    val height: Int,
    val sizeBytes: Long,
    val mimeType: String,
    val thumbnailBytes: ByteArray?
)

sealed interface ReelUploadState {
    data object Idle : ReelUploadState
    data object Preparing : ReelUploadState
    data class Uploading(val progress: Float, val statusText: String) : ReelUploadState
    data class Completed(
        val reelId: String,
        val videoUrl: String,
        val thumbnailUrl: String,
        val storagePath: String,
        val durationMs: Long,
        val width: Int,
        val height: Int
    ) : ReelUploadState
    data class Failed(val message: String, val retryable: Boolean = true) : ReelUploadState
    data object Cancelled : ReelUploadState
}

/**
 * Real Firebase Storage uploader for Reels videos with MediaMetadataRetriever extraction,
 * validation, live upload progress, cancel, and retry support.
 */
class ReelUploadManager(
    private val storage: FirebaseStorage = FirebaseStorage.getInstance()
) {
    private val _state = MutableStateFlow<ReelUploadState>(ReelUploadState.Idle)
    val state: StateFlow<ReelUploadState> = _state.asStateFlow()

    @Volatile
    private var activeTask: UploadTask? = null

    @Volatile
    private var cancelledByUser = false

    fun reset() {
        cancelledByUser = false
        activeTask = null
        _state.value = ReelUploadState.Idle
    }

    fun cancel() {
        cancelledByUser = true
        runCatching { activeTask?.cancel() }
        activeTask = null
        _state.value = ReelUploadState.Cancelled
    }

    suspend fun extractMetadata(
        context: Context,
        videoUri: Uri,
        coverTimeMs: Long = 200L
    ): ExtractedVideoMetadata = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val mimeType = resolver.getType(videoUri) ?: "video/mp4"
        var sizeBytes = 0L
        runCatching {
            resolver.query(videoUri, arrayOf(OpenableColumns.SIZE), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (idx >= 0) sizeBytes = cursor.getLong(idx)
                }
            }
        }
        val retriever = MediaMetadataRetriever()
        var durationMs = 0L
        var width = 720
        var height = 1280
        var thumbBytes: ByteArray? = null
        try {
            retriever.setDataSource(context, videoUri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 720
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 1280
            val rot = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)?.toIntOrNull() ?: 0
            if (rot == 90 || rot == 270) {
                width = rawH
                height = rawW
            } else {
                width = rawW
                height = rawH
            }
            val safeTimeUs = coverTimeMs.coerceIn(0L, durationMs.coerceAtLeast(0L)) * 1000L
            val frame = retriever.getFrameAtTime(safeTimeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: retriever.frameAtTime
            if (frame != null) {
                val maxDim = 720
                val scale = minOf(1f, maxDim.toFloat() / maxOf(frame.width, frame.height).coerceAtLeast(1))
                val scaled = if (scale < 1f) {
                    Bitmap.createScaledBitmap(
                        frame,
                        (frame.width * scale).toInt().coerceAtLeast(1),
                        (frame.height * scale).toInt().coerceAtLeast(1),
                        true
                    )
                } else frame
                val out = ByteArrayOutputStream()
                scaled.compress(Bitmap.CompressFormat.JPEG, 78, out)
                thumbBytes = out.toByteArray()
                if (scaled !== frame) scaled.recycle()
                frame.recycle()
            }
        } finally {
            runCatching { retriever.release() }
        }
        ExtractedVideoMetadata(
            durationMs = durationMs,
            width = width,
            height = height,
            sizeBytes = sizeBytes,
            mimeType = mimeType,
            thumbnailBytes = thumbBytes
        )
    }

    suspend fun uploadReel(
        context: Context,
        uid: String,
        videoUri: Uri,
        trimStartMs: Long,
        trimEndMs: Long,
        coverTimeMs: Long = 200L,
        reelId: String = UUID.randomUUID().toString().replace("-", "").take(20)
    ): Result<ReelUploadState.Completed> {
        cancelledByUser = false
        _state.value = ReelUploadState.Preparing
        return try {
            val meta = extractMetadata(context, videoUri, coverTimeMs)
            val validation = RecommendationEngine.validateVideoUpload(
                durationMs = meta.durationMs,
                sizeBytes = meta.sizeBytes,
                mimeType = meta.mimeType,
                trimStartMs = trimStartMs,
                trimEndMs = trimEndMs
            )
            if (!validation.valid) {
                val msg = validation.errorMessage ?: "Video failed validation."
                _state.value = ReelUploadState.Failed(msg, retryable = false)
                return Result.failure(IllegalArgumentException(msg))
            }

            if (cancelledByUser) {
                _state.value = ReelUploadState.Cancelled
                return Result.failure(IllegalStateException("Upload cancelled"))
            }

            val ext = when {
                meta.mimeType.contains("quicktime") -> "mov"
                meta.mimeType.contains("webm") -> "webm"
                else -> "mp4"
            }
            val storagePath = "reels/$uid/$reelId/original.$ext"
            val videoRef = storage.reference.child(storagePath)
            val videoMeta = StorageMetadata.Builder()
                .setContentType(meta.mimeType)
                .setCacheControl("public,max-age=31536000")
                .build()

            _state.value = ReelUploadState.Uploading(0.02f, "Uploading video...")
            val uploadTask = videoRef.putFile(videoUri, videoMeta)
            activeTask = uploadTask

            val uploaded = suspendCancellableCoroutine<Boolean> { cont ->
                uploadTask.addOnProgressListener { snap ->
                    val ratio = if (snap.totalByteCount > 0L) {
                        (snap.bytesTransferred.toFloat() / snap.totalByteCount.toFloat()).coerceIn(0f, 1f)
                    } else 0f
                    val pct = (ratio * 100).toInt()
                    _state.value = ReelUploadState.Uploading(ratio * 0.9f, "Uploading video ($pct%)...")
                }.addOnSuccessListener {
                    if (cont.isActive) cont.resume(true)
                }.addOnFailureListener { e ->
                    if (cont.isActive) cont.resumeWithException(e)
                }.addOnCanceledListener {
                    if (cont.isActive) cont.resume(false)
                }
                cont.invokeOnCancellation {
                    runCatching { uploadTask.cancel() }
                }
            }
            activeTask = null

            if (!uploaded || cancelledByUser) {
                _state.value = ReelUploadState.Cancelled
                return Result.failure(IllegalStateException("Upload cancelled"))
            }

            _state.value = ReelUploadState.Uploading(0.92f, "Finalizing cover image...")
            val videoUrl = videoRef.downloadUrl.await().toString()

            var thumbnailUrl = ""
            if (meta.thumbnailBytes != null) {
                runCatching {
                    val thumbRef = storage.reference.child("reels/$uid/$reelId/thumb.jpg")
                    val thumbMeta = StorageMetadata.Builder()
                        .setContentType("image/jpeg")
                        .setCacheControl("public,max-age=31536000")
                        .build()
                    thumbRef.putBytes(meta.thumbnailBytes, thumbMeta).await()
                    thumbnailUrl = thumbRef.downloadUrl.await().toString()
                }
            }

            val completed = ReelUploadState.Completed(
                reelId = reelId,
                videoUrl = videoUrl,
                thumbnailUrl = thumbnailUrl,
                storagePath = storagePath,
                durationMs = if (trimEndMs > trimStartMs) (trimEndMs - trimStartMs) else meta.durationMs,
                width = meta.width,
                height = meta.height
            )
            _state.value = completed
            Result.success(completed)
        } catch (e: Exception) {
            activeTask = null
            if (cancelledByUser) {
                _state.value = ReelUploadState.Cancelled
                return Result.failure(e)
            }
            val friendly = when {
                e is StorageException && e.errorCode == StorageException.ERROR_BUCKET_NOT_FOUND ->
                    "Firebase Storage bucket isn't enabled yet in Firebase Console. Enable Storage & deploy storage.rules to upload videos."
                e is StorageException && e.errorCode == StorageException.ERROR_NOT_AUTHORIZED ->
                    "Storage upload permission denied. Deploy storage.rules in Firebase Console and try again."
                e is StorageException && e.errorCode == StorageException.ERROR_OBJECT_NOT_FOUND ->
                    "Storage bucket returned not found. Verify Firebase Storage is activated in Console."
                else -> e.localizedMessage ?: "Video upload failed. Check your connection and retry."
            }
            _state.value = ReelUploadState.Failed(friendly, retryable = true)
            Result.failure(e)
        }
    }
}
