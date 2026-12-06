package com.happyday.alarm.data.model

import java.util.Locale

enum class ThemeMode(val label: String) {
    DARK("Dark"),
    LIGHT("Light"),
    SYSTEM("System")
}

data class AppSettings(
    val themeMode: ThemeMode = ThemeMode.DARK,
    val alarmEnabled: Boolean = false,
    val alarmHour: Int = 6,
    val alarmMinute: Int = 30,
    val selectedAlarmFileName: String? = null,
    val maxVolumePercent: Float = 0.85f,
    val githubJsonUrl: String = DEFAULT_GITHUB_JSON_URL
) {
    fun formattedAlarmTime(): String {
        val safeHour = alarmHour.coerceIn(MIN_ALARM_HOUR, MAX_ALARM_HOUR)
        val safeMinute = alarmMinute.coerceIn(0, 59)
        return String.format(Locale.US, "%02d:%02d", safeHour, safeMinute)
    }

    companion object {
        const val DEFAULT_GITHUB_JSON_URL =
            "https://raw.githubusercontent.com/markusricker/HappyDay/main/news.json"
        const val MIN_ALARM_HOUR = 5
        const val MAX_ALARM_HOUR = 23
    }
}
