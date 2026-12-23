package com.example.data

import androidx.annotation.Keep
import com.example.R
import com.example.ui.theme.FichasPalette
import com.example.ui.theme.PrioritySurfaceTokens
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

enum class TaskPriority(val sortRank: Int, val labelRes: Int) {
    HIGH(0, R.string.priority_high),
    MEDIUM(1, R.string.priority_medium),
    LOW(2, R.string.priority_low),
    NONE(3, R.string.priority_none);

    fun surfaceTokens(palette: FichasPalette): PrioritySurfaceTokens = when (this) {
        HIGH -> palette.high
        MEDIUM -> palette.medium
        LOW -> palette.low
        NONE -> palette.none
    }

    companion object {
        fun fromRaw(raw: String?): TaskPriority =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE

        val logicalOrder: List<TaskPriority> = listOf(NONE, LOW, MEDIUM, HIGH)
    }
}

enum class TaskRepeat(val labelRes: Int) {
    NONE(R.string.repeat_none),
    DAILY(R.string.repeat_daily),
    WEEKLY(R.string.repeat_weekly),
    MONTHLY(R.string.repeat_monthly);

    companion object {
        fun fromRaw(raw: String?): TaskRepeat =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: NONE
    }
}

@Keep
@IgnoreExtraProperties
data class SubtaskItem(
    val id: String = UUID.randomUUID().toString().replace("-", "").take(12),
    val title: String = "",
    val done: Boolean = false
) {
    fun toMap(): Map<String, Any> = mapOf(
        "id" to id,
        "title" to title.trim().take(140),
        "done" to done
    )
}

@Keep
@IgnoreExtraProperties
data class TaskItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val notes: String = "",
    val priority: String = TaskPriority.NONE.name,
    val completed: Boolean = false,
    val listId: String = DEFAULT_LIST_ID,
    val listName: String = DEFAULT_LIST_NAME,
    val dueDate: String = "",
    val dueTime: String = "",
    val subtasks: List<SubtaskItem> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val priorityEnum: TaskPriority
        get() = TaskPriority.fromRaw(priority)

    val completedSubtasksCount: Int
        get() = subtasks.count { it.done }

    companion object {
        const val DEFAULT_LIST_ID = "personal"
        const val DEFAULT_LIST_NAME = "Personal"
        const val MAX_TITLE_LENGTH = 140
        const val MAX_NOTES_LENGTH = 1200
        const val MAX_SUBTASKS = 25
        const val MAX_LIST_NAME_LENGTH = 40
    }
}

@Keep
@IgnoreExtraProperties
data class TaskList(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    val userId: String = "",
    val showCompleted: Boolean = true,
    val defaultPriority: String = TaskPriority.MEDIUM.name,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val defaultPriorityEnum: TaskPriority
        get() = TaskPriority.fromRaw(defaultPriority)
}

data class DayChip(
    val isoDate: String,
    val dayNumber: String,
    val dayShort: String,
    val isToday: Boolean,
    val isTomorrow: Boolean
)

object DateHelper {
    private val spanishLocale = Locale.forLanguageTag("es-ES")

    private fun isoFormatter(): SimpleDateFormat =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).apply { isLenient = false }

    private fun displayDayFormatter(): SimpleDateFormat =
        SimpleDateFormat("d MMM", spanishLocale)

    private fun dayNameShortFormatter(): SimpleDateFormat =
        SimpleDateFormat("EEE", spanishLocale)

    private fun dayNumberFormatter(): SimpleDateFormat =
        SimpleDateFormat("dd", spanishLocale)

    fun todayIso(): String = isoFormatter().format(Date())

    fun offsetDaysIso(daysOffset: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, daysOffset)
        return isoFormatter().format(cal.time)
    }

    fun fromMillisToIso(millis: Long): String {
        val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
        cal.timeInMillis = millis
        val localYear = cal.get(Calendar.YEAR)
        val localMonth = cal.get(Calendar.MONTH) + 1
        val localDay = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", localYear, localMonth, localDay)
    }

    fun toUtcMillis(isoDate: String): Long? {
        if (isoDate.isBlank()) return null
        return runCatching {
            val parts = isoDate.split("-")
            if (parts.size != 3) return null
            val cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"))
            cal.clear()
            cal.set(parts[0].toInt(), parts[1].toInt() - 1, parts[2].toInt())
            cal.timeInMillis
        }.getOrNull()
    }

    fun buildUpcomingDays(count: Int = 10): List<DayChip> {
        val cal = Calendar.getInstance()
        return (0 until count).map { offset ->
            val date = cal.time
            val iso = isoFormatter().format(date)
            val rawShort = dayNameShortFormatter().format(date).replace(".", "")
            val capitalized = rawShort.replaceFirstChar {
                if (it.isLowerCase()) it.titlecase(spanishLocale) else it.toString()
            }.take(3)
            val chip = DayChip(
                isoDate = iso,
                dayNumber = dayNumberFormatter().format(date),
                dayShort = capitalized,
                isToday = offset == 0,
                isTomorrow = offset == 1
            )
            cal.add(Calendar.DAY_OF_YEAR, 1)
            chip
        }
    }

    fun formatShortDate(isoDate: String, todayLabel: String, tomorrowLabel: String): String {
        if (isoDate.isBlank()) return ""
        val today = todayIso()
        val tomorrow = offsetDaysIso(1)
        if (isoDate == today) return todayLabel
        if (isoDate == tomorrow) return tomorrowLabel
        return runCatching {
            val date = isoFormatter().parse(isoDate) ?: return isoDate
            displayDayFormatter().format(date).replace(".", "")
        }.getOrDefault(isoDate)
    }

    fun formatTime(time24: String): String {
        if (time24.isBlank()) return ""
        return runCatching {
            val parts = time24.split(":")
            if (parts.size != 2) return time24
            val hour = parts[0].toInt()
            val minute = parts[1].toInt()
            String.format(Locale.US, "%02d:%02d", hour, minute)
        }.getOrDefault(time24)
    }

    fun isOverdue(isoDate: String, completed: Boolean): Boolean {
        if (completed || isoDate.isBlank()) return false
        return isoDate < todayIso()
    }
}
