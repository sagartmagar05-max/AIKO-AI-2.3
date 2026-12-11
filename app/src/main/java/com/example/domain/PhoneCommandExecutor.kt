package com.example.domain

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.provider.AlarmClock
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.telecom.TelecomManager
import android.view.KeyEvent
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.data.db.NoteDao
import com.example.data.db.NoteEntity
import com.example.service.AikoAccessibilityService
import com.example.service.AikoNotificationListenerService
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

sealed class PhoneActionOutcome {
    data class Executed(val badge: String, val summary: String) : PhoneActionOutcome()
    data class RequiresCallConfirmation(val phoneNumber: String, val displayTarget: String) : PhoneActionOutcome()
    data class RequiresPermission(val permissionName: String, val explanation: String, val settingsAction: String? = null) : PhoneActionOutcome()
    data class Unsupported(val reason: String) : PhoneActionOutcome()
    data object NotACommand : PhoneActionOutcome()
}

class PhoneCommandExecutor(
    private val context: Context,
    private val noteDao: NoteDao
) {

    /**
     * Free tier actions: Time/Date, Flashlight/Batti ON/OFF, and Open Apps.
     */
    fun tryExecuteFreeOnly(rawInput: String, langCode: String): PhoneActionOutcome {
        val text = rawInput.trim()
        val lower = text.lowercase()

        // 1. Time & Date (Free)
        if (isTimeQuery(lower)) {
            val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
            val now = sdf.format(Date())
            return PhoneActionOutcome.Executed("Time", formattedTimeReply(now, langCode))
        }
        if (isDateQuery(lower)) {
            val sdf = SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.getDefault())
            val today = sdf.format(Date())
            return PhoneActionOutcome.Executed("Date", formattedDateReply(today, langCode))
        }

        // 2. Flashlight / Batti ON & OFF (Free)
        if (isFlashlightCommand(lower)) {
            val turnOn = !isFlashlightOffCommand(lower)
            return setFlashlight(turnOn, langCode)
        }

        // 3. Open Application (Free)
        if (lower.startsWith("open ") || lower.startsWith("launch ") || lower.contains("खोल")) {
            val appQuery = text
                .replace(Regex("^(open|launch)\\s+", RegexOption.IGNORE_CASE), "")
                .replace("खोल", "")
                .trim()
            if (appQuery.isNotBlank() &&
                !appQuery.contains("wifi", true) &&
                !appQuery.contains("bluetooth", true) &&
                !appQuery.contains("settings", true) &&
                !appQuery.contains("camera", true) &&
                !appQuery.contains("data", true)
            ) {
                return openInstalledApp(appQuery)
            }
        }

        return PhoneActionOutcome.NotACommand
    }

    suspend fun tryExecute(rawInput: String, langCode: String): PhoneActionOutcome {
        // Check free commands first
        val freeOutcome = tryExecuteFreeOnly(rawInput, langCode)
        if (freeOutcome !is PhoneActionOutcome.NotACommand) return freeOutcome

        val text = rawInput.trim()
        val lower = text.lowercase()

        // Answer or Reject Incoming Call (Pro)
        if (isAnswerCallCommand(lower)) {
            return answerIncomingCall(langCode)
        }
        if (isEndCallCommand(lower)) {
            return endCurrentCall(langCode)
        }

        // Screen Brightness: High (Badhaune), Low (Kam), Balanced/Thik (50%) (Pro)
        if (isBrightnessCommand(lower)) {
            return adjustBrightness(lower, langCode)
        }

        // Mobile Data ON / OFF Panel (Pro)
        if (isMobileDataCommand(lower)) {
            val turnOn = !lower.contains("off") && !lower.contains("अफ") && !lower.contains("बन्द")
            return openMobileDataPanel(turnOn, langCode)
        }

        // Battery Saver Settings (Pro)
        if (lower.contains("battery saver") || lower.contains("ब्याट्री सेभर")) {
            return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP_MR1) {
                launchSettingsAction(
                    Settings.ACTION_BATTERY_SAVER_SETTINGS,
                    "Battery Saver",
                    "Opened Android Battery Saver controls."
                )
            } else {
                launchSettingsAction(Settings.ACTION_SETTINGS, "Battery", "Opened Settings.")
            }
        }

        // Screen Reader & Activity Question (Pro)
        if (isReadScreenCommand(lower)) {
            if (!AikoAccessibilityService.isConnected()) {
                return PhoneActionOutcome.RequiresPermission(
                    permissionName = "Accessibility Assistant",
                    explanation = "Enable AIKO AI in Accessibility Settings so AIKO can read your active screen and track local activity.",
                    settingsAction = Settings.ACTION_ACCESSIBILITY_SETTINGS
                )
            }
            val summary = AikoAccessibilityService.getScreenSummary()
                ?: "Accessibility Assistant is active, waiting for screen content."
            return PhoneActionOutcome.Executed("Screen Monitor", summary)
        }

        // Social Media Actions (WhatsApp / TikTok / Messenger / Facebook) via Accessibility (Pro)
        val socialOutcome = tryExecuteSocialAction(text, lower)
        if (socialOutcome !is PhoneActionOutcome.NotACommand) {
            return socialOutcome
        }

        // Calculator (Pro)
        val mathResult = MathEvaluator.tryEvaluateSpokenOrText(text)
        if (mathResult != null) {
            val formatted = MathEvaluator.formatResult(mathResult)
            return PhoneActionOutcome.Executed("Calculator", "Calculator result: $formatted")
        }

        // Create Note (Pro)
        val noteContent = extractNoteContent(text)
        if (noteContent != null) {
            noteDao.insertNote(
                NoteEntity(
                    title = noteContent.take(32),
                    content = noteContent,
                    languageCode = langCode
                )
            )
            return PhoneActionOutcome.Executed("Note Saved", "Saved offline note: \"$noteContent\"")
        }

        // Set Alarm (Pro)
        if (lower.contains("alarm") || lower.contains("अलार्म")) {
            return triggerAlarmIntent(lower)
        }

        // Wi-Fi / Bluetooth / System Settings (Pro)
        if (lower.contains("wifi") || lower.contains("wi-fi") || lower.contains("वाइफाइ")) {
            val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                Settings.Panel.ACTION_WIFI
            } else {
                Settings.ACTION_WIFI_SETTINGS
            }
            return launchSettingsAction(action, "Wi-Fi Settings", "Opened Wi-Fi settings panel.")
        }
        if (lower.contains("bluetooth") || lower.contains("ब्लुटुथ")) {
            return launchSettingsAction(Settings.ACTION_BLUETOOTH_SETTINGS, "Bluetooth", "Opened Bluetooth settings.")
        }
        if (lower.contains("battery settings") || lower.contains("battery optimization")) {
            return launchSettingsAction(
                Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS,
                "Battery Settings",
                "Opened battery optimization settings."
            )
        }
        if (lower.contains("display settings")) {
            return launchSettingsAction(Settings.ACTION_DISPLAY_SETTINGS, "Display Settings", "Opened display settings.")
        }
        if (lower.contains("sound settings")) {
            return launchSettingsAction(Settings.ACTION_SOUND_SETTINGS, "Sound Settings", "Opened sound settings.")
        }
        if (lower.contains("open settings") || lower == "settings" || lower.contains("सेटिङ")) {
            return launchSettingsAction(Settings.ACTION_SETTINGS, "Settings", "Opened Android system settings.")
        }

        // Camera (Pro)
        if (lower.contains("open camera") || lower.contains("take photo") || lower.contains("क्यामेरा")) {
            return launchCamera()
        }

        // Volume Control (Pro)
        if (lower.contains("volume") || lower.contains("mute") || lower.contains("unmute") || lower.contains("भोल्युम")) {
            return adjustVolume(lower)
        }

        // Media Playback Control (Pro)
        if (lower.contains("pause music") || lower.contains("stop music") || lower.contains("pause media")) {
            return dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PAUSE, "Media Paused", "Sent media pause command.")
        }
        if (lower.contains("play music") || lower.contains("resume music") || lower.contains("play media")) {
            return dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PLAY, "Media Play", "Sent media play command.")
        }
        if (lower.contains("next song") || lower.contains("next track") || lower.contains("skip track")) {
            return dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_NEXT, "Next Track", "Skipped to next media track.")
        }
        if (lower.contains("previous song") || lower.contains("previous track")) {
            return dispatchMediaKey(KeyEvent.KEYCODE_MEDIA_PREVIOUS, "Previous Track", "Returned to previous media track.")
        }

        // Read Notifications (Pro + Notification Access)
        if (lower.contains("read notification") || lower.contains("notifications") || lower.contains("नोटिफिकेसन")) {
            return readNotificationsIfPermitted()
        }

        // Initiate Call by Phone Number OR Saved Contact Name (Pro + explicit confirmation)
        val callTarget = extractCallTarget(text, lower)
        if (callTarget != null) {
            return resolveCallByNameOrNumber(callTarget)
        }

        // Fallback open app if user said open/launch
        if (lower.startsWith("open ") || lower.startsWith("launch ") || lower.contains("खोल")) {
            val appQuery = text
                .replace(Regex("^(open|launch)\\s+", RegexOption.IGNORE_CASE), "")
                .replace("खोल", "")
                .trim()
            if (appQuery.isNotBlank()) {
                return openInstalledApp(appQuery)
            }
        }

        return PhoneActionOutcome.NotACommand
    }

    fun adjustBrightness(lower: String, langCode: String = "en"): PhoneActionOutcome {
        if (!Settings.System.canWrite(context)) {
            return PhoneActionOutcome.RequiresPermission(
                permissionName = "Modify System Settings",
                explanation = "Grant 'Modify system settings' permission so AIKO AI can set screen brightness High, Low, or Balanced.",
                settingsAction = Settings.ACTION_MANAGE_WRITE_SETTINGS
            )
        }
        return try {
            val resolver = context.contentResolver
            if (lower.contains("auto")) {
                Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC)
                return PhoneActionOutcome.Executed("Brightness Auto", "Set screen brightness to Automatic.")
            }

            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS_MODE, Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL)
            val current = Settings.System.getInt(resolver, Settings.System.SCREEN_BRIGHTNESS, 128)
            val target = when {
                lower.contains("max") || lower.contains("full") -> 255
                lower.contains("high") || lower.contains("up") || lower.contains("increase") ||
                    lower.contains("badi") || lower.contains("badha") || lower.contains("बढा") -> (current + 65).coerceIn(190, 255)
                lower.contains("low") || lower.contains("down") || lower.contains("decrease") ||
                    lower.contains("kam") || lower.contains("ghat") || lower.contains("कम") || lower.contains("घटा") -> (current - 65).coerceIn(25, 80)
                else -> 128 // Balanced / Medium / Thik ma
            }
            Settings.System.putInt(resolver, Settings.System.SCREEN_BRIGHTNESS, target)
            val pct = ((target / 255f) * 100).toInt().coerceIn(5, 100)
            val msg = when (langCode) {
                "ne" -> "स्क्रिन ब्राइटनेस $pct% मा सेट गरियो।"
                "hi" -> "स्क्रीन ब्राइटनेस $pct% पर सेट की गई।"
                else -> "Screen brightness set to $pct%."
            }
            PhoneActionOutcome.Executed("Brightness $pct%", msg)
        } catch (t: Throwable) {
            PhoneActionOutcome.Unsupported("Unable to adjust brightness: ${t.message}")
        }
    }

    fun openMobileDataPanel(turnOn: Boolean, langCode: String = "en"): PhoneActionOutcome {
        val action = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            Settings.Panel.ACTION_INTERNET_CONNECTIVITY
        } else {
            Settings.ACTION_DATA_ROAMING_SETTINGS
        }
        val label = if (turnOn) "Data ON" else "Data OFF"
        val msg = when (langCode) {
            "ne" -> "मोबाइल डाटा ${if (turnOn) "अन" else "अफ"} गर्न इन्टरनेट प्यानल खोलियो।"
            "hi" -> "मोबाइल डेटा ${if (turnOn) "ऑन" else "ऑफ"} करने के लिए इंटरनेट पैनल खोला गया।"
            else -> "Opened Internet & Mobile Data panel to switch data ${if (turnOn) "ON" else "OFF"}."
        }
        return launchSettingsAction(action, label, msg)
    }

    fun answerIncomingCall(langCode: String = "en"): PhoneActionOutcome {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) {
            return PhoneActionOutcome.Unsupported("Answering phone calls by voice requires Android 8.0 or newer.")
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) != PackageManager.PERMISSION_GRANTED) {
            return PhoneActionOutcome.RequiresPermission(
                permissionName = "Answer Phone Calls",
                explanation = "Grant 'Answer Phone Calls' permission so AIKO AI can pick up incoming calls when you say 'Answer call'.",
                settingsAction = null
            )
        }
        return try {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                ?: return PhoneActionOutcome.Unsupported("Telecom service unavailable.")
            @Suppress("DEPRECATION")
            telecom.acceptRingingCall()
            val msg = if (langCode == "ne") "फोन उठाइयो।" else "Answered incoming phone call."
            PhoneActionOutcome.Executed("Call Answered", msg)
        } catch (t: Throwable) {
            PhoneActionOutcome.Unsupported("No ringing call or call answer blocked: ${t.message}")
        }
    }

    fun endCurrentCall(langCode: String = "en"): PhoneActionOutcome {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            return PhoneActionOutcome.Unsupported("Rejecting calls programmatically requires Android 9.0 or newer.")
        }
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ANSWER_PHONE_CALLS) != PackageManager.PERMISSION_GRANTED) {
            return PhoneActionOutcome.RequiresPermission(
                permissionName = "Answer Phone Calls",
                explanation = "Grant 'Answer Phone Calls' permission to decline or end calls.",
                settingsAction = null
            )
        }
        return try {
            val telecom = context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager
                ?: return PhoneActionOutcome.Unsupported("Telecom service unavailable.")
            @Suppress("DEPRECATION")
            val ended = telecom.endCall()
            if (ended) {
                PhoneActionOutcome.Executed("Call Ended", if (langCode == "ne") "फोन काटियो।" else "Ended call.")
            } else {
                PhoneActionOutcome.Unsupported("No active or ringing call found.")
            }
        } catch (t: Throwable) {
            PhoneActionOutcome.Unsupported("Unable to end call: ${t.message}")
        }
    }

    private fun resolveCallByNameOrNumber(target: String): PhoneActionOutcome {
        val digits = target.filter { it.isDigit() || it == '+' }
        // If user spoke a clear phone number, confirm dial directly
        if (digits.length >= 6 && target.all { it.isDigit() || it == '+' || it == ' ' || it == '-' }) {
            return PhoneActionOutcome.RequiresCallConfirmation(
                phoneNumber = digits,
                displayTarget = target
            )
        }

        // Otherwise treat as contact name lookup
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return PhoneActionOutcome.RequiresPermission(
                permissionName = "Contacts",
                explanation = "Grant Contacts permission so AIKO AI can look up \"$target\" by name and dial them.",
                settingsAction = null
            )
        }

        val match = findContactNumberByName(target)
        return if (match != null) {
            PhoneActionOutcome.RequiresCallConfirmation(
                phoneNumber = match.second,
                displayTarget = "${match.first} (${match.second})"
            )
        } else if (digits.length >= 3) {
            PhoneActionOutcome.RequiresCallConfirmation(phoneNumber = digits, displayTarget = target)
        } else {
            PhoneActionOutcome.Unsupported("Could not find a saved contact matching \"$target\".")
        }
    }

    fun findContactNumberByName(queryName: String): Pair<String, String>? {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) != PackageManager.PERMISSION_GRANTED) {
            return null
        }
        val cleanQuery = queryName.trim()
        if (cleanQuery.isBlank()) return null
        return try {
            val projection = arrayOf(
                ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                ContactsContract.CommonDataKinds.Phone.NUMBER
            )
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                projection,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?",
                arrayOf("%$cleanQuery%"),
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val name = cursor.getString(0)?.trim().orEmpty()
                    val num = cursor.getString(1)?.trim().orEmpty()
                    if (name.isNotBlank() && num.isNotBlank()) name to num else null
                } else null
            }
        } catch (_: Throwable) {
            null
        }
    }

    private fun tryExecuteSocialAction(rawText: String, lower: String): PhoneActionOutcome {
        val isScrollNext = lower.contains("scroll down") || lower.contains("next video") ||
            lower.contains("next short") || lower.contains("short gara") || lower.contains("scroll gara") ||
            lower == "scroll" || lower == "next"
        val isScrollPrev = lower.contains("scroll up") || lower.contains("previous video") || lower.contains("back video")
        val isLike = lower == "like" || lower.contains("like post") || lower.contains("like video") ||
            lower.contains("like gara") || lower.contains("लाइक")
        val messagePayload = extractSocialMessagePayload(rawText)

        if (!isScrollNext && !isScrollPrev && !isLike && messagePayload == null) {
            return PhoneActionOutcome.NotACommand
        }

        if (!AikoAccessibilityService.isConnected()) {
            return PhoneActionOutcome.RequiresPermission(
                permissionName = "Accessibility Assistant",
                explanation = "Enable AIKO AI in Accessibility Settings so AIKO can scroll shorts, like posts, and type/send comments or replies in WhatsApp, TikTok, Messenger, and Facebook.",
                settingsAction = Settings.ACTION_ACCESSIBILITY_SETTINGS
            )
        }

        return when {
            isScrollNext -> {
                val ok = AikoAccessibilityService.scrollScreen(forward = true)
                if (ok) PhoneActionOutcome.Executed("Scrolled", "Scrolled down / next short.")
                else PhoneActionOutcome.Unsupported("Unable to perform scroll gesture right now.")
            }
            isScrollPrev -> {
                val ok = AikoAccessibilityService.scrollScreen(forward = false)
                if (ok) PhoneActionOutcome.Executed("Scrolled Up", "Scrolled up to previous item.")
                else PhoneActionOutcome.Unsupported("Unable to perform scroll gesture right now.")
            }
            isLike -> {
                val ok = AikoAccessibilityService.likeCurrentPost()
                if (ok) PhoneActionOutcome.Executed("Liked", "Liked the current post or video.")
                else PhoneActionOutcome.Unsupported("Could not find a Like button on this screen.")
            }
            messagePayload != null -> {
                val (ok, detail) = AikoAccessibilityService.commentOrReply(messagePayload)
                if (ok) PhoneActionOutcome.Executed("Reply Sent", detail)
                else PhoneActionOutcome.Unsupported(detail)
            }
            else -> PhoneActionOutcome.NotACommand
        }
    }

    fun setFlashlight(turnOn: Boolean, langCode: String = "en"): PhoneActionOutcome {
        val cameraManager = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager
            ?: return PhoneActionOutcome.Unsupported("Camera service unavailable for flashlight.")
        return try {
            val flashCameraId = cameraManager.cameraIdList.firstOrNull { id ->
                val chars = cameraManager.getCameraCharacteristics(id)
                val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                val facingBack = chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
                hasFlash && facingBack
            } ?: cameraManager.cameraIdList.firstOrNull { id ->
                cameraManager.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
            }

            if (flashCameraId == null) {
                return PhoneActionOutcome.Unsupported("No camera flash hardware found on this device.")
            }
            cameraManager.setTorchMode(flashCameraId, turnOn)
            val msg = when (langCode) {
                "ne" -> if (turnOn) "फ्ल्यास लाइट अन गरियो।" else "फ्ल्यास लाइट अफ गरियो।"
                "hi" -> if (turnOn) "फ्लैशलाइट चालू कर दी गई है।" else "फ्लैशलाइट बंद कर दी गई है।"
                else -> if (turnOn) "Flashlight turned ON." else "Flashlight turned OFF."
            }
            PhoneActionOutcome.Executed(if (turnOn) "Flashlight ON" else "Flashlight OFF", msg)
        } catch (t: Throwable) {
            PhoneActionOutcome.Unsupported("Unable to control flashlight: ${t.message}")
        }
    }

    fun executeConfirmedDial(phoneNumber: String, directCall: Boolean): PhoneActionOutcome {
        return try {
            val sanitized = Uri.encode(phoneNumber)
            val useDirect = directCall && ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CALL_PHONE
            ) == PackageManager.PERMISSION_GRANTED

            val intent = Intent(
                if (useDirect) Intent.ACTION_CALL else Intent.ACTION_DIAL,
                Uri.parse("tel:$sanitized")
            ).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            PhoneActionOutcome.Executed(
                if (useDirect) "Calling" else "Dialer Opened",
                if (useDirect) "Calling $phoneNumber..." else "Opened dialer with $phoneNumber."
            )
        } catch (e: Throwable) {
            PhoneActionOutcome.Unsupported("Unable to open dialer on this device: ${e.message}")
        }
    }

    private fun isFlashlightCommand(lower: String): Boolean =
        (lower.contains("flashlight") || lower.contains("flash light") || lower.contains("flish") ||
            lower.contains("torch") || lower.contains("batti") || lower.contains("bathe") ||
            lower.contains("टर्च") || lower.contains("फ्ल्यास") || lower.contains("बत्ती")) &&
            !lower.contains("battery")

    private fun isFlashlightOffCommand(lower: String): Boolean =
        lower.contains("off") || lower.contains("disable") || lower.contains("निभा") || lower.contains("अफ") || lower.contains("बन्द")

    private fun isBrightnessCommand(lower: String): Boolean =
        lower.contains("brightness") || lower.contains("barnas") || lower.contains("उज्यालो") ||
            (lower.contains("bright") && (lower.contains("up") || lower.contains("down") || lower.contains("high") || lower.contains("low") || lower.contains("medium") || lower.contains("thik")))

    private fun isMobileDataCommand(lower: String): Boolean =
        lower.contains("mobile data") || lower.contains("data on") || lower.contains("data off") ||
            lower.contains("data one") || lower.contains("डाटा अन") || lower.contains("डाटा अफ")

    private fun isAnswerCallCommand(lower: String): Boolean =
        lower.contains("answer call") || lower.contains("pick up call") || lower.contains("receive call") ||
            lower.contains("phone uthau") || lower.contains("call uthau") || lower.contains("फोन उठा")

    private fun isEndCallCommand(lower: String): Boolean =
        lower.contains("reject call") || lower.contains("decline call") || lower.contains("end call") ||
            lower.contains("cut call") || lower.contains("phone kat") || lower.contains("फोन काट")

    private fun isReadScreenCommand(lower: String): Boolean =
        lower.contains("read screen") || lower.contains("what is on my screen") || lower.contains("what's on my screen") ||
            lower.contains("screen summary") || lower.contains("screen ma") || lower.contains("k chaleako") ||
            lower.contains("स्क्रिनमा के छ")

    private fun extractSocialMessagePayload(text: String): String? {
        val patterns = listOf(
            Regex("""^(?:comment|reply|post comment|send reply|send message)\s*(?::|that|saying)?\s+(.+)$""", RegexOption.IGNORE_CASE),
            Regex("""^(?:whatsapp|messenger|facebook|tiktok)\s+(?:reply|comment|message|send)\s+(.+)$""", RegexOption.IGNORE_CASE)
        )
        for (p in patterns) {
            val match = p.find(text.trim())
            val msg = match?.groupValues?.getOrNull(1)?.trim()
            if (!msg.isNullOrBlank()) return msg
        }
        return null
    }

    private fun extractCallTarget(text: String, lower: String): String? {
        if (lower.startsWith("call ") || lower.startsWith("dial ") || lower.contains("phone call")) {
            return text.replace(Regex("^(call|phone call|dial)\\s+", RegexOption.IGNORE_CASE), "")
                .replace(Regex("\\b(now|please)\\b", RegexOption.IGNORE_CASE), "")
                .trim()
                .takeIf { it.isNotBlank() }
        }
        val nepaliCall = Regex("""^(.+?)\s+(?:lai|लाई)\s+(?:call|phone|फोन|कल)""", RegexOption.IGNORE_CASE).find(text)
        if (nepaliCall != null) {
            return nepaliCall.groupValues[1].trim().takeIf { it.isNotBlank() }
        }
        if (lower.contains("फोन गर") || lower.contains("कल गर")) {
            return text.replace("फोन गर", "").replace("कल गर", "").trim().takeIf { it.isNotBlank() }
        }
        return null
    }

    private fun triggerAlarmIntent(lower: String): PhoneActionOutcome {
        val timeRegex = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm|a\.m\.|p\.m\.)?""")
        val match = timeRegex.find(lower)
        val cal = Calendar.getInstance()
        var hour = match?.groupValues?.getOrNull(1)?.toIntOrNull() ?: ((cal.get(Calendar.HOUR_OF_DAY) + 1) % 24)
        val minute = match?.groupValues?.getOrNull(2)?.toIntOrNull() ?: 0
        val meridiem = match?.groupValues?.getOrNull(3).orEmpty()

        if (meridiem.startsWith("p") && hour in 1..11) hour += 12
        if (meridiem.startsWith("a") && hour == 12) hour = 0
        hour = hour.coerceIn(0, 23)
        val safeMinute = minute.coerceIn(0, 59)

        return try {
            val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                putExtra(AlarmClock.EXTRA_HOUR, hour)
                putExtra(AlarmClock.EXTRA_MINUTES, safeMinute)
                putExtra(AlarmClock.EXTRA_MESSAGE, "AIKO AI Alarm")
                putExtra(AlarmClock.EXTRA_SKIP_UI, false)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                val formatted = String.format(Locale.US, "%02d:%02d", hour, safeMinute)
                PhoneActionOutcome.Executed("Alarm", "Configured alarm for $formatted in Clock app.")
            } else {
                PhoneActionOutcome.Unsupported("No compatible Clock app found to set alarms.")
            }
        } catch (e: Throwable) {
            PhoneActionOutcome.Unsupported("Alarm action unavailable: ${e.message}")
        }
    }

    private fun launchSettingsAction(action: String, badge: String, msg: String): PhoneActionOutcome {
        return try {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                PhoneActionOutcome.Executed(badge, msg)
            } else {
                val fallback = Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
                context.startActivity(fallback)
                PhoneActionOutcome.Executed("Settings", "Opened general Settings.")
            }
        } catch (e: Throwable) {
            PhoneActionOutcome.Unsupported("Cannot open $badge on this Android version.")
        }
    }

    private fun launchCamera(): PhoneActionOutcome {
        return try {
            val intent = Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
                PhoneActionOutcome.Executed("Camera", "Opened device camera.")
            } else {
                PhoneActionOutcome.Unsupported("No camera app available.")
            }
        } catch (e: Throwable) {
            PhoneActionOutcome.Unsupported("Unable to launch camera: ${e.message}")
        }
    }

    private fun adjustVolume(lower: String): PhoneActionOutcome {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return PhoneActionOutcome.Unsupported("AudioManager unavailable.")

        val stream = when {
            lower.contains("alarm") -> AudioManager.STREAM_ALARM
            lower.contains("ring") || lower.contains("call") -> AudioManager.STREAM_RING
            else -> AudioManager.STREAM_MUSIC
        }

        return try {
            when {
                lower.contains("up") || lower.contains("increase") || lower.contains("louder") || lower.contains("बढाऊ") -> {
                    audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_RAISE, AudioManager.FLAG_SHOW_UI)
                    PhoneActionOutcome.Executed("Volume Up", "Increased volume.")
                }
                lower.contains("down") || lower.contains("decrease") || lower.contains("quieter") || lower.contains("घटाऊ") -> {
                    audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_LOWER, AudioManager.FLAG_SHOW_UI)
                    PhoneActionOutcome.Executed("Volume Down", "Decreased volume.")
                }
                lower.contains("mute") -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_MUTE, AudioManager.FLAG_SHOW_UI)
                    } else {
                        audioManager.setStreamVolume(stream, 0, AudioManager.FLAG_SHOW_UI)
                    }
                    PhoneActionOutcome.Executed("Muted", "Muted media audio.")
                }
                else -> {
                    val percentMatch = Regex("""(\d{1,3})\s*%?""").find(lower)
                    val pct = percentMatch?.groupValues?.getOrNull(1)?.toIntOrNull()?.coerceIn(0, 100)
                    if (pct != null) {
                        val max = audioManager.getStreamMaxVolume(stream)
                        val target = ((pct / 100f) * max).toInt().coerceIn(0, max)
                        audioManager.setStreamVolume(stream, target, AudioManager.FLAG_SHOW_UI)
                        PhoneActionOutcome.Executed("Volume $pct%", "Set volume to $pct%.")
                    } else {
                        audioManager.adjustStreamVolume(stream, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
                        PhoneActionOutcome.Executed("Volume UI", "Displayed system volume slider.")
                    }
                }
            }
        } catch (_: SecurityException) {
            PhoneActionOutcome.RequiresPermission(
                permissionName = "Do Not Disturb Access",
                explanation = "Changing ringer mute state requires Do Not Disturb access on this Android version.",
                settingsAction = Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS
            )
        }
    }

    private fun dispatchMediaKey(keyCode: Int, badge: String, successMsg: String): PhoneActionOutcome {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
            ?: return PhoneActionOutcome.Unsupported("AudioManager unavailable.")
        return try {
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, keyCode))
            audioManager.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, keyCode))
            PhoneActionOutcome.Executed(badge, successMsg)
        } catch (e: Throwable) {
            PhoneActionOutcome.Unsupported("Media playback control unsupported by current player.")
        }
    }

    private fun readNotificationsIfPermitted(): PhoneActionOutcome {
        val enabledPackages = NotificationManagerCompat.getEnabledListenerPackages(context)
        if (!enabledPackages.contains(context.packageName)) {
            return PhoneActionOutcome.RequiresPermission(
                permissionName = "Notification Access",
                explanation = "Notification reading is disabled for privacy. Enable AIKO AI in Notification Access settings to read notifications.",
                settingsAction = Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS
            )
        }
        val recent = AikoNotificationListenerService.recentSummaries.value
        return if (recent.isEmpty()) {
            PhoneActionOutcome.Executed("Notifications", "Notification Access is active, and you currently have no unread notifications captured.")
        } else {
            val summaryText = recent.take(3).joinToString("\n") { "• ${it.appLabel}: ${it.title} — ${it.text}" }
            PhoneActionOutcome.Executed("Notifications", "Recent notifications:\n$summaryText")
        }
    }

    private fun openInstalledApp(query: String): PhoneActionOutcome {
        val pm = context.packageManager
        val cleanQuery = query.lowercase().trim()

        val aliasPackage = when {
            cleanQuery.contains("whatsapp") -> listOf("com.whatsapp", "com.whatsapp.w4b")
            cleanQuery.contains("tiktok") -> listOf("com.zhiliaoapp.musically", "com.ss.android.ugc.trill")
            cleanQuery.contains("messenger") -> listOf("com.facebook.orca")
            cleanQuery.contains("facebook") || cleanQuery.contains("fassbok") -> listOf("com.facebook.katana")
            else -> emptyList()
        }
        for (pkg in aliasPackage) {
            val directLaunch = pm.getLaunchIntentForPackage(pkg)
            if (directLaunch != null) {
                directLaunch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(directLaunch)
                return PhoneActionOutcome.Executed("Opened $query", "Opening $query.")
            }
        }

        val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val apps = pm.queryIntentActivities(mainIntent, 0)

        val matched = apps.firstOrNull { resolveInfo ->
            val label = resolveInfo.loadLabel(pm).toString().lowercase()
            val pkg = resolveInfo.activityInfo.packageName.lowercase()
            label == cleanQuery || label.contains(cleanQuery) || pkg.contains(cleanQuery)
        }

        return if (matched != null) {
            val launch = pm.getLaunchIntentForPackage(matched.activityInfo.packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                val appLabel = matched.loadLabel(pm).toString()
                PhoneActionOutcome.Executed("Opened $appLabel", "Opening $appLabel.")
            } else {
                PhoneActionOutcome.Unsupported("Found $query, but it cannot be launched directly.")
            }
        } else {
            PhoneActionOutcome.Unsupported("Could not find an installed app matching \"$query\".")
        }
    }

    private fun isTimeQuery(lower: String): Boolean =
        lower.contains("what time") || lower.contains("current time") || lower == "time" ||
            lower.contains("कति बज्यो") || lower.contains("समय") || lower.contains("कितने बजे")

    private fun isDateQuery(lower: String): Boolean =
        lower.contains("what date") || lower.contains("today's date") || lower.contains("what day") ||
            lower.contains("आज के बार") || lower.contains("आजको मिति") || lower.contains("तारीख")

    private fun extractNoteContent(text: String): String? {
        val patterns = listOf(
            Regex("""^(?:create|take|save|make|add)\s+(?:a\s+)?note(?:\s*:|\s+that|\s+to)?\s+(.+)$""", RegexOption.IGNORE_CASE),
            Regex("""^note\s*:\s*(.+)$""", RegexOption.IGNORE_CASE),
            Regex("""^नोट\s+(?:बनाऊ|लेख)\s*(.+)$""")
        )
        for (p in patterns) {
            val m = p.find(text.trim())
            if (m != null) {
                val content = m.groupValues[1].trim()
                if (content.isNotBlank()) return content
            }
        }
        return null
    }

    private fun formattedTimeReply(now: String, langCode: String): String = when (langCode) {
        "ne" -> "अहिले समय $now भएको छ।"
        "hi" -> "अभी $now बजे हैं।"
        "ja" -> "現在の時刻は $now です。"
        "ko" -> "현재 시간은 $now 입니다."
        "es" -> "La hora actual es $now."
        "fr" -> "Il est actuellement $now."
        else -> "The current time is $now."
    }

    private fun formattedDateReply(today: String, langCode: String): String = when (langCode) {
        "ne" -> "आजको मिति $today हो।"
        "hi" -> "आज $today है।"
        "ja" -> "今日は $today です。"
        else -> "Today is $today."
    }
}
