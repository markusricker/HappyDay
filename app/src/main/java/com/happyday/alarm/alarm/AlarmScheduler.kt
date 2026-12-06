package com.happyday.alarm.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.work.WorkManager
import com.happyday.alarm.MainActivity
import com.happyday.alarm.data.local.SettingsRepository
import com.happyday.alarm.data.model.AppSettings
import java.time.ZoneId
import java.time.ZonedDateTime

class AlarmScheduler(
    private val context: Context,
    private val settingsRepository: SettingsRepository
) {
    private val alarmManager: AlarmManager =
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun canScheduleExactAlarms(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            alarmManager.canScheduleExactAlarms()
        } else {
            true
        }
    }

    fun scheduleDailyAlarm(hour: Int, minute: Int) {
        val safeHour = hour.coerceIn(AppSettings.MIN_ALARM_HOUR, AppSettings.MAX_ALARM_HOUR)
        val safeMinute = minute.coerceIn(0, 59)
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        var target = now
            .withHour(safeHour)
            .withMinute(safeMinute)
            .withSecond(0)
            .withNano(0)

        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }

        val triggerAtMillis = target.toInstant().toEpochMilli()
        val alarmIntent = createDailyAlarmPendingIntent()

        if (canScheduleExactAlarms()) {
            val showIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_SHOW_APP,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val alarmClockInfo = AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent)
            alarmManager.setAlarmClock(alarmClockInfo, alarmIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                alarmIntent
            )
        }
    }

    fun cancelDailyAlarm() {
        alarmManager.cancel(createDailyAlarmPendingIntent())
    }

    fun scheduleTestAlarmIn3Seconds() {
        val triggerAtMillis = System.currentTimeMillis() + 3_000L
        val testIntent = PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_TEST_ALARM,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_TRIGGER_ALARM
                putExtra(AlarmReceiver.EXTRA_IS_TEST_ALARM, true)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        if (canScheduleExactAlarms()) {
            val showIntent = PendingIntent.getActivity(
                context,
                REQUEST_CODE_SHOW_APP,
                Intent(context, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            alarmManager.setAlarmClock(
                AlarmManager.AlarmClockInfo(triggerAtMillis, showIntent),
                testIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                testIntent
            )
        }
    }

    fun scheduleDailyNewsFetch() {
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        var target = now
            .withHour(4)
            .withMinute(45)
            .withSecond(0)
            .withNano(0)

        if (!target.isAfter(now)) {
            target = target.plusDays(1)
        }

        scheduleExactOrIdle(
            triggerAtMillis = target.toInstant().toEpochMilli(),
            pendingIntent = createNewsFetchPendingIntent(
                requestCode = REQUEST_CODE_FETCH_PRIMARY,
                attempt = 0
            )
        )
    }

    fun scheduleNewsFetchRetry(attempt: Int) {
        val now = ZonedDateTime.now(ZoneId.systemDefault())
        val targetMinute = when (attempt) {
            1 -> 50
            2 -> 55
            else -> return
        }

        var target = now
            .withHour(4)
            .withMinute(targetMinute)
            .withSecond(0)
            .withNano(0)

        if (!target.isAfter(now)) {
            target = now.plusMinutes(1)
        }

        val requestCode = if (attempt == 1) REQUEST_CODE_FETCH_RETRY_1 else REQUEST_CODE_FETCH_RETRY_2
        scheduleExactOrIdle(
            triggerAtMillis = target.toInstant().toEpochMilli(),
            pendingIntent = createNewsFetchPendingIntent(
                requestCode = requestCode,
                attempt = attempt
            )
        )
    }

    fun cancelNewsFetchRetries() {
        alarmManager.cancel(
            createNewsFetchPendingIntent(REQUEST_CODE_FETCH_RETRY_1, attempt = 1)
        )
        alarmManager.cancel(
            createNewsFetchPendingIntent(REQUEST_CODE_FETCH_RETRY_2, attempt = 2)
        )
        WorkManager.getInstance(context).cancelUniqueWork(NewsFetchWorker.UNIQUE_WORK_NAME)
    }

    suspend fun syncAlarmWithSettings() {
        val settings = settingsRepository.getCurrentSettings()
        if (settings.alarmEnabled) {
            scheduleDailyAlarm(settings.alarmHour, settings.alarmMinute)
        } else {
            cancelDailyAlarm()
        }
        scheduleDailyNewsFetch()
    }

    private fun scheduleExactOrIdle(triggerAtMillis: Long, pendingIntent: PendingIntent) {
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        } else {
            alarmManager.setAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                triggerAtMillis,
                pendingIntent
            )
        }
    }

    private fun createDailyAlarmPendingIntent(): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            REQUEST_CODE_DAILY_ALARM,
            Intent(context, AlarmReceiver::class.java).apply {
                action = AlarmReceiver.ACTION_TRIGGER_ALARM
                putExtra(AlarmReceiver.EXTRA_IS_TEST_ALARM, false)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createNewsFetchPendingIntent(requestCode: Int, attempt: Int): PendingIntent {
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            Intent(context, NewsFetchReceiver::class.java).apply {
                action = NewsFetchReceiver.ACTION_FETCH_NEWS
                putExtra(NewsFetchReceiver.EXTRA_ATTEMPT, attempt)
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    companion object {
        private const val REQUEST_CODE_DAILY_ALARM = 1001
        private const val REQUEST_CODE_TEST_ALARM = 1002
        private const val REQUEST_CODE_SHOW_APP = 1003
        private const val REQUEST_CODE_FETCH_PRIMARY = 2001
        private const val REQUEST_CODE_FETCH_RETRY_1 = 2002
        private const val REQUEST_CODE_FETCH_RETRY_2 = 2003
    }
}
