package com.happyday.alarm.alarm

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.happyday.alarm.HappyDayApplication
import com.happyday.alarm.data.remote.NewsFetchResult

class NewsFetchWorker(
    appContext: Context,
    params: WorkerParameters
) : CoroutineWorker(appContext, params) {

    override suspend fun doWork(): Result {
        val app = applicationContext as HappyDayApplication
        val settings = app.settingsRepository.getCurrentSettings()
        return when (val result = app.gitHubNewsFetcher.fetchNews(settings.githubJsonUrl)) {
            is NewsFetchResult.Success -> {
                app.newsCacheRepository.saveValidNews(result.rawJson, result.payload)
                app.alarmScheduler.cancelNewsFetchRetries()
                app.alarmScheduler.scheduleDailyNewsFetch()
                Result.success()
            }
            is NewsFetchResult.Failure -> {
                Result.retry()
            }
        }
    }

    companion object {
        const val UNIQUE_WORK_NAME = "happyday_news_retry_work"
    }
}
