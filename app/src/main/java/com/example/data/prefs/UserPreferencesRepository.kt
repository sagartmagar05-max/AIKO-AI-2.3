package com.example.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.aikoDataStore: DataStore<Preferences> by preferencesDataStore(name = "aiko_settings")

enum class PerformanceMode(
    val id: String,
    val label: String,
    val ramRange: String,
    val contextTokens: Int,
    val maxHistoryTurns: Int,
    val targetFootprintMb: Int,
    val summary: String
) {
    AUTO("auto", "Adaptive Auto", "Auto-detected", 2048, 8, 512, "Automatically tunes memory & model size for your phone"),
    LITE("lite", "Lite Mode", "0.5 GB - 1.5 GB RAM", 512, 4, 120, "Ultra-light offline brain + OS TTS, minimal animations"),
    LOW_RAM("low_ram", "Low RAM Mode", "1.5 GB - 3 GB RAM", 1024, 6, 350, "Compact 0.5B Q4_0 profile with strict cache trimming"),
    STANDARD("standard", "Standard Mode", "3 GB - 6 GB RAM", 2048, 10, 900, "Balanced 1.5B-2B Q4_K_M local inference & female voice"),
    ADVANCED("advanced", "Advanced Mode", "6 GB - 12 GB RAM", 4096, 16, 2200, "Rich 3B-4B Q4_K_M reasoning with deep local memory"),
    PRO("pro", "Pro Mode", "12 GB - 20+ GB RAM", 8192, 24, 4800, "Full 7B-8B Q4_K_M / Q8_0 local LLM capacity");

    companion object {
        fun fromId(id: String): PerformanceMode = entries.firstOrNull { it.id == id } ?: AUTO
    }
}

enum class AppThemeMode(val id: String, val label: String) {
    DARK("dark", "Dark Futuristic"),
    LIGHT("light", "Light Clean"),
    SYSTEM("system", "System Default");

    companion object {
        fun fromId(id: String): AppThemeMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

enum class AccentColorOption(val id: String, val label: String) {
    PURPLE_BLUE("purple_blue", "Neon Purple & Electric Blue"),
    EMERALD_CYBER("emerald_cyber", "Emerald & Cyan"),
    ROSE_MAGENTA("rose_magenta", "Magenta & Indigo"),
    SOLAR_GOLD("solar_gold", "Solar Gold & Violet"),
    CYAN_MATRIX("cyan_matrix", "Electric Cyan");

    companion object {
        fun fromId(id: String): AccentColorOption = entries.firstOrNull { it.id == id } ?: PURPLE_BLUE
    }
}

data class AikoSettings(
    // Onboarding & Session
    val onboardingCompleted: Boolean = false,
    val loggedInPhone: String = "",
    val lastLoginTimestamp: Long = 0L,
    val adminPinConfigured: Boolean = false,

    // General Settings
    val appUiLanguage: String = "en",
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val accentColor: AccentColorOption = AccentColorOption.PURPLE_BLUE,
    val fontScale: Float = 1.0f,
    val animationsEnabled: Boolean = true,
    val hapticFeedbackEnabled: Boolean = true,
    val fullScreenMode: Boolean = false,
    val autoStartOnBoot: Boolean = true,

    // Personalization
    val aiPersonality: String = "Friendly Companion",
    val customInstructions: String = "",
    val memoryEnabled: Boolean = true,
    val conversationStyle: String = "Friendly", // Formal, Friendly, Professional
    val responseLength: String = "Normal", // Short, Normal, Detailed

    // Voice Settings
    val selectedVoiceId: String = "female_warm_default",
    val voiceGenderPreference: String = "FEMALE", // FEMALE, MALE, ALL
    val voicePitch: Float = 1.05f,
    val speechSpeed: Float = 1.30f, // Brisk natural conversational speed
    val voiceVolume: Float = 1.0f,
    val naturalPausesEnabled: Boolean = false, // Single-pass smooth speech by default (no choppy stutters)
    val speechRecognitionEnabled: Boolean = true,
    val autoSpeakReplies: Boolean = true,
    val wakeWordEnabled: Boolean = true,
    val wakePhrase: String = "Hey Aiko",

    // Language Settings
    val selectedLanguageCode: String = "ne", // AI Response Language
    val speechRecognitionLangCode: String = "ne",
    val voiceLanguageCode: String = "ne",
    val autoDetectLanguage: Boolean = true,

    // AI Settings
    val offlineOnlyMode: Boolean = true,
    val allowOnlineModels: Boolean = false,
    val autoModelSelection: Boolean = true,
    val contextLengthTokens: Int = 2048,
    val responseSpeedMode: String = "Fast", // Fast, Balanced, Detailed

    // Notification Settings
    val notificationsEnabled: Boolean = true,
    val notifyMessages: Boolean = true,
    val notifyBackgroundStatus: Boolean = true,
    val notifyServiceEvents: Boolean = true,
    val notificationSound: Boolean = true,
    val notificationVibration: Boolean = true,
    val notificationPreview: Boolean = true,

    // Background Settings
    val aiEnabled: Boolean = false,
    val alwaysActiveBackground: Boolean = true,
    val persistentNotificationEnabled: Boolean = true,

    // Privacy & Security
    val saveHistoryLocally: Boolean = true,
    val appLockEnabled: Boolean = false,
    val appLockConfigured: Boolean = false,
    val privacyModeEnabled: Boolean = false,
    val announceIncomingCaller: Boolean = true,
    val screenMonitorEnabled: Boolean = true,

    // Performance Settings
    val batterySaverMode: Boolean = false,
    val performanceMode: PerformanceMode = PerformanceMode.AUTO,
    val backgroundResourceTrim: Boolean = true,

    // Accessibility Settings
    val screenReaderSupport: Boolean = false,
    val largeTextEnabled: Boolean = false,
    val highContrastEnabled: Boolean = false,
    val voiceNavigationEnabled: Boolean = true,
    val largeTouchTargetsEnabled: Boolean = false,
    val reducedMotionEnabled: Boolean = false,

    // Advanced Settings
    val developerModeEnabled: Boolean = false
)

class UserPreferencesRepository(private val context: Context) {
    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val LOGGED_IN_PHONE = stringPreferencesKey("logged_in_phone")
        val LAST_LOGIN_TS = longPreferencesKey("last_login_ts")
        val ADMIN_PIN_HASH = stringPreferencesKey("admin_pin_hash")
        val ADMIN_PIN_SALT = stringPreferencesKey("admin_pin_salt")

        // General
        val APP_UI_LANG = stringPreferencesKey("app_ui_lang")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val ANIMATIONS_ENABLED = booleanPreferencesKey("animations_enabled")
        val HAPTIC_ENABLED = booleanPreferencesKey("haptic_enabled")
        val FULL_SCREEN = booleanPreferencesKey("full_screen")
        val AUTO_START_BOOT = booleanPreferencesKey("auto_start_boot")

        // Personalization
        val AI_PERSONALITY = stringPreferencesKey("ai_personality")
        val CUSTOM_INSTRUCTIONS = stringPreferencesKey("custom_instructions")
        val MEMORY_ENABLED = booleanPreferencesKey("memory_enabled")
        val CONVERSATION_STYLE = stringPreferencesKey("conversation_style")
        val RESPONSE_LENGTH = stringPreferencesKey("response_length")

        // Voice & Language
        val SELECTED_VOICE = stringPreferencesKey("selected_voice")
        val VOICE_GENDER = stringPreferencesKey("voice_gender")
        val VOICE_PITCH = floatPreferencesKey("voice_pitch")
        val SPEECH_SPEED = floatPreferencesKey("speech_speed")
        val VOICE_VOLUME = floatPreferencesKey("voice_volume")
        val NATURAL_PAUSES = booleanPreferencesKey("natural_pauses")
        val SPEECH_RECOGNITION_ENABLED = booleanPreferencesKey("speech_recognition_enabled")
        val AUTO_SPEAK = booleanPreferencesKey("auto_speak")
        val WAKE_WORD_ENABLED = booleanPreferencesKey("wake_word_enabled")
        val WAKE_PHRASE = stringPreferencesKey("wake_phrase")
        val SELECTED_LANG = stringPreferencesKey("selected_language")
        val SPEECH_LANG = stringPreferencesKey("speech_rec_language")
        val VOICE_LANG = stringPreferencesKey("voice_language")
        val AUTO_DETECT_LANG = booleanPreferencesKey("auto_detect_lang")

        // AI Settings
        val OFFLINE_ONLY = booleanPreferencesKey("offline_only")
        val ALLOW_ONLINE_MODELS = booleanPreferencesKey("allow_online_models")
        val AUTO_MODEL_SELECTION = booleanPreferencesKey("auto_model_selection")
        val CONTEXT_LENGTH = intPreferencesKey("context_length")
        val RESPONSE_SPEED_MODE = stringPreferencesKey("response_speed_mode")

        // Notifications
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFY_MESSAGES = booleanPreferencesKey("notify_messages")
        val NOTIFY_BACKGROUND = booleanPreferencesKey("notify_background")
        val NOTIFY_SERVICE = booleanPreferencesKey("notify_service")
        val NOTIFY_SOUND = booleanPreferencesKey("notify_sound")
        val NOTIFY_VIBRATION = booleanPreferencesKey("notify_vibration")
        val NOTIFY_PREVIEW = booleanPreferencesKey("notify_preview")

        // Background
        val AI_ENABLED = booleanPreferencesKey("ai_enabled")
        val ALWAYS_ACTIVE = booleanPreferencesKey("always_active")
        val PERSISTENT_NOTIF = booleanPreferencesKey("persistent_notif")

        // Privacy & Security
        val SAVE_HISTORY = booleanPreferencesKey("save_history")
        val APP_LOCK_ENABLED = booleanPreferencesKey("app_lock_enabled")
        val APP_LOCK_HASH = stringPreferencesKey("app_lock_hash")
        val APP_LOCK_SALT = stringPreferencesKey("app_lock_salt")
        val PRIVACY_MODE = booleanPreferencesKey("privacy_mode")
        val ANNOUNCE_CALLER = booleanPreferencesKey("announce_incoming_caller")
        val SCREEN_MONITOR = booleanPreferencesKey("screen_monitor_enabled")

        // Performance
        val BATTERY_SAVER = booleanPreferencesKey("battery_saver")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val BG_RESOURCE_TRIM = booleanPreferencesKey("bg_resource_trim")

        // Accessibility
        val SCREEN_READER_SUPPORT = booleanPreferencesKey("screen_reader_support")
        val LARGE_TEXT = booleanPreferencesKey("large_text")
        val HIGH_CONTRAST = booleanPreferencesKey("high_contrast")
        val VOICE_NAVIGATION = booleanPreferencesKey("voice_navigation")
        val LARGE_TOUCH_TARGETS = booleanPreferencesKey("large_touch_targets")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")

        // Advanced
        val DEVELOPER_MODE = booleanPreferencesKey("developer_mode")
    }

    val settingsFlow: Flow<AikoSettings> = context.aikoDataStore.data.map { prefs ->
        val selectedLang = prefs[Keys.SELECTED_LANG] ?: "ne"
        AikoSettings(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            loggedInPhone = prefs[Keys.LOGGED_IN_PHONE] ?: "",
            lastLoginTimestamp = prefs[Keys.LAST_LOGIN_TS] ?: 0L,
            adminPinConfigured = !(prefs[Keys.ADMIN_PIN_HASH].isNullOrBlank()),

            appUiLanguage = prefs[Keys.APP_UI_LANG] ?: "en",
            themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE] ?: "dark"),
            accentColor = AccentColorOption.fromId(prefs[Keys.ACCENT_COLOR] ?: "purple_blue"),
            fontScale = prefs[Keys.FONT_SCALE] ?: 1.0f,
            animationsEnabled = prefs[Keys.ANIMATIONS_ENABLED] ?: true,
            hapticFeedbackEnabled = prefs[Keys.HAPTIC_ENABLED] ?: true,
            fullScreenMode = prefs[Keys.FULL_SCREEN] ?: false,
            autoStartOnBoot = prefs[Keys.AUTO_START_BOOT] ?: true,

            aiPersonality = prefs[Keys.AI_PERSONALITY] ?: "Friendly Companion",
            customInstructions = prefs[Keys.CUSTOM_INSTRUCTIONS] ?: "",
            memoryEnabled = prefs[Keys.MEMORY_ENABLED] ?: true,
            conversationStyle = prefs[Keys.CONVERSATION_STYLE] ?: "Friendly",
            responseLength = prefs[Keys.RESPONSE_LENGTH] ?: "Normal",

            selectedVoiceId = prefs[Keys.SELECTED_VOICE] ?: "female_warm_default",
            voiceGenderPreference = prefs[Keys.VOICE_GENDER] ?: "FEMALE",
            voicePitch = prefs[Keys.VOICE_PITCH] ?: 1.05f,
            speechSpeed = prefs[Keys.SPEECH_SPEED] ?: 1.30f,
            voiceVolume = prefs[Keys.VOICE_VOLUME] ?: 1.0f,
            naturalPausesEnabled = prefs[Keys.NATURAL_PAUSES] ?: false,
            speechRecognitionEnabled = prefs[Keys.SPEECH_RECOGNITION_ENABLED] ?: true,
            autoSpeakReplies = prefs[Keys.AUTO_SPEAK] ?: true,
            wakeWordEnabled = prefs[Keys.WAKE_WORD_ENABLED] ?: true,
            wakePhrase = prefs[Keys.WAKE_PHRASE] ?: "Hey Aiko",

            selectedLanguageCode = selectedLang,
            speechRecognitionLangCode = prefs[Keys.SPEECH_LANG] ?: selectedLang,
            voiceLanguageCode = prefs[Keys.VOICE_LANG] ?: selectedLang,
            autoDetectLanguage = prefs[Keys.AUTO_DETECT_LANG] ?: true,

            offlineOnlyMode = prefs[Keys.OFFLINE_ONLY] ?: true,
            allowOnlineModels = prefs[Keys.ALLOW_ONLINE_MODELS] ?: false,
            autoModelSelection = prefs[Keys.AUTO_MODEL_SELECTION] ?: true,
            contextLengthTokens = prefs[Keys.CONTEXT_LENGTH] ?: 2048,
            responseSpeedMode = prefs[Keys.RESPONSE_SPEED_MODE] ?: "Fast",

            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: true,
            notifyMessages = prefs[Keys.NOTIFY_MESSAGES] ?: true,
            notifyBackgroundStatus = prefs[Keys.NOTIFY_BACKGROUND] ?: true,
            notifyServiceEvents = prefs[Keys.NOTIFY_SERVICE] ?: true,
            notificationSound = prefs[Keys.NOTIFY_SOUND] ?: true,
            notificationVibration = prefs[Keys.NOTIFY_VIBRATION] ?: true,
            notificationPreview = prefs[Keys.NOTIFY_PREVIEW] ?: true,

            aiEnabled = prefs[Keys.AI_ENABLED] ?: false,
            alwaysActiveBackground = prefs[Keys.ALWAYS_ACTIVE] ?: true,
            persistentNotificationEnabled = prefs[Keys.PERSISTENT_NOTIF] ?: true,

            saveHistoryLocally = prefs[Keys.SAVE_HISTORY] ?: true,
            appLockEnabled = prefs[Keys.APP_LOCK_ENABLED] ?: false,
            appLockConfigured = !(prefs[Keys.APP_LOCK_HASH].isNullOrBlank()),
            privacyModeEnabled = prefs[Keys.PRIVACY_MODE] ?: false,
            announceIncomingCaller = prefs[Keys.ANNOUNCE_CALLER] ?: true,
            screenMonitorEnabled = prefs[Keys.SCREEN_MONITOR] ?: true,

            batterySaverMode = prefs[Keys.BATTERY_SAVER] ?: false,
            performanceMode = PerformanceMode.fromId(prefs[Keys.PERFORMANCE_MODE] ?: "auto"),
            backgroundResourceTrim = prefs[Keys.BG_RESOURCE_TRIM] ?: true,

            screenReaderSupport = prefs[Keys.SCREEN_READER_SUPPORT] ?: false,
            largeTextEnabled = prefs[Keys.LARGE_TEXT] ?: false,
            highContrastEnabled = prefs[Keys.HIGH_CONTRAST] ?: false,
            voiceNavigationEnabled = prefs[Keys.VOICE_NAVIGATION] ?: true,
            largeTouchTargetsEnabled = prefs[Keys.LARGE_TOUCH_TARGETS] ?: false,
            reducedMotionEnabled = prefs[Keys.REDUCED_MOTION] ?: false,

            developerModeEnabled = prefs[Keys.DEVELOPER_MODE] ?: false
        )
    }

    val adminPinCredsFlow: Flow<Pair<String, String>> = context.aikoDataStore.data.map { prefs ->
        (prefs[Keys.ADMIN_PIN_HASH] ?: "") to (prefs[Keys.ADMIN_PIN_SALT] ?: "")
    }

    val appLockCredsFlow: Flow<Pair<String, String>> = context.aikoDataStore.data.map { prefs ->
        (prefs[Keys.APP_LOCK_HASH] ?: "") to (prefs[Keys.APP_LOCK_SALT] ?: "")
    }

    suspend fun setOnboardingCompleted(completed: Boolean) = update { it[Keys.ONBOARDING_COMPLETED] = completed }
    suspend fun setLoggedInPhone(phone: String) = update {
        it[Keys.LOGGED_IN_PHONE] = phone
        if (phone.isNotBlank()) it[Keys.LAST_LOGIN_TS] = System.currentTimeMillis()
    }
    suspend fun saveAdminPinHash(hash: String, salt: String) = update {
        it[Keys.ADMIN_PIN_HASH] = hash
        it[Keys.ADMIN_PIN_SALT] = salt
    }
    suspend fun saveAppLockHash(hash: String, salt: String) = update {
        it[Keys.APP_LOCK_HASH] = hash
        it[Keys.APP_LOCK_SALT] = salt
        it[Keys.APP_LOCK_ENABLED] = true
    }

    // General setters
    suspend fun setAppUiLanguage(lang: String) = update { it[Keys.APP_UI_LANG] = lang }
    suspend fun setThemeMode(mode: AppThemeMode) = update { it[Keys.THEME_MODE] = mode.id }
    suspend fun setAccentColor(accent: AccentColorOption) = update { it[Keys.ACCENT_COLOR] = accent.id }
    suspend fun setFontScale(scale: Float) = update { it[Keys.FONT_SCALE] = scale.coerceIn(0.85f, 1.35f) }
    suspend fun setAnimationsEnabled(enabled: Boolean) = update { it[Keys.ANIMATIONS_ENABLED] = enabled }
    suspend fun setHapticFeedbackEnabled(enabled: Boolean) = update { it[Keys.HAPTIC_ENABLED] = enabled }
    suspend fun setFullScreenMode(enabled: Boolean) = update { it[Keys.FULL_SCREEN] = enabled }
    suspend fun setAutoStartOnBoot(enabled: Boolean) = update { it[Keys.AUTO_START_BOOT] = enabled }

    // Personalization setters
    suspend fun setAiPersonality(personality: String) = update { it[Keys.AI_PERSONALITY] = personality }
    suspend fun setCustomInstructions(instructions: String) = update { it[Keys.CUSTOM_INSTRUCTIONS] = instructions }
    suspend fun setMemoryEnabled(enabled: Boolean) = update { it[Keys.MEMORY_ENABLED] = enabled }
    suspend fun setConversationStyle(style: String) = update { it[Keys.CONVERSATION_STYLE] = style }
    suspend fun setResponseLength(length: String) = update { it[Keys.RESPONSE_LENGTH] = length }

    // Voice & Language setters
    suspend fun setSelectedVoice(voiceId: String) = update { it[Keys.SELECTED_VOICE] = voiceId }
    suspend fun setVoiceGenderPreference(gender: String) = update { it[Keys.VOICE_GENDER] = gender }
    suspend fun setVoicePitch(pitch: Float) = update { it[Keys.VOICE_PITCH] = pitch.coerceIn(0.6f, 1.5f) }
    suspend fun setSpeechSpeed(speed: Float) = update { it[Keys.SPEECH_SPEED] = speed.coerceIn(0.6f, 2.0f) }
    suspend fun setVoiceVolume(volume: Float) = update { it[Keys.VOICE_VOLUME] = volume.coerceIn(0.1f, 1.0f) }
    suspend fun setNaturalPauses(enabled: Boolean) = update { it[Keys.NATURAL_PAUSES] = enabled }
    suspend fun setSpeechRecognitionEnabled(enabled: Boolean) = update { it[Keys.SPEECH_RECOGNITION_ENABLED] = enabled }
    suspend fun setAutoSpeak(enabled: Boolean) = update { it[Keys.AUTO_SPEAK] = enabled }
    suspend fun setWakeWordEnabled(enabled: Boolean) = update { it[Keys.WAKE_WORD_ENABLED] = enabled }
    suspend fun setWakePhrase(phrase: String) = update { it[Keys.WAKE_PHRASE] = phrase }
    suspend fun setSelectedLanguage(code: String) = update { it[Keys.SELECTED_LANG] = code }
    suspend fun setSpeechRecognitionLang(code: String) = update { it[Keys.SPEECH_LANG] = code }
    suspend fun setVoiceLanguage(code: String) = update { it[Keys.VOICE_LANG] = code }
    suspend fun setAutoDetectLanguage(enabled: Boolean) = update { it[Keys.AUTO_DETECT_LANG] = enabled }

    // AI setters
    suspend fun setOfflineOnly(enabled: Boolean) = update { it[Keys.OFFLINE_ONLY] = enabled }
    suspend fun setAllowOnlineModels(enabled: Boolean) = update { it[Keys.ALLOW_ONLINE_MODELS] = enabled }
    suspend fun setAutoModelSelection(enabled: Boolean) = update { it[Keys.AUTO_MODEL_SELECTION] = enabled }
    suspend fun setContextLengthTokens(tokens: Int) = update { it[Keys.CONTEXT_LENGTH] = tokens.coerceIn(512, 8192) }
    suspend fun setResponseSpeedMode(mode: String) = update { it[Keys.RESPONSE_SPEED_MODE] = mode }

    // Notifications setters
    suspend fun setNotificationsEnabled(enabled: Boolean) = update { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    suspend fun setNotifyMessages(enabled: Boolean) = update { it[Keys.NOTIFY_MESSAGES] = enabled }
    suspend fun setNotifyBackgroundStatus(enabled: Boolean) = update { it[Keys.NOTIFY_BACKGROUND] = enabled }
    suspend fun setNotifyServiceEvents(enabled: Boolean) = update { it[Keys.NOTIFY_SERVICE] = enabled }
    suspend fun setNotificationSound(enabled: Boolean) = update { it[Keys.NOTIFY_SOUND] = enabled }
    suspend fun setNotificationVibration(enabled: Boolean) = update { it[Keys.NOTIFY_VIBRATION] = enabled }
    suspend fun setNotificationPreview(enabled: Boolean) = update { it[Keys.NOTIFY_PREVIEW] = enabled }

    // Background setters
    suspend fun setAiEnabled(enabled: Boolean) = update { it[Keys.AI_ENABLED] = enabled }
    suspend fun setAlwaysActive(enabled: Boolean) = update { it[Keys.ALWAYS_ACTIVE] = enabled }
    suspend fun setPersistentNotificationEnabled(enabled: Boolean) = update { it[Keys.PERSISTENT_NOTIF] = enabled }

    // Privacy & Security setters
    suspend fun setSaveHistory(enabled: Boolean) = update { it[Keys.SAVE_HISTORY] = enabled }
    suspend fun setAppLockEnabled(enabled: Boolean) = update { it[Keys.APP_LOCK_ENABLED] = enabled }
    suspend fun setPrivacyModeEnabled(enabled: Boolean) = update {
        it[Keys.PRIVACY_MODE] = enabled
        if (enabled) {
            it[Keys.SCREEN_MONITOR] = false
            it[Keys.SAVE_HISTORY] = false
        }
    }
    suspend fun setAnnounceIncomingCaller(enabled: Boolean) = update { it[Keys.ANNOUNCE_CALLER] = enabled }
    suspend fun setScreenMonitorEnabled(enabled: Boolean) = update { it[Keys.SCREEN_MONITOR] = enabled }

    // Performance setters
    suspend fun setBatterySaver(enabled: Boolean) = update { it[Keys.BATTERY_SAVER] = enabled }
    suspend fun setPerformanceMode(mode: PerformanceMode) = update { it[Keys.PERFORMANCE_MODE] = mode.id }
    suspend fun setBackgroundResourceTrim(enabled: Boolean) = update { it[Keys.BG_RESOURCE_TRIM] = enabled }

    // Accessibility setters
    suspend fun setScreenReaderSupport(enabled: Boolean) = update { it[Keys.SCREEN_READER_SUPPORT] = enabled }
    suspend fun setLargeTextEnabled(enabled: Boolean) = update { it[Keys.LARGE_TEXT] = enabled }
    suspend fun setHighContrastEnabled(enabled: Boolean) = update { it[Keys.HIGH_CONTRAST] = enabled }
    suspend fun setVoiceNavigationEnabled(enabled: Boolean) = update { it[Keys.VOICE_NAVIGATION] = enabled }
    suspend fun setLargeTouchTargetsEnabled(enabled: Boolean) = update { it[Keys.LARGE_TOUCH_TARGETS] = enabled }
    suspend fun setReducedMotionEnabled(enabled: Boolean) = update { it[Keys.REDUCED_MOTION] = enabled }

    // Advanced setters
    suspend fun setDeveloperModeEnabled(enabled: Boolean) = update { it[Keys.DEVELOPER_MODE] = enabled }

    suspend fun resetAllPreferences() {
        update { prefs ->
            val phone = prefs[Keys.LOGGED_IN_PHONE] ?: ""
            val onboarding = prefs[Keys.ONBOARDING_COMPLETED] ?: true
            val adminHash = prefs[Keys.ADMIN_PIN_HASH]
            val adminSalt = prefs[Keys.ADMIN_PIN_SALT]
            val lastTs = prefs[Keys.LAST_LOGIN_TS] ?: 0L
            prefs.clear()
            prefs[Keys.ONBOARDING_COMPLETED] = onboarding
            prefs[Keys.LOGGED_IN_PHONE] = phone
            prefs[Keys.LAST_LOGIN_TS] = lastTs
            if (adminHash != null) prefs[Keys.ADMIN_PIN_HASH] = adminHash
            if (adminSalt != null) prefs[Keys.ADMIN_PIN_SALT] = adminSalt
        }
    }

    private suspend inline fun update(crossinline block: (MutablePreferences) -> Unit) {
        context.aikoDataStore.edit { block(it) }
    }
}
