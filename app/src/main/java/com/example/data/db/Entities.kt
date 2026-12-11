package com.example.data.db

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: String,
    val isFromUser: Boolean,
    val text: String,
    val languageCode: String,
    val actionBadge: String? = null,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "memory_facts")
data class MemoryFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val keyLabel: String,
    val factValue: String,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes")
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val languageCode: String = "en",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "installed_models")
data class InstalledModelEntity(
    @PrimaryKey val modelId: String,
    val displayName: String,
    val fileName: String,
    val localPath: String,
    val sizeMb: Int,
    val quantization: String,
    val minRamGb: Float,
    val isDownloaded: Boolean,
    val isActive: Boolean,
    val ggufVerified: Boolean = false,
    val installedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "language_packs")
data class LanguagePackEntity(
    @PrimaryKey val code: String,
    val nativeName: String,
    val englishName: String,
    val localeTag: String,
    val speechRecognitionInstalled: Boolean,
    val aiBrainInstalled: Boolean,
    val voiceSynthesisInstalled: Boolean,
    val piperVoiceFile: String? = null,
    val sizeMb: Int = 45
) {
    val isOfflineReady: Boolean
        get() = speechRecognitionInstalled && aiBrainInstalled && voiceSynthesisInstalled
}

@Entity(tableName = "user_accounts")
data class UserAccountEntity(
    @PrimaryKey val phoneNumber: String,
    val isAdmin: Boolean = false,
    val isProLifetime: Boolean = false,
    val freePlanNote: String = "Free: Time/Date, Flashlight ON/OFF, Open Apps",
    val passwordHash: String = "",
    val passwordSalt: String = "",
    val displayName: String = "",
    val email: String = "",
    val bio: String = "",
    val walletBalanceNpr: Int = 0,
    val activatedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "payment_submissions")
data class PaymentSubmissionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phoneNumber: String,
    val amountNpr: Int = 980,
    val requestType: String = "DEPOSIT", // DEPOSIT or PRO_PURCHASE
    val screenshotPath: String,
    val transactionNote: String = "",
    val status: String = "PENDING", // PENDING, APPROVED, REJECTED
    val submittedAt: Long = System.currentTimeMillis(),
    val reviewedAt: Long? = null
)

@Entity(tableName = "wallet_transactions")
data class WalletTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val phoneNumber: String,
    val type: String, // DEPOSIT_CREDIT, PRO_PURCHASE, ADMIN_CREDIT
    val amountNpr: Int,
    val note: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "app_activity_logs")
data class AppActivityLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val packageName: String,
    val appLabel: String,
    val screenTitle: String,
    val summaryText: String,
    val actionType: String = "SCREEN", // SCREEN, CLICK, CALL, VOICE, SOCIAL
    val timestamp: Long = System.currentTimeMillis()
)
