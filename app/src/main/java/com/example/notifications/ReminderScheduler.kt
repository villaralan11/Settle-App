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
import java.util.TimeZone

data class ReminderOccurrence(
    val date: String,
    val triggerMillis: Long
)

object ReminderScheduler {
    const val CHANNEL_ID = "settle_task_reminders"
    const val EXTRA_TASK_ID = "extra_task_id"
    const val EXTRA_TASK_TITLE = "extra_task_title"
    const val EXTRA_TASK_SUBTITLE = "extra_task_subtitle"
    const val EXTRA_DUE_DATE = "extra_due_date"
    const val EXTRA_DUE_TIME = "extra_due_time"
    const val EXTRA_REPEAT = "extra_repeat"
    const val EXTRA_TRIGGER_MILLIS = "extra_trigger_millis"

    private const val PREFS_NAME = "settle_reminders"
    private const val KEY_SCHEDULED_IDS = "scheduled_ids"
    private const val MILLIS_PER_DAY = 86_400_000L

    private data class ParsedDate(val year: Int, val monthZeroBased: Int, val day: Int)
    private data class ParsedTime(val hour: Int, val minute: Int)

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

    private fun parseDate(dueDate: String, timeZone: TimeZone): ParsedDate? {
        if (dueDate.isBlank()) return null
        val parts = dueDate.trim().split("-")
        if (parts.size != 3) return null

        val year = parts[0].toIntOrNull() ?: return null
        val month = parts[1].toIntOrNull()?.minus(1) ?: return null
        val day = parts[2].toIntOrNull() ?: return null
        if (year !in 1..9999 || month !in 0..11 || day !in 1..31) return null

        val validator = Calendar.getInstance(timeZone).apply {
            isLenient = false
            clear()
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, day)
        }
        return try {
            // Force strict validation (rejects dates like 2026-02-29 or 2026-04-31)
            validator.timeInMillis
            ParsedDate(
                year = validator.get(Calendar.YEAR),
                monthZeroBased = validator.get(Calendar.MONTH),
                day = validator.get(Calendar.DAY_OF_MONTH)
            )
        } catch (_: IllegalArgumentException) {
            null
        }
    }

    private fun parseTime(dueTime: String): ParsedTime? {
        if (dueTime.isBlank()) return null
        val parts = dueTime.trim().split(":")
        if (parts.size != 2) return null

        val hour = parts[0].toIntOrNull() ?: return null
        val minute = parts[1].toIntOrNull() ?: return null
        if (hour !in 0..23 || minute !in 0..59) return null
        return ParsedTime(hour = hour, minute = minute)
    }

    private fun buildOccurrenceCalendar(
        anchor: ParsedDate,
        time: ParsedTime,
        repeat: TaskRepeat,
        periods: Int,
        timeZone: TimeZone
    ): Calendar {
        val cal = Calendar.getInstance(timeZone).apply {
            clear()
        }
        when (repeat) {
            TaskRepeat.NONE -> {
                cal.set(anchor.year, anchor.monthZeroBased, anchor.day, time.hour, time.minute, 0)
            }

            TaskRepeat.DAILY -> {
                cal.set(anchor.year, anchor.monthZeroBased, anchor.day, time.hour, time.minute, 0)
                if (periods != 0) cal.add(Calendar.DAY_OF_YEAR, periods)
            }

            TaskRepeat.WEEKLY -> {
                cal.set(anchor.year, anchor.monthZeroBased, anchor.day, time.hour, time.minute, 0)
                if (periods != 0) cal.add(Calendar.DATE, periods * 7)
            }

            TaskRepeat.MONTHLY -> {
                val totalMonths = anchor.year * 12 + anchor.monthZeroBased + periods
                val targetYear = totalMonths / 12
                val targetMonth = totalMonths % 12
                cal.set(Calendar.YEAR, targetYear)
                cal.set(Calendar.MONTH, targetMonth)
                cal.set(Calendar.DAY_OF_MONTH, 1)
                val maxDay = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
                cal.set(Calendar.DAY_OF_MONTH, minOf(anchor.day, maxDay))
                cal.set(Calendar.HOUR_OF_DAY, time.hour)
                cal.set(Calendar.MINUTE, time.minute)
                cal.set(Calendar.SECOND, 0)
            }
        }
        cal.set(Calendar.MILLISECOND, 0)
        return cal
    }

    private fun formatDate(cal: Calendar): String = String.format(
        Locale.US,
        "%04d-%02d-%02d",
        cal.get(Calendar.YEAR),
        cal.get(Calendar.MONTH) + 1,
        cal.get(Calendar.DAY_OF_MONTH)
    )

    fun computeTriggerMillis(
        dueDate: String,
        dueTime: String,
        timeZone: TimeZone = TimeZone.getDefault()
    ): Long? {
        val anchor = parseDate(dueDate, timeZone) ?: return null
        val time = parseTime(dueTime) ?: return null
        return buildOccurrenceCalendar(anchor, time, TaskRepeat.NONE, 0, timeZone).timeInMillis
    }

    fun computeOccurrenceDate(
        anchorDate: String,
        repeat: TaskRepeat,
        periods: Int,
        timeZone: TimeZone = TimeZone.getDefault()
    ): String? {
        if (periods < 0) return null
        if (repeat == TaskRepeat.NONE && periods > 0) return null
        val anchor = parseDate(anchorDate, timeZone) ?: return null
        val cal = buildOccurrenceCalendar(anchor, ParsedTime(12, 0), repeat, periods, timeZone)
        return formatDate(cal)
    }

    /**
     * Computes the first occurrence strictly after [nowMillis] by stepping [periods]
     * from the original [dueDate] anchor so month-end dates (like the 31st) never drift.
     */
    fun computeNextOccurrence(
        dueDate: String,
        dueTime: String,
        repeat: TaskRepeat,
        nowMillis: Long,
        timeZone: TimeZone = TimeZone.getDefault()
    ): ReminderOccurrence? {
        val anchor = parseDate(dueDate, timeZone) ?: return null
        val time = parseTime(dueTime) ?: return null
        val anchorCal = buildOccurrenceCalendar(anchor, time, TaskRepeat.NONE, 0, timeZone)
        val anchorMillis = anchorCal.timeInMillis

        if (anchorMillis > nowMillis) {
            return ReminderOccurrence(date = formatDate(anchorCal), triggerMillis = anchorMillis)
        }
        if (repeat == TaskRepeat.NONE) {
            return null
        }

        val nowCal = Calendar.getInstance(timeZone).apply { timeInMillis = nowMillis }
        var n = when (repeat) {
            TaskRepeat.DAILY -> ((nowMillis - anchorMillis) / MILLIS_PER_DAY).toInt().coerceAtLeast(1) - 1
            TaskRepeat.WEEKLY -> ((nowMillis - anchorMillis) / (MILLIS_PER_DAY * 7L)).toInt().coerceAtLeast(1) - 1
            TaskRepeat.MONTHLY -> {
                val monthDiff = (nowCal.get(Calendar.YEAR) - anchor.year) * 12 +
                    (nowCal.get(Calendar.MONTH) - anchor.monthZeroBased)
                (monthDiff - 1).coerceAtLeast(0)
            }

            TaskRepeat.NONE -> return null
        }
        if (n < 0) n = 0

        var candidate = buildOccurrenceCalendar(anchor, time, repeat, n, timeZone)
        while (candidate.timeInMillis <= nowMillis) {
            n++
            candidate = buildOccurrenceCalendar(anchor, time, repeat, n, timeZone)
        }
        return ReminderOccurrence(date = formatDate(candidate), triggerMillis = candidate.timeInMillis)
    }

    fun schedule(
        context: Context,
        task: TaskItem,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        if (task.id.isBlank()) return
        val appContext = context.applicationContext
        val repeat = LocalPrefsStore(appContext).loadTaskRepeat(task.id)
        val next = computeNextOccurrence(
            dueDate = task.dueDate,
            dueTime = task.dueTime,
            repeat = repeat,
            nowMillis = nowMillis
        )
        if (task.completed || next == null) {
            cancel(appContext, task.id)
            return
        }

        scheduleInternal(appContext, task, repeat, next)
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val updated = prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty().toMutableSet()
        if (updated.add(task.id)) {
            prefs.edit().putStringSet(KEY_SCHEDULED_IDS, updated).apply()
        }
    }

    private fun scheduleInternal(
        appContext: Context,
        task: TaskItem,
        repeat: TaskRepeat,
        next: ReminderOccurrence
    ) {
        ensureChannel(appContext)
        val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        val pendingIntent = buildPendingIntent(
            context = appContext,
            taskId = task.id,
            title = task.title,
            subtitle = task.notes.ifBlank { task.listName },
            originalDueDate = task.dueDate,
            dueTime = task.dueTime,
            repeat = repeat,
            triggerMillis = next.triggerMillis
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
                    next.triggerMillis,
                    pendingIntent
                )
            } else {
                alarmManager.setAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    next.triggerMillis,
                    pendingIntent
                )
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                next.triggerMillis,
                pendingIntent
            )
        }
    }

    fun cancel(context: Context, taskId: String) {
        if (taskId.isBlank()) return
        val appContext = context.applicationContext
        cancelInternal(appContext, taskId)
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val existing = prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty()
        if (taskId in existing) {
            val updated = existing.toMutableSet().apply { remove(taskId) }
            prefs.edit().putStringSet(KEY_SCHEDULED_IDS, updated).apply()
        }
    }

    private fun cancelInternal(appContext: Context, taskId: String) {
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

    fun syncAll(
        context: Context,
        tasks: List<TaskItem>,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val localPrefs = LocalPrefsStore(appContext)
        val previouslyScheduled = prefs.getStringSet(KEY_SCHEDULED_IDS, emptySet()).orEmpty()

        val activeIds = mutableSetOf<String>()
        tasks.forEach { task ->
            if (task.id.isBlank()) return@forEach
            val repeat = localPrefs.loadTaskRepeat(task.id)
            val next = computeNextOccurrence(
                dueDate = task.dueDate,
                dueTime = task.dueTime,
                repeat = repeat,
                nowMillis = nowMillis
            )
            if (!task.completed && next != null) {
                scheduleInternal(appContext, task, repeat, next)
                activeIds.add(task.id)
            } else {
                cancelInternal(appContext, task.id)
            }
        }

        // Cancel alarms for tasks that were deleted or no longer exist
        (previouslyScheduled - activeIds).forEach { staleId ->
            cancelInternal(appContext, staleId)
        }
        prefs.edit().putStringSet(KEY_SCHEDULED_IDS, activeIds).apply()
    }

    fun nextOccurrenceDate(dueDate: String, repeat: TaskRepeat): String? =
        computeOccurrenceDate(anchorDate = dueDate, repeat = repeat, periods = 1)

    private fun requestCodeFor(taskId: String): Int = taskId.hashCode() and 0x7FFFFFFF

    private fun buildPendingIntent(
        context: Context,
        taskId: String,
        title: String,
        subtitle: String,
        originalDueDate: String,
        dueTime: String,
        repeat: TaskRepeat,
        triggerMillis: Long
    ): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(EXTRA_TASK_ID, taskId)
            putExtra(EXTRA_TASK_TITLE, title)
            putExtra(EXTRA_TASK_SUBTITLE, subtitle)
            putExtra(EXTRA_DUE_DATE, originalDueDate)
            putExtra(EXTRA_DUE_TIME, dueTime)
            putExtra(EXTRA_REPEAT, repeat.name)
            putExtra(EXTRA_TRIGGER_MILLIS, triggerMillis)
        }
        return PendingIntent.getBroadcast(
            context,
            requestCodeFor(taskId),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }
}

