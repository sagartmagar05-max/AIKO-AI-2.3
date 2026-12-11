package com.example.ai

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import com.example.data.db.InstalledModelEntity
import com.example.data.db.ModelDao
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.TimeUnit

data class DownloadProgressState(
    val activeModelId: String? = null,
    val progressFraction: Float = 0f,
    val statusMessage: String = ""
)

data class ModelCatalogEntry(
    val modelId: String,
    val displayName: String,
    val fileName: String,
    val sizeMb: Int,
    val quantization: String,
    val minRamGb: Float,
    val downloadUrl: String,
    val recommendedFor: String
)

class ModelDownloadManager(
    private val context: Context,
    private val modelDao: ModelDao
) {
    private val httpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .build()

    private val _downloadState = MutableStateFlow(DownloadProgressState())
    val downloadState: StateFlow<DownloadProgressState> = _downloadState.asStateFlow()

    val catalog: List<ModelCatalogEntry> = listOf(
        ModelCatalogEntry(
            modelId = "aiko_builtin_neural",
            displayName = "AIKO Built-in Neural-Symbolic Brain",
            fileName = "bundled_core.bin",
            sizeMb = 4,
            quantization = "INT4-Core",
            minRamGb = 0.5f,
            downloadUrl = "",
            recommendedFor = "Lite & Low RAM (0.5GB - 2GB)"
        ),
        ModelCatalogEntry(
            modelId = "qwen25_05b_q4",
            displayName = "Qwen 2.5 0.5B Instruct",
            fileName = "qwen2.5-0.5b-instruct-q4_k_m.gguf",
            sizeMb = 398,
            quantization = "Q4_K_M",
            minRamGb = 1.5f,
            downloadUrl = "https://huggingface.co/Qwen/Qwen2.5-0.5B-Instruct-GGUF/resolve/main/qwen2.5-0.5b-instruct-q4_k_m.gguf",
            recommendedFor = "Low RAM & Standard (1.5GB - 4GB)"
        ),
        ModelCatalogEntry(
            modelId = "llama32_1b_q4",
            displayName = "Llama 3.2 1B Instruct",
            fileName = "Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            sizeMb = 760,
            quantization = "Q4_K_M",
            minRamGb = 3.0f,
            downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-1B-Instruct-GGUF/resolve/main/Llama-3.2-1B-Instruct-Q4_K_M.gguf",
            recommendedFor = "Standard Mode (3GB - 6GB)"
        ),
        ModelCatalogEntry(
            modelId = "gemma2_2b_q4",
            displayName = "Gemma 2 2B Instruct",
            fileName = "gemma-2-2b-it-Q4_K_M.gguf",
            sizeMb = 1620,
            quantization = "Q4_K_M",
            minRamGb = 6.0f,
            downloadUrl = "https://huggingface.co/bartowski/gemma-2-2b-it-GGUF/resolve/main/gemma-2-2b-it-Q4_K_M.gguf",
            recommendedFor = "Advanced Mode (6GB - 12GB)"
        ),
        ModelCatalogEntry(
            modelId = "llama32_3b_q4",
            displayName = "Llama 3.2 3B Instruct",
            fileName = "Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            sizeMb = 2020,
            quantization = "Q4_K_M",
            minRamGb = 8.0f,
            downloadUrl = "https://huggingface.co/bartowski/Llama-3.2-3B-Instruct-GGUF/resolve/main/Llama-3.2-3B-Instruct-Q4_K_M.gguf",
            recommendedFor = "Pro Mode (12GB - 20GB)"
        )
    )

    suspend fun seedCatalogIfEmpty() {
        val modelsDir = getModelsDir()
        val entities = catalog.map { entry ->
            val file = File(modelsDir, entry.fileName)
            val isBuiltin = entry.modelId == "aiko_builtin_neural"
            val existsOnDisk = isBuiltin || (file.exists() && file.length() > 1024L)
            val inspection = if (!isBuiltin && existsOnDisk) LlamaCppBridge.inspectGgufFile(file) else null
            InstalledModelEntity(
                modelId = entry.modelId,
                displayName = entry.displayName,
                fileName = entry.fileName,
                localPath = if (existsOnDisk && !isBuiltin) file.absolutePath else "",
                sizeMb = entry.sizeMb,
                quantization = entry.quantization,
                minRamGb = entry.minRamGb,
                isDownloaded = existsOnDisk,
                isActive = isBuiltin,
                ggufVerified = inspection?.isValidGguf ?: isBuiltin
            )
        }
        val currentActive = modelDao.getActiveModel()
        modelDao.upsertModels(entities)
        if (currentActive != null) {
            modelDao.setActiveModel(currentActive.modelId)
        }
    }

    fun isNetworkAvailable(): Boolean {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    suspend fun downloadModel(entry: ModelCatalogEntry): Result<InstalledModelEntity> = withContext(Dispatchers.IO) {
        if (entry.downloadUrl.isBlank()) {
            return@withContext Result.failure(IllegalArgumentException("Built-in model is already installed."))
        }
        if (!isNetworkAvailable()) {
            return@withContext Result.failure(IllegalStateException("Offline mode: connect to Wi-Fi/internet only while downloading new model weights."))
        }

        val modelsDir = getModelsDir()
        val destFile = File(modelsDir, entry.fileName)
        val tempFile = File(modelsDir, "${entry.fileName}.part")

        _downloadState.value = DownloadProgressState(entry.modelId, 0.02f, "Connecting to model repository...")
        return@withContext try {
            val req = Request.Builder().url(entry.downloadUrl).build()
            httpClient.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) {
                    throw IllegalStateException("Download failed with HTTP ${resp.code}")
                }
                val body = resp.body ?: throw IllegalStateException("Empty download response")
                val totalBytes = body.contentLength()
                var copied = 0L
                val buf = ByteArray(16 * 1024)

                body.byteStream().use { input ->
                    FileOutputStream(tempFile).use { output ->
                        while (true) {
                            val read = input.read(buf)
                            if (read <= 0) break
                            output.write(buf, 0, read)
                            copied += read
                            val fraction = if (totalBytes > 0) (copied.toFloat() / totalBytes).coerceIn(0f, 1f) else 0.5f
                            _downloadState.value = DownloadProgressState(
                                activeModelId = entry.modelId,
                                progressFraction = fraction,
                                statusMessage = "Downloading ${copied / (1024 * 1024)} MB..."
                            )
                        }
                    }
                }
            }

            if (destFile.exists()) destFile.delete()
            tempFile.renameTo(destFile)
            val inspection = LlamaCppBridge.inspectGgufFile(destFile)
            val entity = InstalledModelEntity(
                modelId = entry.modelId,
                displayName = entry.displayName,
                fileName = entry.fileName,
                localPath = destFile.absolutePath,
                sizeMb = inspection.fileSizeMb.takeIf { it > 0 } ?: entry.sizeMb,
                quantization = entry.quantization,
                minRamGb = entry.minRamGb,
                isDownloaded = true,
                isActive = false,
                ggufVerified = inspection.isValidGguf
            )
            modelDao.upsertModel(entity)
            _downloadState.value = DownloadProgressState()
            Result.success(entity)
        } catch (t: Throwable) {
            tempFile.delete()
            _downloadState.value = DownloadProgressState(statusMessage = t.message ?: "Download failed")
            Result.failure(t)
        }
    }

    suspend fun importLocalGguf(uri: Uri, displayName: String): Result<InstalledModelEntity> = withContext(Dispatchers.IO) {
        return@withContext try {
            val safeName = displayName.replace(Regex("[^a-zA-Z0-9._-]"), "_").ifBlank { "custom_model.gguf" }
            val destFile = File(getModelsDir(), safeName)
            context.contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(destFile).use { output ->
                    input.copyTo(output, bufferSize = 32 * 1024)
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to read selected file."))

            val inspection = LlamaCppBridge.inspectGgufFile(destFile)
            if (!inspection.isValidGguf) {
                destFile.delete()
                return@withContext Result.failure(IllegalArgumentException("Selected file is not a valid GGUF model (missing GGUF magic header)."))
            }

            val id = "custom_${System.currentTimeMillis()}"
            val entity = InstalledModelEntity(
                modelId = id,
                displayName = safeName.removeSuffix(".gguf"),
                fileName = safeName,
                localPath = destFile.absolutePath,
                sizeMb = inspection.fileSizeMb.coerceAtLeast(1),
                quantization = "GGUF v${inspection.version}",
                minRamGb = 2.0f,
                isDownloaded = true,
                isActive = true,
                ggufVerified = true
            )
            modelDao.upsertModel(entity)
            modelDao.setActiveModel(id)
            Result.success(entity)
        } catch (t: Throwable) {
            Result.failure(t)
        }
    }

    suspend fun deleteLocalModel(model: InstalledModelEntity) = withContext(Dispatchers.IO) {
        if (model.modelId == "aiko_builtin_neural") return@withContext
        if (model.localPath.isNotBlank()) {
            File(model.localPath).delete()
        }
        if (model.modelId.startsWith("custom_")) {
            modelDao.deleteModel(model.modelId)
        } else {
            modelDao.upsertModel(model.copy(localPath = "", isDownloaded = false, isActive = false, ggufVerified = false))
        }
        modelDao.setActiveModel("aiko_builtin_neural")
    }

    private fun getModelsDir(): File = File(context.filesDir, "models").apply { mkdirs() }
}
