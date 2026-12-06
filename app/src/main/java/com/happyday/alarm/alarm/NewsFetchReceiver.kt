package com.happyday.alarm.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.PowerManager
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OutOfQuotaPolicy
import androidx.work.WorkManager
import com.happyday.alarm.HappyDayApplication
import com.happyday.alarm.data.remote.NewsFetchResult
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class NewsFetchReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val attempt = intent?.getIntExtra(EXTRA_ATTEMPT, 0) ?: 0
        val pendingResult = goAsync()
        val app = context.applicationContext as HappyDayApplication

        val powerManager = context.getSystemService(Context.POWER_SERVICE) as PowerManager
        val wakeLock = powerManager.newWakeLock(
            PowerManager.PARTIAL_WAKE_LOCK,
            "HappyDay:NewsFetchWakeLock"
        ).apply {
            setReferenceCounted(false)
            acquire(30_000L)
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val settings = app.settingsRepository.getCurrentSettings()
                val result = app.gitHubNewsFetcher.fetchNews(settings.githubJsonUrl)

                when (result) {
                    is NewsFetchResult.Success -> {
                        app.newsCacheRepository.saveValidNews(result.rawJson, result.payload)
                        app.alarmScheduler.cancelNewsFetchRetries()
                        app.alarmScheduler.scheduleDailyNewsFetch()
                    }
                    is NewsFetchResult.Failure -> {
                        enqueueConnectedNetworkWorker(context)
                        when (attempt) {
                            0 -> app.alarmScheduler.scheduleNewsFetchRetry(attempt = 1)
                            1 -> app.alarmScheduler.scheduleNewsFetchRetry(attempt = 2)
                            else -> app.alarmScheduler.scheduleDailyNewsFetch()
                        }
                    }
                }
            } finally {
                if (wakeLock.isHeld) {
                    wakeLock.release()
                }
                pendingResult.finish()
            }
        }
    }

    private fun enqueueConnectedNetworkWorker(context: Context) {
        val constraints = Constraints.Builder()
            .setRequiredNetworkType(NetworkType.CONNECTED)
            .build()

        val request = OneTimeWorkRequestBuilder<NewsFetchWorker>()
            .setConstraints(constraints)
            .setExpedited(OutOfQuotaPolicy.RUN_AS_NON_EXPEDITED_WORK_REQUEST)
            .build()

        WorkManager.getInstance(context).enqueueUniqueWork(
            NewsFetchWorker.UNIQUE_WORK_NAME,
            ExistingWorkPolicy.REPLACE,
            request
        )
    }

    companion object {
        const val ACTION_FETCH_NEWS = "com.happyday.alarm.ACTION_FETCH_NEWS"
        const val EXTRA_ATTEMPT = "extra_attempt"
    }
}
