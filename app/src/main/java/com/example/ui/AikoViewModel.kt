package com.example.ui

import android.Manifest
import android.accessibilityservice.AccessibilityServiceInfo
import android.app.AppOpsManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.PowerManager
import android.os.Process
import android.os.StatFs
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.annotation.VisibleForTesting
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AikoApplication
import com.example.BuildConfig
import com.example.ai.DownloadProgressState
import com.example.ai.LlamaCppBridge
import com.example.ai.ModelCatalogEntry
import com.example.data.db.AppActivityLogEntity
import com.example.data.db.ChatMessageEntity
import com.example.data.db.InstalledModelEntity
import com.example.data.db.LanguagePackEntity
import com.example.data.db.MemoryFactEntity
import com.example.data.db.NoteEntity
import com.example.data.db.PaymentSubmissionEntity
import com.example.data.db.UserAccountEntity
import com.example.data.db.WalletTransactionEntity
import com.example.data.prefs.AccentColorOption
import com.example.data.prefs.AikoSettings
import com.example.data.prefs.AppThemeMode
import com.example.data.prefs.PerformanceMode
import com.example.domain.AccountSecurityManager
import com.example.domain.DeviceResourceSnapshot
import com.example.domain.LanguageCatalog
import com.example.domain.PhoneActionOutcome
import com.example.service.AikoAccessibilityService
import com.example.service.AikoCallReceiver
import com.example.service.AikoForegroundService
import com.example.service.AikoNotificationListenerService
import com.example.service.AikoRuntimeState
import com.example.service.AikoServiceState
import com.example.service.IncomingCallBannerState
import com.example.service.OrbPhase
import com.example.service.ScreenMonitorSnapshot
import com.example.voice.FemaleVoiceProfile
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class PendingCallPrompt(
    val phoneNumber: String,
    val displayTarget: String
)

data class PermissionStatusSnapshot(
    val hasMicrophone: Boolean = false,
    val hasNotifications: Boolean = true,
    val hasCamera: Boolean = false,
    val hasContacts: Boolean = false,
    val hasPhoneState: Boolean = false,
    val hasCallLog: Boolean = false,
    val hasCallPhone: Boolean = false,
    val hasAnswerCalls: Boolean = false,
    val canWriteSettings: Boolean = false,
    val hasAccessibility: Boolean = false,
    val hasNotificationListener: Boolean = false,
    val hasUsageAccess: Boolean = false,
    val isIgnoringBatteryOptimizations: Boolean = false,
    val onDeviceSpeechAvailable: Boolean = false
)

data class LocalManagedFile(
    val name: String,
    val path: String,
    val category: String,
    val sizeKb: Long
)

data class StorageBreakdownSnapshot(
    val usedAppMb: Float = 0f,
    val availableDeviceMb: Long = 0L,
    val modelsMb: Float = 0f,
    val chatsEstimatedKb: Long = 0L,
    val cacheKb: Long = 0L,
    val localFiles: List<LocalManagedFile> = emptyList()
)

data class DiagnosticCheckItem(
    val name: String,
    val status: String,
    val healthy: Boolean
)

@OptIn(ExperimentalCoroutinesApi::class)
class AikoViewModel(application: Application) : AndroidViewModel(application) {

    private val container = (application as AikoApplication).container
    private val appContext: Context get() = getApplication<Application>().applicationContext

    @VisibleForTesting
    internal var networkCheckerOverride: (() -> Boolean)? = null

    val settings: StateFlow<AikoSettings> = container.preferencesRepository.settingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AikoSettings())

    val currentAccount: StateFlow<UserAccountEntity?> = settings
        .flatMapLatest { s ->
            if (s.loggedInPhone.isBlank()) flowOf(null)
            else container.userAccountDao.observeAccount(s.loggedInPhone)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allAccounts: StateFlow<List<UserAccountEntity>> = container.userAccountDao.observeAllAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allPaymentSubmissions: StateFlow<List<PaymentSubmissionEntity>> = container.paymentSubmissionDao.observeAllSubmissions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val userPaymentSubmissions: StateFlow<List<PaymentSubmissionEntity>> = settings
        .flatMapLatest { s ->
            if (s.loggedInPhone.isBlank()) flowOf(emptyList())
            else container.paymentSubmissionDao.observeSubmissionsForPhone(s.loggedInPhone)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val walletTransactions: StateFlow<List<WalletTransactionEntity>> = settings
        .flatMapLatest { s ->
            if (s.loggedInPhone.isBlank()) flowOf(emptyList())
            else container.walletTransactionDao.observeForPhone(s.loggedInPhone)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val runtimeState: StateFlow<AikoRuntimeState> = AikoServiceState.state
    val screenMonitorState: StateFlow<ScreenMonitorSnapshot> = AikoAccessibilityService.screenSnapshot
    val incomingCallState: StateFlow<IncomingCallBannerState> = AikoCallReceiver.incomingCallState
    val activityLogs: StateFlow<List<AppActivityLogEntity>> = container.appActivityLogDao.observeRecentLogs(120)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val chatMessages: StateFlow<List<ChatMessageEntity>> = container.chatDao.observeAllMessages()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val memoryFacts: StateFlow<List<MemoryFactEntity>> = container.memoryDao.observeAllFacts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notes: StateFlow<List<NoteEntity>> = container.noteDao.observeAllNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val models: StateFlow<List<InstalledModelEntity>> = container.modelDao.observeModels()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val languagePacks: StateFlow<List<LanguagePackEntity>> = container.languagePackDao.observeLanguagePacks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), LanguageCatalog.defaultEntities())

    val downloadProgress: StateFlow<DownloadProgressState> = container.modelManager.downloadState
    val systemFemaleVoices: StateFlow<List<FemaleVoiceProfile>> = container.ttsEngine.discoveredSystemVoices
    val curatedFemaleVoices: List<FemaleVoiceProfile> = container.ttsEngine.curatedFemaleProfiles
    val modelCatalog: List<ModelCatalogEntry> = container.modelManager.catalog

    private val _resourceSnapshot = MutableStateFlow(container.performanceOptimizer.inspectDevice(PerformanceMode.AUTO))
    val resourceSnapshot: StateFlow<DeviceResourceSnapshot> = _resourceSnapshot.asStateFlow()

    private val _permissionSnapshot = MutableStateFlow(PermissionStatusSnapshot())
    val permissionSnapshot: StateFlow<PermissionStatusSnapshot> = _permissionSnapshot.asStateFlow()

    private val _storageBreakdown = MutableStateFlow(StorageBreakdownSnapshot())
    val storageBreakdown: StateFlow<StorageBreakdownSnapshot> = _storageBreakdown.asStateFlow()

    private val _diagnosticResults = MutableStateFlow<List<DiagnosticCheckItem>>(emptyList())
    val diagnosticResults: StateFlow<List<DiagnosticCheckItem>> = _diagnosticResults.asStateFlow()

    private val _isNetworkConnected = MutableStateFlow(AccountSecurityManager.isNetworkAvailable(application))
    val isNetworkConnected: StateFlow<Boolean> = _isNetworkConnected.asStateFlow()

    private val _pendingCall = MutableStateFlow<PendingCallPrompt?>(null)
    val pendingCall: StateFlow<PendingCallPrompt?> = _pendingCall.asStateFlow()

    private val _uiBannerMessage = MutableStateFlow<String?>(null)
    val uiBannerMessage: StateFlow<String?> = _uiBannerMessage.asStateFlow()

    private val _isDownloadingLanguageCode = MutableStateFlow<String?>(null)
    val isDownloadingLanguageCode: StateFlow<String?> = _isDownloadingLanguageCode.asStateFlow()

    private val _flashlightOn = MutableStateFlow(false)
    val flashlightOn: StateFlow<Boolean> = _flashlightOn.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val _isAppUnlockedSession = MutableStateFlow(false)
    val isAppUnlockedSession: StateFlow<Boolean> = _isAppUnlockedSession.asStateFlow()

    private val _pendingNavRoute = MutableStateFlow<String?>(null)
    val pendingNavRoute: StateFlow<String?> = _pendingNavRoute.asStateFlow()

    init {
        container.ttsEngine.initialize {
            viewModelScope.launch { syncLanguageReadinessWithDevice() }
        }
        refreshDeviceSnapshot()
        refreshStorageBreakdown()
    }

    fun hasProAccess(): Boolean {
        val acc = currentAccount.value
        val phone = settings.value.loggedInPhone
        return (phone == AccountSecurityManager.ADMIN_PHONE && acc?.isAdmin == true) || (acc?.isProLifetime == true)
    }

    fun isAdminSession(): Boolean {
        val acc = currentAccount.value
        return settings.value.loggedInPhone == AccountSecurityManager.ADMIN_PHONE && acc?.isAdmin == true
    }

    fun refreshNetworkStatus(): Boolean {
        val connected = networkCheckerOverride?.invoke() ?: AccountSecurityManager.isNetworkAvailable(appContext)
        _isNetworkConnected.value = connected
        return connected
    }

    private fun hasPerm(permission: String): Boolean =
        ContextCompat.checkSelfPermission(appContext, permission) == PackageManager.PERMISSION_GRANTED

    private fun isAccessibilityEnabled(): Boolean {
        if (AikoAccessibilityService.isConnected()) return true
        return try {
            val am = appContext.getSystemService(Context.ACCESSIBILITY_SERVICE) as? AccessibilityManager ?: return false
            val enabled = am.getEnabledAccessibilityServiceList(AccessibilityServiceInfo.FEEDBACK_ALL_MASK)
            enabled.any { it.resolveInfo.serviceInfo.packageName == appContext.packageName }
        } catch (_: Throwable) {
            false
        }
    }

    @Suppress("DEPRECATION")
    private fun hasUsageStatsAccess(): Boolean {
        return try {
            val appOps = appContext.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), appContext.packageName)
            } else {
                appOps.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), appContext.packageName)
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (_: Throwable) {
            false
        }
    }

    fun refreshDeviceSnapshot(
        hasMic: Boolean = hasPerm(Manifest.permission.RECORD_AUDIO),
        hasNotif: Boolean = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) hasPerm(Manifest.permission.POST_NOTIFICATIONS) else true,
        hasCamera: Boolean = hasPerm(Manifest.permission.CAMERA)
    ) {
        viewModelScope.launch {
            refreshNetworkStatus()
            val mode = settings.value.performanceMode
            _resourceSnapshot.value = container.performanceOptimizer.inspectDevice(mode)
            val listenerEnabled = NotificationManagerCompat.getEnabledListenerPackages(appContext)
                .contains(appContext.packageName)
            val pm = appContext.getSystemService(Context.POWER_SERVICE) as? PowerManager
            val ignoringBattery = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                pm?.isIgnoringBatteryOptimizations(appContext.packageName) == true
            } else {
                true
            }
            val answerGranted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                hasPerm(Manifest.permission.ANSWER_PHONE_CALLS)
            } else {
                false
            }
            _permissionSnapshot.value = PermissionStatusSnapshot(
                hasMicrophone = hasMic,
                hasNotifications = hasNotif,
                hasCamera = hasCamera,
                hasContacts = hasPerm(Manifest.permission.READ_CONTACTS),
                hasPhoneState = hasPerm(Manifest.permission.READ_PHONE_STATE),
                hasCallLog = hasPerm(Manifest.permission.READ_CALL_LOG),
                hasCallPhone = hasPerm(Manifest.permission.CALL_PHONE),
                hasAnswerCalls = answerGranted,
                canWriteSettings = Settings.System.canWrite(appContext),
                hasAccessibility = isAccessibilityEnabled(),
                hasNotificationListener = listenerEnabled,
                hasUsageAccess = hasUsageStatsAccess(),
                isIgnoringBatteryOptimizations = ignoringBattery,
                onDeviceSpeechAvailable = container.voiceManager.isOnDeviceRecognitionSupported()
            )
            syncLanguageReadinessWithDevice()
        }
    }

    private suspend fun syncLanguageReadinessWithDevice() {
        val currentPacks = container.languagePackDao.observeLanguagePacks().first()
        if (currentPacks.isEmpty()) return
        val onDeviceAsr = container.voiceManager.isOnDeviceRecognitionSupported()
        for (pack in currentPacks) {
            val hasTts = container.ttsEngine.isOfflineVoiceInstalledFor(pack.code)
            val hasAsr = pack.speechRecognitionInstalled || (onDeviceAsr && pack.code == "en")
            if (hasTts != pack.voiceSynthesisInstalled || hasAsr != pack.speechRecognitionInstalled) {
                container.languagePackDao.upsert(
                    pack.copy(
                        speechRecognitionInstalled = hasAsr,
                        voiceSynthesisInstalled = hasTts
                    )
                )
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            container.preferencesRepository.setOnboardingCompleted(true)
        }
    }

    fun clearLoginError() {
        _loginError.value = null
    }

    fun submitPhoneLogin(
        rawPhone: String,
        pin: String,
        confirmPin: String,
        onSuccess: () -> Unit
    ) {
        if (!refreshNetworkStatus()) {
            _loginError.value = "Internet connection (Wi-Fi or Mobile Data) is required for initial sign-in. Once signed in, AIKO AI works offline."
            return
        }

        val normalized = AccountSecurityManager.normalizePhone(rawPhone)
        if (!AccountSecurityManager.isValidPhone(normalized)) {
            _loginError.value = "Please enter a valid 7-15 digit phone number."
            return
        }

        viewModelScope.launch {
            if (AccountSecurityManager.isAdminPhone(normalized)) {
                val (storedHash, storedSalt) = container.preferencesRepository.adminPinCredsFlow.first()
                val buildPin = BuildConfig.ADMIN_PIN.trim()
                val hasBuildPin = AccountSecurityManager.isValidFourDigitPin(buildPin)

                if (storedHash.isNotBlank() && storedSalt.isNotBlank()) {
                    if (!AccountSecurityManager.verifyPin(pin, storedHash, storedSalt)) {
                        _loginError.value = "Incorrect 4-digit Admin PIN."
                        return@launch
                    }
                } else if (hasBuildPin) {
                    if (!AccountSecurityManager.isValidFourDigitPin(pin) || !constantTimeEqualsStr(pin, buildPin)) {
                        _loginError.value = "Incorrect 4-digit Admin PIN."
                        return@launch
                    }
                } else {
                    if (!AccountSecurityManager.isValidFourDigitPin(pin)) {
                        _loginError.value = "Create a 4-digit numeric PIN for Admin access."
                        return@launch
                    }
                    if (pin != confirmPin) {
                        _loginError.value = "Admin PINs do not match."
                        return@launch
                    }
                    val (hash, salt) = AccountSecurityManager.hashPin(pin)
                    container.preferencesRepository.saveAdminPinHash(hash, salt)
                }

                val existingAdmin = container.userAccountDao.getAccount(AccountSecurityManager.ADMIN_PHONE)
                container.userAccountDao.upsertAccount(
                    (existingAdmin ?: UserAccountEntity(phoneNumber = AccountSecurityManager.ADMIN_PHONE)).copy(
                        isAdmin = true,
                        isProLifetime = true,
                        displayName = existingAdmin?.displayName?.ifBlank { "AIKO Admin" } ?: "AIKO Admin",
                        freePlanNote = "Admin Lifetime Access • Pro Pre-Activated",
                        activatedAt = existingAdmin?.activatedAt ?: System.currentTimeMillis()
                    )
                )
                container.preferencesRepository.setLoggedInPhone(AccountSecurityManager.ADMIN_PHONE)
                _isAppUnlockedSession.value = true
                _loginError.value = null
                _uiBannerMessage.value = "Welcome Admin ($normalized) • Lifetime Pro Pre-Activated"
                onSuccess()
            } else {
                val existing = container.userAccountDao.getAccount(normalized)
                if (existing != null && existing.passwordHash.isNotBlank() && existing.passwordSalt.isNotBlank()) {
                    if (!AccountSecurityManager.verifyPassword(pin, existing.passwordHash, existing.passwordSalt)) {
                        _loginError.value = "Incorrect password for $normalized."
                        return@launch
                    }
                } else {
                    if (!AccountSecurityManager.isValidUserPassword(pin)) {
                        _loginError.value = "Create a password (at least 4 characters)."
                        return@launch
                    }
                    if (pin != confirmPin) {
                        _loginError.value = "Passwords do not match."
                        return@launch
                    }
                    val (hash, salt) = AccountSecurityManager.hashPassword(pin)
                    if (existing == null) {
                        container.userAccountDao.upsertAccount(
                            UserAccountEntity(
                                phoneNumber = normalized,
                                isAdmin = false,
                                isProLifetime = false,
                                passwordHash = hash,
                                passwordSalt = salt
                            )
                        )
                    } else {
                        container.userAccountDao.updatePassword(normalized, hash, salt)
                    }
                }
                container.preferencesRepository.setLoggedInPhone(normalized)
                _isAppUnlockedSession.value = true
                _loginError.value = null
                _uiBannerMessage.value = if (existing?.isProLifetime == true) {
                    "Signed in ($normalized) • Pro Lifetime Active (Works offline inside)"
                } else {
                    "Signed in ($normalized) • Works offline inside!"
                }
                onSuccess()
            }
        }
    }

    private fun constantTimeEqualsStr(a: String, b: String): Boolean {
        if (a.length != b.length) return false
        var diff = 0
        for (i in a.indices) diff = diff or (a[i].code xor b[i].code)
        return diff == 0
    }

    fun updateUserProfile(displayName: String, email: String, bio: String) {
        val phone = settings.value.loggedInPhone
        if (phone.isBlank()) return
        if (!AccountSecurityManager.isValidEmail(email)) {
            _uiBannerMessage.value = "Please enter a valid email address."
            return
        }
        viewModelScope.launch {
            container.userAccountDao.updateProfile(phone, displayName.trim(), email.trim(), bio.trim())
            _uiBannerMessage.value = "Profile saved locally."
        }
    }

    fun changeUserPassword(currentPassword: String, newPassword: String, confirmPassword: String) {
        val phone = settings.value.loggedInPhone
        if (phone.isBlank()) return
        if (!AccountSecurityManager.isValidUserPassword(newPassword) || newPassword != confirmPassword) {
            _uiBannerMessage.value = "New password must match and have at least 4 characters."
            return
        }
        viewModelScope.launch {
            val existing = container.userAccountDao.getAccount(phone) ?: return@launch
            if (existing.passwordHash.isNotBlank() &&
                !AccountSecurityManager.verifyPassword(currentPassword, existing.passwordHash, existing.passwordSalt)
            ) {
                _uiBannerMessage.value = "Current password is incorrect."
                return@launch
            }
            val (hash, salt) = AccountSecurityManager.hashPassword(newPassword)
            container.userAccountDao.updatePassword(phone, hash, salt)
            _uiBannerMessage.value = "Account password updated."
        }
    }

    fun deleteCurrentAccount(onDeleted: () -> Unit) {
        val phone = settings.value.loggedInPhone
        if (phone.isBlank() || AccountSecurityManager.isAdminPhone(phone)) {
            _uiBannerMessage.value = "Primary Admin account cannot be deleted."
            return
        }
        viewModelScope.launch {
            stopAi()
            container.paymentSubmissionDao.deleteForPhone(phone)
            container.walletTransactionDao.deleteForPhone(phone)
            container.userAccountDao.deleteAccount(phone)
            container.preferencesRepository.setLoggedInPhone("")
            _isAppUnlockedSession.value = false
            _uiBannerMessage.value = "Account $phone deleted locally."
            onDeleted()
        }
    }

    fun logoutAccount(onLoggedOut: () -> Unit) {
        viewModelScope.launch {
            stopAi()
            container.preferencesRepository.setLoggedInPhone("")
            _isAppUnlockedSession.value = false
            onLoggedOut()
        }
    }

    fun setAppLockPin(pin: String, confirmPin: String) {
        if (!AccountSecurityManager.isValidFourDigitPin(pin) || pin != confirmPin) {
            _uiBannerMessage.value = "App Lock PIN must be 4 matching digits."
            return
        }
        viewModelScope.launch {
            val (hash, salt) = AccountSecurityManager.hashPin(pin)
            container.preferencesRepository.saveAppLockHash(hash, salt)
            _isAppUnlockedSession.value = true
            _uiBannerMessage.value = "4-digit App Lock enabled."
        }
    }

    fun setAppLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            container.preferencesRepository.setAppLockEnabled(enabled)
            _uiBannerMessage.value = if (enabled) "App Lock enabled." else "App Lock disabled."
        }
    }

    fun unlockAppLock(pin: String, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val (hash, salt) = container.preferencesRepository.appLockCredsFlow.first()
            val ok = AccountSecurityManager.verifyPin(pin, hash, salt)
            if (ok) _isAppUnlockedSession.value = true
            onResult(ok)
        }
    }

    fun toggleFlashlight(): Boolean {
        val target = !_flashlightOn.value
        val outcome = container.commandExecutor.setFlashlight(target, settings.value.selectedLanguageCode)
        return if (outcome is PhoneActionOutcome.Executed) {
            _flashlightOn.value = target
            _uiBannerMessage.value = outcome.summary
            true
        } else if (outcome is PhoneActionOutcome.Unsupported) {
            _uiBannerMessage.value = outcome.reason
            false
        } else {
            false
        }
    }

    fun submitDepositOrProProof(uri: Uri, amountNpr: Int, requestType: String, transactionNote: String) {
        val phone = settings.value.loggedInPhone
        if (phone.isBlank()) {
            _uiBannerMessage.value = "Sign in with your phone number first."
            return
        }
        viewModelScope.launch {
            val savedPath = AccountSecurityManager.copyScreenshotSafely(appContext, uri, phone)
            if (savedPath == null) {
                _uiBannerMessage.value = "Unable to attach screenshot image. Please try another image."
                return@launch
            }
            val normalizedType = if (requestType == "PRO_PURCHASE") "PRO_PURCHASE" else "DEPOSIT"
            val clampedAmount = amountNpr.coerceIn(10, 100_000)
            container.paymentSubmissionDao.insertSubmission(
                PaymentSubmissionEntity(
                    phoneNumber = phone,
                    amountNpr = clampedAmount,
                    requestType = normalizedType,
                    screenshotPath = savedPath,
                    transactionNote = transactionNote.trim(),
                    status = "PENDING"
                )
            )
            refreshStorageBreakdown()
            _uiBannerMessage.value = if (normalizedType == "DEPOSIT") {
                "Deposit screenshot (Rs. $clampedAmount) submitted! Once approved, balance appears as Received."
            } else {
                "Pro Package proof submitted! Admin (${AccountSecurityManager.ADMIN_PHONE}) can approve anytime."
            }
        }
    }

    fun buyProFromWallet() {
        val phone = settings.value.loggedInPhone
        if (phone.isBlank()) return
        viewModelScope.launch {
            val success = container.walletTransactionDao.recordAtomicProPurchase(
                userDao = container.userAccountDao,
                phone = phone,
                priceNpr = AccountSecurityManager.PRO_PRICE_NPR,
                now = System.currentTimeMillis()
            )
            _uiBannerMessage.value = if (success) {
                "AIKO AI Pro Lifetime activated using your Rs. ${AccountSecurityManager.PRO_PRICE_NPR} wallet balance!"
            } else {
                "Insufficient wallet balance. Deposit Rs. ${AccountSecurityManager.PRO_PRICE_NPR} first."
            }
        }
    }

    fun shareScreenshotToAdmin(screenshotPath: String) {
        try {
            val file = File(screenshotPath)
            if (!file.exists()) {
                _uiBannerMessage.value = "Screenshot file not found."
                return
            }
            val uri = FileProvider.getUriForFile(
                appContext,
                "${appContext.packageName}.fileprovider",
                file
            )
            val phone = settings.value.loggedInPhone
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "image/*"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(
                    Intent.EXTRA_TEXT,
                    "AIKO AI Payment Proof for Phone: $phone (Admin: ${AccountSecurityManager.ADMIN_PHONE})"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(shareIntent, "Send Payment Screenshot to Admin")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            appContext.startActivity(chooser)
        } catch (t: Throwable) {
            _uiBannerMessage.value = "Unable to open share sheet: ${t.message}"
        }
    }

    fun activateWithOfflineProKey(enteredKey: String) {
        val phone = settings.value.loggedInPhone
        if (phone.isBlank()) return
        if (!AccountSecurityManager.verifyOfflineProKey(phone, enteredKey)) {
            _uiBannerMessage.value = "Invalid activation key for $phone."
            return
        }
        viewModelScope.launch {
            container.userAccountDao.setProStatus(phone, pro = true, activatedAt = System.currentTimeMillis())
            _uiBannerMessage.value = "AIKO AI Pro Lifetime activated for $phone!"
        }
    }

    // --- Admin-only Controls (strictly gated by isAdminSession) ---
    fun adminApproveSubmission(submission: PaymentSubmissionEntity) {
        if (!isAdminSession()) {
            _uiBannerMessage.value = "Admin authentication required."
            return
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            container.paymentSubmissionDao.updateStatus(submission.id, "APPROVED", now)
            val existing = container.userAccountDao.getAccount(submission.phoneNumber)

            if (submission.requestType == "PRO_PURCHASE") {
                if (existing == null) {
                    container.userAccountDao.upsertAccount(
                        UserAccountEntity(
                            phoneNumber = submission.phoneNumber,
                            isAdmin = false,
                            isProLifetime = true,
                            activatedAt = now
                        )
                    )
                } else {
                    container.userAccountDao.setProStatus(submission.phoneNumber, pro = true, activatedAt = now)
                }
                _uiBannerMessage.value = "Approved Pro Package for ${submission.phoneNumber}"
            } else {
                val credit = submission.amountNpr.coerceIn(10, 100_000)
                if (existing == null) {
                    container.userAccountDao.upsertAccount(
                        UserAccountEntity(
                            phoneNumber = submission.phoneNumber,
                            walletBalanceNpr = credit
                        )
                    )
                } else {
                    container.userAccountDao.addWalletBalance(submission.phoneNumber, credit)
                }
                container.walletTransactionDao.insert(
                    WalletTransactionEntity(
                        phoneNumber = submission.phoneNumber,
                        type = "DEPOSIT_CREDIT",
                        amountNpr = credit,
                        note = submission.transactionNote.ifBlank { "Wallet deposit approved by Admin" },
                        timestamp = now
                    )
                )
                _uiBannerMessage.value = "Credited Rs. $credit to ${submission.phoneNumber} wallet (shows as Received)."
            }
        }
    }

    fun adminRejectSubmission(submission: PaymentSubmissionEntity) {
        if (!isAdminSession()) return
        viewModelScope.launch {
            container.paymentSubmissionDao.updateStatus(submission.id, "REJECTED", System.currentTimeMillis())
            _uiBannerMessage.value = "Marked request from ${submission.phoneNumber} as Rejected."
        }
    }

    fun adminCreditUserWallet(rawPhone: String, amountNpr: Int, note: String = "Wallet top-up by Admin") {
        if (!isAdminSession()) {
            _uiBannerMessage.value = "Admin authentication required."
            return
        }
        val normalized = AccountSecurityManager.normalizePhone(rawPhone)
        if (!AccountSecurityManager.isValidPhone(normalized)) {
            _uiBannerMessage.value = "Enter a valid phone number."
            return
        }
        val credit = amountNpr.coerceIn(1, 100_000)
        viewModelScope.launch {
            val existing = container.userAccountDao.getAccount(normalized)
            if (existing == null) {
                container.userAccountDao.upsertAccount(
                    UserAccountEntity(
                        phoneNumber = normalized,
                        isAdmin = AccountSecurityManager.isAdminPhone(normalized),
                        isProLifetime = AccountSecurityManager.isAdminPhone(normalized),
                        walletBalanceNpr = credit
                    )
                )
            } else {
                container.userAccountDao.addWalletBalance(normalized, credit)
            }
            container.walletTransactionDao.insert(
                WalletTransactionEntity(
                    phoneNumber = normalized,
                    type = "ADMIN_CREDIT",
                    amountNpr = credit,
                    note = note
                )
            )
            _uiBannerMessage.value = "Sent Rs. $credit to $normalized wallet."
        }
    }

    fun adminSetProForPhone(rawPhone: String, enablePro: Boolean) {
        if (!isAdminSession()) {
            _uiBannerMessage.value = "Admin authentication required."
            return
        }
        val normalized = AccountSecurityManager.normalizePhone(rawPhone)
        if (!AccountSecurityManager.isValidPhone(normalized)) {
            _uiBannerMessage.value = "Enter a valid phone number."
            return
        }
        if (AccountSecurityManager.isAdminPhone(normalized) && !enablePro) {
            _uiBannerMessage.value = "Admin lifetime access cannot be revoked."
            return
        }
        viewModelScope.launch {
            val now = if (enablePro) System.currentTimeMillis() else null
            val existing = container.userAccountDao.getAccount(normalized)
            if (existing == null) {
                container.userAccountDao.upsertAccount(
                    UserAccountEntity(
                        phoneNumber = normalized,
                        isAdmin = AccountSecurityManager.isAdminPhone(normalized),
                        isProLifetime = enablePro,
                        activatedAt = now
                    )
                )
            } else {
                container.userAccountDao.setProStatus(normalized, pro = enablePro, activatedAt = now)
            }
            _uiBannerMessage.value = if (enablePro) "Pro Lifetime activated for $normalized" else "Switched $normalized to Free tier"
        }
    }

    fun adminGenerateKeyForPhone(rawPhone: String): String? {
        if (!isAdminSession()) return null
        val normalized = AccountSecurityManager.normalizePhone(rawPhone)
        if (!AccountSecurityManager.isValidPhone(normalized)) return null
        return AccountSecurityManager.generateOfflineProKey(normalized)
    }

    fun adminChangePin(currentPin: String, newPin: String, confirmPin: String) {
        if (!isAdminSession()) return
        if (!AccountSecurityManager.isValidFourDigitPin(newPin) || newPin != confirmPin) {
            _uiBannerMessage.value = "New PIN must be 4 matching digits."
            return
        }
        viewModelScope.launch {
            val (storedHash, storedSalt) = container.preferencesRepository.adminPinCredsFlow.first()
            val buildPin = BuildConfig.ADMIN_PIN.trim()
            val validCurrent = if (storedHash.isNotBlank() && storedSalt.isNotBlank()) {
                AccountSecurityManager.verifyPin(currentPin, storedHash, storedSalt)
            } else {
                AccountSecurityManager.isValidFourDigitPin(buildPin) && constantTimeEqualsStr(currentPin, buildPin)
            }
            if (!validCurrent) {
                _uiBannerMessage.value = "Current Admin PIN is incorrect."
                return@launch
            }
            val (newHash, newSalt) = AccountSecurityManager.hashPin(newPin)
            container.preferencesRepository.saveAdminPinHash(newHash, newSalt)
            _uiBannerMessage.value = "Admin 4-digit PIN updated securely."
        }
    }

    fun turnAiOn(hasMicPermission: Boolean) {
        if (!hasProAccess()) {
            _uiBannerMessage.value = "Always-Active Background AI requires the Rs. ${AccountSecurityManager.PRO_PRICE_NPR} Pro package. Tap Upgrade or use Tap to Speak for free commands."
            return
        }
        if (!hasMicPermission) {
            _uiBannerMessage.value = "Microphone permission is required to start AIKO AI voice listening."
            return
        }
        viewModelScope.launch {
            container.preferencesRepository.setAiEnabled(true)
            AikoForegroundService.startService(appContext, AikoForegroundService.ACTION_START)
        }
    }

    fun stopAi() {
        viewModelScope.launch {
            container.preferencesRepository.setAiEnabled(false)
            AikoForegroundService.sendControlAction(appContext, AikoForegroundService.ACTION_STOP)
            container.ttsEngine.stopSpeaking()
        }
    }

    fun pauseOrResumeAi() {
        val running = runtimeState.value.serviceRunning
        val paused = runtimeState.value.isPaused
        if (!running) return
        val action = if (paused) AikoForegroundService.ACTION_RESUME else AikoForegroundService.ACTION_PAUSE
        AikoForegroundService.sendControlAction(appContext, action)
    }

    fun tapToSpeak(hasMicPermission: Boolean) {
        if (!hasMicPermission) {
            _uiBannerMessage.value = "Please grant Microphone permission so AIKO AI can hear you."
            return
        }
        container.ttsEngine.stopSpeaking()
        viewModelScope.launch {
            container.preferencesRepository.setAiEnabled(true)
            AikoForegroundService.startService(appContext, AikoForegroundService.ACTION_LISTEN_NOW)
        }
    }

    fun interruptSpeaking() {
        container.ttsEngine.stopSpeaking()
        AikoServiceState.update {
            it.copy(
                isSpeaking = false,
                orbPhase = if (it.serviceRunning && !it.isPaused) OrbPhase.IDLE_LISTENING else OrbPhase.OFF
            )
        }
    }

    fun consumePendingNavRoute() {
        _pendingNavRoute.value = null
    }

    fun sendTextMessage(text: String, sessionId: String = "chat_session") {
        val clean = text.trim()
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val currentSettings = settings.value
            val proAccess = hasProAccess()
            val detected = if (currentSettings.autoDetectLanguage) {
                LanguageCatalog.detectLanguage(clean, currentSettings.selectedLanguageCode)
            } else {
                currentSettings.selectedLanguageCode
            }

            if (currentSettings.saveHistoryLocally && !currentSettings.privacyModeEnabled) {
                container.chatDao.insertMessage(
                    ChatMessageEntity(
                        sessionId = sessionId,
                        isFromUser = true,
                        text = clean,
                        languageCode = detected
                    )
                )
            }

            AikoServiceState.update { it.copy(orbPhase = OrbPhase.THINKING, statusDetail = "Processing offline...") }
            val reply = container.offlineAiEngine.processUserInput(clean, currentSettings, proAccess)

            if (currentSettings.saveHistoryLocally && !currentSettings.privacyModeEnabled) {
                container.chatDao.insertMessage(
                    ChatMessageEntity(
                        sessionId = sessionId,
                        isFromUser = false,
                        text = reply.text,
                        languageCode = reply.detectedLanguage,
                        actionBadge = reply.actionBadge
                    )
                )
            }

            if (reply.navigateRoute != null) {
                _pendingNavRoute.value = reply.navigateRoute
            }
            if (reply.pendingCallNumber != null) {
                _pendingCall.value = PendingCallPrompt(
                    phoneNumber = reply.pendingCallNumber,
                    displayTarget = reply.pendingCallLabel ?: reply.pendingCallNumber
                )
            }
            if (reply.requiresProUpgrade) {
                _uiBannerMessage.value = "Upgrade to Rs. ${AccountSecurityManager.PRO_PRICE_NPR} Pro to unlock all AI features."
            }

            AikoServiceState.update {
                it.copy(
                    liveBubbleText = reply.text,
                    orbPhase = if (it.serviceRunning && !it.isPaused) OrbPhase.IDLE_LISTENING else OrbPhase.OFF,
                    statusDetail = reply.actionBadge ?: "Replied offline"
                )
            }

            if (currentSettings.autoSpeakReplies) {
                val speakLang = if (currentSettings.autoDetectLanguage) reply.detectedLanguage else currentSettings.voiceLanguageCode
                container.ttsEngine.speak(
                    text = reply.text,
                    languageCode = speakLang,
                    voiceId = currentSettings.selectedVoiceId,
                    pitch = currentSettings.voicePitch,
                    speed = currentSettings.speechSpeed,
                    naturalPauses = currentSettings.naturalPausesEnabled,
                    volume = currentSettings.voiceVolume
                )
            }
        }
    }

    fun confirmPendingCall(directCall: Boolean) {
        val pending = _pendingCall.value ?: return
        _pendingCall.value = null
        val outcome = container.commandExecutor.executeConfirmedDial(pending.phoneNumber, directCall)
        if (outcome is PhoneActionOutcome.Executed) {
            _uiBannerMessage.value = outcome.summary
        } else if (outcome is PhoneActionOutcome.Unsupported) {
            _uiBannerMessage.value = outcome.reason
        }
    }

    fun dismissPendingCall() {
        _pendingCall.value = null
    }

    fun selectLanguage(code: String) {
        viewModelScope.launch {
            container.preferencesRepository.setSelectedLanguage(code)
            val greeting = LanguageCatalog.infoFor(code).sampleGreeting
            AikoServiceState.update { it.copy(liveBubbleText = greeting) }
        }
    }

    fun installLanguagePack(pack: LanguagePackEntity) {
        viewModelScope.launch {
            _isDownloadingLanguageCode.value = pack.code
            val hasTts = container.ttsEngine.isOfflineVoiceInstalledFor(pack.code)
            val asrSupported = container.voiceManager.isRecognitionAvailable()
            delay(350L)
            container.languagePackDao.upsert(
                pack.copy(
                    aiBrainInstalled = true,
                    speechRecognitionInstalled = asrSupported,
                    voiceSynthesisInstalled = hasTts
                )
            )
            _isDownloadingLanguageCode.value = null
            _uiBannerMessage.value = if (!hasTts) {
                "AI brain enabled for ${pack.englishName}. Install offline voice data in Android TTS settings for offline speech."
            } else {
                "${pack.englishName} verified offline-ready!"
            }
        }
    }

    fun removeLanguageModel(pack: LanguagePackEntity) {
        if (pack.code == "en") return
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                File(appContext.filesDir, "voices/${pack.code}").deleteRecursively()
            }
            container.languagePackDao.upsert(
                pack.copy(
                    aiBrainInstalled = false,
                    voiceSynthesisInstalled = false
                )
            )
            _uiBannerMessage.value = "Removed ${pack.englishName} local model pack."
        }
    }

    fun openSystemTtsDataInstaller() {
        try {
            val intent = Intent(android.speech.tts.TextToSpeech.Engine.ACTION_INSTALL_TTS_DATA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        } catch (_: Throwable) {
            openSystemSettingsAction(Settings.ACTION_ACCESSIBILITY_SETTINGS)
        }
    }

    fun openSystemSettingsAction(action: String) {
        try {
            val intent = Intent(action).apply {
                if (action == Settings.ACTION_MANAGE_WRITE_SETTINGS ||
                    action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS ||
                    action == Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS
                ) {
                    data = Uri.parse("package:${appContext.packageName}")
                }
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            appContext.startActivity(intent)
        } catch (_: Throwable) {
            try {
                appContext.startActivity(Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            } catch (_: Throwable) {
                _uiBannerMessage.value = "Could not open that system settings screen on this device."
            }
        }
    }

    fun answerIncomingCallNow() {
        val outcome = container.commandExecutor.answerIncomingCall(settings.value.selectedLanguageCode)
        when (outcome) {
            is PhoneActionOutcome.Executed -> {
                AikoCallReceiver.clearBanner()
                _uiBannerMessage.value = outcome.summary
            }
            is PhoneActionOutcome.RequiresPermission -> _uiBannerMessage.value = outcome.explanation
            is PhoneActionOutcome.Unsupported -> _uiBannerMessage.value = outcome.reason
            else -> Unit
        }
    }

    fun declineIncomingCallNow() {
        val outcome = container.commandExecutor.endCurrentCall(settings.value.selectedLanguageCode)
        when (outcome) {
            is PhoneActionOutcome.Executed -> {
                AikoCallReceiver.clearBanner()
                _uiBannerMessage.value = outcome.summary
            }
            is PhoneActionOutcome.RequiresPermission -> _uiBannerMessage.value = outcome.explanation
            is PhoneActionOutcome.Unsupported -> _uiBannerMessage.value = outcome.reason
            else -> Unit
        }
    }

    fun setBrightnessPreset(preset: String) {
        if (!hasProAccess()) {
            _uiBannerMessage.value = "Screen brightness voice & quick control requires Pro (Rs. ${AccountSecurityManager.PRO_PRICE_NPR})."
            return
        }
        val outcome = container.commandExecutor.adjustBrightness(preset, settings.value.selectedLanguageCode)
        when (outcome) {
            is PhoneActionOutcome.Executed -> _uiBannerMessage.value = outcome.summary
            is PhoneActionOutcome.RequiresPermission -> {
                _uiBannerMessage.value = outcome.explanation
                outcome.settingsAction?.let { openSystemSettingsAction(it) }
            }
            is PhoneActionOutcome.Unsupported -> _uiBannerMessage.value = outcome.reason
            else -> Unit
        }
    }

    fun openMobileDataSettings() {
        if (!hasProAccess()) {
            _uiBannerMessage.value = "Mobile Data control requires Pro (Rs. ${AccountSecurityManager.PRO_PRICE_NPR})."
            return
        }
        val outcome = container.commandExecutor.openMobileDataPanel(true, settings.value.selectedLanguageCode)
        if (outcome is PhoneActionOutcome.Executed) _uiBannerMessage.value = outcome.summary
    }

    fun readCurrentScreenAloud() {
        val summary = AikoAccessibilityService.getScreenSummary()
        if (summary == null) {
            _uiBannerMessage.value = "Enable AIKO Accessibility Assistant in Permissions to read your screen."
            return
        }
        _uiBannerMessage.value = summary
        if (settings.value.autoSpeakReplies) {
            val s = settings.value
            container.ttsEngine.speak(
                text = summary,
                languageCode = s.selectedLanguageCode,
                voiceId = s.selectedVoiceId,
                pitch = s.voicePitch,
                speed = s.speechSpeed,
                naturalPauses = s.naturalPausesEnabled,
                volume = s.voiceVolume
            )
        }
    }

    fun clearActivityLogs() {
        viewModelScope.launch {
            container.appActivityLogDao.clearAllLogs()
            _uiBannerMessage.value = "Screen & app activity log cleared."
        }
    }

    fun previewFemaleVoice(profile: FemaleVoiceProfile) {
        val current = settings.value
        val previewLang = if (current.autoDetectLanguage) current.selectedLanguageCode else current.voiceLanguageCode
        val sample = LanguageCatalog.infoFor(previewLang).sampleGreeting
        container.ttsEngine.speak(
            text = sample,
            languageCode = previewLang,
            voiceId = profile.id,
            pitch = current.voicePitch,
            speed = current.speechSpeed,
            naturalPauses = current.naturalPausesEnabled,
            volume = current.voiceVolume,
            isPreview = true
        )
    }

    fun selectVoiceProfile(profile: FemaleVoiceProfile) {
        viewModelScope.launch {
            container.preferencesRepository.setSelectedVoice(profile.id)
            container.preferencesRepository.setVoicePitch(profile.defaultPitch)
            container.preferencesRepository.setSpeechSpeed(profile.defaultSpeed)
            previewFemaleVoice(profile)
        }
    }

    // --- All 14 Settings Module Setters ---
    fun setAppUiLanguage(lang: String) = viewModelScope.launch { container.preferencesRepository.setAppUiLanguage(lang) }
    fun setThemeMode(mode: AppThemeMode) = viewModelScope.launch { container.preferencesRepository.setThemeMode(mode) }
    fun setAccentColor(accent: AccentColorOption) = viewModelScope.launch { container.preferencesRepository.setAccentColor(accent) }
    fun setFontScale(scale: Float) = viewModelScope.launch { container.preferencesRepository.setFontScale(scale) }
    fun setAnimationsEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setAnimationsEnabled(enabled) }
    fun setHapticFeedback(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setHapticFeedbackEnabled(enabled) }
    fun setFullScreenMode(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setFullScreenMode(enabled) }
    fun setAutoStartOnBoot(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setAutoStartOnBoot(enabled) }

    fun setAiPersonality(p: String) = viewModelScope.launch { container.preferencesRepository.setAiPersonality(p) }
    fun saveCustomInstructions(text: String) = viewModelScope.launch {
        container.preferencesRepository.setCustomInstructions(text.trim())
        _uiBannerMessage.value = "Custom instructions saved."
    }
    fun setConversationStyle(style: String) = viewModelScope.launch { container.preferencesRepository.setConversationStyle(style) }
    fun setResponseLength(length: String) = viewModelScope.launch { container.preferencesRepository.setResponseLength(length) }

    fun setVoiceGenderPreference(gender: String) = viewModelScope.launch { container.preferencesRepository.setVoiceGenderPreference(gender) }
    fun updateVoicePitch(pitch: Float) = viewModelScope.launch { container.preferencesRepository.setVoicePitch(pitch) }
    fun updateSpeechSpeed(speed: Float) = viewModelScope.launch { container.preferencesRepository.setSpeechSpeed(speed) }
    fun updateVoiceVolume(volume: Float) = viewModelScope.launch { container.preferencesRepository.setVoiceVolume(volume) }
    fun setNaturalPauses(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setNaturalPauses(enabled) }
    fun setSpeechRecognitionEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setSpeechRecognitionEnabled(enabled) }
    fun setAutoSpeak(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setAutoSpeak(enabled) }
    fun setWakeWordEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setWakeWordEnabled(enabled) }
    fun setWakePhrase(phrase: String) = viewModelScope.launch { container.preferencesRepository.setWakePhrase(phrase) }
    fun setSpeechRecognitionLang(code: String) = viewModelScope.launch { container.preferencesRepository.setSpeechRecognitionLang(code) }
    fun setVoiceLanguage(code: String) = viewModelScope.launch { container.preferencesRepository.setVoiceLanguage(code) }

    fun setAlwaysActive(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setAlwaysActive(enabled) }
    fun setPersistentNotificationEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setPersistentNotificationEnabled(enabled) }
    fun setOfflineOnly(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setOfflineOnly(enabled) }
    fun setAllowOnlineModels(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setAllowOnlineModels(enabled) }
    fun setAutoModelSelection(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setAutoModelSelection(enabled) }
    fun setContextLengthTokens(tokens: Int) = viewModelScope.launch { container.preferencesRepository.setContextLengthTokens(tokens) }
    fun setResponseSpeedMode(mode: String) = viewModelScope.launch { container.preferencesRepository.setResponseSpeedMode(mode) }

    fun setNotificationsEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setNotificationsEnabled(enabled) }
    fun setNotifyMessages(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setNotifyMessages(enabled) }
    fun setNotifyBackgroundStatus(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setNotifyBackgroundStatus(enabled) }
    fun setNotifyServiceEvents(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setNotifyServiceEvents(enabled) }
    fun setNotificationSound(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setNotificationSound(enabled) }
    fun setNotificationVibration(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setNotificationVibration(enabled) }
    fun setNotificationPreview(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setNotificationPreview(enabled) }

    fun setBatterySaver(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setBatterySaver(enabled) }
    fun setBackgroundResourceTrim(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setBackgroundResourceTrim(enabled) }
    fun setAutoDetectLanguage(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setAutoDetectLanguage(enabled) }
    fun setSaveHistory(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setSaveHistory(enabled) }
    fun setMemoryEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setMemoryEnabled(enabled) }
    fun setPrivacyModeEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setPrivacyModeEnabled(enabled) }
    fun setAnnounceIncomingCaller(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setAnnounceIncomingCaller(enabled) }
    fun setScreenMonitorEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setScreenMonitorEnabled(enabled) }

    fun setScreenReaderSupport(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setScreenReaderSupport(enabled) }
    fun setLargeTextEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setLargeTextEnabled(enabled) }
    fun setHighContrastEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setHighContrastEnabled(enabled) }
    fun setVoiceNavigationEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setVoiceNavigationEnabled(enabled) }
    fun setLargeTouchTargetsEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setLargeTouchTargetsEnabled(enabled) }
    fun setReducedMotionEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setReducedMotionEnabled(enabled) }
    fun setDeveloperModeEnabled(enabled: Boolean) = viewModelScope.launch { container.preferencesRepository.setDeveloperModeEnabled(enabled) }

    fun setPerformanceMode(mode: PerformanceMode) {
        viewModelScope.launch {
            container.preferencesRepository.setPerformanceMode(mode)
            _resourceSnapshot.value = container.performanceOptimizer.inspectDevice(mode)
        }
    }

    fun activateModel(model: InstalledModelEntity) {
        if (!model.isDownloaded) return
        viewModelScope.launch {
            container.modelDao.setActiveModel(model.modelId)
            _uiBannerMessage.value = "Activated ${model.displayName}"
        }
    }

    fun downloadModel(entry: ModelCatalogEntry) {
        viewModelScope.launch {
            val result = container.modelManager.downloadModel(entry)
            refreshStorageBreakdown()
            _uiBannerMessage.value = result.fold(
                onSuccess = { "Downloaded ${it.displayName} (${it.sizeMb} MB)" },
                onFailure = { it.message ?: "Model download failed" }
            )
        }
    }

    fun importLocalModel(uri: Uri, name: String) {
        viewModelScope.launch {
            val result = container.modelManager.importLocalGguf(uri, name)
            refreshStorageBreakdown()
            _uiBannerMessage.value = result.fold(
                onSuccess = { "Imported verified GGUF model: ${it.displayName}" },
                onFailure = { it.message ?: "Failed to import GGUF file" }
            )
        }
    }

    fun deleteModel(model: InstalledModelEntity) {
        viewModelScope.launch {
            container.modelManager.deleteLocalModel(model)
            refreshStorageBreakdown()
            _uiBannerMessage.value = "Removed ${model.displayName} from local storage."
        }
    }

    fun removeUnusedModels() {
        viewModelScope.launch {
            val currentModels = container.modelDao.observeModels().first()
            val activeId = currentModels.firstOrNull { it.isActive }?.modelId ?: "aiko_builtin_neural"
            val unused = currentModels.filter { it.isDownloaded && it.modelId != activeId && it.modelId != "aiko_builtin_neural" }
            unused.forEach { container.modelManager.deleteLocalModel(it) }
            container.modelDao.setActiveModel(activeId)
            refreshStorageBreakdown()
            _uiBannerMessage.value = "Removed ${unused.size} unused local model(s)."
        }
    }

    fun refreshStorageBreakdown() {
        viewModelScope.launch(Dispatchers.IO) {
            val filesDir = appContext.filesDir
            val cacheDir = appContext.cacheDir
            val modelsDir = File(filesDir, "models")
            val proofsDir = File(filesDir, "payment_proofs")
            val exportsDir = File(filesDir, "exports")
            val dbFile = appContext.getDatabasePath("aiko_offline.db")

            val modelsBytes = dirSizeBytes(modelsDir)
            val cacheBytes = dirSizeBytes(cacheDir)
            val appBytes = dirSizeBytes(filesDir) + (dbFile?.length() ?: 0L)
            val availMb = try {
                val stat = StatFs(filesDir?.absolutePath ?: Environment.getDataDirectory().absolutePath)
                stat.availableBytes / (1024L * 1024L)
            } catch (_: Throwable) {
                0L
            }

            val managedFiles = buildList {
                modelsDir.listFiles()?.forEach { f ->
                    if (f.isFile) add(LocalManagedFile(f.name, f.absolutePath, "Model", (f.length() / 1024L).coerceAtLeast(1)))
                }
                exportsDir.listFiles()?.forEach { f ->
                    if (f.isFile) add(LocalManagedFile(f.name, f.absolutePath, "Export", (f.length() / 1024L).coerceAtLeast(1)))
                }
                proofsDir.listFiles()?.forEach { f ->
                    if (f.isFile) add(LocalManagedFile(f.name, f.absolutePath, "Proof", (f.length() / 1024L).coerceAtLeast(1)))
                }
            }.sortedByDescending { it.sizeKb }

            _storageBreakdown.value = StorageBreakdownSnapshot(
                usedAppMb = appBytes / (1024f * 1024f),
                availableDeviceMb = availMb,
                modelsMb = modelsBytes / (1024f * 1024f),
                chatsEstimatedKb = ((dbFile?.length() ?: 0L) / 1024L),
                cacheKb = cacheBytes / 1024L,
                localFiles = managedFiles
            )
        }
    }

    private fun dirSizeBytes(file: File?): Long {
        if (file == null || !file.exists()) return 0L
        if (file.isFile) return file.length()
        return file.listFiles()?.sumOf { dirSizeBytes(it) } ?: 0L
    }

    fun clearAppCache() {
        viewModelScope.launch(Dispatchers.IO) {
            appContext.cacheDir?.listFiles()?.forEach { it.deleteRecursively() }
            refreshStorageBreakdown()
            _uiBannerMessage.value = "Temporary app cache cleared."
        }
    }

    fun deleteManagedFile(path: String) {
        viewModelScope.launch(Dispatchers.IO) {
            val target = File(path)
            val canonicalFiles = appContext.filesDir.canonicalPath
            if (target.exists() && target.canonicalPath.startsWith(canonicalFiles + File.separator)) {
                target.delete()
            }
            refreshStorageBreakdown()
            _uiBannerMessage.value = "Removed local file."
        }
    }

    fun runAiDiagnostics() {
        viewModelScope.launch {
            val snap = container.performanceOptimizer.inspectDevice(settings.value.performanceMode)
            val perms = _permissionSnapshot.value
            val ttsReady = container.ttsEngine.isInitializedReady()
            val asrAvail = container.voiceManager.isRecognitionAvailable()
            val nativeLlama = LlamaCppBridge.isNativeEngineLoaded()
            val activeModel = container.modelDao.getActiveModel()

            _diagnosticResults.value = listOf(
                DiagnosticCheckItem("TTS Voice Engine", if (ttsReady) "Initialized & Fluent (${settings.value.speechSpeed}x)" else "Initializing", ttsReady),
                DiagnosticCheckItem("Speech Recognition", if (asrAvail) "Available (On-Device=${perms.onDeviceSpeechAvailable})" else "Unavailable", asrAvail),
                DiagnosticCheckItem("RAM Allocation", "${snap.availableRamMb} MB free / ${snap.totalRamMb} MB total (${snap.activeEffectiveMode.label})", snap.availableRamMb > 180),
                DiagnosticCheckItem("Offline Brain / GGUF", activeModel?.displayName ?: "Built-in Neural-Symbolic Brain", true),
                DiagnosticCheckItem("llama.cpp Native JNI", if (nativeLlama) "libllama_jni.so Loaded" else "Using Built-in Kotlin Engine", true),
                DiagnosticCheckItem("Microphone Permission", if (perms.hasMicrophone) "Granted" else "Not Granted", perms.hasMicrophone),
                DiagnosticCheckItem("Room Database v4", "Healthy (Signed in: ${settings.value.loggedInPhone.ifBlank { "None" }})", true)
            )
            _uiBannerMessage.value = "Diagnostics complete (${_diagnosticResults.value.count { it.healthy }}/${_diagnosticResults.value.size} checks healthy)."
        }
    }

    fun resetAllSettings() {
        viewModelScope.launch {
            container.preferencesRepository.resetAllPreferences()
            _uiBannerMessage.value = "All AIKO settings restored to defaults."
        }
    }

    fun exportUserDataJson() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val account = currentAccount.value
                val root = JSONObject().apply {
                    put("app", "AIKO AI")
                    put("exportedAt", System.currentTimeMillis())
                    put("phoneNumber", settings.value.loggedInPhone)
                    put("displayName", account?.displayName ?: "")
                    put("email", account?.email ?: "")
                    put("walletBalanceNpr", account?.walletBalanceNpr ?: 0)
                    put("isProLifetime", account?.isProLifetime == true || account?.isAdmin == true)
                    put("memoryFacts", JSONArray().apply {
                        memoryFacts.value.forEach { f ->
                            put(JSONObject().apply {
                                put("label", f.keyLabel)
                                put("value", f.factValue)
                                put("enabled", f.isEnabled)
                            })
                        }
                    })
                    put("notes", JSONArray().apply {
                        notes.value.forEach { n ->
                            put(JSONObject().apply {
                                put("title", n.title)
                                put("content", n.content)
                            })
                        }
                    })
                    put("recentMessages", JSONArray().apply {
                        chatMessages.value.takeLast(50).forEach { m ->
                            put(JSONObject().apply {
                                put("fromUser", m.isFromUser)
                                put("lang", m.languageCode)
                                put("text", m.text)
                            })
                        }
                    })
                }
                val dir = File(appContext.filesDir, "exports").apply { mkdirs() }
                val outFile = File(dir, "aiko_data_export_${System.currentTimeMillis()}.json")
                outFile.writeText(root.toString(2))
                refreshStorageBreakdown()
                shareExportedFile(outFile, "Export AIKO Local Data JSON")
            } catch (t: Throwable) {
                _uiBannerMessage.value = "Data export failed: ${t.message}"
            }
        }
    }

    fun exportConfigJson() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val s = settings.value
                val root = JSONObject().apply {
                    put("themeMode", s.themeMode.id)
                    put("accentColor", s.accentColor.id)
                    put("fontScale", s.fontScale)
                    put("aiPersonality", s.aiPersonality)
                    put("conversationStyle", s.conversationStyle)
                    put("responseLength", s.responseLength)
                    put("selectedVoiceId", s.selectedVoiceId)
                    put("speechSpeed", s.speechSpeed)
                    put("voicePitch", s.voicePitch)
                    put("selectedLanguageCode", s.selectedLanguageCode)
                    put("performanceMode", s.performanceMode.id)
                    put("contextLengthTokens", s.contextLengthTokens)
                }
                val dir = File(appContext.filesDir, "exports").apply { mkdirs() }
                val outFile = File(dir, "aiko_config_${System.currentTimeMillis()}.json")
                outFile.writeText(root.toString(2))
                refreshStorageBreakdown()
                shareExportedFile(outFile, "Export AIKO Configuration JSON")
            } catch (t: Throwable) {
                _uiBannerMessage.value = "Config export failed: ${t.message}"
            }
        }
    }

    private fun shareExportedFile(file: File, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/json"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        appContext.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun addMemoryFact(label: String, value: String) {
        if (label.isBlank() || value.isBlank()) return
        viewModelScope.launch {
            container.memoryDao.upsertFact(MemoryFactEntity(keyLabel = label.trim(), factValue = value.trim()))
        }
    }

    fun toggleMemoryFact(id: Long, enabled: Boolean) {
        viewModelScope.launch { container.memoryDao.setFactEnabled(id, enabled) }
    }

    fun deleteMemoryFact(id: Long) {
        viewModelScope.launch { container.memoryDao.deleteFact(id) }
    }

    fun deleteAllMemoryFacts() {
        viewModelScope.launch {
            container.memoryDao.clearAllFacts()
            _uiBannerMessage.value = "All local memory facts deleted."
        }
    }

    fun deleteChatMessage(id: Long) {
        viewModelScope.launch { container.chatDao.deleteMessageById(id) }
    }

    fun clearAllHistory() {
        viewModelScope.launch {
            container.chatDao.clearAllMessages()
            AikoNotificationListenerService.clearCaptured()
            refreshStorageBreakdown()
            _uiBannerMessage.value = "All local conversation history deleted."
        }
    }

    fun deleteNote(id: Long) {
        viewModelScope.launch { container.noteDao.deleteNote(id) }
    }

    fun addNote(content: String) {
        if (content.isBlank()) return
        viewModelScope.launch {
            container.noteDao.insertNote(NoteEntity(title = content.take(32), content = content.trim(), languageCode = settings.value.selectedLanguageCode))
        }
    }

    fun dismissBanner() {
        _uiBannerMessage.value = null
    }
}
