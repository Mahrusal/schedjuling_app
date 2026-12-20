package com.example.messaging

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.local.DayFlowDatabase
import com.example.data.local.ReminderStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

object LocalNotificationHelper {
    const val CHANNEL_ID = "dayflow_personal_reminders"
    const val EXTRA_LOG_ID = "extra_log_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_MESSAGE = "extra_message"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            manager?.createNotificationChannel(channel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            NotificationManagerCompat.from(context).areNotificationsEnabled()
        }
    }

    fun showNotificationNow(
        context: Context,
        notificationId: Int,
        title: String,
        message: String
    ): DispatchResult {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) {
            return DispatchResult.Failed("Notification permission is disabled. Enable notifications in settings.")
        }

        val tapIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val tapPendingIntent = PendingIntent.getActivity(
            context,
            notificationId,
            tapIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message.lines().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(tapPendingIntent)
            .build()

        return runCatching {
            NotificationManagerCompat.from(context).notify(notificationId, notification)
            DispatchResult.NotifiedImmediately(notificationId)
        }.getOrElse {
            DispatchResult.Failed(it.message ?: "Could not post local notification.")
        }
    }

    fun scheduleLocalReminder(
        context: Context,
        logId: Long,
        triggerAtMillis: Long,
        title: String,
        message: String
    ): DispatchResult {
        ensureChannel(context)
        val now = System.currentTimeMillis()
        if (triggerAtMillis <= now + 3_000L) {
            return showNotificationNow(
                context = context,
                notificationId = logId.toInt().coerceAtLeast(1),
                title = title,
                message = message
            )
        }

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager
            ?: return DispatchResult.Failed("Alarm service unavailable on this device.")

        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            putExtra(EXTRA_LOG_ID, logId)
            putExtra(EXTRA_TITLE, title)
            putExtra(EXTRA_MESSAGE, message)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            logId.toInt(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        // Uses Play-policy-friendly setAndAllowWhileIdle without restricted SCHEDULE_EXACT_ALARM
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            triggerAtMillis,
            pendingIntent
        )
        return DispatchResult.ScheduledLocal(triggerAtMillis)
    }

    fun cancelScheduledReminder(context: Context, logId: Long) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(context, ReminderAlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            logId.toInt(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }
}

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val logId = intent.getLongExtra(LocalNotificationHelper.EXTRA_LOG_ID, -1L)
        val title = intent.getStringExtra(LocalNotificationHelper.EXTRA_TITLE) ?: "DayFlow Reminder"
        val message = intent.getStringExtra(LocalNotificationHelper.EXTRA_MESSAGE) ?: "You have an upcoming item."

        val result = LocalNotificationHelper.showNotificationNow(
            context = context,
            notificationId = if (logId > 0) logId.toInt() else System.currentTimeMillis().toInt(),
            title = title,
            message = message
        )

        if (logId > 0) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = DayFlowDatabase.getInstance(context).dayFlowDao()
                    when (result) {
                        is DispatchResult.NotifiedImmediately -> {
                            dao.updateReminderStatus(logId, ReminderStatus.DELIVERED_LOCAL, System.currentTimeMillis())
                        }
                        is DispatchResult.Failed -> {
                            dao.markReminderError(logId, ReminderStatus.FAILED, result.reason)
                        }
                        else -> Unit
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }
}

class BootCompletedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = DayFlowDatabase.getInstance(context).dayFlowDao()
                val futureLogs = dao.getFutureScheduledLocalReminders(System.currentTimeMillis())
                futureLogs.forEach { log ->
                    LocalNotificationHelper.scheduleLocalReminder(
                        context = context,
                        logId = log.id,
                        triggerAtMillis = log.scheduledForMillis,
                        title = log.eventTitle,
                        message = log.messageBody
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
