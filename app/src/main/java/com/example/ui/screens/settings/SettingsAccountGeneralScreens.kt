package com.example.ui.screens.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.example.data.db.UserAccountEntity
import com.example.data.prefs.AccentColorOption
import com.example.data.prefs.AikoSettings
import com.example.data.prefs.AppThemeMode
import com.example.domain.AccountSecurityManager
import com.example.domain.LanguageCatalog
import com.example.ui.AikoRoutes
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.LocalAikoVisualConfig
import com.example.ui.theme.WarningAmber
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 1. ACCOUNT SETTINGS SCREEN
 */
@Composable
fun AccountSettingsScreen(
    settings: AikoSettings,
    account: UserAccountEntity?,
    onSaveProfile: (displayName: String, email: String, bio: String) -> Unit,
    onChangeUserPassword: (current: String, newPass: String, confirmPass: String) -> Unit,
    onChangeAdminPin: (current: String, newPin: String, confirmPin: String) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    val isAdmin = account?.isAdmin == true && settings.loggedInPhone == AccountSecurityManager.ADMIN_PHONE
    var nameInput by remember(account?.displayName) { mutableStateOf(account?.displayName ?: "") }
    var emailInput by remember(account?.email) { mutableStateOf(account?.email ?: "") }
    var bioInput by remember(account?.bio) { mutableStateOf(account?.bio ?: "") }

    var showPasswordDialog by remember { mutableStateOf(false) }
    var showLogoutConfirm by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    SettingsSubPageScaffold(title = "Account Settings", onBack = onBack) {
        // Profile Overview
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = if (account?.isProLifetime == true || isAdmin) ActiveEmerald else visual.cardBorder) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Person, contentDescription = null, tint = visual.secondaryAccent)
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("Phone: ${settings.loggedInPhone}", style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                    Text(
                        text = when {
                            isAdmin -> "Admin Lifetime Pro • Pre-Activated"
                            account?.isProLifetime == true -> "Pro Lifetime Active"
                            else -> "Free Tier • Upgrade Rs. ${AccountSecurityManager.PRO_PRICE_NPR}"
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (isAdmin || account?.isProLifetime == true) ActiveEmerald else WarningAmber
                    )
                }
                OutlinedButton(onClick = { onNavigate(AikoRoutes.UPGRADE) }) {
                    Icon(Icons.Filled.AccountBalanceWallet, contentDescription = null, tint = visual.secondaryAccent)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Rs. ${account?.walletBalanceNpr ?: 0}", color = visual.secondaryAccent)
                }
            }
        }

        // Edit Profile, Username & Email
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Profile, Username & Email", style = MaterialTheme.typography.titleMedium, color = visual.secondaryAccent)
            Text("Edit your display name, email, and personal status stored locally.", style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedTextField(
                value = nameInput,
                onValueChange = { nameInput = it.take(40) },
                label = { Text("Username / Display Name") },
                leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = emailInput,
                onValueChange = { emailInput = it.take(80) },
                label = { Text("Email Address") },
                leadingIcon = { Icon(Icons.Filled.Email, contentDescription = null) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = bioInput,
                onValueChange = { bioInput = it.take(140) },
                label = { Text("Profile Bio / Status") },
                minLines = 2,
                maxLines = 3,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(10.dp))
            NeonGradientButton(
                text = "Save Profile Changes",
                onClick = { onSaveProfile(nameInput, emailInput, bioInput) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Password & Security
        SettingsCategoryRow(
            icon = Icons.Filled.Lock,
            iconTint = visual.primaryAccent,
            title = if (isAdmin) "Change 4-Digit Admin PIN" else "Change Login Password",
            subtitle = if (isAdmin) "Update your 4-digit Admin passcode" else "Update your account password securely",
            trailingValue = "Update",
            onClick = { showPasswordDialog = true }
        )

        SettingsCategoryRow(
            icon = Icons.Filled.Security,
            iconTint = ActiveEmerald,
            title = "Account Security & App Lock",
            subtitle = "App Lock PIN, Privacy Mode & Permission controls",
            trailingValue = if (settings.appLockEnabled) "Locked" else "Open",
            onClick = { onNavigate(AikoRoutes.SETTINGS_PRIVACY) }
        )

        // Session Info & Logout
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Login & Session Management", style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
            val loginTimeText = if (settings.lastLoginTimestamp > 0L) {
                SimpleDateFormat("MMM d, yyyy • hh:mm a", Locale.getDefault()).format(Date(settings.lastLoginTimestamp))
            } else "Active Session"
            Text("Last signed in: $loginTimeText (Works offline after login)", style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
            Spacer(modifier = Modifier.height(10.dp))
            OutlinedButton(
                onClick = { showLogoutConfirm = true },
                border = BorderStroke(1.dp, WarningAmber),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = WarningAmber)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Log Out / Switch Phone Number", color = WarningAmber)
            }
        }

        // Delete Account
        GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = DangerCrimson.copy(alpha = 0.6f)) {
            Text("Delete Account", style = MaterialTheme.typography.titleMedium, color = DangerCrimson)
            Text(
                text = if (isAdmin) "Admin primary account cannot be deleted, though you can reset settings or logs." else "Permanently deletes your local profile, wallet submissions, and session.",
                style = MaterialTheme.typography.bodySmall,
                color = visual.subtitleColor
            )
            if (!isAdmin) {
                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = { showDeleteConfirm = true },
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Filled.DeleteForever, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Delete My Account")
                }
            }
        }
    }

    if (showPasswordDialog) {
        var cur by remember { mutableStateOf("") }
        var newP by remember { mutableStateOf("") }
        var conf by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showPasswordDialog = false },
            title = { Text(if (isAdmin) "Change 4-Digit Admin PIN" else "Change Account Password") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = cur,
                        onValueChange = { cur = if (isAdmin) it.filter { c -> c.isDigit() }.take(4) else it.take(32) },
                        label = { Text(if (isAdmin) "Current 4-Digit PIN" else "Current Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = if (isAdmin) KeyboardType.NumberPassword else KeyboardType.Password),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = newP,
                        onValueChange = { newP = if (isAdmin) it.filter { c -> c.isDigit() }.take(4) else it.take(32) },
                        label = { Text(if (isAdmin) "New 4-Digit PIN" else "New Password (min 4 chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = if (isAdmin) KeyboardType.NumberPassword else KeyboardType.Password),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = conf,
                        onValueChange = { conf = if (isAdmin) it.filter { c -> c.isDigit() }.take(4) else it.take(32) },
                        label = { Text("Confirm New") },
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = if (isAdmin) KeyboardType.NumberPassword else KeyboardType.Password),
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (isAdmin) onChangeAdminPin(cur, newP, conf) else onChangeUserPassword(cur, newP, conf)
                    showPasswordDialog = false
                }) { Text("Update") }
            },
            dismissButton = {
                TextButton(onClick = { showPasswordDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showLogoutConfirm) {
        AlertDialog(
            onDismissRequest = { showLogoutConfirm = false },
            title = { Text("Log Out?") },
            text = { Text("Logging out pauses background AI listening and returns to the Phone Login screen (network required to sign back in).") },
            confirmButton = {
                Button(onClick = {
                    showLogoutConfirm = false
                    onLogout()
                }) { Text("Log Out") }
            },
            dismissButton = { TextButton(onClick = { showLogoutConfirm = false }) { Text("Cancel") } }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete Account Permanently?") },
            text = { Text("This deletes your local account (${settings.loggedInPhone}), saved password, and payment submissions on this device. This cannot be undone.") },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteAccount()
                    }
                ) { Text("Delete") }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } }
        )
    }
}

/**
 * 2. GENERAL SETTINGS SCREEN
 */
@Composable
fun GeneralSettingsScreen(
    settings: AikoSettings,
    onSetAppUiLang: (String) -> Unit,
    onSetThemeMode: (AppThemeMode) -> Unit,
    onSetAccentColor: (AccentColorOption) -> Unit,
    onSetFontScale: (Float) -> Unit,
    onSetAnimations: (Boolean) -> Unit,
    onSetHaptic: (Boolean) -> Unit,
    onSetFullScreen: (Boolean) -> Unit,
    onSetAutoStart: (Boolean) -> Unit,
    onBack: () -> Unit
) {
    SettingsSubPageScaffold(title = "General Settings", onBack = onBack) {
        SettingDropdownCard(
            title = "App Language",
            description = "Choose display language for AIKO interface labels",
            selectedLabel = LanguageCatalog.infoFor(settings.appUiLanguage).englishName,
            options = LanguageCatalog.supportedLanguages.take(6).map { it.code to it.nativeName },
            onSelect = onSetAppUiLang
        )

        SettingDropdownCard(
            title = "Theme",
            description = "Switch immediately between Dark Futuristic, Light Clean, or System Default",
            selectedLabel = settings.themeMode.label,
            options = AppThemeMode.entries.map { it.id to it.label },
            onSelect = { onSetThemeMode(AppThemeMode.fromId(it)) }
        )

        SettingDropdownCard(
            title = "Accent Color",
            description = "Customize highlight colors across cards, orbs, and switches",
            selectedLabel = settings.accentColor.label,
            options = AccentColorOption.entries.map { it.id to it.label },
            onSelect = { onSetAccentColor(AccentColorOption.fromId(it)) }
        )

        SettingSliderCard(
            title = "Font Size",
            description = "Scale text size comfortably across all AIKO screens",
            valueLabel = "${(settings.fontScale * 100).toInt()}%",
            value = settings.fontScale,
            valueRange = 0.85f..1.35f,
            onValueChange = onSetFontScale
        )

        SettingSwitchCard(
            title = "Animations",
            description = "Enable smooth animated AI orb waves and transitions",
            checked = settings.animationsEnabled,
            onCheckedChange = onSetAnimations
        )

        SettingSwitchCard(
            title = "Haptic Feedback",
            description = "Subtle tactile vibration when toggling switches or tapping controls",
            checked = settings.hapticFeedbackEnabled,
            onCheckedChange = onSetHaptic
        )

        SettingSwitchCard(
            title = "Full Screen",
            description = "Hide system status/navigation bars for an immersive view (swipe edge to reveal)",
            checked = settings.fullScreenMode,
            onCheckedChange = onSetFullScreen
        )

        SettingSwitchCard(
            title = "Auto Start on Device Reboot",
            description = "Post a quick one-tap resume notification after reboot when Always-Active AI is ON",
            checked = settings.autoStartOnBoot,
            onCheckedChange = onSetAutoStart
        )
    }
}

/**
 * 3. PERSONALIZATION SETTINGS SCREEN
 */
@Composable
fun PersonalizationSettingsScreen(
    settings: AikoSettings,
    memoryCount: Int,
    onSetPersonality: (String) -> Unit,
    onSaveCustomInstructions: (String) -> Unit,
    onSetMemoryEnabled: (Boolean) -> Unit,
    onSetConversationStyle: (String) -> Unit,
    onSetResponseLength: (String) -> Unit,
    onSetDefaultLanguage: (String) -> Unit,
    onOpenMemoryManager: () -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    var instructionsInput by remember(settings.customInstructions) { mutableStateOf(settings.customInstructions) }

    SettingsSubPageScaffold(title = "Personalization", onBack = onBack) {
        SettingDropdownCard(
            title = "AI Personality",
            description = "Shape how AIKO AI responds and greets you",
            selectedLabel = settings.aiPersonality,
            options = listOf(
                "Friendly Companion" to "Friendly Companion",
                "Helpful Assistant" to "Helpful Assistant",
                "Concise & Direct" to "Concise & Direct",
                "Tutor & Explainer" to "Tutor & Explainer",
                "Nepali Local Dost" to "Nepali Local Dost"
            ),
            onSelect = onSetPersonality
        )

        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Text("Custom Instructions", style = MaterialTheme.typography.titleMedium, color = visual.secondaryAccent)
            Text(
                "Tell AIKO what to remember in every reply (e.g., preferred name, language mix, or focus).",
                style = MaterialTheme.typography.bodySmall,
                color = visual.subtitleColor
            )
            Spacer(modifier = Modifier.height(8.dp))
            OutlinedTextField(
                value = instructionsInput,
                onValueChange = { instructionsInput = it.take(400) },
                placeholder = { Text("e.g., Always answer briskly in Nepali or simple English...") },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(8.dp))
            NeonGradientButton(
                text = "Save Custom Instructions",
                onClick = { onSaveCustomInstructions(instructionsInput) },
                modifier = Modifier.fillMaxWidth()
            )
        }

        SettingSwitchCard(
            title = "AI Memory",
            description = "Remember user-saved facts across offline conversations",
            checked = settings.memoryEnabled,
            onCheckedChange = onSetMemoryEnabled
        )

        SettingsCategoryRow(
            icon = Icons.Filled.Person,
            iconTint = visual.primaryAccent,
            title = "Manage Saved Memory Facts",
            subtitle = "View, toggle, or delete saved facts",
            trailingValue = "$memoryCount saved",
            onClick = onOpenMemoryManager
        )

        SettingDropdownCard(
            title = "Conversation Style",
            description = "Choose Formal, Friendly, or Professional tone",
            selectedLabel = settings.conversationStyle,
            options = listOf("Formal" to "Formal", "Friendly" to "Friendly", "Professional" to "Professional"),
            onSelect = onSetConversationStyle
        )

        SettingDropdownCard(
            title = "Response Length",
            description = "Control how short or detailed AI replies are",
            selectedLabel = settings.responseLength,
            options = listOf("Short" to "Short", "Normal" to "Normal", "Detailed" to "Detailed"),
            onSelect = onSetResponseLength
        )

        SettingDropdownCard(
            title = "Default Language",
            description = "Primary response language when auto-detect falls back",
            selectedLabel = LanguageCatalog.infoFor(settings.selectedLanguageCode).nativeName,
            options = LanguageCatalog.supportedLanguages.map { it.code to it.nativeName },
            onSelect = onSetDefaultLanguage
        )
    }
}
