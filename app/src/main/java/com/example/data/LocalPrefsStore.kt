package com.example.data

import android.content.Context
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable

enum class ThemeMode {
    SYSTEM,
    LIGHT,
    DARK;

    @Composable
    fun resolveDarkTheme(): Boolean = when (this) {
        SYSTEM -> isSystemInDarkTheme()
        LIGHT -> false
        DARK -> true
    }

    companion object {
        fun fromRaw(raw: String?): ThemeMode =
            entries.firstOrNull { it.name.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

data class LocalAppPrefs(
    val preferredName: String = "",
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultPriority: TaskPriority = TaskPriority.MEDIUM,
    val pendingOnboardingPrioritySync: Boolean = false
)

class LocalPrefsStore(context: Context) {
    private val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): LocalAppPrefs = LocalAppPrefs(
        preferredName = prefs.getString(KEY_NAME, "").orEmpty(),
        themeMode = ThemeMode.fromRaw(prefs.getString(KEY_THEME, ThemeMode.SYSTEM.name)),
        defaultPriority = TaskPriority.fromRaw(prefs.getString(KEY_PRIORITY, TaskPriority.MEDIUM.name))
            .takeIf { prefs.contains(KEY_PRIORITY) } ?: TaskPriority.MEDIUM,
        pendingOnboardingPrioritySync = prefs.getBoolean(KEY_PENDING_SYNC, false)
    )

    fun savePreferredName(name: String) {
        prefs.edit().putString(KEY_NAME, name.trim().take(32)).apply()
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME, mode.name).apply()
    }

    fun saveDefaultPriority(priority: TaskPriority, markPendingSync: Boolean = false) {
        prefs.edit()
            .putString(KEY_PRIORITY, priority.name)
            .putBoolean(KEY_PENDING_SYNC, markPendingSync)
            .apply()
    }

    fun clearPendingPrioritySync() {
        prefs.edit().putBoolean(KEY_PENDING_SYNC, false).apply()
    }

    fun loadTaskRepeat(taskId: String): TaskRepeat {
        if (taskId.isBlank()) return TaskRepeat.NONE
        return TaskRepeat.fromRaw(prefs.getString(repeatKey(taskId), TaskRepeat.NONE.name))
    }

    fun saveTaskRepeat(taskId: String, repeat: TaskRepeat) {
        if (taskId.isBlank()) return
        if (repeat == TaskRepeat.NONE) {
            prefs.edit().remove(repeatKey(taskId)).apply()
        } else {
            prefs.edit().putString(repeatKey(taskId), repeat.name).apply()
        }
    }

    fun deleteTaskRepeat(taskId: String) {
        if (taskId.isBlank()) return
        prefs.edit().remove(repeatKey(taskId)).apply()
    }

    private fun repeatKey(taskId: String): String = "$KEY_REPEAT_PREFIX$taskId"

    private companion object {
        const val PREFS_NAME = "settle_local_prefs"
        const val KEY_NAME = "preferred_name"
        const val KEY_THEME = "theme_mode"
        const val KEY_PRIORITY = "default_priority"
        const val KEY_PENDING_SYNC = "pending_onboarding_priority_sync"
        const val KEY_REPEAT_PREFIX = "task_repeat_"
    }
}
