package com.example.domain

import com.example.data.db.LanguagePackEntity

data class LanguageBadgeInfo(
    val code: String,
    val badge: String,
    val nativeName: String,
    val englishName: String,
    val localeTag: String,
    val sampleGreeting: String,
    val sizeMb: Int,
    val defaultAiInstalled: Boolean
)

object LanguageCatalog {

    val supportedLanguages: List<LanguageBadgeInfo> = listOf(
        LanguageBadgeInfo("ne", "NP", "नेपाली (Nepali)", "Nepali", "ne-NP", "नमस्कार! म आइको हुँ। म तपाईंलाई कसरी मद्दत गरूँ?", 48, true),
        LanguageBadgeInfo("en", "US", "English", "English", "en-US", "Hello! I am Aiko, your offline voice assistant. How can I help?", 42, true),
        LanguageBadgeInfo("hi", "IN", "हिन्दी (Hindi)", "Hindi", "hi-IN", "नमस्ते! मैं आइको हूँ। बताइए मैं आपकी क्या मदद कर सकती हूँ?", 46, true),
        LanguageBadgeInfo("ja", "JP", "日本語 (Japanese)", "Japanese", "ja-JP", "こんにちは！私はアイコです。何かお手伝いできますか？", 54, true),
        LanguageBadgeInfo("ko", "KR", "한국어 (Korean)", "Korean", "ko-KR", "안녕하세요! 저는 아이코입니다. 무엇을 도와드릴까요?", 52, true),
        LanguageBadgeInfo("zh", "CN", "中文 (Chinese)", "Chinese", "zh-CN", "你好！我是Aiko，你的离线语音助手。有什么可以帮你？", 58, true),
        LanguageBadgeInfo("ar", "SA", "العربية (Arabic)", "Arabic", "ar-SA", "مرحباً! أنا آيكو، مساعدتك الصوتية. كيف يمكنني مساعدتك؟", 50, true),
        LanguageBadgeInfo("fr", "FR", "Français (French)", "French", "fr-FR", "Bonjour ! Je suis Aiko, votre assistante hors ligne.", 44, true),
        LanguageBadgeInfo("de", "DE", "Deutsch (German)", "German", "de-DE", "Hallo! Ich bin Aiko, deine Offline-Sprachassistentin.", 44, true),
        LanguageBadgeInfo("es", "ES", "Español (Spanish)", "Spanish", "es-ES", "¡Hola! Soy Aiko, tu asistente de voz sin conexión.", 44, true),
        LanguageBadgeInfo("pt", "BR", "Português (Portuguese)", "Portuguese", "pt-BR", "Olá! Eu sou a Aiko, sua assistente de voz offline.", 44, true),
        LanguageBadgeInfo("bn", "BD", "বাংলা (Bengali)", "Bengali", "bn-BD", "নমস্কার! আমি আইকো, আপনার অফলাইন ভয়েস অ্যাসিস্ট্যান্ট।", 48, true),
        LanguageBadgeInfo("ur", "PK", "اردو (Urdu)", "Urdu", "ur-PK", "السلام علیکم! میں آئیکو ہوں، آپ کی آف لائن اسسٹنٹ۔", 48, true),
        // Additional downloadable language models
        LanguageBadgeInfo("ta", "IN", "தமிழ் (Tamil)", "Tamil", "ta-IN", "வணக்கம்! நான் ஐகோ, உங்கள் ஆஃப்லைன் உதவியாளர்.", 49, false),
        LanguageBadgeInfo("th", "TH", "ไทย (Thai)", "Thai", "th-TH", "สวัสดีค่ะ ฉันคือไอโกะ ผู้ช่วยเสียงออฟไลน์ของคุณค่ะ", 47, false)
    )

    fun defaultEntities(): List<LanguagePackEntity> = supportedLanguages.map { info ->
        // Honest readiness: AI brain rules are bundled for core 13 languages;
        // Speech Recognition and Voice Synthesis are marked true only when verified on device or installed locally.
        LanguagePackEntity(
            code = info.code,
            nativeName = info.nativeName,
            englishName = info.englishName,
            localeTag = info.localeTag,
            speechRecognitionInstalled = info.code == "en",
            aiBrainInstalled = info.defaultAiInstalled,
            voiceSynthesisInstalled = info.code == "en",
            piperVoiceFile = null,
            sizeMb = info.sizeMb
        )
    }

    fun badgeFor(code: String): String =
        supportedLanguages.firstOrNull { it.code == code }?.badge ?: code.uppercase()

    fun infoFor(code: String): LanguageBadgeInfo =
        supportedLanguages.firstOrNull { it.code == code } ?: supportedLanguages[1]

    /**
     * Lightweight offline script & keyword language auto-detection across all 13+ supported languages.
     */
    fun detectLanguage(text: String, fallbackCode: String): String {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) return fallbackCode

        // Script-based instant offline detection
        for (ch in trimmed) {
            val codePoint = ch.code
            when {
                codePoint in 0x0900..0x097F -> {
                    // Devanagari: distinguish Nepali vs Hindi keywords
                    val lower = trimmed.lowercase()
                    val nepaliMarkers = listOf("छ", "हो", "हुन्", "मलाई", "तपाईं", "मेरो", "कसरी", "नेपाल", "के छ", "गर", "खोल", "भन", "हुँ", "गर्नु", "अलार्म")
                    val hindiMarkers = listOf("हूँ", "है", "हैं", "मैं", "आप", "मेरा", "कैसे", "क्या", "करो", "खोलो", "बताओ")
                    val neScore = nepaliMarkers.count { lower.contains(it) }
                    val hiScore = hindiMarkers.count { lower.contains(it) }
                    return if (hiScore > neScore) "hi" else "ne"
                }
                codePoint in 0x3040..0x30FF -> return "ja"
                codePoint in 0xAC00..0xD7AF || codePoint in 0x1100..0x11FF -> return "ko"
                codePoint in 0x4E00..0x9FFF -> return "zh"
                codePoint in 0x0600..0x06FF -> {
                    val urduChars = listOf('ٹ', 'ڈ', 'ڑ', 'ے', 'ں', 'ھ', 'پ', 'چ', 'گ')
                    return if (trimmed.any { it in urduChars }) "ur" else "ar"
                }
                codePoint in 0x0980..0x09FF -> return "bn"
                codePoint in 0x0B80..0x0BFF -> return "ta"
                codePoint in 0x0E00..0x0E7F -> return "th"
            }
        }

        // Romanized Nepali & Latin language cues
        val lower = trimmed.lowercase()
        val romanNepaliCues = listOf("kasto", "xa", "chha", "tapai", "mero", "nepali", "sanchai", "khol", "gara", "bajyo", "baje", "namaskar", "aiko")
        if (romanNepaliCues.any { Regex("""\b$it\b""").containsMatchIn(lower) }) {
            return if (lower.contains("kasto") || lower.contains("sanchai") || lower.contains("tapai") || lower.contains("chha") || lower.contains("xa") || lower.contains("bajyo")) "ne" else fallbackCode
        }
        val frCues = listOf("bonjour", "merci", "comment", "ouvre", "quelle heure")
        if (frCues.any { lower.contains(it) }) return "fr"
        val deCues = listOf("hallo", "danke", "wie spät", "öffne", "guten tag")
        if (deCues.any { lower.contains(it) }) return "de"
        val esCues = listOf("hola", "gracias", "qué hora", "abre", "buenos días")
        if (esCues.any { lower.contains(it) }) return "es"
        val ptCues = listOf("olá", "obrigado", "obrigada", "que horas", "abra")
        if (ptCues.any { lower.contains(it) }) return "pt"

        return if (trimmed.any { it in 'a'..'z' || it in 'A'..'Z' }) {
            if (fallbackCode == "en" || fallbackCode == "ne" || fallbackCode == "hi") fallbackCode else "en"
        } else {
            fallbackCode
        }
    }
}
