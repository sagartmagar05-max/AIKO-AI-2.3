package com.example.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.speech.SpeechRecognizer
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.AikoApplication
import com.example.MainActivity
import com.example.R
import com.example.data.db.ChatMessageEntity
import com.example.domain.LanguageCatalog
import com.example.voice.VoiceRecognitionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AikoForegroundService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var wakeLock: PowerManager.WakeLock? = null
    private var listenLoopJob: Job? = null
    private var rmsCollectJob: Job? = null
    private var speakingCollectJob: Job? = null
    private var isPausedInternal: Boolean = false
    private var isStopping: Boolean = false
    private var consecutiveErrors: Int = 0

    private val appContainer by lazy { (application as AikoApplication).container }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        appContainer.ttsEngine.initialize()

        rmsCollectJob = serviceScope.launch {
            appContainer.voiceManager.rmsLevel.collect { rms ->
                AikoServiceState.update { it.copy(micLevel = rms) }
            }
        }
        speakingCollectJob = serviceScope.launch {
            appContainer.ttsEngine.isSpeaking.collect { speaking ->
                AikoServiceState.update { state ->
                    val nextPhase = when {
                        !state.serviceRunning -> OrbPhase.OFF
                        state.isPaused -> OrbPhase.PAUSED
                        speaking -> OrbPhase.SPEAKING
                        state.isListening -> OrbPhase.ACTIVE_LISTENING
                        else -> OrbPhase.IDLE_LISTENING
                    }
                    state.copy(isSpeaking = speaking, orbPhase = nextPhase)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val action = intent?.action ?: ACTION_START
        when (action) {
            ACTION_STOP -> {
                stopAiService()
                return START_NOT_STICKY
            }
            ACTION_PAUSE -> {
                pauseListening()
                return START_STICKY
            }
            ACTION_RESUME -> {
                resumeListening()
                return START_STICKY
            }
            ACTION_LISTEN_NOW -> {
                if (!hasMicPermission()) {
                    AikoServiceState.update {
                        it.copy(statusDetail = "Microphone permission required before AIKO AI can listen.")
                    }
                    stopSelf()
                    return START_NOT_STICKY
                }
                ensureForegroundStarted()
                isPausedInternal = false
                triggerSingleCommandListen(bypassWakeWord = true)
                return START_STICKY
            }
            else -> {
                if (!hasMicPermission()) {
                    AikoServiceState.update {
                        it.copy(
                            serviceRunning = false,
                            orbPhase = OrbPhase.OFF,
                            statusDetail = "Grant Microphone permission to enable Always-Active AI."
                        )
                    }
                    stopSelf()
                    return START_NOT_STICKY
                }
                ensureForegroundStarted()
                startAlwaysActive()
                return START_STICKY
            }
        }
    }

    private fun ensureForegroundStarted() {
        val notification = buildNotification(isPaused = isPausedInternal)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
        } catch (t: Throwable) {
            AikoServiceState.update {
                it.copy(
                    serviceRunning = false,
                    orbPhase = OrbPhase.OFF,
                    statusDetail = "Background mic blocked by OS (${t.javaClass.simpleName}). Re-open app and tap AI ON."
                )
            }
            stopSelf()
        }
    }

    private fun startAlwaysActive() {
        isStopping = false
        isPausedInternal = false
        acquireWakeLockIfAllowed()
        AikoServiceState.update {
            it.copy(
                serviceRunning = true,
                isPaused = false,
                orbPhase = OrbPhase.IDLE_LISTENING,
                statusDetail = "AI Active • Listening for \"Hey Aiko\" (including screen off)"
            )
        }
        updateNotification(false)
        scheduleContinuousListenLoop()
    }

    private fun pauseListening() {
        isPausedInternal = true
        listenLoopJob?.cancel()
        appContainer.voiceManager.stopListening()
        appContainer.ttsEngine.stopSpeaking()
        releaseWakeLock()
        AikoServiceState.update {
            it.copy(
                serviceRunning = true,
                isPaused = true,
                isListening = false,
                orbPhase = OrbPhase.PAUSED,
                statusDetail = "AI Paused • Tap Resume to listen again"
            )
        }
        updateNotification(true)
    }

    private fun resumeListening() {
        if (!hasMicPermission()) return
        isPausedInternal = false
        acquireWakeLockIfAllowed()
        AikoServiceState.update {
            it.copy(
                serviceRunning = true,
                isPaused = false,
                orbPhase = OrbPhase.IDLE_LISTENING,
                statusDetail = "AI Active • Resumed listening"
            )
        }
        updateNotification(false)
        scheduleContinuousListenLoop()
    }

    private fun stopAiService() {
        isStopping = true
        listenLoopJob?.cancel()
        appContainer.voiceManager.stopListening()
        appContainer.ttsEngine.stopSpeaking()
        releaseWakeLock()
        serviceScope.launch {
            appContainer.preferencesRepository.setAiEnabled(false)
        }
        AikoServiceState.update {
            it.copy(
                serviceRunning = false,
                isPaused = false,
                isListening = false,
                isSpeaking = false,
                isWakeLockHeld = false,
                micLevel = 0f,
                orbPhase = OrbPhase.OFF,
                statusDetail = "AIKO AI stopped. Tap AI ON whenever you need me."
            )
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun scheduleContinuousListenLoop() {
        listenLoopJob?.cancel()
        listenLoopJob = serviceScope.launch {
            while (!isStopping && !isPausedInternal) {
                val settings = appContainer.preferencesRepository.settingsFlow.first()
                if (!settings.aiEnabled) {
                    stopAiService()
                    break
                }
                val activeAccount = if (settings.loggedInPhone.isNotBlank()) {
                    appContainer.userAccountDao.getAccount(settings.loggedInPhone)
                } else null
                val hasProAccess = (activeAccount?.isAdmin == true) || (activeAccount?.isProLifetime == true)

                if (!settings.alwaysActiveBackground || !hasProAccess) {
                    if (!hasProAccess) {
                        AikoServiceState.update {
                            it.copy(
                                isListening = false,
                                orbPhase = OrbPhase.IDLE_LISTENING,
                                statusDetail = "Free Plan • Tap Mic for Time, Flashlight & Open App (Always-Active requires Pro)"
                            )
                        }
                    }
                    // Wait quietly until user taps mic manually or upgrades to Pro
                    delay(1500L)
                    continue
                }
                if (appContainer.ttsEngine.isSpeaking.value) {
                    delay(450L)
                    continue
                }
                if (!appContainer.voiceManager.isRecognitionAvailable()) {
                    AikoServiceState.update {
                        it.copy(statusDetail = "SpeechRecognizer service unavailable on this device; use Chat text input.")
                    }
                    delay(5000L)
                    continue
                }

                val localeTag = LanguageCatalog.infoFor(settings.speechRecognitionLangCode).localeTag
                val awaitResult = kotlinx.coroutines.CompletableDeferred<Unit>()

                AikoServiceState.update { it.copy(isListening = true, orbPhase = OrbPhase.ACTIVE_LISTENING) }
                appContainer.voiceManager.startListening(
                    languageLocaleTag = localeTag,
                    preferOffline = settings.offlineOnlyMode,
                    onResult = { transcript ->
                        consecutiveErrors = 0
                        serviceScope.launch {
                            handleRecognizedTranscript(transcript, bypassWakeWord = !settings.wakeWordEnabled)
                            awaitResult.complete(Unit)
                        }
                    },
                    onError = { errorCode, msg ->
                        AikoServiceState.update { it.copy(isListening = false) }
                        if (errorCode == SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS) {
                            AikoServiceState.update { it.copy(statusDetail = msg) }
                            pauseListening()
                        } else {
                            consecutiveErrors++
                        }
                        awaitResult.complete(Unit)
                    }
                )
                awaitResult.await()
                val backoffMs = when {
                    settings.batterySaverMode -> 1000L
                    consecutiveErrors >= 3 -> 1600L
                    else -> 150L
                }
                delay(backoffMs)
            }
        }
    }

    private fun triggerSingleCommandListen(bypassWakeWord: Boolean) {
        listenLoopJob?.cancel()
        appContainer.ttsEngine.stopSpeaking() // Barge-in interruption
        listenLoopJob = serviceScope.launch {
            val settings = appContainer.preferencesRepository.settingsFlow.first()
            if (!settings.speechRecognitionEnabled) {
                AikoServiceState.update {
                    it.copy(statusDetail = "Speech Recognition disabled in Voice Settings.")
                }
                return@launch
            }
            if (!appContainer.voiceManager.isRecognitionAvailable()) {
                AikoServiceState.update {
                    it.copy(statusDetail = "On-device SpeechRecognizer unavailable; type in Chat screen.")
                }
                return@launch
            }
            val localeTag = LanguageCatalog.infoFor(settings.speechRecognitionLangCode).localeTag
            val done = kotlinx.coroutines.CompletableDeferred<Unit>()
            AikoServiceState.update {
                it.copy(
                    isListening = true,
                    orbPhase = OrbPhase.ACTIVE_LISTENING,
                    statusDetail = "Listening to your command..."
                )
            }
            appContainer.voiceManager.startListening(
                languageLocaleTag = localeTag,
                preferOffline = settings.offlineOnlyMode,
                onResult = { transcript ->
                    serviceScope.launch {
                        handleRecognizedTranscript(transcript, bypassWakeWord = bypassWakeWord)
                        done.complete(Unit)
                    }
                },
                onError = { _, msg ->
                    AikoServiceState.update {
                        it.copy(isListening = false, orbPhase = OrbPhase.IDLE_LISTENING, statusDetail = msg)
                    }
                    done.complete(Unit)
                }
            )
            done.await()
            if (settings.aiEnabled && settings.alwaysActiveBackground && !isPausedInternal) {
                delay(500L)
                scheduleContinuousListenLoop()
            }
        }
    }

    private suspend fun handleRecognizedTranscript(transcript: String, bypassWakeWord: Boolean) {
        val settings = appContainer.preferencesRepository.settingsFlow.first()
        AikoServiceState.update { it.copy(lastTranscript = transcript, isListening = false) }

        val effectiveQuery = if (!bypassWakeWord && settings.wakeWordEnabled) {
            if (!VoiceRecognitionManager.matchesWakePhrase(transcript, settings.wakePhrase)) {
                AikoServiceState.update {
                    it.copy(
                        orbPhase = OrbPhase.IDLE_LISTENING,
                        statusDetail = "Say \"${settings.wakePhrase}\" followed by your request"
                    )
                }
                return
            }
            val stripped = VoiceRecognitionManager.stripWakePhrase(transcript, settings.wakePhrase)
            if (stripped.isBlank()) {
                val greeting = LanguageCatalog.infoFor(settings.selectedLanguageCode).sampleGreeting
                AikoServiceState.update { it.copy(liveBubbleText = greeting, statusDetail = "Hey! I'm listening.") }
                if (settings.autoSpeakReplies) {
                    appContainer.ttsEngine.speak(
                        text = greeting,
                        languageCode = settings.voiceLanguageCode,
                        voiceId = settings.selectedVoiceId,
                        pitch = settings.voicePitch,
                        speed = settings.speechSpeed,
                        naturalPauses = settings.naturalPausesEnabled,
                        volume = settings.voiceVolume
                    )
                }
                return
            }
            stripped
        } else {
            transcript
        }

        AikoServiceState.update { it.copy(orbPhase = OrbPhase.THINKING, statusDetail = "Thinking offline...") }

        if (settings.saveHistoryLocally && !settings.privacyModeEnabled) {
            appContainer.chatDao.insertMessage(
                ChatMessageEntity(
                    sessionId = "voice_session",
                    isFromUser = true,
                    text = effectiveQuery,
                    languageCode = settings.selectedLanguageCode
                )
            )
        }

        val activeAccount = if (settings.loggedInPhone.isNotBlank()) {
            appContainer.userAccountDao.getAccount(settings.loggedInPhone)
        } else null
        val hasProAccess = (activeAccount?.isAdmin == true) || (activeAccount?.isProLifetime == true)

        val reply = appContainer.offlineAiEngine.processUserInput(effectiveQuery, settings, hasProAccess)

        if (settings.saveHistoryLocally && !settings.privacyModeEnabled) {
            appContainer.chatDao.insertMessage(
                ChatMessageEntity(
                    sessionId = "voice_session",
                    isFromUser = false,
                    text = reply.text,
                    languageCode = reply.detectedLanguage,
                    actionBadge = reply.actionBadge
                )
            )
        }

        AikoServiceState.update {
            it.copy(
                liveBubbleText = reply.text,
                orbPhase = if (settings.autoSpeakReplies) OrbPhase.SPEAKING else OrbPhase.IDLE_LISTENING,
                statusDetail = reply.actionBadge ?: "Responded offline"
            )
        }

        if (settings.autoSpeakReplies) {
            val speakLang = if (settings.autoDetectLanguage) reply.detectedLanguage else settings.voiceLanguageCode
            appContainer.ttsEngine.speak(
                text = reply.text,
                languageCode = speakLang,
                voiceId = settings.selectedVoiceId,
                pitch = settings.voicePitch,
                speed = settings.speechSpeed,
                naturalPauses = settings.naturalPausesEnabled,
                volume = settings.voiceVolume
            )
        }
    }

    private fun acquireWakeLockIfAllowed() {
        try {
            if (wakeLock == null) {
                val pm = getSystemService(Context.POWER_SERVICE) as? PowerManager
                wakeLock = pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "AikoAi::VoiceWakeLock")?.apply {
                    setReferenceCounted(false)
                }
            }
            if (wakeLock?.isHeld == false) {
                wakeLock?.acquire(10 * 60 * 1000L) // Renewable 10-min partial wakelock for screen-off listening
            }
            AikoServiceState.update { it.copy(isWakeLockHeld = wakeLock?.isHeld == true) }
        } catch (_: Throwable) {
            AikoServiceState.update { it.copy(isWakeLockHeld = false) }
        }
    }

    private fun releaseWakeLock() {
        try {
            if (wakeLock?.isHeld == true) {
                wakeLock?.release()
            }
        } catch (_: Throwable) {
        }
        AikoServiceState.update { it.copy(isWakeLockHeld = false) }
    }

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    private fun updateNotification(isPaused: Boolean) {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        try {
            nm.notify(NOTIFICATION_ID, buildNotification(isPaused))
        } catch (_: SecurityException) {
        }
    }

    private fun buildNotification(isPaused: Boolean): Notification {
        val openIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply { flags = Intent.FLAG_ACTIVITY_SINGLE_TOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val toggleAction = if (isPaused) {
            val resumePending = PendingIntent.getService(
                this,
                101,
                Intent(this, AikoForegroundService::class.java).setAction(ACTION_RESUME),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action(0, getString(R.string.action_resume), resumePending)
        } else {
            val pausePending = PendingIntent.getService(
                this,
                102,
                Intent(this, AikoForegroundService::class.java).setAction(ACTION_PAUSE),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            NotificationCompat.Action(0, getString(R.string.action_pause), pausePending)
        }

        val stopPending = PendingIntent.getService(
            this,
            103,
            Intent(this, AikoForegroundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_aiko_logo_transparent)
            .setContentTitle(
                if (isPaused) getString(R.string.notification_title_paused)
                else getString(R.string.notification_title_listening)
            )
            .setContentText(
                if (isPaused) getString(R.string.notification_text_paused)
                else getString(R.string.notification_text_listening)
            )
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setContentIntent(openIntent)
            .addAction(toggleAction)
            .addAction(0, getString(R.string.action_stop_ai), stopPending)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        // Safely mark recovery count if OS attempts cleanup while Always-Active is enabled
        AikoServiceState.update { it.copy(recoveryCount = it.recoveryCount + 1) }
        super.onTaskRemoved(rootIntent)
    }

    override fun onDestroy() {
        listenLoopJob?.cancel()
        rmsCollectJob?.cancel()
        speakingCollectJob?.cancel()
        releaseWakeLock()
        appContainer.voiceManager.destroy()
        serviceScope.cancel()
        super.onDestroy()
    }

    companion object {
        const val CHANNEL_ID = "aiko_always_active_channel"
        const val NOTIFICATION_ID = 4201

        const val ACTION_START = "com.example.aiko.ACTION_START"
        const val ACTION_PAUSE = "com.example.aiko.ACTION_PAUSE"
        const val ACTION_RESUME = "com.example.aiko.ACTION_RESUME"
        const val ACTION_STOP = "com.example.aiko.ACTION_STOP"
        const val ACTION_LISTEN_NOW = "com.example.aiko.ACTION_LISTEN_NOW"

        fun startService(context: Context, action: String = ACTION_START) {
            val intent = Intent(context, AikoForegroundService::class.java).setAction(action)
            ContextCompat.startForegroundService(context, intent)
        }

        fun sendControlAction(context: Context, action: String) {
            val intent = Intent(context, AikoForegroundService::class.java).setAction(action)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && action == ACTION_START) {
                ContextCompat.startForegroundService(context, intent)
            } else {
                context.startService(intent)
            }
        }
    }
}
