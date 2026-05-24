package com.vimalchaudhary07.neurogenai.llm

import android.content.Context
import com.vimalchaudhary07.neurogenai.model.DownloadStateUi
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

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
            val connection = URL(model.downloadUrl).openConnection() as HttpURLConnection
            connection.connectTimeout = CONNECT_TIMEOUT_MS
            connection.readTimeout = READ_TIMEOUT_MS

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

    private companion object {
        const val BUFFER_SIZE = 8 * 1024
        const val BYTES_PER_MB = 1024L * 1024L
        const val CONNECT_TIMEOUT_MS = 15_000
        const val READ_TIMEOUT_MS = 30_000
    }
}
