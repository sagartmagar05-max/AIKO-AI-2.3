package com.example.ui.screens

import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.BrightnessHigh
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.PhoneInTalk
import androidx.compose.material.icons.filled.QueryStats
import androidx.compose.material.icons.filled.ScreenSearchDesktop
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SwapVert
import androidx.compose.material.icons.filled.ThumbUp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.db.AppActivityLogEntity
import com.example.data.prefs.AikoSettings
import com.example.service.ScreenMonitorSnapshot
import com.example.ui.PermissionStatusSnapshot
import com.example.ui.components.AikoCosmicBackground
import com.example.ui.components.AikoSubScreenTopBar
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class PermissionEntryUi(
    val title: String,
    val purpose: String,
    val granted: Boolean,
    val icon: ImageVector,
    val actionLabel: String,
    val testTag: String,
    val onGrant: () -> Unit
)

/**
 * Full Permissions Center showing every permission required for Voice, Calls, Brightness, Accessibility & Activity Monitoring
 */
@Composable
fun PermissionsCenterScreen(
    permissions: PermissionStatusSnapshot,
    onRequestRuntimePermissions: () -> Unit,
    onOpenSettingsAction: (String) -> Unit,
    onRefreshStatus: () -> Unit,
    onBack: () -> Unit
) {
    val entries = listOf(
        PermissionEntryUi(
            title = "Microphone (Voice & Wake Word)",
            purpose = "Needed to hear 'Hey Aiko' and your voice commands.",
            granted = permissions.hasMicrophone,
            icon = Icons.Filled.Mic,
            actionLabel = "Allow",
            testTag = "perm_mic_btn",
            onGrant = onRequestRuntimePermissions
        ),
        PermissionEntryUi(
            title = "Contacts (Call by Name & Caller ID)",
            purpose = "Speak a contact's name to call them, and announce the saved name when someone rings.",
            granted = permissions.hasContacts,
            icon = Icons.Filled.Contacts,
            actionLabel = "Allow",
            testTag = "perm_contacts_btn",
            onGrant = onRequestRuntimePermissions
        ),
        PermissionEntryUi(
            title = "Phone State, Call Log & Answer Calls",
            purpose = "Read incoming caller number, announce who is calling, and answer/end calls by voice.",
            granted = permissions.hasPhoneState && permissions.hasCallLog && permissions.hasCallPhone &&
                (Build.VERSION.SDK_INT < Build.VERSION_CODES.O || permissions.hasAnswerCalls),
            icon = Icons.Filled.PhoneInTalk,
            actionLabel = "Allow",
            testTag = "perm_phone_btn",
            onGrant = onRequestRuntimePermissions
        ),
        PermissionEntryUi(
            title = "Notifications",
            purpose = "Show Always-Active background voice controls & service status.",
            granted = permissions.hasNotifications,
            icon = Icons.Filled.Notifications,
            actionLabel = "Allow",
            testTag = "perm_notif_btn",
            onGrant = onRequestRuntimePermissions
        ),
        PermissionEntryUi(
            title = "Modify System Settings (Brightness)",
            purpose = "Set screen brightness High (Badhaune), Low (Kam), or Balanced (Thik) directly.",
            granted = permissions.canWriteSettings,
            icon = Icons.Filled.BrightnessHigh,
            actionLabel = "Open",
            testTag = "perm_write_settings_btn",
            onGrant = { onOpenSettingsAction(Settings.ACTION_MANAGE_WRITE_SETTINGS) }
        ),
        PermissionEntryUi(
            title = "AIKO Accessibility Assistant",
            purpose = "Read screen content, track local mobile activity, and scroll/like/comment/reply in WhatsApp, TikTok, Messenger & Facebook.",
            granted = permissions.hasAccessibility,
            icon = Icons.Filled.AccessibilityNew,
            actionLabel = "Enable",
            testTag = "perm_accessibility_btn",
            onGrant = { onOpenSettingsAction(Settings.ACTION_ACCESSIBILITY_SETTINGS) }
        ),
        PermissionEntryUi(
            title = "Notification Access",
            purpose = "Read incoming notifications and VoIP call alerts only when enabled.",
            granted = permissions.hasNotificationListener,
            icon = Icons.Filled.Notifications,
            actionLabel = "Enable",
            testTag = "perm_notif_listener_btn",
            onGrant = { onOpenSettingsAction(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS) }
        ),
        PermissionEntryUi(
            title = "App Usage Access (Activity History)",
            purpose = "Lets AIKO summarize which apps were opened and how long they ran.",
            granted = permissions.hasUsageAccess,
            icon = Icons.Filled.QueryStats,
            actionLabel = "Allow",
            testTag = "perm_usage_btn",
            onGrant = { onOpenSettingsAction(Settings.ACTION_USAGE_ACCESS_SETTINGS) }
        ),
        PermissionEntryUi(
            title = "Unrestricted Battery",
            purpose = "Prevents Android OEMs from killing Always-Active voice & caller announcements.",
            granted = permissions.isIgnoringBatteryOptimizations,
            icon = Icons.Filled.BatteryChargingFull,
            actionLabel = "Allow",
            testTag = "perm_battery_btn",
            onGrant = { onOpenSettingsAction(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) }
        )
    )

    val grantedCount = entries.count { it.granted }

    AikoCosmicBackground(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AikoSubScreenTopBar(title = "All Required Permissions", onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = if (grantedCount == entries.size) ActiveEmerald else ElectricBlue
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$grantedCount of ${entries.size} Permissions Active",
                                style = MaterialTheme.typography.titleLarge,
                                color = TextPrimary
                            )
                            Text(
                                text = "Grant the permissions below so AIKO AI can control calls, brightness, social apps, and monitor your screen safely.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                        OutlinedButton(onClick = onRefreshStatus) {
                            Text("Refresh")
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    NeonGradientButton(
                        text = "Allow All Standard Permissions",
                        icon = Icons.Filled.CheckCircle,
                        onClick = onRequestRuntimePermissions,
                        testTag = "perm_grant_all_runtime",
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                entries.forEach { entry ->
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (entry.granted) ActiveEmerald.copy(alpha = 0.7f) else WarningAmber.copy(alpha = 0.65f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = entry.icon,
                                contentDescription = null,
                                tint = if (entry.granted) ActiveEmerald else ElectricBlue,
                                modifier = Modifier.size(26.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(entry.title, style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text(entry.purpose, style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            if (entry.granted) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = ActiveEmerald.copy(alpha = 0.16f)
                                ) {
                                    Text(
                                        text = "Granted",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = ActiveEmerald,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                }
                            } else {
                                Button(
                                    onClick = entry.onGrant,
                                    colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                    modifier = Modifier.testTag(entry.testTag)
                                ) {
                                    Text(entry.actionLabel)
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
            }
        }
    }
}

/**
 * Live Mobile Screen Monitor, Social Assistant (WhatsApp/TikTok/Messenger/Facebook) & App Activity History
 */
@Composable
fun ScreenMonitorScreen(
    settings: AikoSettings,
    hasPro: Boolean,
    permissions: PermissionStatusSnapshot,
    screenSnapshot: ScreenMonitorSnapshot,
    activityLogs: List<AppActivityLogEntity>,
    onToggleScreenMonitor: (Boolean) -> Unit,
    onToggleAnnounceCaller: (Boolean) -> Unit,
    onToggleFlashlight: () -> Unit,
    onSetBrightness: (String) -> Unit,
    onOpenMobileData: () -> Unit,
    onReadScreenAloud: () -> Unit,
    onQuickCommand: (String) -> Unit,
    onClearActivityLogs: () -> Unit,
    onOpenPermissions: () -> Unit,
    onOpenUpgrade: () -> Unit,
    onBack: () -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var socialReplyDraft by remember { mutableStateOf("") }
    val sdf = remember { SimpleDateFormat("MMM d, hh:mm:ss a", Locale.getDefault()) }

    val filteredLogs = remember(activityLogs, searchQuery) {
        if (searchQuery.isBlank()) activityLogs
        else activityLogs.filter {
            it.appLabel.contains(searchQuery, true) ||
                it.screenTitle.contains(searchQuery, true) ||
                it.summaryText.contains(searchQuery, true)
        }
    }

    AikoCosmicBackground(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AikoSubScreenTopBar(
                title = "Screen & Activity Monitor",
                onBack = onBack,
                trailingAction = {
                    IconButton(onClick = onClearActivityLogs, modifier = Modifier.testTag("clear_activity_logs_btn")) {
                        Icon(Icons.Filled.Delete, contentDescription = "Clear activity log", tint = DangerCrimson)
                    }
                }
            )

            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 640.dp)
                    .align(Alignment.CenterHorizontally)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    if (!permissions.hasAccessibility) {
                        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = WarningAmber) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Filled.Warning, contentDescription = null, tint = WarningAmber)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Enable AIKO Accessibility Assistant to see all open screens, app activity, and control WhatsApp/TikTok/Messenger/Facebook.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Button(
                                onClick = onOpenPermissions,
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple),
                                modifier = Modifier.testTag("monitor_open_permissions_btn")
                            ) {
                                Text("Open Permissions Center")
                            }
                        }
                    }
                }

                // Quick Phone Controls Card (Data, Light/Batti, Brightness High / Low / Balanced)
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Text("Quick Phone & Display Controls", style = MaterialTheme.typography.titleMedium, color = ElectricBlue)
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(
                                onClick = onToggleFlashlight,
                                leadingIcon = { Icon(Icons.Filled.FlashlightOn, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Batti / Light") },
                                colors = AssistChipDefaults.assistChipColors(labelColor = ActiveEmerald)
                            )
                            AssistChip(
                                onClick = onOpenMobileData,
                                leadingIcon = { Icon(Icons.Filled.SwapVert, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Data ON/OFF") },
                                colors = AssistChipDefaults.assistChipColors(labelColor = ElectricBlue)
                            )
                            AssistChip(
                                onClick = { onSetBrightness("brightness high") },
                                leadingIcon = { Icon(Icons.Filled.BrightnessHigh, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                label = { Text("Brightness High") }
                            )
                            AssistChip(
                                onClick = { onSetBrightness("brightness medium thik") },
                                label = { Text("Brightness Thik") }
                            )
                            AssistChip(
                                onClick = { onSetBrightness("brightness low") },
                                label = { Text("Brightness Low") }
                            )
                        }
                    }
                }

                // Toggles Card
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Live Screen & App Tracker", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Records opened apps & screen actions locally (passwords masked).", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Switch(checked = settings.screenMonitorEnabled, onCheckedChange = onToggleScreenMonitor)
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Announce Incoming Caller", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                Text("Speaks caller's Contact Name or Phone Number when ringing.", style = MaterialTheme.typography.bodySmall, color = TextSecondary)
                            }
                            Switch(checked = settings.announceIncomingCaller, onCheckedChange = onToggleAnnounceCaller)
                        }
                    }
                }

                // Live Foreground Screen & Social Assistant
                item {
                    GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = ElectricBlue) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.ScreenSearchDesktop, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Current Active App: ${screenSnapshot.currentAppLabel}", style = MaterialTheme.typography.titleMedium, color = TextPrimary)
                                if (screenSnapshot.currentPackage.isNotBlank()) {
                                    Text(screenSnapshot.currentPackage, style = MaterialTheme.typography.labelSmall, color = TextMuted)
                                }
                            }
                            OutlinedButton(onClick = onReadScreenAloud) {
                                Text("Read")
                            }
                        }
                        if (screenSnapshot.visibleTexts.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = screenSnapshot.visibleTexts.take(4).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))
                        Text("Social & Screen Actions (WhatsApp, TikTok, Messenger, Facebook)", style = MaterialTheme.typography.labelMedium, color = NeonMagenta)
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            AssistChip(onClick = { onQuickCommand("Open WhatsApp") }, label = { Text("WhatsApp") })
                            AssistChip(onClick = { onQuickCommand("Open TikTok") }, label = { Text("TikTok") })
                            AssistChip(onClick = { onQuickCommand("Open Messenger") }, label = { Text("Messenger") })
                            AssistChip(onClick = { onQuickCommand("Open Facebook") }, label = { Text("Facebook") })
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedButton(
                                onClick = { if (hasPro) onQuickCommand("scroll down") else onOpenUpgrade() },
                                modifier = Modifier.weight(1f)
                            ) { Text("Scroll / Short") }
                            OutlinedButton(
                                onClick = { if (hasPro) onQuickCommand("like post") else onOpenUpgrade() },
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.ThumbUp, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Like")
                            }
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = socialReplyDraft,
                                onValueChange = { socialReplyDraft = it },
                                label = { Text("Comment / Reply text") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (!hasPro) {
                                        onOpenUpgrade()
                                    } else if (socialReplyDraft.isNotBlank()) {
                                        onQuickCommand("reply ${socialReplyDraft.trim()}")
                                        socialReplyDraft = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = NeonPurple)
                            ) { Text("Send") }
                        }
                    }
                }

                // Activity History Search Header
                item {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        label = { Text("Search mobile activity (app, call, screen)...") },
                        leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = ElectricBlue) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                if (filteredLogs.isEmpty()) {
                    item {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "No mobile activity logs recorded yet. Once Accessibility Assistant or Incoming Call Announcer runs, every opened app, tap, and call will appear here.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(filteredLogs, key = { it.id }) { log ->
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${log.appLabel} • ${log.actionType}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = when (log.actionType) {
                                        "CALL" -> ActiveEmerald
                                        "SOCIAL" -> NeonMagenta
                                        else -> ElectricBlue
                                    }
                                )
                                Text(
                                    text = sdf.format(Date(log.timestamp)),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = TextMuted
                                )
                            }
                            if (log.screenTitle.isNotBlank() && log.screenTitle != log.appLabel) {
                                Text(log.screenTitle, style = MaterialTheme.typography.bodySmall, color = TextPrimary)
                            }
                            Text(log.summaryText, style = MaterialTheme.typography.bodyMedium, color = TextSecondary)
                        }
                    }
                }

                item { Spacer(modifier = Modifier.height(14.dp)) }
            }
        }
    }
}
