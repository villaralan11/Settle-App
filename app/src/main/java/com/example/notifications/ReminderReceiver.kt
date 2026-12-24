package com.example.notifications

import android.Manifest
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
import com.example.data.TaskItem
import com.example.data.TaskRepeat

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_ID).orEmpty()
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_TITLE)
            ?.ifBlank { context.getString(R.string.app_name) }
            ?: context.getString(R.string.app_name)
        val subtitle = intent.getStringExtra(ReminderScheduler.EXTRA_TASK_SUBTITLE).orEmpty()
        val originalDueDate = intent.getStringExtra(ReminderScheduler.EXTRA_DUE_DATE).orEmpty()
        val dueTime = intent.getStringExtra(ReminderScheduler.EXTRA_DUE_TIME).orEmpty()
        val repeat = TaskRepeat.fromRaw(intent.getStringExtra(ReminderScheduler.EXTRA_REPEAT))
        val scheduledTrigger = intent.getLongExtra(ReminderScheduler.EXTRA_TRIGGER_MILLIS, 0L)

        if (taskId.isNotBlank() && repeat != TaskRepeat.NONE && originalDueDate.isNotBlank() && dueTime.isNotBlank()) {
            val rescheduleFrom = maxOf(System.currentTimeMillis(), scheduledTrigger)
            ReminderScheduler.schedule(
                context = context,
                task = TaskItem(
                    id = taskId,
                    title = title,
                    notes = subtitle,
                    dueDate = originalDueDate,
                    dueTime = dueTime,
                    completed = false
                ),
                nowMillis = rescheduleFrom
            )
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        ReminderScheduler.ensureChannel(context)

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            (taskId.hashCode() and 0x7FFFFFFF),
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .apply {
                if (subtitle.isNotBlank()) {
                    setContentText(subtitle)
                } else {
                    setContentText(context.getString(R.string.notification_default_body))
                }
            }
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .setContentIntent(contentIntent)
            .build()

        val notificationId = if (taskId.isNotBlank()) taskId.hashCode() and 0x7FFFFFFF else 1001
        NotificationManagerCompat.from(context).notify(notificationId, notification)
    }
}
