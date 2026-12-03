package com.example.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.StudyGoalConfig
import com.example.core.model.ThemePreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.studyVerseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "studyverse_preferences"
)

class StudyVersePreferences(private val context: Context) {

    private object Keys {
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val DAILY_GOAL_MINUTES = intPreferencesKey("daily_goal_minutes")
        val ACTIVE_FOCUS_CATEGORY = stringPreferencesKey("active_focus_category")
        val NOTIFY_WITH_CHAT_PREVIEW = booleanPreferencesKey("notify_with_chat_preview")
    }

    val themePreference: Flow<ThemePreference> = context.studyVerseDataStore.data.map { prefs ->
        val raw = prefs[Keys.THEME_PREFERENCE]
        ThemePreference.entries.firstOrNull { it.name == raw } ?: ThemePreference.DARK
    }

    val studyGoalConfig: Flow<StudyGoalConfig> = context.studyVerseDataStore.data.map { prefs ->
        StudyGoalConfig(
            targetMinutesPerDay = prefs[Keys.DAILY_GOAL_MINUTES] ?: 45,
            completedMinutesToday = 0,
            activeFocusCategoryId = prefs[Keys.ACTIVE_FOCUS_CATEGORY]
        )
    }

    val notifyWithChatPreview: Flow<Boolean> = context.studyVerseDataStore.data.map { prefs ->
        prefs[Keys.NOTIFY_WITH_CHAT_PREVIEW] ?: true
    }

    suspend fun setThemePreference(preference: ThemePreference) {
        context.studyVerseDataStore.edit { prefs ->
            prefs[Keys.THEME_PREFERENCE] = preference.name
        }
    }

    suspend fun setDailyGoalMinutes(minutes: Int) {
        context.studyVerseDataStore.edit { prefs ->
            prefs[Keys.DAILY_GOAL_MINUTES] = minutes.coerceIn(15, 360)
        }
    }

    suspend fun setActiveFocusCategory(categoryId: String?) {
        context.studyVerseDataStore.edit { prefs ->
            if (categoryId == null) {
                prefs.remove(Keys.ACTIVE_FOCUS_CATEGORY)
            } else {
                prefs[Keys.ACTIVE_FOCUS_CATEGORY] = categoryId
            }
        }
    }

    suspend fun setNotifyWithChatPreview(enabled: Boolean) {
        context.studyVerseDataStore.edit { prefs ->
            prefs[Keys.NOTIFY_WITH_CHAT_PREVIEW] = enabled
        }
    }
}
