package com.example.service

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.AikoApplication
import com.example.MainActivity
import com.example.R
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Safely restores user awareness after device reboot or app update without violating
 * Android 14/15/16 restrictions on starting microphone foreground services from background boot receivers.
 */
class AikoBootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? AikoApplication ?: return@launch
                val settings = app.container.preferencesRepository.settingsFlow.first()
                if (settings.autoStartOnBoot && settings.aiEnabled && settings.alwaysActiveBackground && settings.notificationsEnabled) {
                    postResumePromptNotification(context)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun postResumePromptNotification(context: Context) {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val channelId = AikoForegroundService.CHANNEL_ID
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            nm.createNotificationChannel(channel)
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("auto_resume_ai", true)
        }
        val openPending = PendingIntent.getActivity(
            context,
            901,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_aiko_logo_transparent)
            .setContentTitle("Resume AIKO AI")
            .setContentText("Device restarted. Tap to reactivate hands-free microphone listening.")
            .setContentIntent(openPending)
            .setAutoCancel(true)
            .build()

        try {
            nm.notify(AikoForegroundService.NOTIFICATION_ID + 1, notification)
        } catch (_: SecurityException) {
            // POST_NOTIFICATIONS not granted on Android 13+
        }
    }
}
