package com.happyday.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat
import com.happyday.alarm.HappyDayApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val isTestAlarm = intent?.getBooleanExtra(EXTRA_IS_TEST_ALARM, false) ?: false

        val serviceIntent = Intent(context, AlarmForegroundService::class.java).apply {
            action = AlarmForegroundService.ACTION_START_ALARM
            putExtra(EXTRA_IS_TEST_ALARM, isTestAlarm)
        }
        ContextCompat.startForegroundService(context, serviceIntent)

        if (!isTestAlarm) {
            val pendingResult = goAsync()
            val app = context.applicationContext as HappyDayApplication
            CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                try {
                    val settings = app.settingsRepository.getCurrentSettings()
                    if (settings.alarmEnabled) {
                        app.alarmScheduler.scheduleDailyAlarm(
                            settings.alarmHour,
                            settings.alarmMinute
                        )
                    }
                } finally {
                    pendingResult.finish()
                }
            }
        }
    }

    companion object {
        const val ACTION_TRIGGER_ALARM = "com.happyday.alarm.ACTION_TRIGGER_ALARM"
        const val EXTRA_IS_TEST_ALARM = "extra_is_test_alarm"
    }
}
