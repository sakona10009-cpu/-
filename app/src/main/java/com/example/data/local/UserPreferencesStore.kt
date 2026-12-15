package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "rifqat_prefs")

data class AppPreferences(
    val darkTheme: Boolean = false,
    val showTashkeel: Boolean = true,
    val readerFontSizeSp: Float = 22f,
    val reminderHour: Int = 6,
    val reminderMinute: Int = 0,
    val localDisplayName: String = "رفيق الذكر",
    val localDailyReminderEnabled: Boolean = true,
    val localEncouragementEnabled: Boolean = true,
    val localWeeklyGoal: Int = 5,
    val readerFontFamily: String = "AMIRI"
)

class UserPreferencesStore(private val context: Context) {
    private object Keys {
        val DARK_THEME = booleanPreferencesKey("dark_theme")
        val SHOW_TASHKEEL = booleanPreferencesKey("show_tashkeel")
        val FONT_SIZE_SP = floatPreferencesKey("font_size_sp")
        val REMINDER_HOUR = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE = intPreferencesKey("reminder_minute")
        val LOCAL_DISPLAY_NAME = stringPreferencesKey("local_display_name")
        val LOCAL_DAILY_REMINDER = booleanPreferencesKey("local_daily_reminder")
        val LOCAL_ENCOURAGEMENT = booleanPreferencesKey("local_encouragement")
        val LOCAL_WEEKLY_GOAL = intPreferencesKey("local_weekly_goal")
        val READER_FONT_FAMILY = stringPreferencesKey("reader_font_family")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            darkTheme = prefs[Keys.DARK_THEME] ?: false,
            showTashkeel = prefs[Keys.SHOW_TASHKEEL] ?: true,
            readerFontSizeSp = prefs[Keys.FONT_SIZE_SP] ?: 22f,
            reminderHour = prefs[Keys.REMINDER_HOUR] ?: 6,
            reminderMinute = prefs[Keys.REMINDER_MINUTE] ?: 0,
            localDisplayName = prefs[Keys.LOCAL_DISPLAY_NAME] ?: "رفيق الذكر",
            localDailyReminderEnabled = prefs[Keys.LOCAL_DAILY_REMINDER] ?: true,
            localEncouragementEnabled = prefs[Keys.LOCAL_ENCOURAGEMENT] ?: true,
            localWeeklyGoal = prefs[Keys.LOCAL_WEEKLY_GOAL] ?: 5,
            readerFontFamily = prefs[Keys.READER_FONT_FAMILY] ?: "AMIRI"
        )
    }

    suspend fun setDarkTheme(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DARK_THEME] = enabled }
    }

    suspend fun setShowTashkeel(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_TASHKEEL] = enabled }
    }

    suspend fun setFontSizeSp(sizeSp: Float) {
        context.dataStore.edit { it[Keys.FONT_SIZE_SP] = sizeSp.coerceIn(16f, 34f) }
    }

    suspend fun setReaderFontFamily(fontKey: String) {
        val normalized = when (fontKey) {
            "AMIRI", "TAJAWAL", "SYSTEM" -> fontKey
            else -> "AMIRI"
        }
        context.dataStore.edit { it[Keys.READER_FONT_FAMILY] = normalized }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setLocalProfile(displayName: String, weeklyGoal: Int) {
        context.dataStore.edit {
            it[Keys.LOCAL_DISPLAY_NAME] = displayName.trim().ifBlank { "رفيق الذكر" }.take(80)
            it[Keys.LOCAL_WEEKLY_GOAL] = weeklyGoal.coerceIn(1, 200)
        }
    }

    suspend fun setLocalNotificationPrefs(
        dailyReminderEnabled: Boolean,
        encouragementEnabled: Boolean,
        hour: Int,
        minute: Int
    ) {
        context.dataStore.edit {
            it[Keys.LOCAL_DAILY_REMINDER] = dailyReminderEnabled
            it[Keys.LOCAL_ENCOURAGEMENT] = encouragementEnabled
            it[Keys.REMINDER_HOUR] = hour.coerceIn(0, 23)
            it[Keys.REMINDER_MINUTE] = minute.coerceIn(0, 59)
        }
    }
}
