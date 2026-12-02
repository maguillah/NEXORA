package com.example.core.media

import android.content.ContentResolver
import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.core.config.NexoraConfig
import com.example.core.config.UploadLimits
import com.example.domain.model.MediaValidationResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody
import okio.BufferedSink
import okio.source
import java.io.IOException

object MediaValidationHelper {

    private val allowedVideoMimeTypes = setOf("video/mp4", "video/quicktime", "video/webm")
    private val allowedImageMimeTypes = setOf("image/jpeg", "image/png", "image/webp")

    suspend fun validateVideo(
        context: Context,
        uri: Uri,
        isEpisode: Boolean,
        limits: UploadLimits = NexoraConfig.defaultUploadLimits
    ): MediaValidationResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val (name, size) = queryDisplayNameAndSize(resolver, uri)
        val mimeType = resolver.getType(uri) ?: "video/mp4"

        val maxBytes = if (isEpisode) limits.maxEpisodeSizeBytes else limits.maxShortVideoSizeBytes
        val maxDurationSec = if (isEpisode) limits.maxEpisodeDurationSeconds else limits.maxShortVideoDurationSeconds

        val durationSec = extractVideoDurationSeconds(context, uri)

        val error = when {
            mimeType !in allowedVideoMimeTypes && !mimeType.startsWith("video/") ->
                "Formato não suportado ($mimeType). Use MP4, MOV ou WebM."
            size <= 0L -> "Não foi possível ler o tamanho do arquivo selecionado."
            size > maxBytes -> {
                val maxMb = maxBytes / (1024 * 1024)
                "O vídeo excede o limite de $maxMb MB."
            }
            durationSec > maxDurationSec -> {
                "A duração (${durationSec}s) excede o limite de ${maxDurationSec}s."
            }
            else -> null
        }

        MediaValidationResult(
            uri = uri,
            fileName = name,
            mimeType = if (mimeType in allowedVideoMimeTypes) mimeType else "video/mp4",
            sizeBytes = size,
            durationSeconds = durationSec,
            isValid = error == null,
            errorMessage = error
        )
    }

    suspend fun validateImage(
        context: Context,
        uri: Uri,
        limits: UploadLimits = NexoraConfig.defaultUploadLimits
    ): MediaValidationResult = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val (name, size) = queryDisplayNameAndSize(resolver, uri)
        val mimeType = resolver.getType(uri) ?: "image/jpeg"

        val error = when {
            mimeType !in allowedImageMimeTypes && !mimeType.startsWith("image/") ->
                "Use uma imagem JPG, PNG ou WebP."
            size <= 0L -> "Não foi possível ler a imagem selecionada."
            size > limits.maxImageSizeBytes -> {
                val maxMb = limits.maxImageSizeBytes / (1024 * 1024)
                "A imagem excede o limite de $maxMb MB."
            }
            else -> null
        }

        MediaValidationResult(
            uri = uri,
            fileName = name,
            mimeType = if (mimeType in allowedImageMimeTypes) mimeType else "image/jpeg",
            sizeBytes = size,
            durationSeconds = 0,
            isValid = error == null,
            errorMessage = error
        )
    }

    fun formatFileSizeMb(bytes: Long): String {
        if (bytes <= 0L) return "0 MB"
        return String.format("%.1f MB", bytes / (1024f * 1024f))
    }

    private fun queryDisplayNameAndSize(resolver: ContentResolver, uri: Uri): Pair<String, Long> {
        var name = "midia_${System.currentTimeMillis()}"
        var size = -1L
        resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0) name = cursor.getString(nameIdx) ?: name
                    if (sizeIdx >= 0) size = cursor.getLong(sizeIdx)
                }
            }
        if (size <= 0L) {
            size = runCatching {
                resolver.openAssetFileDescriptor(uri, "r")?.use { it.length } ?: -1L
            }.getOrDefault(-1L)
        }
        return name to size
    }

    private fun extractVideoDurationSeconds(context: Context, uri: Uri): Int {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            val ms = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)?.toLongOrNull() ?: 0L
            (ms / 1000L).toInt().coerceAtLeast(1)
        } catch (_: Exception) {
            0
        } finally {
            runCatching { retriever.release() }
        }
    }
}

class ContentUriRequestBody(
    private val contentResolver: ContentResolver,
    private val uri: Uri,
    private val mimeType: String,
    private val totalBytes: Long,
    private val onProgress: (Float) -> Unit
) : RequestBody() {

    override fun contentType(): MediaType? = mimeType.toMediaTypeOrNull()

    override fun contentLength(): Long = if (totalBytes > 0L) totalBytes else -1L

    override fun writeTo(sink: BufferedSink) {
        val stream = contentResolver.openInputStream(uri)
            ?: throw IOException("Não foi possível abrir o arquivo selecionado.")
        stream.use { input ->
            val source = input.source()
            val buffer = okio.Buffer()
            var uploaded = 0L
            var read: Long
            while (source.read(buffer, 8192L).also { read = it } != -1L) {
                sink.write(buffer, read)
                uploaded += read
                if (totalBytes > 0L) {
                    onProgress((uploaded.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f))
                }
            }
            sink.flush()
        }
    }
}
