package com.example.ai

import com.example.data.db.ChatDao
import com.example.data.db.ChatMessageEntity
import com.example.data.db.MemoryDao
import com.example.data.db.MemoryFactEntity
import com.example.data.db.ModelDao
import com.example.data.prefs.AikoSettings
import com.example.domain.AccountSecurityManager
import com.example.domain.LanguageCatalog
import com.example.domain.PerformanceOptimizer
import com.example.domain.PhoneActionOutcome
import com.example.domain.PhoneCommandExecutor
import java.io.File

data class AiReply(
    val text: String,
    val detectedLanguage: String,
    val actionBadge: String? = null,
    val pendingCallNumber: String? = null,
    val pendingCallLabel: String? = null,
    val permissionHintAction: String? = null,
    val requiresProUpgrade: Boolean = false,
    val navigateRoute: String? = null
)

class OfflineAiEngine(
    private val chatDao: ChatDao,
    private val memoryDao: MemoryDao,
    private val modelDao: ModelDao,
    private val commandExecutor: PhoneCommandExecutor,
    private val performanceOptimizer: PerformanceOptimizer
) {

    suspend fun processUserInput(
        rawInput: String,
        settings: AikoSettings,
        hasFullProAccess: Boolean = true
    ): AiReply {
        val cleanInput = rawInput.trim()
        if (cleanInput.isEmpty()) {
            return AiReply("Please speak or type something so I can assist you.", settings.selectedLanguageCode)
        }

        val resolvedLang = if (settings.autoDetectLanguage) {
            LanguageCatalog.detectLanguage(cleanInput, settings.selectedLanguageCode)
        } else {
            settings.selectedLanguageCode
        }

        // Voice Navigation inside AIKO AI (when enabled)
        if (settings.voiceNavigationEnabled) {
            val navRoute = matchInternalVoiceNavigation(cleanInput.lowercase())
            if (navRoute != null) {
                return AiReply(
                    text = "Opening ${navRoute.second}.",
                    detectedLanguage = resolvedLang,
                    actionBadge = "Voice Navigation",
                    navigateRoute = navRoute.first
                )
            }
        }

        // Always allow Free tier actions (Time/Date, Flashlight ON/OFF, Open Apps)
        if (!hasFullProAccess) {
            when (val freeOutcome = commandExecutor.tryExecuteFreeOnly(cleanInput, resolvedLang)) {
                is PhoneActionOutcome.Executed -> {
                    return AiReply(
                        text = freeOutcome.summary,
                        detectedLanguage = resolvedLang,
                        actionBadge = "${freeOutcome.badge} (Free)"
                    )
                }
                is PhoneActionOutcome.Unsupported -> {
                    return AiReply(
                        text = freeOutcome.reason,
                        detectedLanguage = resolvedLang,
                        actionBadge = "Action Info"
                    )
                }
                else -> {
                    val upgradeText = when (resolvedLang) {
                        "ne" -> "निःशुल्क (Free) प्लानमा समय, फ्ल्यास लाइट अन/अफ र एप खोल्ने सुविधा मात्र उपलब्ध छ। सबै AI च्याट र फोन कन्ट्रोल सुविधा खोल्न कृपया रु. ${AccountSecurityManager.PRO_PRICE_NPR} को Pro प्याकेज किन्नुहोस्।"
                        "hi" -> "फ्री प्लान में केवल समय, फ्लैशलाइट ऑन/ऑफ और ऐप खोलने की सुविधा है। सभी फीचर्स के लिए कृपया ₹${AccountSecurityManager.PRO_PRICE_NPR} का Pro पैकेज खरीदें।"
                        else -> "Free tier includes Time, Flashlight ON/OFF, and Opening Apps. Upgrade to the Rs. ${AccountSecurityManager.PRO_PRICE_NPR} Pro package to unlock full AI chat, always-active background mode, and all phone controls."
                    }
                    return AiReply(
                        text = upgradeText,
                        detectedLanguage = resolvedLang,
                        actionBadge = "Pro Required (Rs. ${AccountSecurityManager.PRO_PRICE_NPR})",
                        requiresProUpgrade = true
                    )
                }
            }
        }

        // 1. Check for explicit user-controlled memory storage commands
        if (settings.memoryEnabled && !settings.privacyModeEnabled) {
            val memorySaved = tryStoreUserMemory(cleanInput, resolvedLang)
            if (memorySaved != null) {
                return AiReply(
                    text = memorySaved,
                    detectedLanguage = resolvedLang,
                    actionBadge = "Local Memory"
                )
            }
        }

        // 2. Try authorized Android phone controls
        when (val actionResult = commandExecutor.tryExecute(cleanInput, resolvedLang)) {
            is PhoneActionOutcome.Executed -> {
                return AiReply(
                    text = actionResult.summary,
                    detectedLanguage = resolvedLang,
                    actionBadge = actionResult.badge
                )
            }
            is PhoneActionOutcome.RequiresCallConfirmation -> {
                val promptMsg = when (resolvedLang) {
                    "ne" -> "${actionResult.displayTarget} लाई कल गर्न चाहनुहुन्छ? कृपया पुष्टि गर्नुहोस्।"
                    "hi" -> "क्या आप ${actionResult.displayTarget} को कॉल करना चाहते हैं? कृपया पुष्टि करें।"
                    else -> "Confirm calling ${actionResult.displayTarget}? Tap Confirm below to dial."
                }
                return AiReply(
                    text = promptMsg,
                    detectedLanguage = resolvedLang,
                    actionBadge = "Call Confirmation",
                    pendingCallNumber = actionResult.phoneNumber,
                    pendingCallLabel = actionResult.displayTarget
                )
            }
            is PhoneActionOutcome.RequiresPermission -> {
                return AiReply(
                    text = actionResult.explanation,
                    detectedLanguage = resolvedLang,
                    actionBadge = actionResult.permissionName,
                    permissionHintAction = actionResult.settingsAction
                )
            }
            is PhoneActionOutcome.Unsupported -> {
                return AiReply(
                    text = actionResult.reason,
                    detectedLanguage = resolvedLang,
                    actionBadge = "Action Info"
                )
            }
            PhoneActionOutcome.NotACommand -> Unit
        }

        // 3. Build session context + enabled user local memory
        val snapshot = performanceOptimizer.inspectDevice(settings.performanceMode)
        val historyCount = when (settings.responseSpeedMode) {
            "Fast" -> 4
            "Detailed" -> snapshot.activeEffectiveMode.maxHistoryTurns
            else -> (snapshot.activeEffectiveMode.maxHistoryTurns / 2).coerceAtLeast(4)
        }
        val recentTurns = chatDao.getRecentMessages(historyCount).reversed()
        val memoryFacts = if (settings.memoryEnabled) memoryDao.getEnabledFacts() else emptyList()

        // 4. Attempt native llama.cpp GGUF inference if both native library and verified GGUF file are present
        val activeModel = modelDao.getActiveModel()
        if (activeModel != null && activeModel.isDownloaded && activeModel.localPath.isNotBlank()) {
            val modelFile = File(activeModel.localPath)
            val prompt = buildLlamaPrompt(cleanInput, resolvedLang, recentTurns, memoryFacts, settings)
            val effectiveContext = settings.contextLengthTokens.coerceAtMost(snapshot.activeEffectiveMode.contextTokens)
            val nativeReply = LlamaCppBridge.tryNativeInference(
                modelFile = modelFile,
                prompt = prompt,
                contextLength = effectiveContext
            )
            if (nativeReply != null) {
                return AiReply(
                    text = nativeReply,
                    detectedLanguage = resolvedLang,
                    actionBadge = activeModel.displayName
                )
            }
        }

        // 5. Built-in Offline Neural-Symbolic Conversational Brain honoring Personalization
        val replyText = generateBuiltInOfflineReply(
            input = cleanInput,
            lang = resolvedLang,
            recentTurns = recentTurns,
            memoryFacts = memoryFacts,
            modeName = snapshot.activeEffectiveMode.label,
            settings = settings
        )
        return AiReply(
            text = replyText,
            detectedLanguage = resolvedLang,
            actionBadge = "Offline AI (${settings.conversationStyle})"
        )
    }

    private fun matchInternalVoiceNavigation(lower: String): Pair<String, String>? {
        return when {
            lower == "open account settings" || lower == "account settings" -> "settings_account" to "Account Settings"
            lower == "open voice settings" || lower == "voice settings" -> "settings_voice" to "Voice Settings"
            lower == "open privacy settings" || lower == "privacy settings" -> "settings_privacy" to "Privacy & Security"
            lower == "open storage settings" || lower == "storage settings" -> "settings_storage" to "Storage Settings"
            lower == "open language settings" || lower == "language settings" -> "settings_languages" to "Language Settings"
            lower == "open performance settings" -> "settings_performance" to "Performance Settings"
            lower == "open accessibility settings" -> "settings_accessibility" to "Accessibility Settings"
            lower == "open permissions" || lower == "permissions center" -> "permissions" to "All Required Permissions"
            lower == "open screen monitor" || lower == "screen monitor" -> "screen_monitor" to "Screen Monitor"
            lower == "open upgrade" || lower == "buy pro" || lower == "open wallet" -> "upgrade" to "Wallet & Pro Package"
            lower == "open aiko settings" -> "settings" to "AIKO Settings"
            else -> null
        }
    }

    private suspend fun tryStoreUserMemory(input: String, lang: String): String? {
        val lower = input.lowercase()
        val namePatterns = listOf(
            Regex("""my name is\s+([a-zA-Z0-9\s]{2,30})""", RegexOption.IGNORE_CASE),
            Regex("""call me\s+([a-zA-Z0-9\s]{2,25})""", RegexOption.IGNORE_CASE),
            Regex("""मेरो नाम\s+([^\s।,]{2,25})\s+हो""")
        )
        for (p in namePatterns) {
            val match = p.find(input)
            if (match != null) {
                val name = match.groupValues[1].trim()
                memoryDao.upsertFact(MemoryFactEntity(keyLabel = "User Name", factValue = name))
                return when (lang) {
                    "ne" -> "हजुर $name! मैले तपाईंको नाम स्थानीय मेमोरीमा सुरक्षित गरें।"
                    "hi" -> "नमस्ते $name! मैंने आपका नाम लोकल मेमोरी में सेव कर लिया है।"
                    else -> "Nice to meet you, $name! I have saved your name in local memory."
                }
            }
        }

        if (lower.startsWith("remember that ") || lower.startsWith("remember ")) {
            val fact = input.replace(Regex("^remember(?:\\s+that)?\\s+", RegexOption.IGNORE_CASE), "").trim()
            if (fact.isNotBlank()) {
                memoryDao.upsertFact(MemoryFactEntity(keyLabel = "Personal Note", factValue = fact))
                return "Got it. I stored \"$fact\" in your device-only local memory."
            }
        }
        return null
    }

    private fun buildLlamaPrompt(
        input: String,
        lang: String,
        recentTurns: List<ChatMessageEntity>,
        memoryFacts: List<MemoryFactEntity>,
        settings: AikoSettings
    ): String = buildString {
        append("<|system|>You are AIKO AI (${settings.aiPersonality}), speaking in a ${settings.conversationStyle} style with ${settings.responseLength} replies in language '$lang'.")
        if (settings.customInstructions.isNotBlank()) {
            append(" User custom instructions: ${settings.customInstructions.trim()}.")
        }
        if (memoryFacts.isNotEmpty()) {
            append(" User facts: ")
            append(memoryFacts.joinToString("; ") { "${it.keyLabel}: ${it.factValue}" })
        }
        append("<|end|>\n")
        for (turn in recentTurns.takeLast(6)) {
            val role = if (turn.isFromUser) "user" else "assistant"
            append("<|$role|>${turn.text}<|end|>\n")
        }
        append("<|user|>$input<|end|>\n<|assistant|>")
    }

    private fun generateBuiltInOfflineReply(
        input: String,
        lang: String,
        recentTurns: List<ChatMessageEntity>,
        memoryFacts: List<MemoryFactEntity>,
        modeName: String,
        settings: AikoSettings
    ): String {
        val lower = input.lowercase()
        val userName = memoryFacts.firstOrNull { it.keyLabel.equals("User Name", ignoreCase = true) }?.factValue
        val namePrefix = if (!userName.isNullOrBlank()) "$userName, " else ""

        val base = when {
            lower.contains("who are you") || lower.contains("your name") || lower.contains("तिमी को हौ") || lower.contains("तपाईं को") -> when (lang) {
                "ne" -> "म AIKO AI हुँ, तपाईंको छिटो र स्पष्ट अफलाइन भ्वाइस असिस्टेन्ट। म नेपाली र अन्य भाषामा सहजै बोल्न, बत्ती अन-अफ गर्न, फोन उठाउन, कन्ट्याक्ट नामले कल गर्न, ब्राइटनेस मिलाउन र एप्स चलाउन सक्छु।"
                "hi" -> "मैं AIKO AI हूँ, आपकी तेज और स्पष्ट ऑफलाइन वॉइस असिस्टेंट। मैं बिना इंटरनेट के बात कर सकती हूँ, टॉर्च, कॉल और ऐप्स चला सकती हूँ।"
                "ja" -> "私はAIKO AI、オフライン対応の音声アシスタントです。いつでもお手伝いします。"
                "ko" -> "저는 오프라인 음성 비서 AIKO AI입니다. 언제든지 도와드릴게요."
                else -> "I am AIKO AI, your fast offline voice assistant running in ${settings.aiPersonality} mode."
            }
            lower.contains("what is my name") || lower.contains("who am i") || lower.contains("मेरो नाम के हो") -> {
                if (!userName.isNullOrBlank()) {
                    when (lang) {
                        "ne" -> "तपाईंको नाम $userName हो।"
                        "hi" -> "आपका नाम $userName है।"
                        else -> "Your name is $userName, saved in your local memory."
                    }
                } else {
                    when (lang) {
                        "ne" -> "तपाईंले मलाई अझै आफ्नो नाम भन्नुभएको छैन। 'मेरो नाम ... हो' भन्नुहोस्।"
                        else -> "You haven't told me your name yet. Say \"My name is ...\" and I will remember it locally."
                    }
                }
            }
            lower.contains("hello") || lower.contains("hi") || lower.contains("hey") ||
                lower.contains("नमस्कार") || lower.contains("नमस्ते") || lower.contains("कस्तो छ") ||
                lower.contains("सन्चै") || lower.contains("kasto xa") || lower.contains("kasto chha") -> when (lang) {
                "ne" -> "नमस्कार $namePrefix! म बिल्कुल ठिक छु। भन्नुहोस्, म तपाईंको के काम गरिदिऊँ?"
                "hi" -> "नमस्ते $namePrefix! मैं बिल्कुल ठीक हूँ। बताइए, क्या मदद करूँ?"
                "ja" -> "こんにちは！元気ですよ。今日は何をお手伝いしましょうか？"
                "ko" -> "안녕하세요! 잘 지내고 있어요. 오늘 무엇을 도와드릴까요?"
                "zh" -> "你好！我很好。今天想让我帮您做什么？"
                "ar" -> "مرحباً! أنا بخير. كيف يمكنني مساعدتك اليوم؟"
                "fr" -> "Bonjour ! Je vais très bien. Comment puis-je vous aider ?"
                "de" -> "Hallo! Mir geht es gut. Wie kann ich helfen?"
                "es" -> "¡Hola! Estoy muy bien. ¿En qué puedo ayudarte?"
                "pt" -> "Olá! Estou ótima. Como posso ajudar hoje?"
                "bn" -> "নমস্কার! আমি ভালো আছি। কীভাবে সাহায্য করতে পারি?"
                "ur" -> "السلام علیکم! میں بالکل ٹھیک ہوں۔ آج کیا مدد کروں؟"
                else -> "Hello ${namePrefix}I'm ready and listening! How can I help?"
            }
            lower.contains("thank") || lower.contains("धन्यवाद") || lower.contains("शुक्रिया") -> when (lang) {
                "ne" -> "तपाईंलाई पनि धन्यवाद! चाहिँदा जुनसुकै बेला 'Hey Aiko' भन्नुहोला।"
                "hi" -> "आपका स्वागत है! जब भी जरूरत हो, 'Hey Aiko' बोलें।"
                else -> "You're welcome! Say \"Hey Aiko\" anytime."
            }
            lower.contains("what did i just say") || lower.contains("last message") || lower.contains("repeat") -> {
                val prevUser = recentTurns.lastOrNull { it.isFromUser }?.text
                if (prevUser != null) "Earlier you said: \"$prevUser\"." else "This is the start of our current session."
            }
            lower.contains("help") || lower.contains("what can you do") || lower.contains("मद्दत") -> when (lang) {
                "ne" -> "म भ्वाइसबाट काम गर्न सक्छु: बत्ती अन वा अफ, डाटा अन, ब्राइटनेस कम वा ज्यादा, फोन उठाऊ, रामलाई कल गर, लाइक गर, र स्क्रिनमा के छ भन्नुहोस्।"
                else -> "Try saying: Batti on, Data on, Brightness high or normal, Answer call, Call Ram, Scroll down, Like post, Reply hello, or Read screen."
            }
            else -> {
                val info = LanguageCatalog.infoFor(lang)
                when (lang) {
                    "ne" -> "मैले \"$input\" सुनें। म अफलाइन मोड ($modeName) मा तयार छु — बत्ती, डाटा, ब्राइटनेस, कल वा नोटको आदेश दिन सक्नुहुन्छ।"
                    "hi" -> "मैंने \"$input\" सुना। मैं ऑफलाइन मोड ($modeName) में तैयार हूँ — टॉर्च, कॉल, नोट्स या ऐप्स खोलने के लिए कहें।"
                    else -> "I heard \"$input\" (${info.englishName}, $modeName). Ask me for flashlight, time, calculations, notes, alarms, calls, or apps."
                }
            }
        }

        val styled = when (settings.conversationStyle) {
            "Formal" -> if (lang == "en") "Certainly. $base" else base
            "Professional" -> if (lang == "en") "Understood. $base" else base
            else -> base
        }

        return when (settings.responseLength) {
            "Short" -> styled.substringBefore(" — ").substringBefore(". ").trim().let {
                if (it.endsWith(".") || it.endsWith("।") || it.endsWith("?") || it.endsWith("!")) it else "$it."
            }
            "Detailed" -> {
                val extra = if (settings.customInstructions.isNotBlank()) {
                    " Following your note: ${settings.customInstructions.take(60)}."
                } else {
                    " Running smoothly offline in ${settings.performanceMode.label} (${settings.contextLengthTokens} context tokens)."
                }
                styled + extra
            }
            else -> styled
        }
    }
}
