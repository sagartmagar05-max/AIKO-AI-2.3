package com.example.ui.screens

import android.net.Uri
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ai.DownloadProgressState
import com.example.ai.LlamaCppBridge
import com.example.ai.ModelCatalogEntry
import com.example.data.db.InstalledModelEntity
import com.example.data.prefs.AikoSettings
import com.example.data.prefs.PerformanceMode
import com.example.domain.DeviceResourceSnapshot
import com.example.service.AikoRuntimeState
import com.example.ui.PermissionStatusSnapshot
import com.example.ui.components.AikoCosmicBackground
import com.example.ui.components.AikoSubScreenTopBar
import com.example.ui.components.AnimatedAikoOrb
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

/**
 * Screen 11: AI Model Manager & Adaptive RAM Optimizer (0.5GB - 20GB RAM)
 */
@Composable
fun AiModelManagerScreen(
    settings: AikoSettings,
    snapshot: DeviceResourceSnapshot,
    models: List<InstalledModelEntity>,
    catalog: List<ModelCatalogEntry>,
    downloadProgress: DownloadProgressState,
    onSelectPerformanceMode: (PerformanceMode) -> Unit,
    onActivateModel: (InstalledModelEntity) -> Unit,
    onDownloadModel: (ModelCatalogEntry) -> Unit,
    onImportLocalModel: (Uri, String) -> Unit,
    onDeleteModel: (InstalledModelEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val ggufPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var displayName = "imported_model.gguf"
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameCol = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (cursor.moveToFirst() && nameCol >= 0) {
                    displayName = cursor.getString(nameCol) ?: displayName
                }
            }
            onImportLocalModel(uri, displayName)
        }
    }

    AikoCosmicBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            AikoSubScreenTopBar(title = "AI Model Manager", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // RAM & Storage Live Monitor
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Device Memory & Inference Engine",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Total RAM: ${snapshot.totalRamMb} MB • Available: ${snapshot.availableRamMb} MB • Free Storage: ${snapshot.freeStorageMb} MB",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ElectricBlue
                    )
                    Text(
                        text = "Recommended: ${snapshot.recommendedMode.label} • Active: ${snapshot.activeEffectiveMode.label}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = ActiveEmerald
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    val jniLoaded = LlamaCppBridge.isNativeEngineLoaded()
                    Text(
                        text = if (jniLoaded) "llama.cpp JNI Engine: Loaded" else "Engine: Built-in Neural-Symbolic Brain active (add libllama_jni.so + .gguf for full LLM decoding)",
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                // Adaptive RAM Performance Modes
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("RAM Optimization Mode (0.5 GB – 20 GB)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                    Spacer(modifier = Modifier.height(8.dp))
                    PerformanceMode.entries.forEach { mode ->
                        val selected = settings.performanceMode == mode
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) Color(0xCC231B4C) else Color(0x660E0C1D),
                            border = BorderStroke(1.dp, if (selected) ElectricBlue else GlassBorder.copy(alpha = 0.4f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp)
                                .clickable { onSelectPerformanceMode(mode) }
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(mode.label, style = MaterialTheme.typography.titleMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                    Text(mode.ramRange, style = MaterialTheme.typography.labelSmall, color = ElectricBlue)
                                }
                                Text(mode.summary, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                        }
                    }
                }

                // Import local GGUF via zero-permission SAF
                OutlinedButton(
                    onClick = { ggufPicker.launch(arrayOf("*/*")) },
                    border = BorderStroke(1.dp, ElectricBlue),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.FolderOpen, contentDescription = null, tint = ElectricBlue)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Import Local .GGUF Model File", color = ElectricBlue)
                }

                if (downloadProgress.activeModelId != null) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(downloadProgress.statusMessage, style = MaterialTheme.typography.bodyMedium, color = ElectricBlue)
                        Spacer(modifier = Modifier.height(8.dp))
                        LinearProgressIndicator(
                            progress = { downloadProgress.progressFraction },
                            color = ElectricBlue,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }

                Text("Quantized Local Models", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                models.forEach { model ->
                    val catalogEntry = catalog.firstOrNull { it.modelId == model.modelId }
                    val enoughRam = snapshot.totalRamMb >= (model.minRamGb * 1024f)
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (model.isActive) ActiveEmerald else GlassBorder
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(model.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(
                                    text = "${model.quantization} • ${model.sizeMb} MB • Min ${model.minRamGb} GB RAM",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (enoughRam) ElectricBlue else WarningAmber
                                )
                                if (catalogEntry != null) {
                                    Text(catalogEntry.recommendedFor, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                                }
                            }
                            if (model.isDownloaded) {
                                if (model.isActive) {
                                    Text("ACTIVE", style = MaterialTheme.typography.labelLarge, color = ActiveEmerald)
                                } else {
                                    Button(onClick = { onActivateModel(model) }) { Text("Use") }
                                }
                                if (model.modelId != "aiko_builtin_neural") {
                                    IconButton(onClick = { onDeleteModel(model) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete model", tint = DangerCrimson)
                                    }
                                }
                            } else if (catalogEntry != null) {
                                IconButton(onClick = { onDownloadModel(catalogEntry) }) {
                                    Icon(Icons.Filled.Download, contentDescription = "Download ${model.displayName}", tint = ElectricBlue)
                                }
                            }
                        }
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Minimum Practical Requirements", style = MaterialTheme.typography.titleMedium, color = WarningAmber)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "• 0.5 GB – 1.5 GB RAM: Lite Mode built-in offline engine & system TTS (~120 MB footprint).\n• 2 GB – 4 GB RAM: 0.5B–1B Q4 quantized GGUF models.\n• 6 GB – 20 GB RAM: 2B–8B Q4_K_M / Q8_0 GGUF models.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Screen 12: Background Service Status Screen (matches reference mockup)
 */
@Composable
fun BackgroundServiceStatusScreen(
    runtimeState: AikoRuntimeState,
    permissionSnapshot: PermissionStatusSnapshot,
    hasMicPermission: Boolean,
    onRequestMic: () -> Unit,
    onStartAi: () -> Unit,
    onPauseResume: () -> Unit,
    onStopAi: () -> Unit,
    onOpenSettingsAction: (String) -> Unit,
    onBack: () -> Unit
) {
    AikoCosmicBackground(
        modifier = Modifier.fillMaxSize(),
        showCityHorizon = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AikoSubScreenTopBar(title = "Background Service", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background((if (runtimeState.serviceRunning) ActiveEmerald else WarningAmber).copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = if (runtimeState.serviceRunning) ActiveEmerald else WarningAmber,
                        modifier = Modifier.size(40.dp)
                    )
                }

                Text(
                    text = if (runtimeState.serviceRunning) "AIKO AI is Running in Background" else "Background Service is Stopped",
                    style = MaterialTheme.typography.headlineMedium,
                    color = TextPrimary,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold
                )

                Text(
                    text = if (runtimeState.serviceRunning) {
                        "You can use other apps or turn off your screen. Aiko holds a partial wake-lock and persistent notification to listen and respond."
                    } else {
                        "Tap AI ON to start the foreground microphone service."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                AnimatedAikoOrb(
                    orbPhase = runtimeState.orbPhase,
                    micLevel = runtimeState.micLevel,
                    size = 190.dp,
                    showAvatar = true
                )

                // Active / Listening pill
                Surface(
                    shape = RoundedCornerShape(24.dp),
                    color = Color(0xCC0D231C),
                    border = BorderStroke(1.dp, if (runtimeState.serviceRunning && !runtimeState.isPaused) ActiveEmerald else WarningAmber)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Filled.Mic, contentDescription = null, tint = ActiveEmerald, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = when {
                                !runtimeState.serviceRunning -> "Stopped"
                                runtimeState.isPaused -> "Paused • Mic Idle"
                                else -> "Active • Listening..."
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                    }
                }

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Service & Screen-Off Diagnostics", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text("• Foreground Mic Service: ${if (runtimeState.serviceRunning) "Running" else "Inactive"}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("• Screen-Off Partial WakeLock: ${if (runtimeState.isWakeLockHeld) "Held safely while active" else "Released"}", style = MaterialTheme.typography.bodyMedium, color = TextPrimary)
                    Text("• Battery Optimization Exempt: ${if (permissionSnapshot.isIgnoringBatteryOptimizations) "Yes" else "Recommended on OEM ROMs"}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                    Text("• Self-Recoveries Recorded: ${runtimeState.recoveryCount}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                }

                if (!permissionSnapshot.isIgnoringBatteryOptimizations) {
                    OutlinedButton(
                        onClick = { onOpenSettingsAction(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) },
                        border = BorderStroke(1.dp, ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Allow Uninterrupted Screen-Off Battery Mode", color = ElectricBlue)
                    }
                }

                if (!runtimeState.serviceRunning) {
                    NeonGradientButton(
                        text = "Start Always-Active AI",
                        icon = Icons.Filled.PlayArrow,
                        onClick = { if (hasMicPermission) onStartAi() else onRequestMic() },
                        testTag = "service_start_button",
                        colors = listOf(ActiveEmerald, ElectricBlue),
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    NeonGradientButton(
                        text = if (runtimeState.isPaused) "Resume Listening" else "Pause Listening",
                        icon = if (runtimeState.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                        onClick = onPauseResume,
                        testTag = "service_pause_resume_button",
                        colors = listOf(NeonViolet, NeonPurple),
                        modifier = Modifier.fillMaxWidth()
                    )
                    NeonGradientButton(
                        text = "Tap to Stop",
                        icon = Icons.Filled.Stop,
                        onClick = onStopAi,
                        testTag = "service_stop_button",
                        colors = listOf(Color(0xFF3A121C), DangerCrimson),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
