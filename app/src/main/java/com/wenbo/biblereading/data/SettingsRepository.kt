package com.wenbo.biblereading.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class LanguageMode(val key: String) {
    BOTH("both"),
    ZH("zh"),
    EN("en");

    companion object {
        fun fromKey(key: String?): LanguageMode = entries.firstOrNull { it.key == key } ?: BOTH
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(key: String?): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

data class AppSettings(
    val reminderEnabled: Boolean = true,
    val reminderHour: Int = 8,
    val reminderMinute: Int = 0,
    val languageMode: LanguageMode = LanguageMode.BOTH,
    val fontScale: Float = 1.0f,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val lastBookId: Int = 1,
    val lastChapter: Int = 1,
    val notificationPrompted: Boolean = false,
)

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

/**
 * 界面设置（DataStore）。方法只改偏好值；
 * 提醒的实际安排由 [com.wenbo.biblereading.di.AppContainer] 统一处理。
 */
class SettingsRepository(private val context: Context) {

    private val dataStore: DataStore<Preferences>
        get() = context.applicationContext.dataStore

    val settings: Flow<AppSettings> = dataStore.data
        .catch { e ->
            if (e is IOException) emit(emptyPreferences()) else throw e
        }
        .map { p ->
            AppSettings(
                reminderEnabled = p[Keys.REMINDER_ENABLED] ?: true,
                languageMode = LanguageMode.fromKey(p[Keys.LANGUAGE_MODE]),
                reminderHour = (p[Keys.REMINDER_HOUR] ?: 8).coerceIn(0, 23),
                reminderMinute = (p[Keys.REMINDER_MINUTE] ?: 0).coerceIn(0, 59),
                fontScale = p[Keys.FONT_SCALE] ?: 1.0f,
                themeMode = ThemeMode.fromKey(p[Keys.THEME_MODE]),
                lastBookId = p[Keys.LAST_BOOK_ID] ?: 1,
                lastChapter = p[Keys.LAST_CHAPTER] ?: 1,
                notificationPrompted = p[Keys.NOTIFICATION_PROMPTED] ?: false,
            )
        }

    suspend fun setReminderEnabled(enabled: Boolean) = edit { it[Keys.REMINDER_ENABLED] = enabled }

    suspend fun setReminderTime(hour: Int, minute: Int) = edit {
        it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
        it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
    }

    suspend fun setLanguageMode(mode: LanguageMode) = edit { it[Keys.LANGUAGE_MODE] = mode.key }

    suspend fun setFontScale(scale: Float) = edit { it[Keys.FONT_SCALE] = scale }

    suspend fun setThemeMode(mode: ThemeMode) = edit { it[Keys.THEME_MODE] = mode.key }

    suspend fun setLastPosition(bookId: Int, chapter: Int) = edit {
        it[Keys.LAST_BOOK_ID] = bookId
        it[Keys.LAST_CHAPTER] = chapter
    }

    suspend fun setNotificationPrompted(prompted: Boolean) = edit { it[Keys.NOTIFICATION_PROMPTED] = prompted }

    private suspend fun edit(block: (MutablePreferences) -> Unit) {
        dataStore.edit(block)
    }

    private object Keys {
        val REMINDER_ENABLED = booleanPreferencesKey("reminder_enabled")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val LANGUAGE_MODE = stringPreferencesKey("language_mode")
        val FONT_SCALE = floatPreferencesKey("font_scale")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val LAST_BOOK_ID = intPreferencesKey("last_book_id")
        val LAST_CHAPTER = intPreferencesKey("last_chapter")
        val NOTIFICATION_PROMPTED = booleanPreferencesKey("notification_prompted")
    }
}
