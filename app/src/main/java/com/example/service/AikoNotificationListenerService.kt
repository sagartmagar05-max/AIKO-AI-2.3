package com.example.service

import android.app.Notification
import android.content.pm.PackageManager
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class CapturedNotificationSummary(
    val key: String,
    val appLabel: String,
    val title: String,
    val text: String,
    val postTime: Long
)

class AikoNotificationListenerService : NotificationListenerService() {

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val notification = sbn?.notification ?: return
        if (sbn.packageName == packageName) return

        val extras = notification.extras ?: return
        val title = extras.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty().trim()
        val text = extras.getCharSequence(Notification.EXTRA_TEXT)?.toString().orEmpty().trim()
        if (title.isBlank() && text.isBlank()) return

        val appLabel = try {
            val appInfo = packageManager.getApplicationInfo(sbn.packageName, 0)
            packageManager.getApplicationLabel(appInfo).toString()
        } catch (_: PackageManager.NameNotFoundException) {
            sbn.packageName
        }

        val entry = CapturedNotificationSummary(
            key = sbn.key,
            appLabel = appLabel,
            title = title,
            text = text,
            postTime = sbn.postTime
        )
        val updated = (listOf(entry) + _recentSummaries.value.filterNot { it.key == sbn.key }).take(15)
        _recentSummaries.value = updated
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        val key = sbn?.key ?: return
        _recentSummaries.value = _recentSummaries.value.filterNot { it.key == key }
    }

    companion object {
        private val _recentSummaries = MutableStateFlow<List<CapturedNotificationSummary>>(emptyList())
        val recentSummaries: StateFlow<List<CapturedNotificationSummary>> = _recentSummaries.asStateFlow()

        fun clearCaptured() {
            _recentSummaries.value = emptyList()
        }
    }
}
