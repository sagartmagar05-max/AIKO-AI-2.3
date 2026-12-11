package com.example.ui.screens.settings

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.SupportAgent
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.data.db.AppActivityLogEntity
import com.example.data.db.InstalledModelEntity
import com.example.data.prefs.AikoSettings
import com.example.data.prefs.PerformanceMode
import com.example.domain.AccountSecurityManager
import com.example.domain.DeviceResourceSnapshot
import com.example.ui.AikoRoutes
import com.example.ui.DiagnosticCheckItem
import com.example.ui.StorageBreakdownSnapshot
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalAikoVisualConfig
import com.example.ui.theme.WarningAmber
import java.util.Locale

/**
 * 10. STORAGE SETTINGS SCREEN
 */
@Composable
fun StorageSettingsScreen(
    storage: StorageBreakdownSnapshot,
    models: List<InstalledModelEntity>,
    onRefreshStorage: () -> Unit,
    onClearCache: () -> Unit,
    onDeleteModel: (InstalledModelEntity) -> Unit,
    onRemoveUnusedModels: () -> Unit,
    onDeleteManagedFile: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    var showRemoveUnusedConfirm by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) { onRefreshStorage() }

    val downloadedModels = models.filter { it.isDownloaded }
    val unusedModels = downloadedModels.filter { !it.isActive }

    SettingsSubPageScaffold(title = "Storage Settings", onBack = onBack) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Storage Overview", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
            Spacer(modifier = Modifier.height(8.dp))
            StorageMetricRow("Used App Storage", String.format(Locale.US, "%.2f MB", storage.usedAppMb))
            StorageMetricRow("Available Device Storage", "${storage.availableDeviceMb} MB")
            StorageMetricRow("AI Model Storage", String.format(Locale.US, "%.2f MB", storage.modelsMb))
            StorageMetricRow("Chat & DB Storage", "${storage.chatsEstimatedKb} KB")
            StorageMetricRow("Temporary Cache", "${storage.cacheKb} KB")
            Spacer(modifier = Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(onClick = onClearCache, modifier = Modifier.weight(1f)) {
                    Icon(Icons.Filled.CleaningServices, contentDescription = null)
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Clear Cache")
                }
                OutlinedButton(
                    onClick = { showRemoveUnusedConfirm = true },
                    enabled = unusedModels.isNotEmpty(),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Prune Unused (${unusedModels.size})")
                }
            }
        }

        SettingSectionHeader("Downloaded Models (${downloadedModels.size})")
        if (downloadedModels.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("No external GGUF models downloaded yet. Built-in neural-symbolic AI runs with zero extra storage.", color = visual.subtitleColor)
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = { onNavigate(AikoRoutes.MODELS) }, modifier = Modifier.fillMaxWidth()) {
                    Text("Browse Model Manager")
                }
            }
        } else {
            downloadedModels.forEach { m ->
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = if (m.isActive) ActiveEmerald else visual.cardBorder) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Memory, contentDescription = null, tint = if (m.isActive) ActiveEmerald else ElectricBlue)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(m.displayName, style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                            Text("${m.sizeMb} MB • ${m.quantization} • ${if (m.isActive) "Active" else "Unused"}", style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
                        }
                        IconButton(onClick = { onDeleteModel(m) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete ${m.displayName}", tint = DangerCrimson)
                        }
                    }
                }
            }
        }

        SettingSectionHeader("Manage App Files (${storage.localFiles.size})")
        if (storage.localFiles.isEmpty()) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Text("No exported JSONs, payment proofs, or local assets stored yet.", color = visual.subtitleColor)
            }
        } else {
            storage.localFiles.forEach { file ->
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Filled.Description, contentDescription = null, tint = ElectricBlue)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(file.name, style = MaterialTheme.typography.bodyMedium, color = visual.titleColor)
                            Text("${file.category} • ${file.sizeKb} KB", style = MaterialTheme.typography.labelSmall, color = visual.subtitleColor)
                        }
                        IconButton(onClick = { onDeleteManagedFile(file.path) }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Delete ${file.name}", tint = DangerCrimson)
                        }
                    }
                }
            }
        }
    }

    if (showRemoveUnusedConfirm) {
        AlertDialog(
            onDismissRequest = { showRemoveUnusedConfirm = false },
            title = { Text("Remove Unused Models?") },
            text = { Text("Deletes ${unusedModels.size} inactive local model file(s) from device storage while preserving your active model.") },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson), onClick = {
                    onRemoveUnusedModels()
                    showRemoveUnusedConfirm = false
                }) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { showRemoveUnusedConfirm = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun StorageMetricRow(label: String, value: String) {
    val visual = LocalAikoVisualConfig.current
    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = visual.subtitleColor, modifier = Modifier.weight(1f))
        Text(value, style = MaterialTheme.typography.labelLarge, color = visual.titleColor)
    }
}

/**
 * 11. PERFORMANCE SETTINGS SCREEN
 */
@Composable
fun PerformanceSettingsScreen(
    settings: AikoSettings,
    snapshot: DeviceResourceSnapshot,
    onSetPerformanceMode: (PerformanceMode) -> Unit,
    onSetBatterySaver: (Boolean) -> Unit,
    onSetReduceAnimations: (Boolean) -> Unit,
    onSetAutoModelSelection: (Boolean) -> Unit,
    onSetBgResourceTrim: (Boolean) -> Unit,
    onRefreshSnapshot: () -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    LaunchedEffect(Unit) { onRefreshSnapshot() }

    SettingsSubPageScaffold(title = "Performance Settings", onBack = onBack) {
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ElectricBlue) {
            Text("Automatic RAM Detection", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
            Spacer(modifier = Modifier.height(6.dp))
            StorageMetricRow("Total Device RAM", "${snapshot.totalRamMb} MB")
            StorageMetricRow("Available RAM Now", "${snapshot.availableRamMb} MB")
            StorageMetricRow("Recommended Profile", snapshot.recommendedMode.label)
            StorageMetricRow("Active Effective Mode", snapshot.activeEffectiveMode.label)
            StorageMetricRow("Android Runtime", "${snapshot.androidVersionLabel} (API ${snapshot.sdkInt})")
        }

        SettingSectionHeader("Select Performance Mode")
        PerformanceMode.entries.forEach { mode ->
            val selected = settings.performanceMode == mode
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (selected) ActiveEmerald else visual.cardBorder,
                onClick = { onSetPerformanceMode(mode) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.Memory,
                        contentDescription = null,
                        tint = if (selected) ActiveEmerald else visual.secondaryAccent
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${mode.label} (${mode.ramRange})", style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                        Text("${mode.summary} • ${mode.contextTokens} ctx", style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
                    }
                }
            }
        }

        SettingSwitchCard(
            title = "Battery Saver",
            description = "Slow background polling cadence and conserve energy when idle",
            checked = settings.batterySaverMode,
            onCheckedChange = onSetBatterySaver
        )
        SettingSwitchCard(
            title = "Reduce Animations",
            description = "Minimize orb glow motion for extra smoothness on low-RAM phones",
            checked = !settings.animationsEnabled || settings.reducedMotionEnabled,
            onCheckedChange = onSetReduceAnimations
        )
        SettingSwitchCard(
            title = "Automatic Model Selection",
            description = "Automatically match offline brain limits to detected RAM",
            checked = settings.autoModelSelection,
            onCheckedChange = onSetAutoModelSelection
        )
        SettingSwitchCard(
            title = "Background Resource Management",
            description = "Trim temporary audio/model caches when background AI pauses",
            checked = settings.backgroundResourceTrim,
            onCheckedChange = onSetBgResourceTrim
        )
    }
}

/**
 * 12. ACCESSIBILITY SETTINGS SCREEN
 */
@Composable
fun AccessibilitySettingsScreen(
    settings: AikoSettings,
    onSetScreenReader: (Boolean) -> Unit,
    onSetLargeText: (Boolean) -> Unit,
    onSetHighContrast: (Boolean) -> Unit,
    onSetVoiceNav: (Boolean) -> Unit,
    onSetSpeechOutput: (Boolean) -> Unit,
    onSetLargeTouchTargets: (Boolean) -> Unit,
    onSetReducedMotion: (Boolean) -> Unit,
    onOpenAndroidAccessibility: () -> Unit,
    onBack: () -> Unit
) {
    SettingsSubPageScaffold(title = "Accessibility Settings", onBack = onBack) {
        SettingSwitchCard(
            title = "Screen Reader Support",
            description = "Enhanced TalkBack hints and explicit accessibility state labels",
            checked = settings.screenReaderSupport,
            onCheckedChange = onSetScreenReader
        )
        OutlinedButton(onClick = onOpenAndroidAccessibility, modifier = Modifier.fillMaxWidth()) {
            Text("Open Android Accessibility Settings")
        }
        SettingSwitchCard(
            title = "Large Text",
            description = "Increases readable typography scale across all AIKO screens (+15%)",
            checked = settings.largeTextEnabled,
            onCheckedChange = onSetLargeText
        )
        SettingSwitchCard(
            title = "High Contrast",
            description = "Stronger card borders and high-legibility foreground contrast",
            checked = settings.highContrastEnabled,
            onCheckedChange = onSetHighContrast
        )
        SettingSwitchCard(
            title = "Voice Navigation",
            description = "Say \"Open voice settings\", \"Open privacy settings\", or \"Open wallet\" to navigate by voice",
            checked = settings.voiceNavigationEnabled,
            onCheckedChange = onSetVoiceNav
        )
        SettingSwitchCard(
            title = "Speech Output (Auto-Speak Replies)",
            description = "Automatically read AI replies aloud",
            checked = settings.autoSpeakReplies,
            onCheckedChange = onSetSpeechOutput
        )
        SettingSwitchCard(
            title = "Button Accessibility (Large Touch Targets)",
            description = "Expands interactive row height and touch area beyond 48dp",
            checked = settings.largeTouchTargetsEnabled,
            onCheckedChange = onSetLargeTouchTargets
        )
        SettingSwitchCard(
            title = "Reduced Motion",
            description = "Stops animated neon orb ripples across screens",
            checked = settings.reducedMotionEnabled,
            onCheckedChange = onSetReducedMotion
        )
    }
}

/**
 * 13. ADVANCED SETTINGS SCREEN
 */
@Composable
fun AdvancedSettingsScreen(
    settings: AikoSettings,
    models: List<InstalledModelEntity>,
    resourceSnapshot: DeviceResourceSnapshot,
    activityLogs: List<AppActivityLogEntity>,
    diagnosticResults: List<DiagnosticCheckItem>,
    onSetDeveloperMode: (Boolean) -> Unit,
    onRunDiagnostics: () -> Unit,
    onResetSettings: () -> Unit,
    onExportConfigJson: () -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    var showResetConfirm by remember { mutableStateOf(false) }
    val activeModel = models.firstOrNull { it.isActive }

    SettingsSubPageScaffold(title = "Advanced Settings", onBack = onBack) {
        SettingSwitchCard(
            title = "Developer Mode",
            description = "Expose internal model tokens, inference timings & diagnostic details",
            checked = settings.developerModeEnabled,
            onCheckedChange = onSetDeveloperMode
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Debug & Model Information", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
            Spacer(modifier = Modifier.height(6.dp))
            StorageMetricRow("App Version", "v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})")
            StorageMetricRow("Active Model", activeModel?.displayName ?: "Built-in Offline Brain")
            StorageMetricRow("Quantization", activeModel?.quantization ?: "Neural-Symbolic Rule/LLM")
            StorageMetricRow("Context Window", "${settings.contextLengthTokens} tokens")
            StorageMetricRow("SDK / Runtime", "${resourceSnapshot.androidVersionLabel} • API ${resourceSnapshot.sdkInt}")
            if (settings.developerModeEnabled) {
                StorageMetricRow("Voice Engine Speed", "${settings.speechSpeed}x • Pauses=${settings.naturalPausesEnabled}")
                StorageMetricRow("Free Heap / Avail RAM", "${resourceSnapshot.availableRamMb} MB")
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Build, contentDescription = null, tint = ActiveEmerald)
                Spacer(modifier = Modifier.width(8.dp))
                Text("AI Diagnostics", style = MaterialTheme.typography.titleMedium, color = ActiveEmerald)
            }
            Spacer(modifier = Modifier.height(8.dp))
            NeonGradientButton(
                text = "Run Live AI & System Diagnostics",
                onClick = onRunDiagnostics,
                modifier = Modifier.fillMaxWidth()
            )
            if (diagnosticResults.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                diagnosticResults.forEach { item ->
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 3.dp)) {
                        Icon(
                            imageVector = if (item.healthy) Icons.Filled.CheckCircle else Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = if (item.healthy) ActiveEmerald else WarningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("${item.name}: ${item.status}", style = MaterialTheme.typography.bodySmall, color = visual.titleColor)
                    }
                }
            }
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Service Logs (${activityLogs.size} captured)", style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
            Spacer(modifier = Modifier.height(6.dp))
            if (activityLogs.isEmpty()) {
                Text("No background service events logged yet.", style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
            } else {
                activityLogs.take(5).forEach { log ->
                    Text("• [${log.actionType}] ${log.appLabel}: ${log.summaryText.take(65)}", style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = { onNavigate(AikoRoutes.SCREEN_MONITOR) }, modifier = Modifier.fillMaxWidth()) {
                Text("Open Full Service & Screen Logs")
            }
        }

        NeonGradientButton(
            text = "Export Configuration (JSON)",
            icon = Icons.Filled.Download,
            onClick = onExportConfigJson,
            modifier = Modifier.fillMaxWidth()
        )

        Button(
            onClick = { showResetConfirm = true },
            colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.RestartAlt, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Reset Settings to Defaults")
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text("Reset All Settings?") },
            text = { Text("Restores theme, voice speed, personalization, and AI settings to recommended defaults. Your signed-in account, wallet, and chats remain safe.") },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson), onClick = {
                    onResetSettings()
                    showResetConfirm = false
                }) { Text("Reset Settings") }
            },
            dismissButton = { TextButton(onClick = { showResetConfirm = false }) { Text("Cancel") } }
        )
    }
}

/**
 * 14. ABOUT AIKO AI SCREEN
 */
@Composable
fun AboutAikoSettingsScreen(
    onOpenLogoGallery: () -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    val context = LocalContext.current
    var modalTopic by remember { mutableStateOf<String?>(null) }

    SettingsSubPageScaffold(title = "About AIKO AI", onBack = onBack) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_aiko_logo_transparent),
                contentDescription = stringResource(id = R.string.cd_aiko_logo),
                modifier = Modifier.size(92.dp)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text("AIKO AI", style = MaterialTheme.typography.headlineMedium, color = visual.titleColor)
            Text("Version v${BuildConfig.VERSION_NAME} • Offline-First Voice Assistant", style = MaterialTheme.typography.bodySmall, color = visual.secondaryAccent)
        }

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Developer Information", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Developed for Android 7.0 – 16 (API 24–36) using Kotlin, Jetpack Compose Material 3, Room SQLite, DataStore, and offline voice/AI engines.",
                style = MaterialTheme.typography.bodySmall,
                color = visual.subtitleColor
            )
        }

        SettingsCategoryRow(
            icon = Icons.Filled.Description,
            iconTint = ActiveEmerald,
            title = "Privacy Policy",
            subtitle = "Zero hidden recording & 100% local private storage",
            trailingValue = "Read",
            onClick = { modalTopic = "PRIVACY" }
        )

        SettingsCategoryRow(
            icon = Icons.Filled.Description,
            iconTint = ElectricBlue,
            title = "Terms & Conditions",
            subtitle = "Free Tier vs Lifetime Pro Package terms",
            trailingValue = "Read",
            onClick = { modalTopic = "TERMS" }
        )

        SettingsCategoryRow(
            icon = Icons.Filled.Description,
            iconTint = WarningAmber,
            title = "Open Source Licenses",
            subtitle = "Jetpack Compose, Room, DataStore, OkHttp, llama.cpp notices",
            trailingValue = "View",
            onClick = { modalTopic = "LICENSES" }
        )

        SettingsCategoryRow(
            icon = Icons.Filled.SupportAgent,
            iconTint = ActiveEmerald,
            title = "Contact Support",
            subtitle = "Reach Admin & Support (${AccountSecurityManager.ADMIN_PHONE})",
            trailingValue = "Contact",
            onClick = {
                try {
                    val dialIntent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:${AccountSecurityManager.ADMIN_PHONE}"))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(dialIntent)
                } catch (_: Throwable) {
                }
            }
        )

        OutlinedButton(
            onClick = onOpenLogoGallery,
            border = BorderStroke(1.dp, visual.primaryAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("View AIKO AI Logo & Artwork", color = visual.secondaryAccent)
        }
    }

    modalTopic?.let { topic ->
        val (title, body) = when (topic) {
            "PRIVACY" -> "Privacy Policy" to "AIKO AI processes voice, chat history, notes, personal memory facts, and wallet receipts strictly inside your Android device storage. No hidden audio recording occurs; background listening displays a persistent Android foreground notification."
            "TERMS" -> "Terms & Conditions" to "Phone number login verifies network once on sign-in and continues working offline afterward. Free accounts can check time/date, toggle flashlight, and open installed apps. Lifetime Pro (Rs. ${AccountSecurityManager.PRO_PRICE_NPR}) unlocks always-active listening, smart phone controls, AI chat, and full offline packs."
            else -> "Open Source Licenses" to "• AndroidX Jetpack Compose, Lifecycle, Navigation, Room & DataStore (Apache 2.0)\n• Kotlin Coroutines & Serialization (Apache 2.0)\n• OkHttp Networking for optional model downloads (Apache 2.0)\n• llama.cpp JNI integration interface (MIT)"
        }
        AlertDialog(
            onDismissRequest = { modalTopic = null },
            title = { Text(title) },
            text = { Text(body) },
            confirmButton = { TextButton(onClick = { modalTopic = null }) { Text("Close") } }
        )
    }
}
