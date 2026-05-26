package com.vimalchaudhary07.neurogenai.llm

import android.content.Context
import com.vimalchaudhary07.neurogenai.model.DownloadStateUi
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URLEncoder
import java.net.URL
import java.nio.charset.StandardCharsets
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONObject

@Singleton
class ModelDownloadManager @Inject constructor(
    @param:ApplicationContext private val context: Context,
) {
    private val _downloadState = MutableStateFlow<DownloadStateUi>(DownloadStateUi.Idle)
    val downloadState: StateFlow<DownloadStateUi> = _downloadState.asStateFlow()

    suspend fun downloadModel(model: LlmModel) = withContext(Dispatchers.IO) {
        val destFile = modelFile(model.id)
        destFile.parentFile?.mkdirs()

        try {
            val connection = URL(resolveDownloadUrl(model)).openConnection() as HttpURLConnection
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS
            connection.instanceFollowRedirects = true
            val responseCode = connection.responseCode
            if (responseCode !in HTTP_SUCCESS_RANGE) {
                throw IOException("Model download failed with HTTP $responseCode")
            }
            val contentType = connection.contentType.orEmpty().lowercase()
            if (contentType.contains("text/html")) {
                throw IOException("Model download URL points to a web page, not a model file.")
            }

            val totalBytes = connection.contentLengthLong.takeIf { it > 0L } ?: model.diskSizeMb * BYTES_PER_MB
            var downloadedBytes = 0L

            connection.inputStream.use { input ->
                destFile.outputStream().use { output ->
                    val buffer = ByteArray(BUFFER_SIZE)
                    while (true) {
                        val bytesRead = input.read(buffer)
                        if (bytesRead == -1) break
                        output.write(buffer, 0, bytesRead)
                        downloadedBytes += bytesRead
                        _downloadState.value = DownloadStateUi.Downloading(
                            percent = ((downloadedBytes * 100) / totalBytes).toInt().coerceIn(0, 100),
                            downloadedMb = downloadedBytes / BYTES_PER_MB.toFloat(),
                            totalMb = totalBytes / BYTES_PER_MB.toFloat(),
                        )
                    }
                }
            }

            _downloadState.value = DownloadStateUi.Verifying
            if (!destFile.exists() || destFile.length() == 0L) {
                throw IOException("Downloaded model file is empty.")
            }
            _downloadState.value = DownloadStateUi.Complete
        } catch (exception: Exception) {
            destFile.delete()
            _downloadState.value = DownloadStateUi.Failed(exception.message ?: "Unknown model download error")
        }
    }

    fun isModelDownloaded(modelId: String): Boolean = modelFile(modelId).exists()

    fun deleteModel(modelId: String) {
        modelFile(modelId).delete()
    }

    fun modelFile(modelId: String): File = File(context.filesDir, "models/$modelId.bin")

    private fun resolveDownloadUrl(model: LlmModel): String {
        if (model.downloadUrl.contains("/resolve/")) return model.downloadUrl
        if (!model.downloadUrl.contains("huggingface.co")) return model.downloadUrl

        val apiUrl = "https://huggingface.co/api/models/${model.huggingFaceId}"
        val connection = URL(apiUrl).openConnection() as HttpURLConnection
        connection.connectTimeout = CONNECT_TIMEOUT_MS
        connection.readTimeout = READ_TIMEOUT_MS
        connection.instanceFollowRedirects = true
        if (connection.responseCode !in HTTP_SUCCESS_RANGE) {
            throw IOException("Unable to resolve Hugging Face model files for ${model.displayName}.")
        }

        val body = connection.inputStream.bufferedReader().use { it.readText() }
        val siblings = JSONObject(body).optJSONArray("siblings")
            ?: throw IOException("No downloadable files found for ${model.displayName}.")
        val fileNames = (0 until siblings.length())
            .mapNotNull { index -> siblings.optJSONObject(index)?.optString("rfilename") }
            .filter { fileName -> MODEL_FILE_EXTENSIONS.any { fileName.endsWith(it, ignoreCase = true) } }
        val selectedFile = fileNames.maxByOrNull { fileName -> fileName.scoreFor(model) }
            ?: throw IOException("No supported MediaPipe model artifact found for ${model.displayName}.")
        val encodedPath = selectedFile.split("/")
            .joinToString(separator = "/") { segment ->
                URLEncoder.encode(segment, StandardCharsets.UTF_8.name()).replace("+", "%20")
            }
        return "https://huggingface.co/${model.huggingFaceId}/resolve/main/$encodedPath?download=true"
    }

    private fun String.scoreFor(model: LlmModel): Int {
        val lower = lowercase()
        return listOf(
            if (lower.endsWith(".task")) 100 else 0,
            if (lower.endsWith(".bin")) 80 else 0,
            if (lower.endsWith(".gguf")) 60 else 0,
            if (lower.contains("q4") || lower.contains("int4")) 25 else 0,
            if (lower.contains(model.id.lowercase())) 20 else 0,
            if (lower.contains("gemma") && model.id.contains("gemma")) 10 else 0,
        ).sum()
    }

    private companion object {
        const val BUFFER_SIZE = 8 * 1024
        const val BYTES_PER_MB = 1024L * 1024L
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
        val HTTP_SUCCESS_RANGE = 200..299
        val MODEL_FILE_EXTENSIONS = listOf(".task", ".bin", ".gguf")
    }
}
