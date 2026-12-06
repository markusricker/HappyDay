package com.happyday.alarm

import android.app.Application
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.happyday.alarm.alarm.AlarmScheduler
import com.happyday.alarm.data.local.AlarmSoundRepository
import com.happyday.alarm.data.local.NewsCacheRepository
import com.happyday.alarm.data.local.SettingsRepository
import com.happyday.alarm.data.remote.GitHubNewsFetcher
import com.happyday.alarm.tts.NewsTtsManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class HappyDayApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var settingsRepository: SettingsRepository
        private set

    lateinit var newsCacheRepository: NewsCacheRepository
        private set

    lateinit var alarmSoundRepository: AlarmSoundRepository
        private set

    lateinit var gitHubNewsFetcher: GitHubNewsFetcher
        private set

    lateinit var alarmScheduler: AlarmScheduler
        private set

    lateinit var newsTtsManager: NewsTtsManager
        private set

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(applicationContext)
        newsCacheRepository = NewsCacheRepository(applicationContext)
        alarmSoundRepository = AlarmSoundRepository(applicationContext)
        gitHubNewsFetcher = GitHubNewsFetcher()
        alarmScheduler = AlarmScheduler(applicationContext, settingsRepository)
        newsTtsManager = NewsTtsManager(applicationContext)

        createNotificationChannels()

        appScope.launch {
            val defaultBundledFile = alarmSoundRepository.syncBundledAlarms()
            if (defaultBundledFile != null) {
                val current = settingsRepository.getCurrentSettings()
                if (current.selectedAlarmFileName == null) {
                    settingsRepository.setSelectedAlarmFile(defaultBundledFile)
                }
            }
        }
    }

    private fun createNotificationChannels() {
        val notificationManager =
            getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val alarmChannel = NotificationChannel(
            ALARM_NOTIFICATION_CHANNEL_ID,
            "HappyDay Wake-Up Alarm",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Full-screen morning alarm alerts"
            lockscreenVisibility = android.app.Notification.VISIBILITY_PUBLIC
            setSound(null, null)
            enableVibration(false)
            setBypassDnd(true)
        }
        notificationManager.createNotificationChannel(alarmChannel)

        val statusChannel = NotificationChannel(
            STATUS_NOTIFICATION_CHANNEL_ID,
            "HappyDay Alarm Status",
            NotificationManager.IMPORTANCE_LOW
        ).apply {
            description = "Quiet background news sync notifications"
            setSound(null, null)
            enableVibration(false)
        }
        notificationManager.createNotificationChannel(statusChannel)
    }

    companion object {
        const val ALARM_NOTIFICATION_CHANNEL_ID = "happyday_alarm_channel_v1"
        const val STATUS_NOTIFICATION_CHANNEL_ID = "happyday_status_channel_v1"
    }
}
