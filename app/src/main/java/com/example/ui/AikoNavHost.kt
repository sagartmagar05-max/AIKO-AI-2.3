package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.BuildConfig
import com.example.domain.AccountSecurityManager
import com.example.ui.components.GlassCard
import com.example.ui.components.NeonGradientButton
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AiModelManagerScreen
import com.example.ui.screens.AikoLogoScreen
import com.example.ui.screens.BackgroundServiceStatusScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.FemaleVoiceScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LanguageScreen
import com.example.ui.screens.LoadingScreen
import com.example.ui.screens.MainHomeScreen
import com.example.ui.screens.PermissionsCenterScreen
import com.example.ui.screens.PhoneLoginScreen
import com.example.ui.screens.ScreenMonitorScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.UpgradeProScreen
import com.example.ui.screens.VoiceAssistantScreen
import com.example.ui.screens.WelcomeScreen
import com.example.ui.screens.settings.AboutAikoSettingsScreen
import com.example.ui.screens.settings.AccessibilitySettingsScreen
import com.example.ui.screens.settings.AccountSettingsScreen
import com.example.ui.screens.settings.AdvancedSettingsScreen
import com.example.ui.screens.settings.AiSettingsScreen
import com.example.ui.screens.settings.BackgroundSettingsScreen
import com.example.ui.screens.settings.GeneralSettingsScreen
import com.example.ui.screens.settings.LanguageSettingsScreen
import com.example.ui.screens.settings.NotificationSettingsScreen
import com.example.ui.screens.settings.PerformanceSettingsScreen
import com.example.ui.screens.settings.PersonalizationSettingsScreen
import com.example.ui.screens.settings.PrivacySecuritySettingsScreen
import com.example.ui.screens.settings.SettingsScreen
import com.example.ui.screens.settings.StorageSettingsScreen
import com.example.ui.screens.settings.VoiceSettingsScreen
import com.example.ui.theme.ActiveEmerald
import com.example.ui.theme.DangerCrimson
import com.example.ui.theme.ElectricBlue
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

object AikoRoutes {
    const val SPLASH = "splash"
    const val LOADING = "loading"
    const val LOGO = "logo"
    const val WELCOME = "welcome"
    const val LOGIN = "login"
    const val HOME = "home"
    const val VOICE = "voice"
    const val CHAT = "chat"
    const val HISTORY = "history"
    const val LANGUAGES = "languages"
    const val FEMALE_VOICE = "female_voice"
    const val MODELS = "models"
    const val SERVICE_STATUS = "service_status"
    const val SETTINGS = "settings"
    const val PRIVACY = "privacy"
    const val ABOUT = "about"
    const val UPGRADE = "upgrade"
    const val ADMIN = "admin"
    const val PERMISSIONS = "permissions"
    const val SCREEN_MONITOR = "screen_monitor"

    // 14 ChatGPT-style organized Settings pages
    const val SETTINGS_ACCOUNT = "settings_account"
    const val SETTINGS_GENERAL = "settings_general"
    const val SETTINGS_PERSONALIZATION = "settings_personalization"
    const val SETTINGS_VOICE = "settings_voice"
    const val SETTINGS_AI = "settings_ai"
    const val SETTINGS_LANGUAGES = "settings_languages"
    const val SETTINGS_NOTIFICATIONS = "settings_notifications"
    const val SETTINGS_BACKGROUND = "settings_background"
    const val SETTINGS_PRIVACY = "settings_privacy"
    const val SETTINGS_STORAGE = "settings_storage"
    const val SETTINGS_PERFORMANCE = "settings_performance"
    const val SETTINGS_ACCESSIBILITY = "settings_accessibility"
    const val SETTINGS_ADVANCED = "settings_advanced"
    const val SETTINGS_ABOUT = "settings_about"
}

@Composable
fun AikoAppRoot(
    viewModel: AikoViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }

    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val currentAccount by viewModel.currentAccount.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val allSubmissions by viewModel.allPaymentSubmissions.collectAsStateWithLifecycle()
    val userSubmissions by viewModel.userPaymentSubmissions.collectAsStateWithLifecycle()
    val walletTransactions by viewModel.walletTransactions.collectAsStateWithLifecycle()
    val isNetworkConnected by viewModel.isNetworkConnected.collectAsStateWithLifecycle()
    val runtimeState by viewModel.runtimeState.collectAsStateWithLifecycle()
    val messages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val memoryFacts by viewModel.memoryFacts.collectAsStateWithLifecycle()
    val notes by viewModel.notes.collectAsStateWithLifecycle()
    val models by viewModel.models.collectAsStateWithLifecycle()
    val languagePacks by viewModel.languagePacks.collectAsStateWithLifecycle()
    val resourceSnapshot by viewModel.resourceSnapshot.collectAsStateWithLifecycle()
    val permissionSnapshot by viewModel.permissionSnapshot.collectAsStateWithLifecycle()
    val storageBreakdown by viewModel.storageBreakdown.collectAsStateWithLifecycle()
    val diagnosticResults by viewModel.diagnosticResults.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val systemVoices by viewModel.systemFemaleVoices.collectAsStateWithLifecycle()
    val pendingCall by viewModel.pendingCall.collectAsStateWithLifecycle()
    val bannerMessage by viewModel.uiBannerMessage.collectAsStateWithLifecycle()
    val downloadingLangCode by viewModel.isDownloadingLanguageCode.collectAsStateWithLifecycle()
    val flashlightOn by viewModel.flashlightOn.collectAsStateWithLifecycle()
    val loginError by viewModel.loginError.collectAsStateWithLifecycle()
    val screenSnapshot by viewModel.screenMonitorState.collectAsStateWithLifecycle()
    val incomingCall by viewModel.incomingCallState.collectAsStateWithLifecycle()
    val activityLogs by viewModel.activityLogs.collectAsStateWithLifecycle()
    val isAppUnlockedSession by viewModel.isAppUnlockedSession.collectAsStateWithLifecycle()
    val pendingNavRoute by viewModel.pendingNavRoute.collectAsStateWithLifecycle()

    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            } else true
        )
    }
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    var pendingActionAfterMic by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { grants ->
        val micGranted = grants[Manifest.permission.RECORD_AUDIO] ?: hasMicPermission
        val notifGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            grants[Manifest.permission.POST_NOTIFICATIONS] ?: hasNotifPermission
        } else true
        val cameraGranted = grants[Manifest.permission.CAMERA] ?: hasCameraPermission
        hasMicPermission = micGranted
        hasNotifPermission = notifGranted
        hasCameraPermission = cameraGranted
        viewModel.refreshDeviceSnapshot(hasMic = micGranted, hasNotif = notifGranted, hasCamera = cameraGranted)
        if (micGranted) {
            pendingActionAfterMic?.invoke()
        }
        pendingActionAfterMic = null
    }

    fun requestMicAndRun(action: () -> Unit) {
        if (hasMicPermission) {
            action()
        } else {
            pendingActionAfterMic = action
            val perms = buildList {
                add(Manifest.permission.RECORD_AUDIO)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !hasNotifPermission) {
                    add(Manifest.permission.POST_NOTIFICATIONS)
                }
            }.toTypedArray()
            permissionLauncher.launch(perms)
        }
    }

    fun requestCameraPermission() {
        permissionLauncher.launch(arrayOf(Manifest.permission.CAMERA))
    }

    fun requestAllStandardPermissions() {
        val perms = buildList {
            add(Manifest.permission.RECORD_AUDIO)
            add(Manifest.permission.CAMERA)
            add(Manifest.permission.READ_CONTACTS)
            add(Manifest.permission.READ_PHONE_STATE)
            add(Manifest.permission.READ_CALL_LOG)
            add(Manifest.permission.CALL_PHONE)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                add(Manifest.permission.ANSWER_PHONE_CALLS)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }.toTypedArray()
        permissionLauncher.launch(perms)
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshDeviceSnapshot()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(Unit) {
        viewModel.refreshDeviceSnapshot(
            hasMic = hasMicPermission,
            hasNotif = hasNotifPermission,
            hasCamera = hasCameraPermission
        )
    }

    LaunchedEffect(bannerMessage) {
        val msg = bannerMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissBanner()
        }
    }

    LaunchedEffect(pendingNavRoute) {
        val route = pendingNavRoute
        if (!route.isNullOrBlank()) {
            viewModel.consumePendingNavRoute()
            try {
                navController.navigate(route) { launchSingleTop = true }
            } catch (_: Throwable) {
            }
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        contentWindowInsets = androidx.compose.foundation.layout.WindowInsets(0, 0, 0, 0)
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            NavHost(
                navController = navController,
                startDestination = AikoRoutes.SPLASH
            ) {
                composable(AikoRoutes.SPLASH) {
                    SplashScreen(
                        onFinished = {
                            navController.navigate(AikoRoutes.LOADING) {
                                popUpTo(AikoRoutes.SPLASH) { inclusive = true }
                            }
                        }
                    )
                }

                composable(AikoRoutes.LOADING) {
                    LoadingScreen(
                        ramLabel = resourceSnapshot.activeEffectiveMode.label,
                        onLoaded = {
                            val next = when {
                                !settings.onboardingCompleted -> AikoRoutes.WELCOME
                                settings.loggedInPhone.isBlank() -> AikoRoutes.LOGIN
                                else -> AikoRoutes.HOME
                            }
                            navController.navigate(next) {
                                popUpTo(AikoRoutes.LOADING) { inclusive = true }
                            }
                        }
                    )
                }

                composable(AikoRoutes.WELCOME) {
                    WelcomeScreen(
                        onGetStarted = {
                            viewModel.completeOnboarding()
                            val next = if (settings.loggedInPhone.isBlank()) AikoRoutes.LOGIN else AikoRoutes.HOME
                            navController.navigate(next) {
                                popUpTo(AikoRoutes.WELCOME) { inclusive = true }
                            }
                        }
                    )
                }

                composable(AikoRoutes.LOGIN) {
                    val adminPinConfigured = settings.adminPinConfigured ||
                        AccountSecurityManager.isValidFourDigitPin(BuildConfig.ADMIN_PIN.trim())
                    PhoneLoginScreen(
                        adminPinConfigured = adminPinConfigured,
                        knownAccounts = allAccounts,
                        isNetworkConnected = isNetworkConnected,
                        loginError = loginError,
                        onRecheckNetwork = { viewModel.refreshNetworkStatus() },
                        onClearError = { viewModel.clearLoginError() },
                        onSubmitLogin = { phone, pinOrPass, confirmSecret ->
                            viewModel.submitPhoneLogin(phone, pinOrPass, confirmSecret) {
                                navController.navigate(AikoRoutes.HOME) {
                                    popUpTo(AikoRoutes.LOGIN) { inclusive = true }
                                }
                            }
                        }
                    )
                }

                composable(AikoRoutes.LOGO) {
                    AikoLogoScreen(onBack = { navController.popBackStack() })
                }

                composable(AikoRoutes.HOME) {
                    MainHomeScreen(
                        settings = settings,
                        currentAccount = currentAccount,
                        runtimeState = runtimeState,
                        notes = notes,
                        flashlightOn = flashlightOn,
                        hasMicPermission = hasMicPermission,
                        pendingCall = pendingCall,
                        onRequestMicPermission = { requestMicAndRun { viewModel.turnAiOn(true) } },
                        onAiOn = { requestMicAndRun { viewModel.turnAiOn(true) } },
                        onStopAi = { viewModel.stopAi() },
                        onPauseResume = { viewModel.pauseOrResumeAi() },
                        onTapToSpeak = { requestMicAndRun { viewModel.tapToSpeak(true) } },
                        onInterruptSpeaking = { viewModel.interruptSpeaking() },
                        onToggleFlashlight = { viewModel.toggleFlashlight() },
                        onNavigate = { route ->
                            if (route != AikoRoutes.HOME) {
                                navController.navigate(route) { launchSingleTop = true }
                            }
                        },
                        onQuickCommand = { cmd -> viewModel.sendTextMessage(cmd) },
                        onAddNote = { content -> viewModel.addNote(content) },
                        onDeleteNote = { id -> viewModel.deleteNote(id) },
                        onConfirmCall = { direct -> viewModel.confirmPendingCall(direct) },
                        onDismissCall = { viewModel.dismissPendingCall() }
                    )
                }

                composable(AikoRoutes.VOICE) {
                    VoiceAssistantScreen(
                        settings = settings,
                        runtimeState = runtimeState,
                        hasMicPermission = hasMicPermission,
                        onRequestMic = { requestMicAndRun { viewModel.tapToSpeak(true) } },
                        onTapToSpeak = { requestMicAndRun { viewModel.tapToSpeak(true) } },
                        onInterruptSpeaking = { viewModel.interruptSpeaking() },
                        onQuickVoiceQuery = { query -> viewModel.sendTextMessage(query, "voice_session") },
                        onStopAi = { viewModel.stopAi() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.CHAT) {
                    ChatScreen(
                        messages = messages,
                        settings = settings,
                        runtimeState = runtimeState,
                        hasMicPermission = hasMicPermission,
                        onRequestMic = { requestMicAndRun { viewModel.tapToSpeak(true) } },
                        onTapMic = { requestMicAndRun { viewModel.tapToSpeak(true) } },
                        onSendMessage = { text -> viewModel.sendTextMessage(text) },
                        onToggleAutoSpeak = { viewModel.setAutoSpeak(it) },
                        onInterruptSpeaking = { viewModel.interruptSpeaking() },
                        onClearHistory = { viewModel.clearAllHistory() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.HISTORY) {
                    HistoryScreen(
                        messages = messages,
                        isAiActive = runtimeState.serviceRunning && !runtimeState.isPaused,
                        onDeleteMessage = { viewModel.deleteChatMessage(it) },
                        onClearAll = { viewModel.clearAllHistory() },
                        onOpenChat = { navController.navigate(AikoRoutes.CHAT) { launchSingleTop = true } },
                        onNavigate = { route ->
                            if (route != AikoRoutes.HISTORY) {
                                navController.navigate(route) { launchSingleTop = true }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.LANGUAGES) {
                    LanguageScreen(
                        settings = settings,
                        languagePacks = languagePacks,
                        downloadingLangCode = downloadingLangCode,
                        onSelectLanguage = { viewModel.selectLanguage(it) },
                        onToggleAutoDetect = { viewModel.setAutoDetectLanguage(it) },
                        onInstallPack = { viewModel.installLanguagePack(it) },
                        onOpenSystemTtsInstaller = { viewModel.openSystemTtsDataInstaller() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.FEMALE_VOICE) {
                    FemaleVoiceScreen(
                        settings = settings,
                        curatedVoices = viewModel.curatedFemaleVoices,
                        systemVoices = systemVoices,
                        isSpeaking = runtimeState.isSpeaking,
                        onSelectVoice = { viewModel.selectVoiceProfile(it) },
                        onPreviewVoice = { viewModel.previewFemaleVoice(it) },
                        onStopSpeaking = { viewModel.interruptSpeaking() },
                        onPitchChange = { viewModel.updateVoicePitch(it) },
                        onSpeedChange = { viewModel.updateSpeechSpeed(it) },
                        onNaturalPausesChange = { viewModel.setNaturalPauses(it) },
                        onAutoSpeakChange = { viewModel.setAutoSpeak(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.MODELS) {
                    AiModelManagerScreen(
                        settings = settings,
                        snapshot = resourceSnapshot,
                        models = models,
                        catalog = viewModel.modelCatalog,
                        downloadProgress = downloadProgress,
                        onSelectPerformanceMode = { viewModel.setPerformanceMode(it) },
                        onActivateModel = { viewModel.activateModel(it) },
                        onDownloadModel = { viewModel.downloadModel(it) },
                        onImportLocalModel = { uri, name -> viewModel.importLocalModel(uri, name) },
                        onDeleteModel = { viewModel.deleteModel(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SERVICE_STATUS) {
                    BackgroundServiceStatusScreen(
                        runtimeState = runtimeState,
                        permissionSnapshot = permissionSnapshot,
                        hasMicPermission = hasMicPermission,
                        onRequestMic = { requestMicAndRun { viewModel.turnAiOn(true) } },
                        onStartAi = { requestMicAndRun { viewModel.turnAiOn(true) } },
                        onPauseResume = { viewModel.pauseOrResumeAi() },
                        onStopAi = { viewModel.stopAi() },
                        onOpenSettingsAction = { viewModel.openSystemSettingsAction(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                // Main Settings Hub + All 14 Settings Pages
                composable(AikoRoutes.SETTINGS) {
                    SettingsScreen(
                        settings = settings,
                        currentAccount = currentAccount,
                        runtimeState = runtimeState,
                        onNavigate = { route ->
                            if (route != AikoRoutes.SETTINGS) {
                                navController.navigate(route) { launchSingleTop = true }
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_ACCOUNT) {
                    AccountSettingsScreen(
                        settings = settings,
                        account = currentAccount,
                        onSaveProfile = { n, e, b -> viewModel.updateUserProfile(n, e, b) },
                        onChangeUserPassword = { c, n, cf -> viewModel.changeUserPassword(c, n, cf) },
                        onChangeAdminPin = { c, n, cf -> viewModel.adminChangePin(c, n, cf) },
                        onLogout = {
                            viewModel.logoutAccount {
                                navController.navigate(AikoRoutes.LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        },
                        onDeleteAccount = {
                            viewModel.deleteCurrentAccount {
                                navController.navigate(AikoRoutes.LOGIN) {
                                    popUpTo(0) { inclusive = true }
                                }
                            }
                        },
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_GENERAL) {
                    GeneralSettingsScreen(
                        settings = settings,
                        onSetAppUiLang = { viewModel.setAppUiLanguage(it) },
                        onSetThemeMode = { viewModel.setThemeMode(it) },
                        onSetAccentColor = { viewModel.setAccentColor(it) },
                        onSetFontScale = { viewModel.setFontScale(it) },
                        onSetAnimations = { viewModel.setAnimationsEnabled(it) },
                        onSetHaptic = { viewModel.setHapticFeedback(it) },
                        onSetFullScreen = { viewModel.setFullScreenMode(it) },
                        onSetAutoStart = { viewModel.setAutoStartOnBoot(it) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_PERSONALIZATION) {
                    PersonalizationSettingsScreen(
                        settings = settings,
                        memoryCount = memoryFacts.size,
                        onSetPersonality = { viewModel.setAiPersonality(it) },
                        onSaveCustomInstructions = { viewModel.saveCustomInstructions(it) },
                        onSetMemoryEnabled = { viewModel.setMemoryEnabled(it) },
                        onSetConversationStyle = { viewModel.setConversationStyle(it) },
                        onSetResponseLength = { viewModel.setResponseLength(it) },
                        onSetDefaultLanguage = { viewModel.selectLanguage(it) },
                        onOpenMemoryManager = { navController.navigate(AikoRoutes.SETTINGS_PRIVACY) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_VOICE) {
                    VoiceSettingsScreen(
                        settings = settings,
                        curatedVoices = viewModel.curatedFemaleVoices,
                        systemVoices = systemVoices,
                        permissions = permissionSnapshot,
                        isSpeaking = runtimeState.isSpeaking,
                        onSelectVoice = { viewModel.selectVoiceProfile(it) },
                        onPreviewVoice = { viewModel.previewFemaleVoice(it) },
                        onStopSpeaking = { viewModel.interruptSpeaking() },
                        onSetGenderPreference = { viewModel.setVoiceGenderPreference(it) },
                        onSpeedChange = { viewModel.updateSpeechSpeed(it) },
                        onPitchChange = { viewModel.updateVoicePitch(it) },
                        onVolumeChange = { viewModel.updateVoiceVolume(it) },
                        onNaturalPausesChange = { viewModel.setNaturalPauses(it) },
                        onSpeechRecognitionChange = { viewModel.setSpeechRecognitionEnabled(it) },
                        onAutoDetectChange = { viewModel.setAutoDetectLanguage(it) },
                        onBackgroundConversationChange = { viewModel.setAlwaysActive(it) },
                        onWakeWordEnabledChange = { viewModel.setWakeWordEnabled(it) },
                        onUpdateWakePhrase = { viewModel.setWakePhrase(it) },
                        onRequestMic = { requestMicAndRun {} },
                        onOpenMicAppSettings = { viewModel.openSystemSettingsAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_AI) {
                    AiSettingsScreen(
                        settings = settings,
                        models = models,
                        resourceSnapshot = resourceSnapshot,
                        memoryCount = memoryFacts.size,
                        onActivateModel = { viewModel.activateModel(it) },
                        onSetOfflineOnly = { viewModel.setOfflineOnly(it) },
                        onSetAllowOnlineModels = { viewModel.setAllowOnlineModels(it) },
                        onSetAutoModelSelection = { viewModel.setAutoModelSelection(it) },
                        onSetPerformanceMode = { viewModel.setPerformanceMode(it) },
                        onSetContextLength = { viewModel.setContextLengthTokens(it) },
                        onSetResponseSpeedMode = { viewModel.setResponseSpeedMode(it) },
                        onSetMemoryEnabled = { viewModel.setMemoryEnabled(it) },
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_LANGUAGES) {
                    LanguageSettingsScreen(
                        settings = settings,
                        languagePacks = languagePacks,
                        downloadingLangCode = downloadingLangCode,
                        onSetSpeechRecLang = { viewModel.setSpeechRecognitionLang(it) },
                        onSetAiResponseLang = { viewModel.selectLanguage(it) },
                        onSetVoiceLang = { viewModel.setVoiceLanguage(it) },
                        onSetAutoDetect = { viewModel.setAutoDetectLanguage(it) },
                        onInstallPack = { viewModel.installLanguagePack(it) },
                        onRemovePack = { viewModel.removeLanguageModel(it) },
                        onOpenTtsInstaller = { viewModel.openSystemTtsDataInstaller() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_NOTIFICATIONS) {
                    NotificationSettingsScreen(
                        settings = settings,
                        permissions = permissionSnapshot,
                        onSetNotificationsEnabled = { viewModel.setNotificationsEnabled(it) },
                        onSetNotifyMessages = { viewModel.setNotifyMessages(it) },
                        onSetNotifyBackground = { viewModel.setNotifyBackgroundStatus(it) },
                        onSetNotifyService = { viewModel.setNotifyServiceEvents(it) },
                        onSetSound = { viewModel.setNotificationSound(it) },
                        onSetVibration = { viewModel.setNotificationVibration(it) },
                        onSetPreview = { viewModel.setNotificationPreview(it) },
                        onOpenSystemNotifications = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                viewModel.openSystemSettingsAction(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            } else {
                                viewModel.openSystemSettingsAction(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                            }
                        },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_BACKGROUND) {
                    BackgroundSettingsScreen(
                        settings = settings,
                        runtimeState = runtimeState,
                        permissions = permissionSnapshot,
                        onStartAi = { requestMicAndRun { viewModel.turnAiOn(true) } },
                        onStopAi = { viewModel.stopAi() },
                        onPauseResumeAi = { viewModel.pauseOrResumeAi() },
                        onSetAlwaysActive = { viewModel.setAlwaysActive(it) },
                        onSetPersistentNotif = { viewModel.setPersistentNotificationEnabled(it) },
                        onOpenBatterySettings = { viewModel.openSystemSettingsAction(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS) },
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }

                val privacyContent: @Composable () -> Unit = {
                    PrivacySecuritySettingsScreen(
                        settings = settings,
                        permissions = permissionSnapshot,
                        memoryFacts = memoryFacts,
                        onToggleSaveHistory = { viewModel.setSaveHistory(it) },
                        onToggleMemory = { viewModel.setMemoryEnabled(it) },
                        onAddMemoryFact = { k, v -> viewModel.addMemoryFact(k, v) },
                        onToggleMemoryFact = { id, en -> viewModel.toggleMemoryFact(id, en) },
                        onDeleteMemoryFact = { viewModel.deleteMemoryFact(it) },
                        onClearAllHistory = { viewModel.clearAllHistory() },
                        onDeleteAllMemory = { viewModel.deleteAllMemoryFacts() },
                        onToggleAppLock = { viewModel.setAppLockEnabled(it) },
                        onSetAppLockPin = { p1, p2 -> viewModel.setAppLockPin(p1, p2) },
                        onTogglePrivacyMode = { viewModel.setPrivacyModeEnabled(it) },
                        onExportUserDataJson = { viewModel.exportUserDataJson() },
                        onRequestMic = { requestMicAndRun {} },
                        onRequestCamera = { requestCameraPermission() },
                        onOpenSettingsAction = { viewModel.openSystemSettingsAction(it) },
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(AikoRoutes.SETTINGS_PRIVACY) { privacyContent() }
                composable(AikoRoutes.PRIVACY) { privacyContent() }

                composable(AikoRoutes.SETTINGS_STORAGE) {
                    StorageSettingsScreen(
                        storage = storageBreakdown,
                        models = models,
                        onRefreshStorage = { viewModel.refreshStorageBreakdown() },
                        onClearCache = { viewModel.clearAppCache() },
                        onDeleteModel = { viewModel.deleteModel(it) },
                        onRemoveUnusedModels = { viewModel.removeUnusedModels() },
                        onDeleteManagedFile = { viewModel.deleteManagedFile(it) },
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_PERFORMANCE) {
                    PerformanceSettingsScreen(
                        settings = settings,
                        snapshot = resourceSnapshot,
                        onSetPerformanceMode = { viewModel.setPerformanceMode(it) },
                        onSetBatterySaver = { viewModel.setBatterySaver(it) },
                        onSetReduceAnimations = { reduce ->
                            viewModel.setReducedMotionEnabled(reduce)
                            viewModel.setAnimationsEnabled(!reduce)
                        },
                        onSetAutoModelSelection = { viewModel.setAutoModelSelection(it) },
                        onSetBgResourceTrim = { viewModel.setBackgroundResourceTrim(it) },
                        onRefreshSnapshot = { viewModel.refreshDeviceSnapshot() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_ACCESSIBILITY) {
                    AccessibilitySettingsScreen(
                        settings = settings,
                        onSetScreenReader = { viewModel.setScreenReaderSupport(it) },
                        onSetLargeText = { viewModel.setLargeTextEnabled(it) },
                        onSetHighContrast = { viewModel.setHighContrastEnabled(it) },
                        onSetVoiceNav = { viewModel.setVoiceNavigationEnabled(it) },
                        onSetSpeechOutput = { viewModel.setAutoSpeak(it) },
                        onSetLargeTouchTargets = { viewModel.setLargeTouchTargetsEnabled(it) },
                        onSetReducedMotion = { viewModel.setReducedMotionEnabled(it) },
                        onOpenAndroidAccessibility = { viewModel.openSystemSettingsAction(Settings.ACTION_ACCESSIBILITY_SETTINGS) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SETTINGS_ADVANCED) {
                    AdvancedSettingsScreen(
                        settings = settings,
                        models = models,
                        resourceSnapshot = resourceSnapshot,
                        activityLogs = activityLogs,
                        diagnosticResults = diagnosticResults,
                        onSetDeveloperMode = { viewModel.setDeveloperModeEnabled(it) },
                        onRunDiagnostics = { viewModel.runAiDiagnostics() },
                        onResetSettings = { viewModel.resetAllSettings() },
                        onExportConfigJson = { viewModel.exportConfigJson() },
                        onNavigate = { route -> navController.navigate(route) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }

                val aboutContent: @Composable () -> Unit = {
                    AboutAikoSettingsScreen(
                        onOpenLogoGallery = { navController.navigate(AikoRoutes.LOGO) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(AikoRoutes.SETTINGS_ABOUT) { aboutContent() }
                composable(AikoRoutes.ABOUT) { aboutContent() }

                composable(AikoRoutes.UPGRADE) {
                    UpgradeProScreen(
                        currentAccount = currentAccount,
                        submissions = userSubmissions,
                        walletTransactions = walletTransactions,
                        onSubmitDepositOrProProof = { uri, amount, type, note ->
                            viewModel.submitDepositOrProProof(uri, amount, type, note)
                        },
                        onBuyProFromWallet = { viewModel.buyProFromWallet() },
                        onShareScreenshot = { path -> viewModel.shareScreenshotToAdmin(path) },
                        onActivateProKey = { key -> viewModel.activateWithOfflineProKey(key) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.ADMIN) {
                    AdminPanelScreen(
                        isAdmin = viewModel.isAdminSession(),
                        accounts = allAccounts,
                        submissions = allSubmissions,
                        onApproveSubmission = { viewModel.adminApproveSubmission(it) },
                        onRejectSubmission = { viewModel.adminRejectSubmission(it) },
                        onCreditUserWallet = { phone, amt, note -> viewModel.adminCreditUserWallet(phone, amt, note) },
                        onSetUserProStatus = { phone, pro -> viewModel.adminSetProForPhone(phone, pro) },
                        onGenerateKey = { phone -> viewModel.adminGenerateKeyForPhone(phone) },
                        onChangeAdminPin = { cur, newP, conf -> viewModel.adminChangePin(cur, newP, conf) },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.PERMISSIONS) {
                    PermissionsCenterScreen(
                        permissions = permissionSnapshot,
                        onRequestRuntimePermissions = { requestAllStandardPermissions() },
                        onOpenSettingsAction = { action -> viewModel.openSystemSettingsAction(action) },
                        onRefreshStatus = { viewModel.refreshDeviceSnapshot() },
                        onBack = { navController.popBackStack() }
                    )
                }

                composable(AikoRoutes.SCREEN_MONITOR) {
                    ScreenMonitorScreen(
                        settings = settings,
                        hasPro = viewModel.hasProAccess(),
                        permissions = permissionSnapshot,
                        screenSnapshot = screenSnapshot,
                        activityLogs = activityLogs,
                        onToggleScreenMonitor = { viewModel.setScreenMonitorEnabled(it) },
                        onToggleAnnounceCaller = { viewModel.setAnnounceIncomingCaller(it) },
                        onToggleFlashlight = { viewModel.toggleFlashlight() },
                        onSetBrightness = { preset -> viewModel.setBrightnessPreset(preset) },
                        onOpenMobileData = { viewModel.openMobileDataSettings() },
                        onReadScreenAloud = { viewModel.readCurrentScreenAloud() },
                        onQuickCommand = { cmd -> viewModel.sendTextMessage(cmd) },
                        onClearActivityLogs = { viewModel.clearActivityLogs() },
                        onOpenPermissions = { navController.navigate(AikoRoutes.PERMISSIONS) { launchSingleTop = true } },
                        onOpenUpgrade = { navController.navigate(AikoRoutes.UPGRADE) { launchSingleTop = true } },
                        onBack = { navController.popBackStack() }
                    )
                }
            }

            // Live Incoming Call Overlay Banner
            if (incomingCall.isRinging) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xEE101C2E),
                    border = BorderStroke(1.dp, ActiveEmerald),
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .statusBarsPadding()
                        .padding(horizontal = 14.dp, vertical = 8.dp)
                        .fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(
                            text = incomingCall.callerName?.let { "Incoming Call: $it" }
                                ?: incomingCall.callerNumber?.let { "Incoming Call: $it" }
                                ?: "Incoming Call",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary
                        )
                        Text(
                            text = incomingCall.announcementText,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.padding(top = 8.dp)
                        ) {
                            Button(
                                onClick = { viewModel.answerIncomingCallNow() },
                                colors = ButtonDefaults.buttonColors(containerColor = ActiveEmerald),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.Call, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Answer")
                            }
                            Button(
                                onClick = { viewModel.declineIncomingCallNow() },
                                colors = ButtonDefaults.buttonColors(containerColor = DangerCrimson),
                                modifier = Modifier.weight(1f)
                            ) {
                                Icon(Icons.Filled.CallEnd, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Decline")
                            }
                        }
                    }
                }
            }

            // 4-Digit App Lock PIN Overlay (if enabled by user in Privacy & Security)
            if (settings.loggedInPhone.isNotBlank() && settings.appLockEnabled && settings.appLockConfigured && !isAppUnlockedSession) {
                var lockPinInput by remember { mutableStateOf("") }
                var lockError by remember { mutableStateOf<String?>(null) }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xF5070512))
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 420.dp),
                        borderColor = ElectricBlue
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Lock, contentDescription = null, tint = ElectricBlue)
                            Spacer(modifier = Modifier.width(10.dp))
                            Text("AIKO AI App Lock", style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Enter your 4-digit App Lock PIN for ${settings.loggedInPhone}.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        OutlinedTextField(
                            value = lockPinInput,
                            onValueChange = {
                                lockPinInput = it.filter { c -> c.isDigit() }.take(4)
                                lockError = null
                            },
                            label = { Text("4-Digit PIN") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        if (!lockError.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(lockError!!, style = MaterialTheme.typography.bodySmall, color = DangerCrimson)
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        NeonGradientButton(
                            text = "Unlock AIKO AI",
                            onClick = {
                                viewModel.unlockAppLock(lockPinInput) { ok ->
                                    if (!ok) {
                                        lockError = "Incorrect 4-digit App Lock PIN."
                                    } else {
                                        lockPinInput = ""
                                    }
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
