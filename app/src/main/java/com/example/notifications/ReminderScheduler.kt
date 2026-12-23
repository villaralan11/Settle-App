package com.example.notifications

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.R
import com.example.data.LocalPrefsStore
import com.example.data.TaskItem
import com.example.data.TaskRepeat
import java.util.Calendar
import java.util.Locale

object ReminderScheduler {
    const val CHANNEL_ID = "settle_task_reminders"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_TASK_SUBTITLE = "extra_task_subtitle"
    const val EXTRA_DUE_DATE = "extra_due_date"
    const val EXTRA_DUE_TIME = "extra_due_time"
    const val EXTRA_REPEAT = "extra_repeat"

    private const val PREFS_NAME = "settle_reminders"
    private const val KEY_SCHEDULED_IDS = "scheduled_ids"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return
            if (manager.getNotificationChannel(CHANNEL_ID) != null) return
            val channel = NotificationChannel(
                CHANNEL_ID,
                context.getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = context.getString(R.string.notification_channel_desc)
                enableVibration(true)
            }
            manager.createNotificationChannel(channel)
        }
    }

    fun computeTriggerMillis(dueDate: String, dueTime: String): Long? {
        if (dueDate.isBlank() || dueTime.isBlank()) return null
        val dateParts = dueDate.split("-")
        val timeParts = dueTime.split(":")
        if (dateParts.size != 3 || timeParts.size != 2) return null

        val year = dateParts[0].toIntOrNull() ?: return null
        val month = dateParts[1].toIntOrNull()?.minus(1) ?: return null
        val day = dateParts[2].toIntOrNull() ?: return null
        val hour = timeParts[0].toIntOrNull() ?: return null
        val minute = timeParts[1].toIntOrNull() ?: return null
        if (month !in 0..11 || day !in 1..31 || hour !in 0..23 || minute !in 0..59) return null

        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
            set(Calendar.HOUR_OF_DAY, hour)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        return cal.timeInMillis
    }

    fun schedule(context: Context, task: TaskItem) {
        if (task.id.isBlank()) return
        val appContext = context.applicationContext
        val triggerAt = computeTriggerMillis(task.dueDate, task.dueTime)
        val now = System.currentTimeMillis()
        if (task.completed || triggerAt == null || triggerAt <= now) {
            cancel(appContext, task.id)
            return
        }

        ensureChannel(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val repeat = LocalPrefsStore(appContext).loadTaskRepeat(task.id)
        val pendingIntent = buildPendingIntent(
            context = appContext,
            taskId = task.id,
            title = task.title,
            subtitle = task.notes.ifBlank { task.listName },
            dueDate = task.dueDate,
            dueTime = task.dueTime,
            repeat = repeat
        )

        try {
            val canExact = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                alarmManager.canScheduleExactAlarms()
            } else {
                true
            }
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    triggerAt,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAt,
                pendingIntent
            )
        }
    }

    fun cancel(context: Context, taskId: String) {
        if (taskId.isBlank()) return
        val appContext = context.applicationContext
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val intent = Intent(appContext, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCodeFor(taskId),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        ) ?: return
        alarmManager.cancel(pendingIntent)
        pendingIntent.cancel()
    }

    fun syncAll(context: Context, tasks: List<TaskItem>) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val previouslyScheduled = prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty()

        val activeIds = mutableSetOf<String>()
        val now = System.currentTimeMillis()
        tasks.forEach { task ->
            val triggerAt = computeTriggerMillis(task.dueDate, task.dueTime)
            if (!task.completed && task.id.isNotBlank() && triggerAt != null && triggerAt > now) {
                schedule(appContext, task)
                activeIds.add(task.id)
            } else if (task.id.isNotBlank()) {
                cancel(appContext, task.id)
            }
        }

        // Cancel alarms for tasks that were deleted or no longer exist
        (previouslyScheduled - activeIds).forEach { staleId ->
            cancel(appContext, staleId)
        }
        prefs.edit().putStringSet(KEY_SCHEDULED_IDS, activeIds).apply()
    }

    fun nextOccurrenceDate(dueDate: String, repeat: TaskRepeat): String? {
        if (repeat == TaskRepeat.NONE || dueDate.isBlank()) return null
        val parts = dueDate.split("-")
        if (parts.size != 3) return null
        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull()?.minus(1) ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        val cal = Calendar.getInstance().apply {
            clear()
            set(year, month, day)
        }
        when (repeat) {
            TaskRepeat.DAILY -> cal.add(Calendar.DAY_OF_YEAR, 1)
            TaskRepeat.WEEKLY -> cal.add(Calendar.WEEK_OF_YEAR, 1)
            TaskRepeat.MONTHLY -> cal.add(Calendar.MONTH, 1)
            TaskRepeat.NONE -> return null
        }
        return String.format(
            Locale.US,
            "%04d-%02d-%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    private fun requestCodeFor(taskId: String): Int = taskId.hashCode() and 0x7FFFFFFF

    private fun buildPendingIntent(
        context: Context,
        taskId: String,
        title: String,
        subtitle: String,
        dueDate: String,
        dueTime: String,
        repeat: TaskRepeat
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TITLE, title)
            putExtra(EXTRA_TASK_SUBTITLE, subtitle)
            putExtra(EXTRA_DUE_DATE, dueDate)
            putExtra(EXTRA_DUE_TIME, dueTime)
            putExtra(EXTRA_REPEAT, repeat.name)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(taskId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
