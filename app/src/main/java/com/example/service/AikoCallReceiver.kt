package com.example.service

import android.Manifest
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.AikoApplication
import com.example.data.db.AppActivityLogEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class IncomingCallBannerState(
    val isRinging: Boolean = false,
    val callerName: String? = null,
    val callerNumber: String? = null,
    val announcementText: String = "",
    val timestamp: Long = 0L
)

class AikoCallReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        if (intent?.action != TelephonyManager.ACTION_PHONE_STATE_CHANGED) return
        val state = intent.getStringExtra(TelephonyManager.EXTRA_STATE) ?: return

        when (state) {
            TelephonyManager.EXTRA_STATE_RINGING -> {
                @Suppress("DEPRECATION")
                val incomingNumber = intent.getStringExtra(TelephonyManager.EXTRA_INCOMING_NUMBER)
                    ?.trim()
                    ?.takeIf { it.isNotBlank() }
                val pending = goAsync()
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    try {
                        handleIncomingRing(context.applicationContext, incomingNumber)
                    } finally {
                        pending.finish()
                    }
                }
            }
            TelephonyManager.EXTRA_STATE_OFFHOOK,
            TelephonyManager.EXTRA_STATE_IDLE -> {
                _incomingCallState.value = IncomingCallBannerState()
            }
        }
    }

    private suspend fun handleIncomingRing(context: Context, rawNumber: String?) {
        val app = context as? AikoApplication ?: return
        val settings = app.container.preferencesRepository.settingsFlow.first()

        val resolvedNumber = rawNumber ?: findRecentCallNotificationNumber()
        val contactName = if (!resolvedNumber.isNullOrBlank()) {
            lookupContactName(context, resolvedNumber)
        } else {
            null
        }

        val announcement = buildAnnouncement(
            contactName = contactName,
            phoneNumber = resolvedNumber,
            langCode = settings.selectedLanguageCode
        )

        _incomingCallState.value = IncomingCallBannerState(
            isRinging = true,
            callerName = contactName,
            callerNumber = resolvedNumber,
            announcementText = announcement,
            timestamp = System.currentTimeMillis()
        )

        try {
            app.container.appActivityLogDao.insertLog(
                AppActivityLogEntity(
                    packageName = "com.android.phone",
                    appLabel = "Phone Call",
                    screenTitle = contactName ?: resolvedNumber ?: "Incoming Call",
                    summaryText = announcement,
                    actionType = "CALL"
                )
            )
        } catch (_: Throwable) {
        }

        if (settings.announceIncomingCaller) {
            app.container.ttsEngine.initialize {
                app.container.ttsEngine.speak(
                    text = announcement,
                    languageCode = settings.selectedLanguageCode,
                    voiceId = settings.selectedVoiceId,
                    pitch = settings.voicePitch,
                    speed = settings.speechSpeed,
                    naturalPauses = settings.naturalPausesEnabled,
                    volume = settings.voiceVolume
                )
            }
        }
    }

    private fun findRecentCallNotificationNumber(): String? {
        val recent = AikoNotificationListenerService.recentSummaries.value
        val callNotif = recent.firstOrNull {
            it.appLabel.contains("phone", true) || it.appLabel.contains("dial", true) || it.title.contains("call", true)
        } ?: return null
        return callNotif.text.ifBlank { callNotif.title }.takeIf { it.isNotBlank() }
    }

    companion object {
        private val _incomingCallState = MutableStateFlow(IncomingCallBannerState())
        val incomingCallState: StateFlow<IncomingCallBannerState> = _incomingCallState.asStateFlow()

        fun clearBanner() {
            _incomingCallState.value = IncomingCallBannerState()
        }

        fun lookupContactName(context: Context, phoneNumber: String): String? {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
                return null
            }
            return try {
                val uri = Uri.withAppendedPath(
                    ContactsContract.PhoneLookup.CONTENT_FILTER_URI,
                    Uri.encode(phoneNumber)
                )
                context.contentResolver.query(
                    uri,
                    arrayOf(ContactsContract.PhoneLookup.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0)?.takeIf { it.isNotBlank() } else null
                }
            } catch (_: Throwable) {
                null
            }
        }

        fun buildAnnouncement(contactName: String?, phoneNumber: String?, langCode: String): String {
            val cleanNumber = phoneNumber?.trim().orEmpty()
            val spokenDigits = cleanNumber.filter { it.isDigit() || it == '+' }.toCharArray().joinToString(" ")
            return when (langCode) {
                "ne" -> when {
                    !contactName.isNullOrBlank() -> "$contactName को फोन आएको छ। उठाउनको लागि 'फोन उठाऊ' भन्नुहोस्।"
                    spokenDigits.isNotBlank() -> "$spokenDigits नम्बरबाट फोन आएको छ।"
                    else -> "नयाँ फोन आएको छ।"
                }
                "hi" -> when {
                    !contactName.isNullOrBlank() -> "$contactName का फोन आ रहा है।"
                    spokenDigits.isNotBlank() -> "$spokenDigits नंबर से फोन आ रहा है।"
                    else -> "एक नया फोन आ रहा है।"
                }
                else -> when {
                    !contactName.isNullOrBlank() -> "Incoming call from $contactName."
                    spokenDigits.isNotBlank() -> "Incoming call from number $spokenDigits."
                    else -> "Incoming phone call is ringing."
                }
            }
        }
    }
}
