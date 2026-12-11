package com.example

import com.example.ai.LlamaCppBridge
import com.example.data.db.LanguagePackEntity
import com.example.data.prefs.PerformanceMode
import com.example.domain.AccountSecurityManager
import com.example.domain.LanguageCatalog
import com.example.domain.MathEvaluator
import com.example.service.AikoCallReceiver
import com.example.voice.VoiceRecognitionManager
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder

class AikoCoreUnitTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun `math evaluator computes spoken and symbolic expressions safely`() {
        assertEquals(100.0, MathEvaluator.tryEvaluateSpokenOrText("25 times 4")!!, 0.001)
        assertEquals(15.0, MathEvaluator.tryEvaluateSpokenOrText("10 + 20 / 4")!!, 0.001)
        assertEquals("100", MathEvaluator.formatResult(100.0))
        assertNull(MathEvaluator.tryEvaluateSpokenOrText("10 / 0"))
        assertNull(MathEvaluator.tryEvaluateSpokenOrText("hello aiko"))
    }

    @Test
    fun `language catalog detects scripts accurately and checks 3-part offline readiness`() {
        assertEquals("ne", LanguageCatalog.detectLanguage("नमस्कार Aiko, तपाईं कस्तो हुनुहुन्छ?", "en"))
        assertEquals("hi", LanguageCatalog.detectLanguage("नमस्ते मैं ठीक हूँ", "en"))
        assertEquals("ja", LanguageCatalog.detectLanguage("こんにちは", "en"))
        assertEquals("ko", LanguageCatalog.detectLanguage("안녕하세요", "en"))
        assertEquals("zh", LanguageCatalog.detectLanguage("你好世界", "en"))
        assertEquals("ar", LanguageCatalog.detectLanguage("مرحبا كيف حالك", "en"))
        assertEquals("bn", LanguageCatalog.detectLanguage("নমস্কার কেমন আছেন", "en"))

        val partialPack = LanguagePackEntity(
            code = "ne",
            nativeName = "नेपाली",
            englishName = "Nepali",
            localeTag = "ne-NP",
            speechRecognitionInstalled = true,
            aiBrainInstalled = true,
            voiceSynthesisInstalled = false
        )
        assertFalse(partialPack.isOfflineReady)

        val fullPack = partialPack.copy(voiceSynthesisInstalled = true)
        assertTrue(fullPack.isOfflineReady)
    }

    @Test
    fun `wake phrase detector matches and strips Hey Aiko cleanly`() {
        assertTrue(VoiceRecognitionManager.matchesWakePhrase("Hey Aiko open YouTube", "Hey Aiko"))
        assertEquals("open YouTube", VoiceRecognitionManager.stripWakePhrase("Hey Aiko, open YouTube", "Hey Aiko"))
        assertFalse(VoiceRecognitionManager.matchesWakePhrase("turn off the lights", "Hey Aiko"))
    }

    @Test
    fun `gguf inspector validates real magic bytes and rejects invalid files`() {
        val validFile = tempFolder.newFile("valid.gguf")
        val header = ByteBuffer.allocate(24).order(ByteOrder.LITTLE_ENDIAN)
        header.put("GGUF".toByteArray(Charsets.US_ASCII))
        header.putInt(3)
        header.putLong(42L)
        header.putLong(12L)
        FileOutputStream(validFile).use { it.write(header.array()) }

        val validResult = LlamaCppBridge.inspectGgufFile(validFile)
        assertTrue(validResult.isValidGguf)
        assertEquals(3, validResult.version)
        assertEquals(42L, validResult.tensorCount)

        val invalidFile = tempFolder.newFile("fake.gguf")
        invalidFile.writeText("NOT_A_GGUF_MODEL")
        assertFalse(LlamaCppBridge.inspectGgufFile(invalidFile).isValidGguf)
    }

    @Test
    fun `performance modes cover 0_5gb to 20gb ram spectrum`() {
        assertNotNull(PerformanceMode.fromId("lite"))
        assertNotNull(PerformanceMode.fromId("low_ram"))
        assertNotNull(PerformanceMode.fromId("standard"))
        assertNotNull(PerformanceMode.fromId("advanced"))
        assertNotNull(PerformanceMode.fromId("pro"))
    }

    @Test
    fun `account security manager enforces admin phone 9706845883, pin, email, and password rules`() {
        assertEquals("9706845883", AccountSecurityManager.ADMIN_PHONE)
        assertEquals(980, AccountSecurityManager.PRO_PRICE_NPR)
        assertTrue(AccountSecurityManager.isAdminPhone(AccountSecurityManager.normalizePhone("+977 9706845883")))
        assertFalse(AccountSecurityManager.isAdminPhone(AccountSecurityManager.normalizePhone("9706844883")))
        assertFalse(AccountSecurityManager.isAdminPhone(AccountSecurityManager.normalizePhone("9800000001")))
        assertTrue(AccountSecurityManager.isValidFourDigitPin("1234"))
        assertFalse(AccountSecurityManager.isValidFourDigitPin("123"))
        assertFalse(AccountSecurityManager.isValidFourDigitPin("12a4"))
        assertTrue(AccountSecurityManager.isValidUserPassword("pass123"))
        assertFalse(AccountSecurityManager.isValidUserPassword("123"))
        assertTrue(AccountSecurityManager.isValidEmail(""))
        assertTrue(AccountSecurityManager.isValidEmail("user@example.com"))
        assertFalse(AccountSecurityManager.isValidEmail("bad-email"))
    }

    @Test
    fun `offline pro key is deterministic per phone number and rejects wrong numbers`() {
        val keyA = AccountSecurityManager.generateOfflineProKey("9801112233")
        val keyB = AccountSecurityManager.generateOfflineProKey("+977-9801112233")
        val keyOther = AccountSecurityManager.generateOfflineProKey("9809998877")

        assertTrue(keyA.startsWith("AIKO-"))
        assertEquals(keyA, keyB)
        assertNotEquals(keyA, keyOther)
        assertTrue(AccountSecurityManager.verifyOfflineProKey("9801112233", keyA.lowercase()))
        assertFalse(AccountSecurityManager.verifyOfflineProKey("9809998877", keyA))
    }

    @Test
    fun `incoming caller announcement speaks contact name or unknown phone number`() {
        val namedNepali = AikoCallReceiver.buildAnnouncement("Sagar", "9801112233", "ne")
        assertTrue(namedNepali.contains("Sagar"))

        val unknownEnglish = AikoCallReceiver.buildAnnouncement(null, "9801112233", "en")
        assertTrue(unknownEnglish.contains("9 8 0"))

        val unknownNepali = AikoCallReceiver.buildAnnouncement(null, "9801112233", "ne")
        assertTrue(unknownNepali.contains("9 8 0"))
    }
}
