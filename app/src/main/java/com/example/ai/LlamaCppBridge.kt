package com.example.ai

import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import java.nio.ByteOrder

data class GgufInspectionResult(
    val isValidGguf: Boolean,
    val version: Int = 0,
    val tensorCount: Long = 0,
    val metadataCount: Long = 0,
    val fileSizeMb: Int = 0
)

/**
 * Native llama.cpp JNI hook + pure-Kotlin GGUF container validator.
 * When a compiled `libllama_jni.so` native library and a valid `.gguf` model file
 * are installed locally, inference delegates directly to llama.cpp. Otherwise the
 * built-in offline neural-symbolic engine handles conversations and phone actions
 * with zero internet dependency.
 */
object LlamaCppBridge {

    @Volatile
    private var nativeLoaded: Boolean = false

    @Volatile
    private var nativeCheckAttempted: Boolean = false

    fun isNativeEngineLoaded(): Boolean {
        if (!nativeCheckAttempted) {
            nativeCheckAttempted = true
            nativeLoaded = try {
                System.loadLibrary("llama_jni")
                true
            } catch (_: UnsatisfiedLinkError) {
                false
            }
        }
        return nativeLoaded
    }

    fun inspectGgufFile(file: File): GgufInspectionResult {
        if (!file.exists() || !file.isFile || file.length() < 24L) {
            return GgufInspectionResult(isValidGguf = false)
        }
        return try {
            RandomAccessFile(file, "r").use { raf ->
                val header = ByteArray(24)
                raf.readFully(header)
                val magic = String(header, 0, 4, Charsets.US_ASCII)
                if (magic != "GGUF") {
                    return GgufInspectionResult(isValidGguf = false)
                }
                val buffer = ByteBuffer.wrap(header, 4, 20).order(ByteOrder.LITTLE_ENDIAN)
                val version = buffer.int
                val tensorCount = buffer.long
                val metadataCount = buffer.long
                GgufInspectionResult(
                    isValidGguf = version in 1..4,
                    version = version,
                    tensorCount = tensorCount,
                    metadataCount = metadataCount,
                    fileSizeMb = (file.length() / (1024L * 1024L)).toInt()
                )
            }
        } catch (_: Throwable) {
            GgufInspectionResult(isValidGguf = false)
        }
    }

    // Native JNI signatures when libllama_jni.so is bundled
    private external fun nativeLoadModel(path: String, contextLength: Int, threads: Int): Long
    private external fun nativeGenerate(handle: Long, prompt: String, maxTokens: Int): String
    private external fun nativeUnload(handle: Long)

    fun tryNativeInference(modelFile: File, prompt: String, contextLength: Int): String? {
        if (!isNativeEngineLoaded()) return null
        val inspection = inspectGgufFile(modelFile)
        if (!inspection.isValidGguf) return null
        return try {
            val handle = nativeLoadModel(modelFile.absolutePath, contextLength, Runtime.getRuntime().availableProcessors().coerceIn(2, 6))
            if (handle == 0L) return null
            try {
                nativeGenerate(handle, prompt, 192).takeIf { it.isNotBlank() }
            } finally {
                nativeUnload(handle)
            }
        } catch (_: Throwable) {
            null
        }
    }
}
