package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashlightOff
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.db.NoteEntity
import com.example.data.db.UserAccountEntity
import com.example.data.prefs.AikoSettings
import com.example.data.prefs.PerformanceMode
import com.example.domain.AccountSecurityManager
import com.example.domain.LanguageCatalog
import com.example.service.AikoRuntimeState
import com.example.service.OrbPhase
import com.example.ui.PendingCallPrompt
import com.example.ui.components.AikoBottomNavBar
import com.example.ui.components.AikoCosmicBackground
import com.example.ui.components.AikoSubScreenTopBar
import com.example.ui.components.AnimatedAikoOrb
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.components.VisibleMicStatusPill
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.GlassSurface
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.NeonViolet
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber

/**
 * Screen 5: Main Home Screen
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainHomeScreen(
    settings: AikoSettings,
    currentAccount: UserAccountEntity?,
    runtimeState: AikoRuntimeState,
    notes: List<NoteEntity>,
    flashlightOn: Boolean,
    hasMicPermission: Boolean,
    pendingCall: PendingCallPrompt?,
    onRequestMicPermission: () -> Unit,
    onAiOn: () -> Unit,
    onStopAi: () -> Unit,
    onPauseResume: () -> Unit,
    onTapToSpeak: () -> Unit,
    onInterruptSpeaking: () -> Unit,
    onToggleFlashlight: () -> Unit,
    onNavigate: (String) -> Unit,
    onQuickCommand: (String) -> Unit,
    onAddNote: (String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onConfirmCall: (Boolean) -> Unit,
    onDismissCall: () -> Unit
) {
    var showToolsSheet by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    val reduceMotion = settings.performanceMode == PerformanceMode.LITE || settings.batterySaverMode
    val isAdmin = currentAccount?.isAdmin == true && settings.loggedInPhone == AccountSecurityManager.ADMIN_PHONE
    val hasPro = isAdmin || (currentAccount?.isProLifetime == true)

    val greetingText = runtimeState.liveBubbleText.ifBlank {
        LanguageCatalog.infoFor(settings.selectedLanguageCode).sampleGreeting
    }

    AikoCosmicBackground(
        modifier = Modifier.fillMaxSize(),
        showCityHorizon = true
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // Top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(
                    onClick = { showMoreSheet = true },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_menu_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Menu,
                        contentDescription = stringResource(id = R.string.cd_drawer),
                        tint = TextPrimary
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = Color(0xFFFACC15),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "AIKO AI",
                            style = MaterialTheme.typography.titleLarge.copy(fontStyle = FontStyle.Italic),
                            color = TextPrimary
                        )
                    }
                    Text(
                        text = stringResource(id = R.string.tagline_always_with_you),
                        style = MaterialTheme.typography.labelSmall,
                        color = TextSecondary
                    )
                }

                if (isAdmin) {
                    IconButton(
                        onClick = { onNavigate("admin") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_admin_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AdminPanelSettings,
                            contentDescription = "Open Admin Panel",
                            tint = ActiveEmerald
                        )
                    }
                } else {
                    IconButton(
                        onClick = { onNavigate("settings") },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = stringResource(id = R.string.cd_settings),
                            tint = TextPrimary
                        )
                    }
                }
            }

            // Scrollable main hero
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Account Tier / Upgrade / Admin Badge
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = if (hasPro) Color(0xCC0D231C) else Color(0xCC24153B),
                    border = BorderStroke(1.dp, if (hasPro) ActiveEmerald else NeonMagenta),
                    modifier = Modifier
                        .clickable {
                            if (isAdmin) onNavigate("admin") else onNavigate("upgrade")
                        }
                        .testTag("home_tier_badge")
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.Star,
                            contentDescription = null,
                            tint = if (hasPro) ActiveEmerald else WarningAmber,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = when {
                                isAdmin -> "Admin Lifetime • Open Admin Panel"
                                hasPro -> "Pro Lifetime Active (${settings.loggedInPhone})"
                                else -> "Free Tier • Upgrade Pro (Rs. ${AccountSecurityManager.PRO_PRICE_NPR})"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = TextPrimary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Floating glass greeting/response bubble
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = GlassSurface,
                    border = BorderStroke(1.dp, GlassBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp)
                ) {
                    Text(
                        text = greetingText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = TextPrimary,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp)
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Animated 3D Orb + Avatar
                AnimatedAikoOrb(
                    orbPhase = runtimeState.orbPhase,
                    micLevel = runtimeState.micLevel,
                    size = 186.dp,
                    showAvatar = true,
                    reduceMotion = reduceMotion,
                    modifier = Modifier.clickable { onNavigate("voice") }
                )

                Spacer(modifier = Modifier.height(8.dp))

                VisibleMicStatusPill(
                    isActive = runtimeState.serviceRunning,
                    isPaused = runtimeState.isPaused,
                    isListening = runtimeState.isListening,
                    onClick = {
                        if (!runtimeState.serviceRunning) {
                            if (hasPro) {
                                if (hasMicPermission) onAiOn() else onRequestMicPermission()
                            } else {
                                onNavigate("upgrade")
                            }
                        } else {
                            onNavigate("service_status")
                        }
                    }
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Primary Mic Tap Button
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(NeonMagenta, NeonPurple, ElectricBlue)
                            )
                        )
                        .border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape)
                        .clickable {
                            if (!hasMicPermission) {
                                onRequestMicPermission()
                            } else if (runtimeState.isSpeaking) {
                                onInterruptSpeaking()
                            } else {
                                onTapToSpeak()
                            }
                        }
                        .testTag("home_mic_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (runtimeState.isSpeaking) Icons.Filled.Stop else Icons.Filled.Mic,
                        contentDescription = stringResource(id = R.string.cd_mic_button),
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (runtimeState.isSpeaking) "Tap to Interrupt Aiko"
                    else if (hasPro) "Tap to Speak or Say \"${settings.wakePhrase}\""
                    else "Tap to Speak (Free: Time, Flashlight & Open App)",
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Always-Active AI ON / Pause / STOP AI control row (or Upgrade CTA for Free)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 460.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (!hasPro) {
                        NeonGradientButton(
                            text = if (flashlightOn) "Flashlight OFF" else "Flashlight ON",
                            icon = if (flashlightOn) Icons.Filled.FlashlightOff else Icons.Filled.FlashlightOn,
                            onClick = onToggleFlashlight,
                            testTag = "free_flashlight_button",
                            colors = listOf(ElectricBlue, NeonViolet),
                            modifier = Modifier.weight(1f)
                        )
                        NeonGradientButton(
                            text = "Buy Pro Rs.980",
                            icon = Icons.Filled.Star,
                            onClick = { onNavigate("upgrade") },
                            testTag = "home_upgrade_button",
                            colors = listOf(NeonPurple, NeonMagenta),
                            modifier = Modifier.weight(1f)
                        )
                    } else if (!runtimeState.serviceRunning) {
                        NeonGradientButton(
                            text = "AI ON (Always Active)",
                            icon = Icons.Filled.PowerSettingsNew,
                            onClick = { if (hasMicPermission) onAiOn() else onRequestMicPermission() },
                            testTag = "ai_on_button",
                            colors = listOf(ActiveEmerald, ElectricBlue),
                            modifier = Modifier.weight(1f)
                        )
                    } else {
                        NeonGradientButton(
                            text = if (runtimeState.isPaused) "Resume" else "Pause",
                            icon = if (runtimeState.isPaused) Icons.Filled.PlayArrow else Icons.Filled.Pause,
                            onClick = onPauseResume,
                            testTag = "pause_resume_button",
                            colors = listOf(NeonViolet, NeonPurple),
                            modifier = Modifier.weight(1f)
                        )
                        NeonGradientButton(
                            text = "STOP AI",
                            icon = Icons.Filled.Stop,
                            onClick = onStopAi,
                            testTag = "stop_ai_button",
                            colors = listOf(DangerCrimson, Color(0xFFB91C1C)),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Quick Action Row: Chat | Tools | More
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HomeQuickTile(
                        title = "Chat",
                        icon = Icons.AutoMirrored.Filled.Chat,
                        accent = ElectricBlue,
                        tag = "tile_chat",
                        onClick = { onNavigate("chat") },
                        modifier = Modifier.weight(1f)
                    )
                    HomeQuickTile(
                        title = "Tools",
                        icon = Icons.Filled.Apps,
                        accent = NeonPurple,
                        tag = "tile_tools",
                        onClick = { showToolsSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                    HomeQuickTile(
                        title = "More",
                        icon = Icons.Filled.MoreHoriz,
                        accent = NeonMagenta,
                        tag = "tile_more",
                        onClick = { showMoreSheet = true },
                        modifier = Modifier.weight(1f)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 520.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onNavigate("screen_monitor") },
                        border = BorderStroke(1.dp, ElectricBlue.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_screen_monitor_button")
                    ) { Text("Screen & Activity", color = ElectricBlue, maxLines = 1) }

                    OutlinedButton(
                        onClick = { onNavigate("permissions") },
                        border = BorderStroke(1.dp, NeonPurple.copy(alpha = 0.65f)),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("home_permissions_button")
                    ) { Text("Permissions", color = TextPrimary, maxLines = 1) }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }

            AikoBottomNavBar(
                currentRoute = "home",
                isAiActive = runtimeState.serviceRunning && !runtimeState.isPaused,
                onNavigate = onNavigate,
                onOrbClick = { onNavigate("voice") }
            )
        }
    }

    // Tools & Notes Bottom Sheet
    if (showToolsSheet) {
        var newNote by remember { mutableStateOf("") }
        ModalBottomSheet(
            onDismissRequest = { showToolsSheet = false },
            containerColor = Color(0xFF131029)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Offline Phone Tools", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val toolChips = buildList {
                        add("What time is it?")
                        add(if (flashlightOn) "Batti / Flashlight off" else "Batti / Flashlight on")
                        add("Open YouTube")
                        add("Open WhatsApp")
                        if (hasPro) {
                            add("Data on")
                            add("Brightness high")
                            add("Brightness medium thik")
                            add("Brightness low")
                            add("Answer call")
                            add("Scroll down")
                            add("Like post")
                            add("Read screen")
                            add("25 times 4")
                            add("Set alarm for 7:00 am")
                            add("Open Wi-Fi")
                            add("Open Camera")
                            add("Read notifications")
                        }
                    }
                    toolChips.forEach { cmd ->
                        AssistChip(
                            onClick = {
                                onQuickCommand(cmd)
                                showToolsSheet = false
                            },
                            label = { Text(cmd) },
                            colors = AssistChipDefaults.assistChipColors(labelColor = ElectricBlue)
                        )
                    }
                }
                if (hasPro) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = newNote,
                            onValueChange = { newNote = it },
                            label = { Text("Quick offline note") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                if (newNote.isNotBlank()) {
                                    onAddNote(newNote)
                                    newNote = ""
                                }
                            }
                        ) { Text("Save") }
                    }
                    if (notes.isNotEmpty()) {
                        Text("Saved Notes (${notes.size})", style = MaterialTheme.typography.titleMedium, color = TextSecondary)
                        notes.take(4).forEach { note ->
                            GlassCard(modifier = Modifier.fillMaxWidth()) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(note.content, style = MaterialTheme.typography.bodyMedium, color = TextPrimary, modifier = Modifier.weight(1f))
                                    IconButton(onClick = { onDeleteNote(note.id) }) {
                                        Icon(Icons.Filled.Delete, contentDescription = "Delete note", tint = DangerCrimson)
                                    }
                                }
                            }
                        }
                    }
                } else {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "Free users can use Time/Date, Flashlight ON/OFF, and Open Apps. Buy Rs. 980 Pro to unlock Calls, Brightness, Data, Screen Monitor & Social controls.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Button(onClick = {
                            showToolsSheet = false
                            onNavigate("upgrade")
                        }) { Text("Upgrade to Pro (Rs. 980)") }
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    // More Menu Bottom Sheet
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = Color(0xFF131029)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("AIKO AI Modules", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                val items = buildList {
                    if (isAdmin) add("admin" to "Admin Panel (Approve & Manage Pro)")
                    add("screen_monitor" to "Screen & App Activity Monitor (Social & Calls)")
                    add("permissions" to "All Required Permissions")
                    add("upgrade" to "Pro Package (Rs. 980 • QR & Screenshot)")
                    add("voice" to "Voice Assistant Orb")
                    add("languages" to "Multilingual Packs (15 Languages)")
                    add("female_voice" to "Natural Female Voice Studio")
                    add("models" to "AI Model Manager & RAM Modes")
                    add("service_status" to "Background Service Status")
                    add("privacy" to "Privacy, Permissions & Memory")
                    add("logo" to "AIKO AI Logo & Assets")
                    add("about" to "About & Android 7–16 Compatibility")
                }
                items.forEach { (route, label) ->
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = GlassSurface,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                showMoreSheet = false
                                onNavigate(route)
                            }
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (pendingCall != null) {
        AlertDialog(
            onDismissRequest = onDismissCall,
            icon = { Icon(Icons.Filled.Call, contentDescription = null, tint = ActiveEmerald) },
            title = { Text("Confirm Phone Call") },
            text = { Text("AIKO AI requires your confirmation before calling ${pendingCall.displayTarget} (${pendingCall.phoneNumber}).") },
            confirmButton = {
                Button(
                    onClick = { onConfirmCall(true) },
                    colors = ButtonDefaults.buttonColors(containerColor = ActiveEmerald)
                ) { Text("Call Now") }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = { onConfirmCall(false) }) { Text("Open Dialer") }
                    TextButton(onClick = onDismissCall) { Text("Cancel") }
                }
            }
        )
    }
}

@Composable
private fun HomeQuickTile(
    title: String,
    icon: ImageVector,
    accent: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .testTag(tag),
        shape = RoundedCornerShape(18.dp),
        color = GlassSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(imageVector = icon, contentDescription = title, tint = accent, modifier = Modifier.size(24.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(text = title, style = MaterialTheme.typography.labelLarge, color = TextPrimary)
        }
    }
}

/**
 * Screen 6: Voice Assistant Screen
 */
@Composable
fun VoiceAssistantScreen(
    settings: AikoSettings,
    runtimeState: AikoRuntimeState,
    hasMicPermission: Boolean,
    onRequestMic: () -> Unit,
    onTapToSpeak: () -> Unit,
    onInterruptSpeaking: () -> Unit,
    onQuickVoiceQuery: (String) -> Unit,
    onStopAi: () -> Unit,
    onBack: () -> Unit
) {
    val reduceMotion = settings.performanceMode == PerformanceMode.LITE || settings.batterySaverMode
    val statusHeadline = when (runtimeState.orbPhase) {
        OrbPhase.ACTIVE_LISTENING -> "Listening..."
        OrbPhase.THINKING -> "Thinking Offline..."
        OrbPhase.SPEAKING -> "Aiko is Speaking"
        OrbPhase.PAUSED -> "Listening Paused"
        OrbPhase.IDLE_LISTENING -> "Say \"${settings.wakePhrase}\""
        OrbPhase.OFF -> "Assistant Ready"
    }

    AikoCosmicBackground(
        modifier = Modifier.fillMaxSize(),
        showCityHorizon = true
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            AikoSubScreenTopBar(
                title = "Voice Assistant",
                onBack = onBack,
                trailingAction = {
                    Text(
                        text = LanguageCatalog.badgeFor(settings.selectedLanguageCode),
                        style = MaterialTheme.typography.labelLarge,
                        color = ElectricBlue,
                        modifier = Modifier.padding(end = 12.dp)
                    )
                }
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .padding(horizontal = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceEvenly
            ) {
                Text(
                    text = statusHeadline,
                    style = MaterialTheme.typography.headlineMedium,
                    color = ElectricBlue,
                    fontWeight = FontWeight.Bold
                )

                AnimatedAikoOrb(
                    orbPhase = runtimeState.orbPhase,
                    micLevel = runtimeState.micLevel,
                    size = 240.dp,
                    showAvatar = true,
                    reduceMotion = reduceMotion
                )

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = runtimeState.lastTranscript.ifBlank { "Tap the mic or say \"${settings.wakePhrase}\"..." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary
                    )
                    if (runtimeState.liveBubbleText.isNotBlank()) {
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = runtimeState.liveBubbleText,
                            style = MaterialTheme.typography.bodyLarge,
                            color = TextPrimary
                        )
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        "What time is it?",
                        "Flashlight on",
                        "Flashlight off",
                        "Open YouTube",
                        "नमस्कार Aiko, कस्तो छ?",
                        "25 times 4"
                    ).forEach { prompt ->
                        AssistChip(
                            onClick = { onQuickVoiceQuery(prompt) },
                            label = { Text(prompt) }
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (runtimeState.isSpeaking) {
                        NeonGradientButton(
                            text = "Interrupt",
                            icon = Icons.Filled.Close,
                            onClick = onInterruptSpeaking,
                            colors = listOf(Color(0xFFF59E0B), DangerCrimson)
                        )
                    }
                    NeonGradientButton(
                        text = if (hasMicPermission) "Listen Now" else "Enable Mic",
                        icon = Icons.Filled.Mic,
                        onClick = { if (hasMicPermission) onTapToSpeak() else onRequestMic() },
                        testTag = "voice_listen_button"
                    )
                    if (runtimeState.serviceRunning) {
                        OutlinedButton(
                            onClick = onStopAi,
                            border = BorderStroke(1.dp, DangerCrimson)
                        ) {
                            Text("Stop AI", color = DangerCrimson)
                        }
                    }
                }
            }
        }
    }
}
