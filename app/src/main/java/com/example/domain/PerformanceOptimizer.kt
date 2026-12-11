package com.example.domain

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.Environment
import android.os.StatFs
import com.example.data.prefs.PerformanceMode

data class DeviceResourceSnapshot(
    val totalRamMb: Long,
    val availableRamMb: Long,
    val isLowRamDevice: Boolean,
    val freeStorageMb: Long,
    val recommendedMode: PerformanceMode,
    val activeEffectiveMode: PerformanceMode,
    val androidVersionLabel: String,
    val sdkInt: Int
)

class PerformanceOptimizer(private val context: Context) {

    fun inspectDevice(selectedMode: PerformanceMode): DeviceResourceSnapshot {
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)

        val totalRamMb = (memInfo.totalMem / (1024L * 1024L)).coerceAtLeast(512L)
        val availRamMb = (memInfo.availMem / (1024L * 1024L)).coerceAtLeast(128L)
        val isLowRam = am?.isLowRamDevice ?: (totalRamMb <= 1536L)

        val freeStorageMb = try {
            val stat = StatFs(context.filesDir?.absolutePath ?: Environment.getDataDirectory().absolutePath)
            stat.availableBytes / (1024L * 1024L)
        } catch (_: Throwable) {
            1024L
        }

        val recommended = recommendModeForRam(totalRamMb, isLowRam)
        val effective = if (selectedMode == PerformanceMode.AUTO) recommended else selectedMode

        val androidLabel = when (Build.VERSION.SDK_INT) {
            in 24..25 -> "Android 7 (Nougat)"
            in 26..27 -> "Android 8 (Oreo)"
            28 -> "Android 9 (Pie)"
            29 -> "Android 10"
            30 -> "Android 11"
            31, 32 -> "Android 12"
            33 -> "Android 13"
            34 -> "Android 14"
            35 -> "Android 15"
            else -> "Android 16+"
        }

        return DeviceResourceSnapshot(
            totalRamMb = totalRamMb,
            availableRamMb = availRamMb,
            isLowRamDevice = isLowRam,
            freeStorageMb = freeStorageMb,
            recommendedMode = recommended,
            activeEffectiveMode = effective,
            androidVersionLabel = androidLabel,
            sdkInt = Build.VERSION.SDK_INT
        )
    }

    fun recommendModeForRam(totalRamMb: Long, isLowRam: Boolean): PerformanceMode {
        return when {
            isLowRam || totalRamMb < 1600L -> PerformanceMode.LITE
            totalRamMb < 3200L -> PerformanceMode.LOW_RAM
            totalRamMb < 6200L -> PerformanceMode.STANDARD
            totalRamMb < 11500L -> PerformanceMode.ADVANCED
            else -> PerformanceMode.PRO
        }
    }

    fun getMinimumRequirementsDoc(): String {
        return "Lite Mode operates on 0.5 GB - 1.5 GB RAM using the built-in neural-symbolic engine (~120 MB footprint) and system TTS. External quantized GGUF models practically require at least 2 GB RAM for 0.5B Q4_0, 4 GB RAM for 1.5B-2B Q4_K_M, 8 GB RAM for 3B-4B, and 12-20 GB RAM for 7B-8B Pro models."
    }
}
