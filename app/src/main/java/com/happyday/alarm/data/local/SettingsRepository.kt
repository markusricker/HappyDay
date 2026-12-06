package com.happyday.alarm.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.happyday.alarm.data.model.AppSettings
import com.happyday.alarm.data.model.ThemeMode
import com.happyday.alarm.data.remote.GitHubUrlUtils
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.settingsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "happyday_settings"
)

class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ALARM_ENABLED = booleanPreferencesKey("alarm_enabled")
        val ALARM_HOUR = intPreferencesKey("alarm_hour")
        val ALARM_MINUTE = intPreferencesKey("alarm_minute")
        val SELECTED_ALARM_FILE = stringPreferencesKey("selected_alarm_file")
        val MAX_VOLUME_PERCENT = floatPreferencesKey("max_volume_percent")
        val GITHUB_JSON_URL = stringPreferencesKey("github_json_url")
    }

    val settingsFlow: Flow<AppSettings> = context.settingsDataStore.data.map { prefs ->
        mapPreferences(prefs)
    }

    suspend fun getCurrentSettings(): AppSettings {
        return mapPreferences(context.settingsDataStore.data.first())
    }

    private fun mapPreferences(prefs: Preferences): AppSettings {
        val themeName = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name
        val themeMode = runCatching { ThemeMode.valueOf(themeName) }
            .getOrDefault(ThemeMode.DARK)

        val hour = (prefs[Keys.ALARM_HOUR] ?: 6)
            .coerceIn(AppSettings.MIN_ALARM_HOUR, AppSettings.MAX_ALARM_HOUR)
        val minute = (prefs[Keys.ALARM_MINUTE] ?: 30).coerceIn(0, 59)
        val volume = (prefs[Keys.MAX_VOLUME_PERCENT] ?: 0.85f).coerceIn(0.10f, 1.0f)
        val rawUrl = prefs[Keys.GITHUB_JSON_URL]
            ?.takeIf { it.isNotBlank() }
            ?: AppSettings.DEFAULT_GITHUB_JSON_URL

        return AppSettings(
            themeMode = themeMode,
            alarmEnabled = prefs[Keys.ALARM_ENABLED] ?: false,
            alarmHour = hour,
            alarmMinute = minute,
            selectedAlarmFileName = prefs[Keys.SELECTED_ALARM_FILE]?.takeIf { it.isNotBlank() },
            maxVolumePercent = volume,
            githubJsonUrl = rawUrl
        )
    }

    suspend fun setThemeMode(themeMode: ThemeMode) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.THEME_MODE] = themeMode.name
        }
    }

    suspend fun setAlarmEnabled(enabled: Boolean) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ALARM_ENABLED] = enabled
        }
    }

    suspend fun setAlarmTime(hour: Int, minute: Int) {
        val safeHour = hour.coerceIn(AppSettings.MIN_ALARM_HOUR, AppSettings.MAX_ALARM_HOUR)
        val safeMinute = minute.coerceIn(0, 59)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.ALARM_HOUR] = safeHour
            prefs[Keys.ALARM_MINUTE] = safeMinute
        }
    }

    suspend fun setSelectedAlarmFile(fileName: String?) {
        context.settingsDataStore.edit { prefs ->
            if (fileName.isNullOrBlank()) {
                prefs.remove(Keys.SELECTED_ALARM_FILE)
            } else {
                prefs[Keys.SELECTED_ALARM_FILE] = fileName
            }
        }
    }

    suspend fun setMaxVolumePercent(volumePercent: Float) {
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.MAX_VOLUME_PERCENT] = volumePercent.coerceIn(0.10f, 1.0f)
        }
    }

    suspend fun setGitHubJsonUrl(url: String) {
        val normalized = GitHubUrlUtils.normalizeToRawUrl(url)
        context.settingsDataStore.edit { prefs ->
            prefs[Keys.GITHUB_JSON_URL] = normalized.ifBlank {
                AppSettings.DEFAULT_GITHUB_JSON_URL
            }
        }
    }
}
