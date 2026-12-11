package com.example.ui.screens.settings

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
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.filled.AccessibilityNew
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.NotificationsActive
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.RecordVoiceOver
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.SettingsPower
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.data.db.UserAccountEntity
import com.example.data.prefs.AikoSettings
import com.example.domain.AccountSecurityManager
import com.example.domain.LanguageCatalog
import com.example.service.AikoRuntimeState
import com.example.ui.AikoRoutes
import com.example.ui.components.AikoBottomNavBar
import com.example.ui.components.AikoCosmicBackground
import com.example.ui.components.AikoSubScreenTopBar
import com.example.ui.components.GlassCard
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.LocalAikoVisualConfig
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonPurple
import com.example.ui.theme.WarningAmber

data class SettingSearchEntry(
    val title: String,
    val description: String,
    val categoryTitle: String,
    val route: String,
    val keywords: String
)

private val AllSearchableSettings: List<SettingSearchEntry> = listOf(
    // 1. Account
    SettingSearchEntry("Profile", "View and edit user profile & bio", "Account", AikoRoutes.SETTINGS_ACCOUNT, "profile bio name"),
    SettingSearchEntry("Username", "Change display name", "Account", AikoRoutes.SETTINGS_ACCOUNT, "username display name"),
    SettingSearchEntry("Email", "Manage account email address", "Account", AikoRoutes.SETTINGS_ACCOUNT, "email mail"),
    SettingSearchEntry("Password & Admin PIN", "Change login password or 4-digit Admin PIN", "Account", AikoRoutes.SETTINGS_ACCOUNT, "password pin change security"),
    SettingSearchEntry("Login & Logout", "Manage active session & switch account", "Account", AikoRoutes.SETTINGS_ACCOUNT, "login logout session"),
    SettingSearchEntry("Account Security", "App lock, verification & protection", "Account", AikoRoutes.SETTINGS_ACCOUNT, "security account lock"),
    SettingSearchEntry("Delete Account", "Permanently delete local account & data", "Account", AikoRoutes.SETTINGS_ACCOUNT, "delete remove account"),
    // 2. General
    SettingSearchEntry("App Language", "Change application UI language", "General", AikoRoutes.SETTINGS_GENERAL, "app language ui"),
    SettingSearchEntry("Theme", "Light, Dark, or System Default", "General", AikoRoutes.SETTINGS_GENERAL, "theme dark light system"),
    SettingSearchEntry("Accent Color", "Change purple, blue, emerald, gold accent", "General", AikoRoutes.SETTINGS_GENERAL, "accent color theme"),
    SettingSearchEntry("Font Size", "Adjust text size scale across app", "General", AikoRoutes.SETTINGS_GENERAL, "font text size scale"),
    SettingSearchEntry("Animation", "Enable or disable orb & UI animations", "General", AikoRoutes.SETTINGS_GENERAL, "animation motion"),
    SettingSearchEntry("Haptic Feedback", "Enable or disable touch vibration", "General", AikoRoutes.SETTINGS_GENERAL, "haptic vibration touch"),
    SettingSearchEntry("Full Screen", "Immersive full-screen bar layout", "General", AikoRoutes.SETTINGS_GENERAL, "full screen immersive"),
    SettingSearchEntry("Auto Start", "Configure boot resume notification behavior", "General", AikoRoutes.SETTINGS_GENERAL, "auto start boot startup"),
    // 3. Personalization
    SettingSearchEntry("AI Personality", "Change AI assistant response personality", "Personalization", AikoRoutes.SETTINGS_PERSONALIZATION, "personality tone companion"),
    SettingSearchEntry("Custom Instructions", "Give AIKO personal rules and preferences", "Personalization", AikoRoutes.SETTINGS_PERSONALIZATION, "custom instructions prompt"),
    SettingSearchEntry("Memory", "Control saved user facts & memory", "Personalization", AikoRoutes.SETTINGS_PERSONALIZATION, "memory remember facts"),
    SettingSearchEntry("Conversation Style", "Formal, Friendly, or Professional tone", "Personalization", AikoRoutes.SETTINGS_PERSONALIZATION, "conversation style formal friendly"),
    SettingSearchEntry("Response Length", "Short, Normal, or Detailed replies", "Personalization", AikoRoutes.SETTINGS_PERSONALIZATION, "response length short detailed"),
    SettingSearchEntry("Default Language", "Select default response language", "Personalization", AikoRoutes.SETTINGS_PERSONALIZATION, "default language"),
    // 4. Voice
    SettingSearchEntry("Voice Selection", "Choose AI speaking voice & preview", "Voice", AikoRoutes.SETTINGS_VOICE, "voice selection preview"),
    SettingSearchEntry("Female Voice", "Natural crisp offline female voices", "Voice", AikoRoutes.SETTINGS_VOICE, "female voice woman"),
    SettingSearchEntry("Male Voice", "Natural clear male voice options", "Voice", AikoRoutes.SETTINGS_VOICE, "male voice man"),
    SettingSearchEntry("Voice Speed", "Adjust fast/slow speaking pace", "Voice", AikoRoutes.SETTINGS_VOICE, "voice speed fast slow chado"),
    SettingSearchEntry("Voice Pitch", "Adjust voice pitch frequency", "Voice", AikoRoutes.SETTINGS_VOICE, "voice pitch tone"),
    SettingSearchEntry("Voice Volume", "Adjust AI speech playback volume", "Voice", AikoRoutes.SETTINGS_VOICE, "voice volume loud"),
    SettingSearchEntry("Speech Recognition", "Configure spoken voice input recognition", "Voice", AikoRoutes.SETTINGS_VOICE, "speech recognition asr mic"),
    SettingSearchEntry("Background Conversation", "Continue hands-free voice sessions", "Voice", AikoRoutes.SETTINGS_VOICE, "background conversation"),
    SettingSearchEntry("Wake Word", "Configure Hey Aiko activation phrase", "Voice", AikoRoutes.SETTINGS_VOICE, "wake word hey aiko"),
    SettingSearchEntry("Microphone Permission", "Manage Android microphone permission", "Voice", AikoRoutes.SETTINGS_VOICE, "mic microphone permission"),
    // 5. AI
    SettingSearchEntry("AI Model Selection", "Choose active local brain or GGUF model", "AI", AikoRoutes.SETTINGS_AI, "ai model gguf"),
    SettingSearchEntry("Offline Mode", "Prefer local models & offline speech", "AI", AikoRoutes.SETTINGS_AI, "offline mode local"),
    SettingSearchEntry("Online Mode", "Optional network downloads for extra models", "AI", AikoRoutes.SETTINGS_AI, "online mode network"),
    SettingSearchEntry("Context Length", "Configure conversation context window", "AI", AikoRoutes.SETTINGS_AI, "context length tokens"),
    SettingSearchEntry("Response Speed", "Fast, Balanced, or Detailed inference", "AI", AikoRoutes.SETTINGS_AI, "response speed inference"),
    SettingSearchEntry("Model Manager", "Download, import, and delete local models", "AI", AikoRoutes.MODELS, "model manager download gguf"),
    // 6. Languages
    SettingSearchEntry("Speech Recognition Language", "Language listened for by SpeechRecognizer", "Languages", AikoRoutes.SETTINGS_LANGUAGES, "asr speech language nepali english"),
    SettingSearchEntry("AI Response Language", "Language used in AI replies", "Languages", AikoRoutes.SETTINGS_LANGUAGES, "response language nepali hindi japanese"),
    SettingSearchEntry("Female Voice Language", "Language used by spoken TTS voice", "Languages", AikoRoutes.SETTINGS_LANGUAGES, "voice language tts"),
    SettingSearchEntry("Download Offline Language", "Download & verify offline language packs", "Languages", AikoRoutes.SETTINGS_LANGUAGES, "download language offline"),
    SettingSearchEntry("Remove Language Model", "Remove cached offline voice language data", "Languages", AikoRoutes.SETTINGS_LANGUAGES, "remove delete language"),
    SettingSearchEntry("Automatic Language Detection", "Auto-detect Nepali, English, Hindi & more", "Languages", AikoRoutes.SETTINGS_LANGUAGES, "auto detect language"),
    // 7. Notifications
    SettingSearchEntry("Enable Notifications", "Master toggle & system notification settings", "Notifications", AikoRoutes.SETTINGS_NOTIFICATIONS, "notifications enable alerts"),
    SettingSearchEntry("Message Notifications", "Alerts for assistant replies", "Notifications", AikoRoutes.SETTINGS_NOTIFICATIONS, "message notification"),
    SettingSearchEntry("AI Background Status", "Persistent notification for active AI", "Notifications", AikoRoutes.SETTINGS_NOTIFICATIONS, "background status notification"),
    SettingSearchEntry("Service Notifications", "Incoming call & action service alerts", "Notifications", AikoRoutes.SETTINGS_NOTIFICATIONS, "service notification"),
    SettingSearchEntry("Sound & Vibration", "Notification audio tone and vibration", "Notifications", AikoRoutes.SETTINGS_NOTIFICATIONS, "sound vibration"),
    SettingSearchEntry("Notification Preview", "Show or hide message content on lock screen", "Notifications", AikoRoutes.SETTINGS_NOTIFICATIONS, "notification preview privacy"),
    // 8. Background
    SettingSearchEntry("Background AI Service", "Start, Stop, Pause, Resume listening", "Background", AikoRoutes.SETTINGS_BACKGROUND, "background ai service start stop pause resume"),
    SettingSearchEntry("Always Active Mode", "Keep listening across apps & screen off", "Background", AikoRoutes.SETTINGS_BACKGROUND, "always active foreground"),
    SettingSearchEntry("Persistent Notification", "Show foreground active notification", "Background", AikoRoutes.SETTINGS_BACKGROUND, "persistent notification"),
    SettingSearchEntry("Battery Optimization Guidance", "Exempt AIKO AI from OEM sleep", "Background", AikoRoutes.SETTINGS_BACKGROUND, "battery optimization sleep"),
    // 9. Privacy & Security
    SettingSearchEntry("Permissions Center", "Microphone, Contacts, Phone, Camera, Notifications", "Privacy & Security", AikoRoutes.PERMISSIONS, "permissions microphone camera file notification"),
    SettingSearchEntry("Chat History Control", "Save or pause local chat history", "Privacy & Security", AikoRoutes.SETTINGS_PRIVACY, "chat history save"),
    SettingSearchEntry("Clear Chat History", "Wipe all local messages", "Privacy & Security", AikoRoutes.SETTINGS_PRIVACY, "clear chat history delete"),
    SettingSearchEntry("Delete Local Memory", "Wipe all saved personal facts", "Privacy & Security", AikoRoutes.SETTINGS_PRIVACY, "delete memory clear"),
    SettingSearchEntry("App Lock", "Protect AIKO AI with a 4-digit PIN lock", "Privacy & Security", AikoRoutes.SETTINGS_PRIVACY, "app lock pin"),
    SettingSearchEntry("Privacy Mode", "Pause activity monitor & history logging", "Privacy & Security", AikoRoutes.SETTINGS_PRIVACY, "privacy mode incognito"),
    SettingSearchEntry("Data Export", "Export local chats, notes, and memory as JSON", "Privacy & Security", AikoRoutes.SETTINGS_PRIVACY, "data export backup json"),
    SettingSearchEntry("No Hidden Recording", "Transparent mic & local-only guarantees", "Privacy & Security", AikoRoutes.SETTINGS_PRIVACY, "no hidden recording mic"),
    // 10. Storage
    SettingSearchEntry("Used & Available Storage", "Device free space & app storage usage", "Storage", AikoRoutes.SETTINGS_STORAGE, "used available storage space"),
    SettingSearchEntry("Clear Cache", "Free temporary cache files", "Storage", AikoRoutes.SETTINGS_STORAGE, "clear cache temp"),
    SettingSearchEntry("Downloaded Models & Files", "Manage local GGUF models & proofs", "Storage", AikoRoutes.SETTINGS_STORAGE, "downloaded models files remove unused"),
    // 11. Performance
    SettingSearchEntry("Performance Modes", "Lite, Low RAM, Standard, Advanced, Pro modes", "Performance", AikoRoutes.SETTINGS_PERFORMANCE, "lite low ram standard advanced pro mode"),
    SettingSearchEntry("Battery Saver", "Reduce wake polling & energy usage", "Performance", AikoRoutes.SETTINGS_PERFORMANCE, "battery saver power"),
    SettingSearchEntry("Automatic RAM Detection", "Real-time RAM, CPU & heap inspection", "Performance", AikoRoutes.SETTINGS_PERFORMANCE, "ram detection memory"),
    SettingSearchEntry("Background Resource Management", "Trim background caches automatically", "Performance", AikoRoutes.SETTINGS_PERFORMANCE, "background resource trim"),
    // 12. Accessibility
    SettingSearchEntry("Screen Reader Support", "TalkBack compatibility & announcements", "Accessibility", AikoRoutes.SETTINGS_ACCESSIBILITY, "screen reader talkback"),
    SettingSearchEntry("Large Text", "Boost readability with larger typography", "Accessibility", AikoRoutes.SETTINGS_ACCESSIBILITY, "large text font"),
    SettingSearchEntry("High Contrast", "Sharper borders & higher contrast surfaces", "Accessibility", AikoRoutes.SETTINGS_ACCESSIBILITY, "high contrast"),
    SettingSearchEntry("Voice Navigation", "Navigate screens using voice commands", "Accessibility", AikoRoutes.SETTINGS_ACCESSIBILITY, "voice navigation"),
    SettingSearchEntry("Button Accessibility", "Larger touch targets on controls", "Accessibility", AikoRoutes.SETTINGS_ACCESSIBILITY, "button accessibility touch"),
    SettingSearchEntry("Reduced Motion", "Disable pulsing orb & motion effects", "Accessibility", AikoRoutes.SETTINGS_ACCESSIBILITY, "reduced motion animations"),
    // 13. Advanced
    SettingSearchEntry("Developer Mode", "Diagnostic overlays & runtime metrics", "Advanced", AikoRoutes.SETTINGS_ADVANCED, "developer mode debug"),
    SettingSearchEntry("AI Diagnostics", "Run live health check on TTS, ASR, RAM & DB", "Advanced", AikoRoutes.SETTINGS_ADVANCED, "diagnostics test health"),
    SettingSearchEntry("Service Logs", "Inspect screen & assistant activity logs", "Advanced", AikoRoutes.SETTINGS_ADVANCED, "service logs"),
    SettingSearchEntry("Reset Settings", "Restore default AIKO AI settings", "Advanced", AikoRoutes.SETTINGS_ADVANCED, "reset settings defaults"),
    SettingSearchEntry("Export Configuration", "Share non-secret app config JSON", "Advanced", AikoRoutes.SETTINGS_ADVANCED, "export configuration"),
    // 14. About
    SettingSearchEntry("Privacy Policy & Terms", "Legal policy, terms & open source licenses", "About", AikoRoutes.SETTINGS_ABOUT, "privacy policy terms licenses"),
    SettingSearchEntry("Contact Support", "Contact AIKO AI team & Admin", "About", AikoRoutes.SETTINGS_ABOUT, "contact support help")
)

/**
 * ChatGPT-Style Organized Settings Hub with Live Search & Account/Wallet Header
 */
@Composable
fun SettingsScreen(
    settings: AikoSettings,
    currentAccount: UserAccountEntity?,
    runtimeState: AikoRuntimeState,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    var searchQuery by remember { mutableStateOf("") }
    val isAdmin = currentAccount?.isAdmin == true && settings.loggedInPhone == AccountSecurityManager.ADMIN_PHONE
    val isPro = isAdmin || (currentAccount?.isProLifetime == true)

    val searchMatches = remember(searchQuery) {
        val q = searchQuery.trim()
        if (q.isEmpty()) emptyList()
        else AllSearchableSettings.filter {
            it.title.contains(q, true) ||
                it.description.contains(q, true) ||
                it.categoryTitle.contains(q, true) ||
                it.keywords.contains(q, true)
        }
    }

    AikoCosmicBackground(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize()) {
            AikoSubScreenTopBar(title = "Settings", onBack = onBack)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Live Search Bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = { Text("Search all 14 settings categories...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null, tint = visual.secondaryAccent) },
                    singleLine = true,
                    shape = RoundedCornerShape(18.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = visual.secondaryAccent,
                        unfocusedBorderColor = visual.cardBorder,
                        focusedTextColor = visual.titleColor,
                        unfocusedTextColor = visual.titleColor
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("settings_search_input")
                )

                if (searchQuery.isNotBlank()) {
                    Text(
                        text = "${searchMatches.size} matching setting${if (searchMatches.size == 1) "" else "s"}",
                        style = MaterialTheme.typography.labelLarge,
                        color = visual.secondaryAccent
                    )
                    if (searchMatches.isEmpty()) {
                        GlassCard(modifier = Modifier.fillMaxWidth()) {
                            Text("No settings matched \"$searchQuery\". Try \"voice\", \"theme\", \"password\", \"storage\", or \"nepali\".", color = visual.subtitleColor)
                        }
                    } else {
                        searchMatches.forEach { item ->
                            SettingsCategoryRow(
                                icon = Icons.Filled.Tune,
                                iconTint = visual.secondaryAccent,
                                title = item.title,
                                subtitle = "${item.categoryTitle} • ${item.description}",
                                trailingValue = "Open",
                                largeTarget = settings.largeTouchTargetsEnabled,
                                onClick = { onNavigate(item.route) }
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(12.dp))
                } else {
                    // Top Account + Wallet + Plan Summary Card (ChatGPT-style hero)
                    GlassCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = if (isPro) ActiveEmerald else visual.primaryAccent,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_ACCOUNT) }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(visual.primaryAccent.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (isAdmin) Icons.Filled.AdminPanelSettings else Icons.Filled.AccountCircle,
                                    contentDescription = null,
                                    tint = if (isPro) ActiveEmerald else visual.secondaryAccent,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentAccount?.displayName?.ifBlank { settings.loggedInPhone } ?: settings.loggedInPhone,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = visual.titleColor,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${settings.loggedInPhone} • Wallet: Rs. ${currentAccount?.walletBalanceNpr ?: 0}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = visual.subtitleColor
                                )
                                Text(
                                    text = when {
                                        isAdmin -> "Admin Lifetime • Pre-Activated Pro"
                                        isPro -> "Pro Lifetime Active"
                                        else -> "Free Tier • Tap Wallet/Upgrade"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isPro) ActiveEmerald else WarningAmber
                                )
                            }
                            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = visual.secondaryAccent)
                        }
                    }

                    // Admin shortcut (strictly only for Admin 9706845883)
                    if (isAdmin) {
                        SettingsCategoryRow(
                            icon = Icons.Filled.AdminPanelSettings,
                            iconTint = ActiveEmerald,
                            title = "Admin Control Panel",
                            subtitle = "Approve deposits & Pro requests, credit wallets, manage PIN",
                            trailingValue = "Admin",
                            largeTarget = settings.largeTouchTargetsEnabled,
                            onClick = { onNavigate(AikoRoutes.ADMIN) }
                        )
                    }

                    SettingsCategoryRow(
                        icon = Icons.Filled.AccountBalanceWallet,
                        iconTint = ElectricBlue,
                        title = "Wallet Deposit & Pro Package",
                        subtitle = "Balance Rs. ${currentAccount?.walletBalanceNpr ?: 0} • Separate deposit & Rs. 980 Pro",
                        trailingValue = if (isPro) "Pro" else "Buy",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.UPGRADE) }
                    )

                    SettingSectionHeader("Account & Appearance")
                    SettingsCategoryRow(
                        icon = Icons.Filled.AccountCircle,
                        iconTint = visual.primaryAccent,
                        title = "1. Account Settings",
                        subtitle = "Profile, Username, Email, Password, Sessions, Delete Account",
                        trailingValue = currentAccount?.displayName?.ifBlank { "Manage" } ?: "Manage",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_ACCOUNT) }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Filled.SettingsApplications,
                        iconTint = ElectricBlue,
                        title = "2. General Settings",
                        subtitle = "App Language, Theme (${settings.themeMode.label}), Accent, Font Size, Haptics",
                        trailingValue = settings.themeMode.label.substringBefore(" "),
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_GENERAL) }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Filled.AutoAwesome,
                        iconTint = NeonMagenta,
                        title = "3. Personalization",
                        subtitle = "AI Personality, Custom Instructions, Memory, Style & Length",
                        trailingValue = settings.conversationStyle,
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_PERSONALIZATION) }
                    )

                    SettingSectionHeader("Voice, AI & Languages")
                    SettingsCategoryRow(
                        icon = Icons.Filled.RecordVoiceOver,
                        iconTint = ElectricBlue,
                        title = "4. Voice Settings",
                        subtitle = "Female/Male Voices, Speed (${String.format(java.util.Locale.US, "%.2fx", settings.speechSpeed)}), Pitch, Volume, Wake Word",
                        trailingValue = if (settings.voiceGenderPreference == "MALE") "Male" else "Female",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_VOICE) }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Filled.Psychology,
                        iconTint = NeonPurple,
                        title = "5. AI Settings",
                        subtitle = "Models, Offline/Online Mode, RAM, Context (${settings.contextLengthTokens}), Memory",
                        trailingValue = settings.responseSpeedMode,
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_AI) }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Filled.Language,
                        iconTint = ActiveEmerald,
                        title = "6. Language Settings",
                        subtitle = "ASR, AI Response & Voice Languages • Download & Remove Offline Packs",
                        trailingValue = LanguageCatalog.badgeFor(settings.selectedLanguageCode),
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_LANGUAGES) }
                    )

                    SettingSectionHeader("Alerts, Background & Privacy")
                    SettingsCategoryRow(
                        icon = Icons.Filled.NotificationsActive,
                        iconTint = WarningAmber,
                        title = "7. Notification Settings",
                        subtitle = "Message Alerts, Service Status, Sound, Vibration, Previews",
                        trailingValue = if (settings.notificationsEnabled) "ON" else "OFF",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_NOTIFICATIONS) }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Filled.SettingsPower,
                        iconTint = ActiveEmerald,
                        title = "8. Background Settings",
                        subtitle = "Start/Stop/Pause/Resume AI, Always-Active, Persistent Alert, Battery",
                        trailingValue = if (runtimeState.serviceRunning) "Running" else "Off",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_BACKGROUND) }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Filled.Security,
                        iconTint = ElectricBlue,
                        title = "9. Privacy and Security",
                        subtitle = "Permissions, History Control, App Lock, Privacy Mode, Data Export",
                        trailingValue = if (settings.appLockEnabled) "Locked" else "Local",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_PRIVACY) }
                    )

                    SettingSectionHeader("System, Performance & Info")
                    SettingsCategoryRow(
                        icon = Icons.Filled.Storage,
                        iconTint = NeonPurple,
                        title = "10. Storage Settings",
                        subtitle = "Used/Free Space, Models & Chat Storage, Clear Cache, Manage Files",
                        trailingValue = "Manage",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_STORAGE) }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Filled.Speed,
                        iconTint = ActiveEmerald,
                        title = "11. Performance Settings",
                        subtitle = "Lite / Low RAM / Standard / Advanced / Pro Modes & Battery Saver",
                        trailingValue = settings.performanceMode.label,
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_PERFORMANCE) }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Filled.AccessibilityNew,
                        iconTint = ElectricBlue,
                        title = "12. Accessibility Settings",
                        subtitle = "Screen Reader, Large Text, High Contrast, Voice Navigation, Motion",
                        trailingValue = if (settings.highContrastEnabled || settings.largeTextEnabled) "Custom" else "Standard",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_ACCESSIBILITY) }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Filled.Code,
                        iconTint = WarningAmber,
                        title = "13. Advanced Settings",
                        subtitle = "Developer Mode, Debug Info, Diagnostics, Logs, Reset & Config Export",
                        trailingValue = if (settings.developerModeEnabled) "Dev ON" else "Tools",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_ADVANCED) }
                    )
                    SettingsCategoryRow(
                        icon = Icons.Filled.Info,
                        iconTint = NeonMagenta,
                        title = "14. About AIKO AI",
                        subtitle = "App Version v${BuildConfig.VERSION_NAME}, Policy, Terms, Licenses & Support",
                        trailingValue = "v${BuildConfig.VERSION_NAME}",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.SETTINGS_ABOUT) }
                    )

                    SettingsCategoryRow(
                        icon = Icons.Filled.VerifiedUser,
                        iconTint = ActiveEmerald,
                        title = "All Required Permissions Center",
                        subtitle = "Mic, Contacts, Phone, Brightness, Usage Access & Accessibility",
                        trailingValue = "Check",
                        largeTarget = settings.largeTouchTargetsEnabled,
                        onClick = { onNavigate(AikoRoutes.PERMISSIONS) }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                }
            }

            AikoBottomNavBar(
                currentRoute = "settings",
                isAiActive = runtimeState.serviceRunning && !runtimeState.isPaused,
                onNavigate = onNavigate,
                onOrbClick = { onNavigate(AikoRoutes.VOICE) }
            )
        }
    }
}

@Composable
fun SettingsSubPageScaffold(
    title: String,
    onBack: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    AikoCosmicBackground(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .navigationBarsPadding()
        ) {
            AikoSubScreenTopBar(title = title, onBack = onBack, trailingAction = trailingAction)
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 620.dp)
                    .align(Alignment.CenterHorizontally)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                content()
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

@Composable
fun SettingSectionHeader(title: String) {
    val visual = LocalAikoVisualConfig.current
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = visual.secondaryAccent,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = 6.dp, top = 4.dp)
    )
}

@Composable
fun SettingsCategoryRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    trailingValue: String,
    largeTarget: Boolean = false,
    onClick: () -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    val haptic = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = visual.cardBackground,
        border = BorderStroke(if (visual.highContrast) 1.5.dp else 1.dp, visual.cardBorder),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = if (largeTarget) 72.dp else 56.dp)
            .clickable {
                if (visual.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(20.dp))
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Text(trailingValue, style = MaterialTheme.typography.labelSmall, color = visual.secondaryAccent)
            Spacer(modifier = Modifier.width(4.dp))
            Icon(Icons.Filled.ChevronRight, contentDescription = null, tint = visual.secondaryAccent)
        }
    }
}

@Composable
fun SettingSwitchCard(
    title: String,
    description: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    icon: ImageVector? = null,
    iconTint: Color? = null,
    testTag: String = ""
) {
    val visual = LocalAikoVisualConfig.current
    val haptic = LocalHapticFeedback.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (icon != null) {
                Icon(icon, contentDescription = null, tint = iconTint ?: visual.secondaryAccent, modifier = Modifier.size(22.dp))
                Spacer(modifier = Modifier.width(12.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                Text(description, style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
            }
            Spacer(modifier = Modifier.width(8.dp))
            Switch(
                checked = checked,
                onCheckedChange = { next ->
                    if (visual.hapticFeedbackEnabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCheckedChange(next)
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .then(if (testTag.isNotBlank()) Modifier.testTag(testTag) else Modifier)
            )
        }
    }
}

@Composable
fun SettingDropdownCard(
    title: String,
    description: String,
    selectedLabel: String,
    options: List<Pair<String, String>>,
    onSelect: (String) -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    var expanded by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                Text(description, style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Box {
                OutlinedButton(onClick = { expanded = true }) {
                    Text(selectedLabel, color = visual.secondaryAccent)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    options.forEach { (id, label) ->
                        DropdownMenuItem(
                            text = { Text(label) },
                            onClick = {
                                expanded = false
                                onSelect(id)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun SettingSliderCard(
    title: String,
    description: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    val visual = LocalAikoVisualConfig.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, color = visual.titleColor)
                Text(description, style = MaterialTheme.typography.bodySmall, color = visual.subtitleColor)
            }
            Text(valueLabel, style = MaterialTheme.typography.labelLarge, color = visual.secondaryAccent)
        }
        Spacer(modifier = Modifier.height(4.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = visual.secondaryAccent,
                activeTrackColor = visual.primaryAccent
            )
        )
    }
}
