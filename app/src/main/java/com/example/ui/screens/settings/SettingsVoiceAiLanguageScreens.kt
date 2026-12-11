package com.example.ui.screens.settings

import android.provider.Settings
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.db.InstalledModelEntity
import com.example.data.db.LanguagePackEntity
import com.example.data.prefs.AikoSettings
import com.example.domain.DeviceResourceSnapshot
import com.example.domain.LanguageCatalog
import com.example.ui.AikoRoutes
import com.example.ui.PermissionStatusSnapshot
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalAikoVisualConfig
import com.example.ui.theme.WarningAmber
import com.example.voice.FemaleVoiceProfile
import java.util.Locale

/**
 * 4. VOICE SETTINGS SCREEN
 */
@Composable
fun VoiceSettingsScreen(
    settings: AikoSettings,
    curatedVoices: List<FemaleVoiceProfile>,
    systemVoices: List<FemaleVoiceProfile>,
    permissions: PermissionStatusSnapshot,
    isSpeaking: Boolean,
    onSelectVoice: (FemaleVoiceProfile) -> Unit,
    onPreviewVoice: (FemaleVoiceProfile) -> Unit,
    onStopSpeaking: () -> Unit,
    onSetGenderPreference: (String) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onPitchChange: (Float) -> Unit,
    onVolumeChange: (Float) -> Unit,
    onNaturalPausesChange: (Boolean) -> Unit,
    onSpeechRecognitionChange: (Boolean) -> Unit,
    onAutoDetectChange: (Boolean) -> Unit,
    onBackgroundConversationChange: (Boolean) -> Unit,
    onWakeWordEnabledChange: (Boolean) -> Unit,
    onUpdateWakePhrase: (String) -> Unit,
    onRequestMic: () -> Unit,
    onOpenMicAppSettings: () -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    var showWakeDialog by remember { mutableStateOf(false) }

    val allVoices = remember(curatedVoices, systemVoices, settings.voiceGenderPreference) {
        val merged = (curatedVoices + systemVoices).distinctBy { it.id }
        when (settings.voiceGenderPreference) {
            "FEMALE" -> merged.filter { it.gender == "FEMALE" }
            "MALE" -> merged.filter { it.gender == "MALE" }
            else -> merged
        }
    }

    SettingsSubPageScaffold(
        title = "Voice Settings",
        onBack = onBack,
        trailingAction = {
            if (isSpeaking) {
                IconButton(onClick = onStopSpeaking) {
                    Icon(Icons.Filled.Stop, contentDescription = "Stop speaking", tint = DangerCrimson)
                }
            }
        }
    ) {
        // Female / Male / All Voice Filter
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Voice Persona (Female / Male)", style = MaterialTheme.typography.titleMedium, color = visual.secondaryAccent)
            Text("Filter between crisp Female voices and natural Male voices.", style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("FEMALE" to "Female Voice", "MALE" to "Male Voice", "ALL" to "All Voices").forEach { (id, label) ->
                    FilterChip(
                        selected = settings.voiceGenderPreference == id,
                        onClick = {
                            onSetGenderPreference(id)
                            val firstMatch = (curatedVoices + systemVoices).firstOrNull { id == "ALL" || it.gender == id }
                            if (firstMatch != null) onSelectVoice(firstMatch)
                        },
                        label = { Text(label) }
                    )
                }
            }
        }

        // Voice Selection List
        SettingSectionHeader("Select & Preview Voice (${allVoices.size})")
        allVoices.forEach { profile ->
            val selected = settings.selectedVoiceId == profile.id
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (selected) ActiveEmerald else visual.cardBorder,
                onClick = { onSelectVoice(profile) }
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = if (selected) Icons.Filled.CheckCircle else Icons.Filled.RecordVoiceOver,
                        contentDescription = null,
                        tint = if (selected) ActiveEmerald else visual.secondaryAccent
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(profile.displayName, style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                        Text("${profile.gender.lowercase().replaceFirstChar { it.uppercase() }} • ${profile.description}", style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
                    }
                    OutlinedButton(onClick = { onPreviewVoice(profile) }) {
                        Icon(Icons.Filled.PlayArrow, contentDescription = "Preview ${profile.displayName}", tint = visual.secondaryAccent, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Test", color = visual.secondaryAccent)
                    }
                }
            }
        }

        // Speed, Pitch, Volume Sliders
        SettingSliderCard(
            title = "Voice Speed",
            description = "Default 1.30x gives smooth, fast, fluent speech without lag",
            valueLabel = String.format(Locale.US, "%.2fx", settings.speechSpeed),
            value = settings.speechSpeed,
            valueRange = 0.70f..1.85f,
            onValueChange = onSpeedChange
        )

        SettingSliderCard(
            title = "Voice Pitch",
            description = "Higher pitch sounds brighter; lower pitch sounds deeper",
            valueLabel = String.format(Locale.US, "%.2fx", settings.voicePitch),
            value = settings.voicePitch,
            valueRange = 0.70f..1.40f,
            onValueChange = onPitchChange
        )

        SettingSliderCard(
            title = "Voice Volume",
            description = "Control AI speech playback loudness",
            valueLabel = "${(settings.voiceVolume * 100).toInt()}%",
            value = settings.voiceVolume,
            valueRange = 0.15f..1.0f,
            onValueChange = onVolumeChange
        )

        SettingSwitchCard(
            title = "Sentence-by-Sentence Pauses",
            description = "Off (recommended) speaks smoothly without micro-stutters between lines",
            checked = settings.naturalPausesEnabled,
            onCheckedChange = onNaturalPausesChange
        )

        SettingSwitchCard(
            title = "Speech Recognition",
            description = "Recognize spoken voice commands and conversations",
            checked = settings.speechRecognitionEnabled,
            onCheckedChange = onSpeechRecognitionChange
        )

        SettingSwitchCard(
            title = "Auto Language Detection",
            description = "Automatically switch Nepali, English, Hindi & other languages from speech",
            checked = settings.autoDetectLanguage,
            onCheckedChange = onAutoDetectChange
        )

        SettingSwitchCard(
            title = "Background Conversation",
            description = "Keep voice recognition & hands-free replies active while switching apps",
            checked = settings.alwaysActiveBackground,
            onCheckedChange = onBackgroundConversationChange
        )

        SettingSwitchCard(
            title = "Wake Word (Hey Aiko)",
            description = "Listen for \"${settings.wakePhrase}\" while Always-Active mode runs",
            checked = settings.wakeWordEnabled,
            onCheckedChange = onWakeWordEnabledChange
        )

        SettingsCategoryRow(
            icon = Icons.Filled.RecordVoiceOver,
            iconTint = WarningAmber,
            title = "Customize Wake Phrase",
            subtitle = "Currently set to \"${settings.wakePhrase}\"",
            trailingValue = "Edit",
            onClick = { showWakeDialog = true }
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = if (permissions.hasMicrophone) ActiveEmerald else WarningAmber
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Mic, contentDescription = null, tint = if (permissions.hasMicrophone) ActiveEmerald else WarningAmber)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Microphone Permission", style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                    Text(
                        if (permissions.hasMicrophone) "Granted • ASR ${if (permissions.onDeviceSpeechAvailable) "On-Device Ready" else "Android Speech Ready"}" else "Required before voice listening can start",
                        style = MaterialTheme.typography.bodySmall,
                        color = visual.subtitleColor
                    )
                }
                OutlinedButton(
                    onClick = { if (permissions.hasMicrophone) onOpenMicAppSettings() else onRequestMic() }
                ) {
                    Text(if (permissions.hasMicrophone) "Manage" else "Grant")
                }
            }
        }
    }

    if (showWakeDialog) {
        var phrase by remember { mutableStateOf(settings.wakePhrase) }
        AlertDialog(
            onDismissRequest = { showWakeDialog = false },
            title = { Text("Custom Wake Word") },
            text = {
                OutlinedTextField(
                    value = phrase,
                    onValueChange = { phrase = it.take(32) },
                    label = { Text("Wake Phrase (e.g. Hey Aiko)") },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    if (phrase.isNotBlank()) onUpdateWakePhrase(phrase.trim())
                    showWakeDialog = false
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { showWakeDialog = false }) { Text("Cancel") } }
        )
    }
}

/**
 * 5. AI SETTINGS SCREEN
 */
@Composable
fun AiSettingsScreen(
    settings: AikoSettings,
    models: List<InstalledModelEntity>,
    resourceSnapshot: DeviceResourceSnapshot,
    memoryCount: Int,
    onActivateModel: (InstalledModelEntity) -> Unit,
    onSetOfflineOnly: (Boolean) -> Unit,
    onSetAllowOnlineModels: (Boolean) -> Unit,
    onSetAutoModelSelection: (Boolean) -> Unit,
    onSetPerformanceMode: (com.example.data.prefs.PerformanceMode) -> Unit,
    onSetContextLength: (Int) -> Unit,
    onSetResponseSpeedMode: (String) -> Unit,
    onSetMemoryEnabled: (Boolean) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    val downloadedModels = models.filter { it.isDownloaded }
    val activeModel = downloadedModels.firstOrNull { it.isActive } ?: models.firstOrNull { it.isActive }

    SettingsSubPageScaffold(title = "AI Settings", onBack = onBack) {
        SettingDropdownCard(
            title = "AI Model Selection",
            description = "Active offline inference model (${downloadedModels.size} installed)",
            selectedLabel = activeModel?.displayName?.take(18) ?: "Built-in Brain",
            options = downloadedModels.map { it.modelId to "${it.displayName} (${it.sizeMb} MB)" }
                .ifEmpty { listOf("builtin" to "Built-in Neural-Symbolic Brain") },
            onSelect = { id ->
                models.firstOrNull { it.modelId == id }?.let(onActivateModel)
            }
        )

        SettingSwitchCard(
            title = "Offline Mode",
            description = "Run conversations & phone controls using local installed models only",
            checked = settings.offlineOnlyMode,
            onCheckedChange = onSetOfflineOnly
        )

        SettingSwitchCard(
            title = "Online Mode (Optional Downloads)",
            description = "Allow fetching extra GGUF models or language data when connected",
            checked = settings.allowOnlineModels,
            onCheckedChange = onSetAllowOnlineModels
        )

        SettingSwitchCard(
            title = "Automatic Model Selection",
            description = "Recommend ideal model & quantization for ${resourceSnapshot.totalRamMb} MB RAM",
            checked = settings.autoModelSelection,
            onCheckedChange = onSetAutoModelSelection
        )

        SettingDropdownCard(
            title = "RAM Optimization",
            description = "Active profile: ${resourceSnapshot.activeEffectiveMode.label} (${resourceSnapshot.availableRamMb} MB free)",
            selectedLabel = settings.performanceMode.label,
            options = com.example.data.prefs.PerformanceMode.entries.map { it.id to it.label },
            onSelect = { id -> onSetPerformanceMode(com.example.data.prefs.PerformanceMode.fromId(id)) }
        )

        SettingDropdownCard(
            title = "Context Length",
            description = "Tokens kept in active conversation prompt window",
            selectedLabel = "${settings.contextLengthTokens} tokens",
            options = listOf("512" to "512 tokens (Low RAM)", "1024" to "1024 tokens", "2048" to "2048 tokens (Balanced)", "4096" to "4096 tokens", "8192" to "8192 tokens (Pro)"),
            onSelect = { onSetContextLength(it.toIntOrNull() ?: 2048) }
        )

        SettingDropdownCard(
            title = "Response Speed",
            description = "Balance between instant replies and deeper context lookup",
            selectedLabel = settings.responseSpeedMode,
            options = listOf("Fast" to "Fast (4 turns)", "Balanced" to "Balanced", "Detailed" to "Detailed (Max turns)"),
            onSelect = onSetResponseSpeedMode
        )

        SettingSwitchCard(
            title = "AI Memory",
            description = "Use $memoryCount saved facts inside offline conversations",
            checked = settings.memoryEnabled,
            onCheckedChange = onSetMemoryEnabled
        )

        NeonGradientButton(
            text = "Open Full AI Model Manager",
            icon = Icons.Filled.Memory,
            onClick = { onNavigate(AikoRoutes.MODELS) },
            modifier = Modifier.fillMaxWidth()
        )
    }
}

/**
 * 6. LANGUAGE SETTINGS SCREEN
 */
@Composable
fun LanguageSettingsScreen(
    settings: AikoSettings,
    languagePacks: List<LanguagePackEntity>,
    downloadingLangCode: String?,
    onSetSpeechRecLang: (String) -> Unit,
    onSetAiResponseLang: (String) -> Unit,
    onSetVoiceLang: (String) -> Unit,
    onSetAutoDetect: (Boolean) -> Unit,
    onInstallPack: (LanguagePackEntity) -> Unit,
    onRemovePack: (LanguagePackEntity) -> Unit,
    onOpenTtsInstaller: () -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    var pendingRemove by remember { mutableStateOf<LanguagePackEntity?>(null) }
    val allLangOptions = remember { LanguageCatalog.supportedLanguages.map { it.code to it.nativeName } }

    SettingsSubPageScaffold(title = "Language Settings", onBack = onBack) {
        SettingSwitchCard(
            title = "Automatic Language Detection",
            description = "Detects Nepali, English, Hindi, Japanese, Korean & 10 more automatically",
            checked = settings.autoDetectLanguage,
            onCheckedChange = onSetAutoDetect
        )

        SettingDropdownCard(
            title = "Speech Recognition Language",
            description = "Language listened for when you tap Speak",
            selectedLabel = LanguageCatalog.infoFor(settings.speechRecognitionLangCode).nativeName,
            options = allLangOptions,
            onSelect = onSetSpeechRecLang
        )

        SettingDropdownCard(
            title = "AI Response Language",
            description = "Preferred language AIKO replies in",
            selectedLabel = LanguageCatalog.infoFor(settings.selectedLanguageCode).nativeName,
            options = allLangOptions,
            onSelect = onSetAiResponseLang
        )

        SettingDropdownCard(
            title = "Female / Voice Language",
            description = "Default TTS synthesis language when auto-detect is OFF",
            selectedLabel = LanguageCatalog.infoFor(settings.voiceLanguageCode).nativeName,
            options = allLangOptions,
            onSelect = onSetVoiceLang
        )

        OutlinedButton(
            onClick = onOpenTtsInstaller,
            border = BorderStroke(1.dp, visual.secondaryAccent),
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Filled.Download, contentDescription = null, tint = visual.secondaryAccent)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Install Offline System Voice Data (Android TTS)", color = visual.secondaryAccent)
        }

        SettingSectionHeader("Offline Language Models (${languagePacks.size})")
        languagePacks.forEach { pack ->
            val isDownloading = downloadingLangCode == pack.code
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                borderColor = if (pack.isOfflineReady) ActiveEmerald else visual.cardBorder
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("${pack.nativeName} • ${pack.englishName}", style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                        Text(
                            text = "ASR: ${if (pack.speechRecognitionInstalled) "Ready" else "Pending"} • AI: ${if (pack.aiBrainInstalled) "Ready" else "Not Downloaded"} • Voice: ${if (pack.voiceSynthesisInstalled) "Ready" else "Needs TTS Data"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (pack.isOfflineReady) ActiveEmerald else visual.subtitleColor
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    if (!pack.isOfflineReady) {
                        Button(
                            onClick = { onInstallPack(pack) },
                            enabled = !isDownloading
                        ) {
                            Text(if (isDownloading) "..." else "Download")
                        }
                    } else if (pack.code != "en") {
                        IconButton(onClick = { pendingRemove = pack }) {
                            Icon(Icons.Filled.Delete, contentDescription = "Remove ${pack.englishName}", tint = DangerCrimson)
                        }
                    } else {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = ActiveEmerald.copy(alpha = 0.2f)
                        ) {
                            Text("Ready", color = ActiveEmerald, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        }
                    }
                }
            }
        }
    }

    pendingRemove?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text("Remove ${target.englishName} Pack?") },
            text = { Text("Clears cached offline voice files and marks ${target.englishName} as un-downloaded until reinstalled.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                    onClick = {
                        onRemovePack(target)
                        pendingRemove = null
                    }
                ) { Text("Remove") }
            },
            dismissButton = { TextButton(onClick = { pendingRemove = null }) { Text("Cancel") } }
        )
    }
}
