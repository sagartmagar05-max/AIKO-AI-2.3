package com.example

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.example.ai.OfflineAiEngine
import com.example.data.db.AppActivityLogEntity
import com.example.data.db.AppDatabase
import com.example.data.db.PaymentSubmissionEntity
import com.example.data.db.UserAccountEntity
import com.example.data.prefs.AikoSettings
import com.example.data.prefs.PerformanceMode
import com.example.domain.AccountSecurityManager
import com.example.domain.PerformanceOptimizer
import com.example.domain.PhoneCommandExecutor
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [24, 26, 28, 29])
class ExampleRobolectricTest {

    @Test
    fun `manifest targets api 24 through 36 and declares required permissions, services, receivers, and fileprovider`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("AIKO AI", context.getString(R.string.app_name))

        val appInfo = context.applicationInfo
        assertEquals(24, appInfo.minSdkVersion)
        assertEquals(36, appInfo.targetSdkVersion)

        val pkgInfo = context.packageManager.getPackageInfo(
            context.packageName,
            PackageManager.GET_PERMISSIONS or PackageManager.GET_SERVICES or PackageManager.GET_RECEIVERS or PackageManager.GET_PROVIDERS
        )
        val perms = pkgInfo.requestedPermissions?.toSet().orEmpty()
        assertTrue(perms.contains(Manifest.permission.RECORD_AUDIO))
        assertTrue(perms.contains(Manifest.permission.FOREGROUND_SERVICE))
        assertTrue(perms.contains("android.permission.FOREGROUND_SERVICE_MICROPHONE"))
        assertTrue(perms.contains(Manifest.permission.POST_NOTIFICATIONS))
        assertTrue(perms.contains(Manifest.permission.WAKE_LOCK))
        assertTrue(perms.contains(Manifest.permission.READ_CONTACTS))
        assertTrue(perms.contains(Manifest.permission.READ_PHONE_STATE))
        assertTrue(perms.contains(Manifest.permission.READ_CALL_LOG))
        assertTrue(perms.contains(Manifest.permission.ANSWER_PHONE_CALLS))
        assertTrue(perms.contains(Manifest.permission.WRITE_SETTINGS))
        assertTrue(perms.contains(Manifest.permission.CAMERA))
        assertTrue(perms.contains("com.android.alarm.permission.SET_ALARM"))

        val serviceNames = pkgInfo.services?.map { it.name }.orEmpty()
        assertTrue(serviceNames.any { it.endsWith("AikoForegroundService") })
        assertTrue(serviceNames.any { it.endsWith("AikoNotificationListenerService") })
        assertTrue(serviceNames.any { it.endsWith("AikoAccessibilityService") })

        val receiverNames = pkgInfo.receivers?.map { it.name }.orEmpty()
        assertTrue(receiverNames.any { it.endsWith("AikoBootReceiver") })
        assertTrue(receiverNames.any { it.endsWith("AikoCallReceiver") })

        val providerAuthorities = pkgInfo.providers?.mapNotNull { it.authority }.orEmpty()
        assertTrue(providerAuthorities.any { it == "${context.packageName}.fileprovider" })
    }

    @Test
    fun `ram optimizer adapts across 0_5gb to 20gb memory tiers`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val optimizer = PerformanceOptimizer(context)

        assertEquals(PerformanceMode.LITE, optimizer.recommendModeForRam(512L, isLowRam = true))
        assertEquals(PerformanceMode.LITE, optimizer.recommendModeForRam(1024L, isLowRam = false))
        assertEquals(PerformanceMode.LOW_RAM, optimizer.recommendModeForRam(2048L, isLowRam = false))
        assertEquals(PerformanceMode.STANDARD, optimizer.recommendModeForRam(4096L, isLowRam = false))
        assertEquals(PerformanceMode.ADVANCED, optimizer.recommendModeForRam(8192L, isLowRam = false))
        assertEquals(PerformanceMode.PRO, optimizer.recommendModeForRam(16384L, isLowRam = false))

        val snapshot = optimizer.inspectDevice(PerformanceMode.AUTO)
        assertEquals(Build.VERSION.SDK_INT, snapshot.sdkInt)
        assertNotNull(snapshot.activeEffectiveMode)
    }

    @Test
    fun `offline ai brain enforces free tier vs pro brightness, call-by-name, and social commands`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getInstance(context)
        val optimizer = PerformanceOptimizer(context)
        val executor = PhoneCommandExecutor(context, db.noteDao())
        val brain = OfflineAiEngine(db.chatDao(), db.memoryDao(), db.modelDao(), executor, optimizer)

        runBlocking {
            // Free tier allows Time/Date and Batti/Flashlight
            val freeTime = brain.processUserInput("What time is it?", AikoSettings(selectedLanguageCode = "en"), hasFullProAccess = false)
            assertFalse(freeTime.requiresProUpgrade)
            assertTrue(freeTime.actionBadge?.contains("Time") == true)

            val freeBatti = brain.processUserInput("Batti on", AikoSettings(selectedLanguageCode = "ne"), hasFullProAccess = false)
            assertFalse(freeBatti.requiresProUpgrade)

            // Free tier gates Calculator / Brightness / Social to Rs. 980 Pro
            val gatedCalc = brain.processUserInput("25 times 4", AikoSettings(selectedLanguageCode = "en"), hasFullProAccess = false)
            assertTrue(gatedCalc.requiresProUpgrade)
            assertTrue(gatedCalc.text.contains("980"))

            // Pro/Admin tier adjusts Brightness when System write is permitted (Robolectric default) or prompts for permission
            val brightReply = brain.processUserInput("Brightness high", AikoSettings(selectedLanguageCode = "en"), hasFullProAccess = true)
            assertTrue(
                brightReply.actionBadge?.startsWith("Brightness") == true ||
                    brightReply.permissionHintAction == Settings.ACTION_MANAGE_WRITE_SETTINGS
            )

            // Pro/Admin tier checks Call by Name -> asks for Contacts permission cleanly when not granted
            val callNameReply = brain.processUserInput("Call Ram", AikoSettings(selectedLanguageCode = "en"), hasFullProAccess = true)
            assertEquals("Contacts", callNameReply.actionBadge)

            // Pro/Admin tier checks Social Scroll / Like -> asks for Accessibility Assistant when not connected
            val socialReply = brain.processUserInput("Like post", AikoSettings(selectedLanguageCode = "en"), hasFullProAccess = true)
            assertEquals(Settings.ACTION_ACCESSIBILITY_SETTINGS, socialReply.permissionHintAction)

            // Pro/Admin tier unlocks full Calculator, multilingual AI, memory, and notes
            val calcReply = brain.processUserInput("25 times 4", AikoSettings(selectedLanguageCode = "en"), hasFullProAccess = true)
            assertTrue(calcReply.text.contains("100"))
            assertFalse(calcReply.requiresProUpgrade)

            val memoryReply = brain.processUserInput("My name is Sagar", AikoSettings(selectedLanguageCode = "en", memoryEnabled = true), hasFullProAccess = true)
            assertEquals("Local Memory", memoryReply.actionBadge)

            val recallReply = brain.processUserInput("What is my name?", AikoSettings(selectedLanguageCode = "en", memoryEnabled = true), hasFullProAccess = true)
            assertTrue(recallReply.text.contains("Sagar"))

            val noteReply = brain.processUserInput("Create note test offline storage", AikoSettings(selectedLanguageCode = "en"), hasFullProAccess = true)
            assertEquals("Note Saved", noteReply.actionBadge)

            val navReply = brain.processUserInput("Open voice settings", AikoSettings(voiceNavigationEnabled = true), hasFullProAccess = false)
            assertEquals("settings_voice", navReply.navigateRoute)
        }
    }

    @Test
    fun `pbkdf2 password hashing, wallet deposit, atomic pro activation, profile edits, and activity logs work cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = AppDatabase.getInstance(context)

        val (pinHash, pinSalt) = AccountSecurityManager.hashPin("2468")
        assertTrue(AccountSecurityManager.verifyPin("2468", pinHash, pinSalt))
        assertFalse(AccountSecurityManager.verifyPin("0000", pinHash, pinSalt))

        val (passHash, passSalt) = AccountSecurityManager.hashPassword("mySecret99")
        assertTrue(AccountSecurityManager.verifyPassword("mySecret99", passHash, passSalt))
        assertFalse(AccountSecurityManager.verifyPassword("wrong", passHash, passSalt))

        runBlocking {
            val admin = UserAccountEntity(
                phoneNumber = AccountSecurityManager.ADMIN_PHONE,
                isAdmin = true,
                isProLifetime = true,
                displayName = "AIKO Admin",
                activatedAt = 1000L
            )
            val customer = UserAccountEntity(
                phoneNumber = "9801234567",
                isAdmin = false,
                isProLifetime = false,
                passwordHash = passHash,
                passwordSalt = passSalt
            )
            db.userAccountDao().upsertAccount(admin)
            db.userAccountDao().upsertAccount(customer)

            val loadedCustomer = db.userAccountDao().getAccount("9801234567")
            assertNotNull(loadedCustomer)
            assertTrue(AccountSecurityManager.verifyPassword("mySecret99", loadedCustomer!!.passwordHash, loadedCustomer.passwordSalt))

            // Profile edit
            db.userAccountDao().updateProfile("9801234567", "Sagar", "sagar@example.com", "Offline fan")
            assertEquals("Sagar", db.userAccountDao().getAccount("9801234567")?.displayName)

            // Deposit submission -> credit wallet -> atomic Pro self-activation
            val submissionId = db.paymentSubmissionDao().insertSubmission(
                PaymentSubmissionEntity(
                    phoneNumber = "9801234567",
                    amountNpr = 1200,
                    requestType = "DEPOSIT",
                    screenshotPath = "/tmp/proof.jpg",
                    transactionNote = "Wallet top-up",
                    status = "PENDING"
                )
            )
            db.paymentSubmissionDao().updateStatus(submissionId, "APPROVED", 2000L)
            db.userAccountDao().addWalletBalance("9801234567", 1200)
            assertEquals(1200, db.userAccountDao().getAccount("9801234567")?.walletBalanceNpr)

            val bought = db.walletTransactionDao().recordAtomicProPurchase(
                userDao = db.userAccountDao(),
                phone = "9801234567",
                priceNpr = AccountSecurityManager.PRO_PRICE_NPR,
                now = 3000L
            )
            assertTrue(bought)
            val updatedCustomer = db.userAccountDao().getAccount("9801234567")!!
            assertTrue(updatedCustomer.isProLifetime)
            assertEquals(220, updatedCustomer.walletBalanceNpr)

            val txs = db.walletTransactionDao().observeForPhone("9801234567").first()
            assertTrue(txs.any { it.type == "PRO_PURCHASE" && it.amountNpr == -980 })

            db.appActivityLogDao().insertLog(
                AppActivityLogEntity(
                    packageName = "com.whatsapp",
                    appLabel = "WhatsApp",
                    screenTitle = "Chat with Ram",
                    summaryText = "Sent reply",
                    actionType = "SOCIAL"
                )
            )
            val logs = db.appActivityLogDao().observeRecentLogs(10).first()
            assertTrue(logs.any { it.appLabel == "WhatsApp" && it.actionType == "SOCIAL" })
            db.appActivityLogDao().clearAllLogs()
            assertTrue(db.appActivityLogDao().observeRecentLogs(10).first().isEmpty())
        }
    }
}
