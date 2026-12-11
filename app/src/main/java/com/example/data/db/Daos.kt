package com.example.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ChatDao {
    @Query("SELECT * FROM chat_messages ORDER BY timestamp ASC")
    fun observeAllMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages ORDER BY timestamp DESC LIMIT :limit")
    suspend fun getRecentMessages(limit: Int = 12): List<ChatMessageEntity>

    @Query("SELECT * FROM chat_messages WHERE text LIKE '%' || :query || '%' ORDER BY timestamp DESC")
    fun searchMessages(query: String): Flow<List<ChatMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE id = :id")
    suspend fun deleteMessageById(id: Long)

    @Query("DELETE FROM chat_messages")
    suspend fun clearAllMessages()
}

@Dao
interface MemoryDao {
    @Query("SELECT * FROM memory_facts ORDER BY createdAt DESC")
    fun observeAllFacts(): Flow<List<MemoryFactEntity>>

    @Query("SELECT * FROM memory_facts WHERE isEnabled = 1 ORDER BY createdAt DESC")
    suspend fun getEnabledFacts(): List<MemoryFactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFact(fact: MemoryFactEntity): Long

    @Query("UPDATE memory_facts SET isEnabled = :enabled WHERE id = :id")
    suspend fun setFactEnabled(id: Long, enabled: Boolean)

    @Query("DELETE FROM memory_facts WHERE id = :id")
    suspend fun deleteFact(id: Long)

    @Query("DELETE FROM memory_facts")
    suspend fun clearAllFacts()
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY createdAt DESC")
    fun observeAllNotes(): Flow<List<NoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: NoteEntity): Long

    @Query("DELETE FROM notes WHERE id = :id")
    suspend fun deleteNote(id: Long)

    @Query("DELETE FROM notes")
    suspend fun clearAllNotes()
}

@Dao
interface ModelDao {
    @Query("SELECT * FROM installed_models ORDER BY minRamGb ASC")
    fun observeModels(): Flow<List<InstalledModelEntity>>

    @Query("SELECT * FROM installed_models WHERE isActive = 1 LIMIT 1")
    suspend fun getActiveModel(): InstalledModelEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModels(models: List<InstalledModelEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertModel(model: InstalledModelEntity)

    @Query("UPDATE installed_models SET isActive = CASE WHEN modelId = :modelId THEN 1 ELSE 0 END")
    suspend fun setActiveModel(modelId: String)

    @Query("DELETE FROM installed_models WHERE modelId = :modelId")
    suspend fun deleteModel(modelId: String)
}

@Dao
interface LanguagePackDao {
    @Query("SELECT * FROM language_packs ORDER BY englishName ASC")
    fun observeLanguagePacks(): Flow<List<LanguagePackEntity>>

    @Query("SELECT * FROM language_packs WHERE code = :code LIMIT 1")
    suspend fun getLanguagePack(code: String): LanguagePackEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(packs: List<LanguagePackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pack: LanguagePackEntity)
}

@Dao
interface UserAccountDao {
    @Query("SELECT * FROM user_accounts ORDER BY isAdmin DESC, createdAt DESC")
    fun observeAllAccounts(): Flow<List<UserAccountEntity>>

    @Query("SELECT * FROM user_accounts WHERE phoneNumber = :phone LIMIT 1")
    fun observeAccount(phone: String): Flow<UserAccountEntity?>

    @Query("SELECT * FROM user_accounts WHERE phoneNumber = :phone LIMIT 1")
    suspend fun getAccount(phone: String): UserAccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: UserAccountEntity)

    @Query("UPDATE user_accounts SET isProLifetime = :pro, activatedAt = :activatedAt WHERE phoneNumber = :phone")
    suspend fun setProStatus(phone: String, pro: Boolean, activatedAt: Long?)

    @Query("UPDATE user_accounts SET passwordHash = :hash, passwordSalt = :salt WHERE phoneNumber = :phone")
    suspend fun updatePassword(phone: String, hash: String, salt: String)

    @Query("UPDATE user_accounts SET displayName = :displayName, email = :email, bio = :bio WHERE phoneNumber = :phone")
    suspend fun updateProfile(phone: String, displayName: String, email: String, bio: String)

    @Query("UPDATE user_accounts SET walletBalanceNpr = walletBalanceNpr + :deltaNpr WHERE phoneNumber = :phone")
    suspend fun addWalletBalance(phone: String, deltaNpr: Int)

    @Query(
        "UPDATE user_accounts SET walletBalanceNpr = walletBalanceNpr - :priceNpr, isProLifetime = 1, activatedAt = :activatedAt " +
            "WHERE phoneNumber = :phone AND walletBalanceNpr >= :priceNpr"
    )
    suspend fun tryDeductAndActivatePro(phone: String, priceNpr: Int, activatedAt: Long): Int

    @Query("DELETE FROM user_accounts WHERE phoneNumber = :phone")
    suspend fun deleteAccount(phone: String)
}

@Dao
interface PaymentSubmissionDao {
    @Query("SELECT * FROM payment_submissions ORDER BY submittedAt DESC")
    fun observeAllSubmissions(): Flow<List<PaymentSubmissionEntity>>

    @Query("SELECT * FROM payment_submissions WHERE phoneNumber = :phone ORDER BY submittedAt DESC")
    fun observeSubmissionsForPhone(phone: String): Flow<List<PaymentSubmissionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSubmission(submission: PaymentSubmissionEntity): Long

    @Query("UPDATE payment_submissions SET status = :status, reviewedAt = :reviewedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, reviewedAt: Long)

    @Query("DELETE FROM payment_submissions WHERE phoneNumber = :phone")
    suspend fun deleteForPhone(phone: String)
}

@Dao
interface WalletTransactionDao {
    @Query("SELECT * FROM wallet_transactions WHERE phoneNumber = :phone ORDER BY timestamp DESC")
    fun observeForPhone(phone: String): Flow<List<WalletTransactionEntity>>

    @Query("SELECT * FROM wallet_transactions ORDER BY timestamp DESC LIMIT 100")
    fun observeAll(): Flow<List<WalletTransactionEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(tx: WalletTransactionEntity): Long

    @Query("DELETE FROM wallet_transactions WHERE phoneNumber = :phone")
    suspend fun deleteForPhone(phone: String)

    @Transaction
    suspend fun recordAtomicProPurchase(
        userDao: UserAccountDao,
        phone: String,
        priceNpr: Int,
        now: Long
    ): Boolean {
        val updatedRows = userDao.tryDeductAndActivatePro(phone, priceNpr, now)
        if (updatedRows > 0) {
            insert(
                WalletTransactionEntity(
                    phoneNumber = phone,
                    type = "PRO_PURCHASE",
                    amountNpr = -priceNpr,
                    note = "Activated Pro Lifetime Package",
                    timestamp = now
                )
            )
            return true
        }
        return false
    }
}

@Dao
interface AppActivityLogDao {
    @Query("SELECT * FROM app_activity_logs ORDER BY timestamp DESC LIMIT :limit")
    fun observeRecentLogs(limit: Int = 120): Flow<List<AppActivityLogEntity>>

    @Query("SELECT * FROM app_activity_logs WHERE appLabel LIKE '%' || :query || '%' OR summaryText LIKE '%' || :query || '%' OR screenTitle LIKE '%' || :query || '%' ORDER BY timestamp DESC LIMIT :limit")
    fun searchLogs(query: String, limit: Int = 120): Flow<List<AppActivityLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AppActivityLogEntity): Long

    @Query("DELETE FROM app_activity_logs")
    suspend fun clearAllLogs()
}
