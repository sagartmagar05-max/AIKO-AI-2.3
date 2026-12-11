package com.example

import android.app.Application
import android.content.Context
import com.example.ai.ModelDownloadManager
import com.example.ai.OfflineAiEngine
import com.example.data.db.AppDatabase
import com.example.data.db.UserAccountEntity
import com.example.data.prefs.UserPreferencesRepository
import com.example.domain.AccountSecurityManager
import com.example.domain.LanguageCatalog
import com.example.domain.PerformanceOptimizer
import com.example.domain.PhoneCommandExecutor
import com.example.voice.AikoTtsEngine
import com.example.voice.VoiceRecognitionManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(context: Context) {
    val database = AppDatabase.getInstance(context)
    val chatDao = database.chatDao()
    val memoryDao = database.memoryDao()
    val noteDao = database.noteDao()
    val modelDao = database.modelDao()
    val languagePackDao = database.languagePackDao()
    val userAccountDao = database.userAccountDao()
    val paymentSubmissionDao = database.paymentSubmissionDao()
    val walletTransactionDao = database.walletTransactionDao()
    val appActivityLogDao = database.appActivityLogDao()

    val preferencesRepository = UserPreferencesRepository(context)
    val performanceOptimizer = PerformanceOptimizer(context)
    val ttsEngine = AikoTtsEngine(context)
    val voiceManager = VoiceRecognitionManager(context)
    val commandExecutor = PhoneCommandExecutor(context, noteDao)
    val modelManager = ModelDownloadManager(context, modelDao)
    val offlineAiEngine = OfflineAiEngine(
        chatDao = chatDao,
        memoryDao = memoryDao,
        modelDao = modelDao,
        commandExecutor = commandExecutor,
        performanceOptimizer = performanceOptimizer
    )

    private val initScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        initScope.launch {
            modelManager.seedCatalogIfEmpty()
            val existingLangs = languagePackDao.observeLanguagePacks().first()
            if (existingLangs.isEmpty()) {
                languagePackDao.upsertAll(LanguageCatalog.defaultEntities())
            }
            // Seed Lifetime Pro Admin account for 9706845883 (PIN-gated on login)
            val existingAdmin = userAccountDao.getAccount(AccountSecurityManager.ADMIN_PHONE)
            if (existingAdmin == null) {
                userAccountDao.upsertAccount(
                    UserAccountEntity(
                        phoneNumber = AccountSecurityManager.ADMIN_PHONE,
                        isAdmin = true,
                        isProLifetime = true,
                        displayName = "AIKO Admin",
                        freePlanNote = "Admin Lifetime Access • Pro Pre-Activated",
                        activatedAt = System.currentTimeMillis()
                    )
                )
            } else if (!existingAdmin.isProLifetime || !existingAdmin.isAdmin) {
                userAccountDao.upsertAccount(
                    existingAdmin.copy(
                        isAdmin = true,
                        isProLifetime = true,
                        freePlanNote = "Admin Lifetime Access • Pro Pre-Activated",
                        activatedAt = existingAdmin.activatedAt ?: System.currentTimeMillis()
                    )
                )
            }
        }
    }
}

class AikoApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}
