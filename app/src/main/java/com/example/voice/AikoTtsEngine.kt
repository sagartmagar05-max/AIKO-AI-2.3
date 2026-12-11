package com.example.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File
import java.util.Locale
import java.util.UUID

data class FemaleVoiceProfile(
    val id: String,
    val displayName: String,
    val localeTag: String,
    val description: String,
    val defaultPitch: Float,
    val defaultSpeed: Float,
    val gender: String = "FEMALE", // FEMALE or MALE
    val engineVoiceName: String? = null,
    val isPiperCompatible: Boolean = false
)

class AikoTtsEngine(private val context: Context) {

    private var tts: TextToSpeech? = null
    private var isInitialized = false

    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _availableLocales = MutableStateFlow<Set<String>>(emptySet())
    val availableLocales: StateFlow<Set<String>> = _availableLocales.asStateFlow()

    private val _discoveredSystemVoices = MutableStateFlow<List<FemaleVoiceProfile>>(emptyList())
    val discoveredSystemVoices: StateFlow<List<FemaleVoiceProfile>> = _discoveredSystemVoices.asStateFlow()

    val curatedFemaleProfiles: List<FemaleVoiceProfile> = listOf(
        FemaleVoiceProfile("female_warm_default", "Aiko Crisp (Natural & Fast)", "en-US", "Smooth conversational offline female voice", 1.05f, 1.30f, "FEMALE", isPiperCompatible = true),
        FemaleVoiceProfile("female_nepali_soft", "Aiko Nepali (नेपाली स्पष्ट आवाज)", "ne-NP", "Natural, fluent Nepali cadence without pauses", 1.05f, 1.28f, "FEMALE", isPiperCompatible = true),
        FemaleVoiceProfile("female_hindi_clear", "Aiko Hindi (हिन्दी स्पष्ट आवाज)", "hi-IN", "Crisp conversational Hindi female synthesis", 1.04f, 1.28f, "FEMALE", isPiperCompatible = true),
        FemaleVoiceProfile("female_bright_crisp", "Aiko Nova (Brisk & Lively)", "en-US", "Energetic fast-talking clear assistant tone", 1.10f, 1.38f, "FEMALE", isPiperCompatible = true),
        FemaleVoiceProfile("female_calm_story", "Aiko Serenity (Smooth)", "en-GB", "Polished, fluent British female voice", 1.02f, 1.20f, "FEMALE", isPiperCompatible = true),
        FemaleVoiceProfile("male_atlas_fast", "Atlas Male (Clear & Direct)", "en-US", "Natural deep male voice with crisp diction", 0.88f, 1.28f, "MALE", isPiperCompatible = true),
        FemaleVoiceProfile("male_aarav_nepali", "Aarav Male (नेपाली / हिन्दी पुरुष आवाज)", "ne-NP", "Warm conversational male tone for Nepali & Hindi", 0.86f, 1.26f, "MALE", isPiperCompatible = true)
    )

    fun initialize(onReady: (() -> Unit)? = null) {
        if (tts != null) {
            if (isInitialized) onReady?.invoke()
            return
        }
        try {
            tts = TextToSpeech(context.applicationContext) { status ->
                isInitialized = (status == TextToSpeech.SUCCESS)
                if (isInitialized) {
                    tts?.setAudioAttributes(
                        android.media.AudioAttributes.Builder()
                            .setUsage(android.media.AudioAttributes.USAGE_ASSISTANT)
                            .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SPEECH)
                            .build()
                    )
                    tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                        override fun onStart(utteranceId: String?) {
                            _isSpeaking.value = true
                        }

                        override fun onDone(utteranceId: String?) {
                            if (utteranceId?.endsWith("_end") == true || utteranceId == "preview") {
                                _isSpeaking.value = false
                            }
                        }

                        @Deprecated("Deprecated in Java")
                        override fun onError(utteranceId: String?) {
                            _isSpeaking.value = false
                        }

                        override fun onError(utteranceId: String?, errorCode: Int) {
                            _isSpeaking.value = false
                        }
                    })
                    scanInstalledVoices()
                    onReady?.invoke()
                }
            }
        } catch (_: Throwable) {
            isInitialized = false
        }
    }

    fun scanInstalledVoices() {
        val engine = tts ?: return
        try {
            val voices = engine.voices ?: emptySet()
            val offlineLocales = mutableSetOf<String>()
            val candidates = mutableListOf<FemaleVoiceProfile>()

            for (v in voices.sortedByDescending { it.quality }) {
                val langCode = v.locale?.language ?: continue
                if (!v.isNetworkConnectionRequired) {
                    offlineLocales.add(langCode)
                }
                val nameLower = v.name.lowercase()
                val looksFemale = nameLower.contains("female") ||
                    nameLower.contains("-f-") ||
                    nameLower.contains("_f_") ||
                    nameLower.endsWith("f") ||
                    nameLower.contains("sfg") ||
                    nameLower.contains("tpf") ||
                    nameLower.contains("iob") ||
                    nameLower.contains("samantha") ||
                    nameLower.contains("karen") ||
                    nameLower.contains("veena") ||
                    nameLower.contains("lekha")
                val looksMale = nameLower.contains("male") ||
                    nameLower.contains("-m-") ||
                    nameLower.contains("_m_") ||
                    nameLower.contains("iom") ||
                    nameLower.contains("rjs") ||
                    nameLower.contains("daniel") ||
                    nameLower.contains("rishi")

                if ((looksFemale || looksMale) && candidates.size < 20) {
                    val gender = if (looksMale && !looksFemale) "MALE" else "FEMALE"
                    candidates.add(
                        FemaleVoiceProfile(
                            id = "sys_${v.name}",
                            displayName = "${v.locale.displayLanguage} (${v.name.takeLast(12)})",
                            localeTag = v.locale.toLanguageTag(),
                            description = if (v.isNetworkConnectionRequired) "System voice (network)" else "Offline ${gender.lowercase()} voice",
                            defaultPitch = if (gender == "MALE") 0.88f else 1.05f,
                            defaultSpeed = 1.28f,
                            gender = gender,
                            engineVoiceName = v.name
                        )
                    )
                }
            }
            _availableLocales.value = offlineLocales
            _discoveredSystemVoices.value = candidates
        } catch (_: Throwable) {
            // Some OEM TTS engines throw on voice enumeration on older Android 7 devices
        }
    }

    fun isOfflineVoiceInstalledFor(languageCode: String): Boolean {
        if (_availableLocales.value.contains(languageCode)) return true
        val piperDir = File(context.filesDir, "voices/$languageCode")
        if (piperDir.exists() && piperDir.listFiles()?.any { it.name.endsWith(".onnx") } == true) {
            return true
        }
        val engine = tts ?: return false
        return try {
            val locale = Locale.forLanguageTag(languageCode)
            val res = engine.isLanguageAvailable(locale)
            res >= TextToSpeech.LANG_AVAILABLE
        } catch (_: Throwable) {
            false
        }
    }

    fun cleanTextForNaturalSpeech(raw: String): String {
        return raw
            .replace("•", ", ")
            .replace("—", ", ")
            .replace("–", ", ")
            .replace("**", "")
            .replace("`", "")
            .replace("#", "")
            .replace(Regex("""https?://\S+"""), "link")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }

    fun speak(
        text: String,
        languageCode: String,
        voiceId: String,
        pitch: Float,
        speed: Float,
        naturalPauses: Boolean,
        volume: Float = 1.0f,
        isPreview: Boolean = false
    ) {
        val engine = tts
        if (engine == null || !isInitialized) {
            initialize {
                speak(text, languageCode, voiceId, pitch, speed, naturalPauses, volume, isPreview)
            }
            return
        }

        val cleanedText = cleanTextForNaturalSpeech(text)
        if (cleanedText.isBlank()) return

        stopSpeaking()
        applyVoiceAndLocale(engine, languageCode, voiceId)

        val profileIsMale = voiceId.startsWith("male_") ||
            _discoveredSystemVoices.value.firstOrNull { it.id == voiceId }?.gender == "MALE"
        val effectivePitch = if (profileIsMale && pitch > 0.98f) 0.88f else pitch
        engine.setPitch(effectivePitch.coerceIn(0.6f, 1.5f))
        engine.setSpeechRate(speed.coerceIn(0.6f, 2.0f))

        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0.1f, 1.0f))
        }

        _isSpeaking.value = true
        val batchId = if (isPreview) "preview" else UUID.randomUUID().toString().take(8)

        // Speak as one continuous fluid utterance by default so Android TTS never stutters between sentences
        if (!naturalPauses || cleanedText.length < 180) {
            val uttId = if (isPreview) "preview" else "${batchId}_end"
            engine.speak(cleanedText, TextToSpeech.QUEUE_FLUSH, params, uttId)
            return
        }

        val segments = cleanedText.split(Regex("(?<=[।.?!])\\s+")).filter { it.isNotBlank() }
        if (segments.isEmpty()) {
            engine.speak(cleanedText, TextToSpeech.QUEUE_FLUSH, params, "${batchId}_end")
            return
        }

        segments.forEachIndexed { index, segment ->
            val queueMode = if (index == 0) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            val isLast = index == segments.lastIndex
            val uttId = if (isLast) "${batchId}_end" else "${batchId}_$index"
            engine.speak(segment, queueMode, params, uttId)
        }
    }

    private fun applyVoiceAndLocale(engine: TextToSpeech, languageCode: String, voiceId: String) {
        val targetLocale = Locale.forLanguageTag(
            when (languageCode) {
                "ne" -> "ne-NP"
                "hi" -> "hi-IN"
                "ja" -> "ja-JP"
                "ko" -> "ko-KR"
                "zh" -> "zh-CN"
                "ar" -> "ar-SA"
                "fr" -> "fr-FR"
                "de" -> "de-DE"
                "es" -> "es-ES"
                "pt" -> "pt-BR"
                "bn" -> "bn-BD"
                "ur" -> "ur-PK"
                else -> "en-US"
            }
        )

        val wantMale = voiceId.startsWith("male_") ||
            _discoveredSystemVoices.value.firstOrNull { it.id == voiceId }?.gender == "MALE"
        val systemMatch = _discoveredSystemVoices.value.firstOrNull { it.id == voiceId }
        try {
            val voices = engine.voices
            val chosenVoice: Voice? = if (systemMatch?.engineVoiceName != null) {
                voices?.firstOrNull { it.name == systemMatch.engineVoiceName }
            } else {
                voices?.filter { v ->
                    v.locale?.language == targetLocale.language &&
                        !v.isNetworkConnectionRequired &&
                        if (wantMale) {
                            (v.name.contains("male", true) || v.name.contains("-m-", true) || v.name.contains("iom", true)) &&
                                !v.name.contains("female", true)
                        } else {
                            (v.name.contains("female", true) || v.name.contains("-f-", true) || v.name.contains("sfg", true))
                        }
                }?.maxByOrNull { it.quality }
                    ?: voices?.filter { v ->
                        v.locale?.language == targetLocale.language && !v.isNetworkConnectionRequired
                    }?.maxByOrNull { it.quality }
            }

            if (chosenVoice != null) {
                engine.voice = chosenVoice
            } else {
                val avail = engine.setLanguage(targetLocale)
                if (avail == TextToSpeech.LANG_MISSING_DATA || avail == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.language = Locale.US
                }
            }
        } catch (_: Throwable) {
            engine.language = targetLocale
        }
    }

    fun isInitializedReady(): Boolean = isInitialized

    fun stopSpeaking() {
        try {
            tts?.stop()
        } catch (_: Throwable) {
        } finally {
            _isSpeaking.value = false
        }
    }

    fun shutdown() {
        try {
            tts?.stop()
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
        isInitialized = false
        _isSpeaking.value = false
    }
}
