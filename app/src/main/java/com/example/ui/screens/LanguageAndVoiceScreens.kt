package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RadioButtonChecked
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.LanguagePackEntity
import com.example.data.prefs.AikoSettings
import com.example.domain.LanguageCatalog
import com.example.ui.components.AikoCosmicBackground
import com.example.ui.components.AikoSubScreenTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import com.example.voice.FemaleVoiceProfile

/**
 * Screen 9: Language Screen (13+ multilingual packs & honest 3-part offline-ready verification)
 */
@Composable
fun LanguageScreen(
    settings: AikoSettings,
    languagePacks: List<LanguagePackEntity>,
    downloadingLangCode: String?,
    onSelectLanguage: (String) -> Unit,
    onToggleAutoDetect: (Boolean) -> Unit,
    onInstallPack: (LanguagePackEntity) -> Unit,
    onOpenSystemTtsInstaller: () -> Unit,
    onBack: () -> Unit
) {
    var query by remember { mutableStateOf("") }
    val filtered = remember(languagePacks, query) {
        if (query.isBlank()) languagePacks
        else languagePacks.filter {
            it.nativeName.contains(query, ignoreCase = true) ||
                it.englishName.contains(query, ignoreCase = true) ||
                it.code.contains(query, ignoreCase = true)
        }
    }

    AikoCosmicBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AikoSubScreenTopBar(title = "Languages", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it },
                    placeholder = { Text("Search Nepali, English, Hindi, Japanese...", color = TextMuted) },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = ElectricBlue) },
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricBlue,
                        unfocusedBorderColor = GlassBorder,
                        focusedTextColor = TextPrimary,
                        unfocusedTextColor = TextPrimary
                    ),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Automatic Language Detection", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Detects spoken/typed script & replies in your language", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(
                            checked = settings.autoDetectLanguage,
                            onCheckedChange = onToggleAutoDetect
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(filtered, key = { it.code }) { pack ->
                    val isSelected = pack.code == settings.selectedLanguageCode
                    val badge = LanguageCatalog.badgeFor(pack.code)
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) Color(0xCC211B48) else GlassSurface,
                        border = BorderStroke(1.dp, if (isSelected) ElectricBlue else GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectLanguage(pack.code) }
                            .testTag("lang_item_${pack.code}")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .clip(CircleShape)
                                    .background(NeonViolet.copy(alpha = 0.28f))
                                    .border(1.dp, ElectricBlue.copy(alpha = 0.5f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(badge, style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pack.nativeName, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Spacer(modifier = Modifier.height(3.dp))
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                    ComponentChip("ASR", pack.speechRecognitionInstalled)
                                    ComponentChip("AI", pack.aiBrainInstalled)
                                    ComponentChip("TTS", pack.voiceSynthesisInstalled)
                                    if (pack.isOfflineReady) {
                                        Text("OFFLINE READY", style = MaterialTheme.typography.labelSmall, color = ActiveEmerald)
                                    }
                                }
                            }
                            if (downloadingLangCode == pack.code) {
                                CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.dp, color = ElectricBlue)
                            } else if (!pack.isOfflineReady) {
                                IconButton(onClick = { onInstallPack(pack) }) {
                                    Icon(Icons.Filled.Download, contentDescription = "Verify/Install ${pack.englishName}", tint = ElectricBlue)
                                }
                            } else {
                                Icon(Icons.Filled.CheckCircle, contentDescription = "Offline ready", tint = ActiveEmerald)
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.RadioButtonChecked else Icons.Filled.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) ElectricBlue else TextMuted
                            )
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                NeonGradientButton(
                    text = "Install Offline Voice Data (Android TTS)",
                    icon = Icons.Filled.Download,
                    onClick = onOpenSystemTtsInstaller,
                    testTag = "install_tts_data_button",
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ComponentChip(label: String, ready: Boolean) {
    val color = if (ready) ActiveEmerald else WarningAmber
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = color.copy(alpha = 0.16f),
        border = BorderStroke(0.8.dp, color.copy(alpha = 0.55f))
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = color,
            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
        )
    }
}

/**
 * Screen 10: Female Voice Screen (Natural female voices, pitch, speed, pauses, preview, interrupt)
 */
@Composable
fun FemaleVoiceScreen(
    settings: AikoSettings,
    curatedVoices: List<FemaleVoiceProfile>,
    systemVoices: List<FemaleVoiceProfile>,
    isSpeaking: Boolean,
    onSelectVoice: (FemaleVoiceProfile) -> Unit,
    onPreviewVoice: (FemaleVoiceProfile) -> Unit,
    onStopSpeaking: () -> Unit,
    onPitchChange: (Float) -> Unit,
    onSpeedChange: (Float) -> Unit,
    onNaturalPausesChange: (Boolean) -> Unit,
    onAutoSpeakChange: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    val allVoices = remember(curatedVoices, systemVoices) { curatedVoices + systemVoices }

    AikoCosmicBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState())
        ) {
            AikoSubScreenTopBar(title = "Natural Female Voice", onBack = onBack)

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 600.dp)
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Voice Tuning & Cadence", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = "Voice Pitch: ${String.format(java.util.Locale.US, "%.2fx", settings.voicePitch)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Slider(
                        value = settings.voicePitch,
                        onValueChange = onPitchChange,
                        valueRange = 0.7f..1.45f,
                        colors = SliderDefaults.colors(thumbColor = ElectricBlue, activeTrackColor = NeonPurple)
                    )

                    Text(
                        text = "Speech Speed: ${String.format(java.util.Locale.US, "%.2fx", settings.speechSpeed)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary
                    )
                    Slider(
                        value = settings.speechSpeed,
                        onValueChange = onSpeedChange,
                        valueRange = 0.6f..1.6f,
                        colors = SliderDefaults.colors(thumbColor = NeonPurple, activeTrackColor = ElectricBlue)
                    )

                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Natural Sentence Pauses", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Adds subtle breathing cadence between clauses", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(checked = settings.naturalPausesEnabled, onCheckedChange = onNaturalPausesChange)
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Auto-Speak AI Replies", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                            Text("Allow interruption anytime while Aiko speaks", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                        Switch(checked = settings.autoSpeakReplies, onCheckedChange = onAutoSpeakChange)
                    }

                    if (isSpeaking) {
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedButton(
                            onClick = onStopSpeaking,
                            border = BorderStroke(1.dp, DangerCrimson),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, tint = DangerCrimson)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Interrupt Speech Now", color = DangerCrimson)
                        }
                    }
                }

                Text("Female Voice Profiles (Offline & Piper-Compatible)", style = MaterialTheme.typography.titleMedium, color = TextPrimary)

                allVoices.forEach { profile ->
                    val selected = settings.selectedVoiceId == profile.id
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = if (selected) Color(0xCC221A4A) else GlassSurface,
                        border = BorderStroke(1.dp, if (selected) NeonPurple else GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onSelectVoice(profile) }
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Filled.RecordVoiceOver, contentDescription = null, tint = if (selected) ElectricBlue else NeonPurple)
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(profile.displayName, style = MaterialTheme.typography.titleMedium, color = TextPrimary, fontWeight = FontWeight.SemiBold)
                                Text("${profile.localeTag} • ${profile.description}", style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                            }
                            IconButton(onClick = { onPreviewVoice(profile) }) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = "Preview voice", tint = ElectricBlue)
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}
