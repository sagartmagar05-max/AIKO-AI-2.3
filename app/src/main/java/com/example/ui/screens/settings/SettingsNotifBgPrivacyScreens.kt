package com.example.ui.screens.settings

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PowerSettingsNew
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.data.db.MemoryFactEntity
import com.example.data.prefs.AikoSettings
import com.example.service.AikoRuntimeState
import com.example.ui.AikoRoutes
import com.example.ui.PermissionStatusSnapshot
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalAikoVisualConfig
import com.example.ui.theme.WarningAmber

/**
 * 7. NOTIFICATION SETTINGS SCREEN
 */
@Composable
fun NotificationSettingsScreen(
    settings: AikoSettings,
    permissions: PermissionStatusSnapshot,
    onSetNotificationsEnabled: (Boolean) -> Unit,
    onSetNotifyMessages: (Boolean) -> Unit,
    onSetNotifyBackground: (Boolean) -> Unit,
    onSetNotifyService: (Boolean) -> Unit,
    onSetSound: (Boolean) -> Unit,
    onSetVibration: (Boolean) -> Unit,
    onSetPreview: (Boolean) -> Unit,
    onOpenSystemNotifications: () -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    SettingsSubPageScaffold(title = "Notification Settings", onBack = onBack) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = if (permissions.hasNotifications) ActiveEmerald else WarningAmber
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Notifications, contentDescription = null, tint = if (permissions.hasNotifications) ActiveEmerald else WarningAmber)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Android Notification Permission", style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                    Text(
                        if (permissions.hasNotifications) "Granted on Android" else "Notifications blocked in system settings",
                        style = MaterialTheme.typography.bodySmall,
                        color = visual.subtitleColor
                    )
                }
                OutlinedButton(onClick = onOpenSystemNotifications) {
                    Text("System")
                }
            }
        }

        SettingSwitchCard(
            title = "Enable Notifications",
            description = "Master switch for AIKO alerts and status notifications",
            checked = settings.notificationsEnabled,
            onCheckedChange = onSetNotificationsEnabled
        )
        SettingSwitchCard(
            title = "Message Notifications",
            description = "Alert when background responses or scheduled reminders finish",
            checked = settings.notifyMessages,
            onCheckedChange = onSetNotifyMessages
        )
        SettingSwitchCard(
            title = "AI Background Status",
            description = "Show live mic listening & speaking state in notification shade",
            checked = settings.notifyBackgroundStatus,
            onCheckedChange = onSetNotifyBackground
        )
        SettingSwitchCard(
            title = "Service Notifications",
            description = "Boot recovery prompt, incoming caller banner & action alerts",
            checked = settings.notifyServiceEvents,
            onCheckedChange = onSetNotifyService
        )
        SettingSwitchCard(
            title = "Notification Sound",
            description = "Play subtle chime for service alerts",
            checked = settings.notificationSound,
            onCheckedChange = onSetSound
        )
        SettingSwitchCard(
            title = "Vibration",
            description = "Gentle vibration when AI wakes or notifies",
            checked = settings.notificationVibration,
            onCheckedChange = onSetVibration
        )
        SettingSwitchCard(
            title = "Notification Preview",
            description = "Display message text inside notifications (disable for lock-screen privacy)",
            checked = settings.notificationPreview,
            onCheckedChange = onSetPreview
        )
    }
}

/**
 * 8. BACKGROUND SETTINGS SCREEN
 */
@Composable
fun BackgroundSettingsScreen(
    settings: AikoSettings,
    runtimeState: AikoRuntimeState,
    permissions: PermissionStatusSnapshot,
    onStartAi: () -> Unit,
    onStopAi: () -> Unit,
    onPauseResumeAi: () -> Unit,
    onSetAlwaysActive: (Boolean) -> Unit,
    onSetPersistentNotif: (Boolean) -> Unit,
    onOpenBatterySettings: () -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    SettingsSubPageScaffold(title = "Background Settings", onBack = onBack) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = if (runtimeState.serviceRunning) ActiveEmerald else visual.cardBorder
        ) {
            Text(
                text = when {
                    !runtimeState.serviceRunning -> "Background Service Status: STOPPED"
                    runtimeState.isPaused -> "Background Service Status: PAUSED"
                    else -> "Background Service Status: RUNNING (${runtimeState.orbPhase})"
                },
                style = MaterialTheme.typography.titleMedium,
                color = if (runtimeState.serviceRunning && !runtimeState.isPaused) ActiveEmerald else WarningAmber
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(runtimeState.statusDetail, style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                Button(
                    onClick = onStartAi,
                    enabled = !runtimeState.serviceRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = ActiveEmerald),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Start AI")
                }
                OutlinedButton(
                    onClick = onPauseResumeAi,
                    enabled = runtimeState.serviceRunning,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (runtimeState.isPaused) "Resume AI" else "Pause AI")
                }
                Button(
                    onClick = onStopAi,
                    enabled = runtimeState.serviceRunning,
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Filled.Stop, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Stop AI")
                }
            }
        }

        SettingSwitchCard(
            title = "Always Active Mode",
            description = "Continue listening across other Android apps until Stop AI is pressed",
            checked = settings.alwaysActiveBackground,
            onCheckedChange = onSetAlwaysActive
        )

        SettingSwitchCard(
            title = "Persistent Notification",
            description = "Android-required foreground notification showing active AI controls",
            checked = settings.persistentNotificationEnabled,
            onCheckedChange = onSetPersistentNotif
        )

        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            borderColor = if (permissions.isIgnoringBatteryOptimizations) ActiveEmerald else WarningAmber
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.BatteryChargingFull, contentDescription = null, tint = ElectricBlue)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Battery Optimization Guidance", style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                    Text(
                        if (permissions.isIgnoringBatteryOptimizations) {
                            "Unrestricted • Battery optimization already disabled for AIKO AI."
                        } else {
                            "Set AIKO AI to \"Unrestricted\" in Battery Settings so Xiaomi/Samsung/Vivo OEM managers don't kill background voice listening."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = visual.subtitleColor
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(onClick = onOpenBatterySettings, modifier = Modifier.fillMaxWidth()) {
                Text("Open Battery Optimization Settings")
            }
        }

        SettingsCategoryRow(
            icon = Icons.Filled.PowerSettingsNew,
            iconTint = ActiveEmerald,
            title = "Detailed Background Service Diagnostics",
            subtitle = "Inspect wake state, notification channel & OEM tips",
            trailingValue = "Open",
            onClick = { onNavigate(AikoRoutes.SERVICE_STATUS) }
        )
    }
}

/**
 * 9. PRIVACY AND SECURITY SCREEN
 */
@Composable
fun PrivacySecuritySettingsScreen(
    settings: AikoSettings,
    permissions: PermissionStatusSnapshot,
    memoryFacts: List<MemoryFactEntity>,
    onToggleSaveHistory: (Boolean) -> Unit,
    onToggleMemory: (Boolean) -> Unit,
    onAddMemoryFact: (String, String) -> Unit,
    onToggleMemoryFact: (Long, Boolean) -> Unit,
    onDeleteMemoryFact: (Long) -> Unit,
    onClearAllHistory: () -> Unit,
    onDeleteAllMemory: () -> Unit,
    onToggleAppLock: (Boolean) -> Unit,
    onSetAppLockPin: (String, String) -> Unit,
    onTogglePrivacyMode: (Boolean) -> Unit,
    onExportUserDataJson: () -> Unit,
    onRequestMic: () -> Unit,
    onRequestCamera: () -> Unit,
    onOpenSettingsAction: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    var factLabel by remember { mutableStateOf("") }
    var factValue by remember { mutableStateOf("") }
    var showClearChatConfirm by remember { mutableStateOf(false) }
    var showClearMemoryConfirm by remember { mutableStateOf(false) }
    var showAppLockDialog by remember { mutableStateOf(false) }

    SettingsSubPageScaffold(title = "Privacy & Security", onBack = onBack) {
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ActiveEmerald) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = ActiveEmerald)
                Spacer(modifier = Modifier.width(8.dp))
                Text("No Hidden Recording Guarantee", style = MaterialTheme.typography.titleMedium, color = ActiveEmerald)
            }
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "• Explicit Microphone permission required before any listening.\n• Persistent foreground notification & glowing orb are always visible when active.\n• All chats, notes, memory, and settings live locally on this device.",
                style = MaterialTheme.typography.bodySmall,
                color = visual.subtitleColor
            )
        }

        // Permissions Section
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Device Permissions", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
            Spacer(modifier = Modifier.height(8.dp))
            PrivacyPermRow(Icons.Filled.Mic, "Microphone Permission", permissions.hasMicrophone) { onRequestMic() }
            PrivacyPermRow(Icons.Filled.CameraAlt, "Camera / Flashlight Control", permissions.hasCamera) { onRequestCamera() }
            PrivacyPermRow(Icons.Filled.PhotoLibrary, "Photo & File Picker (Zero Storage Perm)", true) {
                onNavigate(AikoRoutes.PERMISSIONS)
            }
            PrivacyPermRow(Icons.Filled.Notifications, "Notification Permission", permissions.hasNotifications) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    onOpenSettingsAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                } else {
                    onOpenSettingsAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                }
            }
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(onClick = { onNavigate(AikoRoutes.PERMISSIONS) }, modifier = Modifier.fillMaxWidth()) {
                Text("Open Full Permissions Center")
            }
        }

        // App Lock & Privacy Mode
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Icon(Icons.Filled.Lock, contentDescription = null, tint = visual.secondaryAccent)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("App Lock (4-Digit PIN)", style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                    Text(
                        if (settings.appLockEnabled && settings.appLockConfigured) "Enabled • PIN protects app reopen" else "Off • Tap switch or Configure PIN",
                        style = MaterialTheme.typography.bodySmall,
                        color = visual.subtitleColor
                    )
                }
                Switch(
                    checked = settings.appLockEnabled && settings.appLockConfigured,
                    onCheckedChange = { enable ->
                        if (enable && !settings.appLockConfigured) {
                            showAppLockDialog = true
                        } else {
                            onToggleAppLock(enable)
                        }
                    }
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedButton(onClick = { showAppLockDialog = true }, modifier = Modifier.fillMaxWidth()) {
                Text(if (settings.appLockConfigured) "Change App Lock PIN" else "Set 4-Digit App Lock PIN")
            }
        }

        SettingSwitchCard(
            title = "Privacy Mode",
            description = "Pauses saving new chat history & disables background screen activity logging",
            checked = settings.privacyModeEnabled,
            onCheckedChange = onTogglePrivacyMode,
            icon = Icons.Filled.Security,
            iconTint = WarningAmber
        )

        SettingSwitchCard(
            title = "Chat History Control (Local Storage)",
            description = "Save conversations inside private on-device SQLite database",
            checked = settings.saveHistoryLocally,
            onCheckedChange = onToggleSaveHistory
        )

        SettingSwitchCard(
            title = "Remember Local Memory Facts",
            description = "Allow AIKO to keep user-saved personal facts locally",
            checked = settings.memoryEnabled,
            onCheckedChange = onToggleMemory
        )

        // Interactive Local Memory Editor
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Manage Local Memory (${memoryFacts.size})", style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
            Spacer(modifier = Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = factLabel, onValueChange = { factLabel = it }, label = { Text("Label") }, singleLine = true, modifier = Modifier.weight(0.42f))
                OutlinedTextField(value = factValue, onValueChange = { factValue = it }, label = { Text("Fact") }, singleLine = true, modifier = Modifier.weight(0.58f))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    onAddMemoryFact(factLabel, factValue)
                    factLabel = ""
                    factValue = ""
                },
                modifier = Modifier.fillMaxWidth()
            ) { Text("Save Fact Locally") }

            memoryFacts.forEach { fact ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp)
                ) {
                    Switch(checked = fact.isEnabled, onCheckedChange = { onToggleMemoryFact(fact.id, it) })
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(fact.keyLabel, style = MaterialTheme.typography.labelLarge, color = ElectricBlue)
                        Text(fact.factValue, style = MaterialTheme.typography.bodySmall, color = visual.titleColor)
                    }
                    IconButton(onClick = { onDeleteMemoryFact(fact.id) }) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete fact", tint = DangerCrimson)
                    }
                }
            }
        }

        // Data Export & Destructive Actions
        NeonGradientButton(
            text = "Data Export (Share Local JSON)",
            icon = Icons.Filled.Download,
            onClick = onExportUserDataJson,
            modifier = Modifier.fillMaxWidth()
        )

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = { showClearChatConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                modifier = Modifier.weight(1f)
            ) {
                Text("Clear Chat History")
            }
            Button(
                onClick = { showClearMemoryConfirm = true },
                colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                modifier = Modifier.weight(1f)
            ) {
                Text("Delete Memory")
            }
        }
    }

    if (showClearChatConfirm) {
        AlertDialog(
            onDismissRequest = { showClearChatConfirm = false },
            title = { Text("Clear All Chat History?") },
            text = { Text("Deletes all saved local conversations and notification snippets from this phone.") },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson), onClick = {
                    onClearAllHistory()
                    showClearChatConfirm = false
                }) { Text("Clear") }
            },
            dismissButton = { TextButton(onClick = { showClearChatConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showClearMemoryConfirm) {
        AlertDialog(
            onDismissRequest = { showClearMemoryConfirm = false },
            title = { Text("Delete All Local Memory?") },
            text = { Text("Removes every personal fact you taught AIKO AI.") },
            confirmButton = {
                Button(colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson), onClick = {
                    onDeleteAllMemory()
                    showClearMemoryConfirm = false
                }) { Text("Delete All") }
            },
            dismissButton = { TextButton(onClick = { showClearMemoryConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showAppLockDialog) {
        var pin1 by remember { mutableStateOf("") }
        var pin2 by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAppLockDialog = false },
            title = { Text("Set 4-Digit App Lock PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pin1,
                        onValueChange = { pin1 = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("4-Digit PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = pin2,
                        onValueChange = { pin2 = it.filter { c -> c.isDigit() }.take(4) },
                        label = { Text("Confirm PIN") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    onSetAppLockPin(pin1, pin2)
                    showAppLockDialog = false
                }) { Text("Enable Lock") }
            },
            dismissButton = { TextButton(onClick = { showAppLockDialog = false }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun PrivacyPermRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    granted: Boolean,
    onAction: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = if (granted) ActiveEmerald else WarningAmber)
        Spacer(modifier = Modifier.width(8.dp))
        Text(label, style = MaterialTheme.typography.bodyMedium, color = visual.titleColor, modifier = Modifier.weight(1f))
        OutlinedButton(onClick = onAction) {
            Text(if (granted) "Granted" else "Allow", color = if (granted) ActiveEmerald else WarningAmber)
        }
    }
}
