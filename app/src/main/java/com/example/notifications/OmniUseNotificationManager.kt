package com.example.notifications

import android.Manifest
import android.annotation.SuppressLint
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.ConversationMode
import java.util.concurrent.atomic.AtomicBoolean

class OmniUseNotificationManager(context: Context) {

    private val appContext = context.applicationContext

    init {
        ensureChannel()
    }

    fun hasPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                appContext,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        }
    }

    fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = appContext.getSystemService(NotificationManager::class.java) ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) == null) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    appContext.getString(R.string.notifications_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = appContext.getString(R.string.notifications_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }
    }

    @SuppressLint("MissingPermission")
    fun notifyAiReplyReady(
        sessionId: String,
        sessionTitle: String,
        mode: ConversationMode,
        replyText: String
    ): Boolean {
        if (isAppForeground.get() || !hasPermission()) return false
        ensureChannel()

        val cleanSnippet = stripMarkdownForPreview(replyText)
            .ifBlank { "Tap to view your Gemini reply." }
            .take(280)
        val title = sessionTitle.ifBlank { mode.title }
        val notificationId = sessionId.hashCode() and 0x7FFFFFFF

        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(BRAND_INDIGO_ARGB)
            .setContentTitle("$title • ${mode.badge}")
            .setContentText(cleanSnippet)
            .setStyle(NotificationCompat.BigTextStyle().bigText(cleanSnippet))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(NotificationCompat.CATEGORY_MESSAGE)
            .setAutoCancel(true)
            .setContentIntent(createLaunchIntent(sessionId, notificationId))
            .build()

        NotificationManagerCompat.from(appContext).notify(notificationId, notification)
        return true
    }

    @SuppressLint("MissingPermission")
    fun sendTestNotification(activeSessionId: String?): Boolean {
        if (!hasPermission()) return false
        ensureChannel()

        val title = appContext.getString(R.string.app_name)
        val body = appContext.getString(R.string.notifications_test_body)
        val notification = NotificationCompat.Builder(appContext, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setColor(BRAND_INDIGO_ARGB)
            .setContentTitle("$title Notifications Active")
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(createLaunchIntent(activeSessionId, TEST_NOTIFICATION_ID))
            .build()

        NotificationManagerCompat.from(appContext).notify(TEST_NOTIFICATION_ID, notification)
        return true
    }

    private fun createLaunchIntent(sessionId: String?, requestCode: Int): PendingIntent {
        val intent = Intent(appContext, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            if (!sessionId.isNullOrBlank()) {
                putExtra(EXTRA_SESSION_ID, sessionId)
            }
        }
        return PendingIntent.getActivity(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun stripMarkdownForPreview(raw: String): String {
        return raw
            .replace(Regex("```[\\s\\S]*?```"), "[Code snippet]")
            .replace(Regex("`([^`]*)`"), "$1")
            .replace(Regex("[*_~#>]"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    companion object {
        const val CHANNEL_ID = "omniuse_responses"
        const val EXTRA_SESSION_ID = "omniuse_extra_session_id"
        private const val TEST_NOTIFICATION_ID = 9001
        private const val BRAND_INDIGO_ARGB = 0xFF6366F1.toInt()

        private val isAppForeground = AtomicBoolean(false)

        fun setAppForeground(inForeground: Boolean) {
            isAppForeground.set(inForeground)
        }

        fun isAppInForeground(): Boolean = isAppForeground.get()

        fun openSystemNotificationSettings(context: Context) {
            val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                }
            } else {
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = android.net.Uri.fromParts("package", context.packageName, null)
                }
            }.apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }
}
