package com.happyday.alarm.data.local

import android.content.Context
import com.happyday.alarm.data.model.NewsPayload
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.serialization.json.Json
import java.io.File

class NewsCacheRepository(private val context: Context) {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    private val cacheFile: File
        get() = File(context.filesDir, CACHE_FILE_NAME)

    private val _cachedNews = MutableStateFlow<NewsPayload?>(readCachedNewsFromDisk())
    val cachedNews: StateFlow<NewsPayload?> = _cachedNews.asStateFlow()

    fun getCurrentCachedNews(): NewsPayload? {
        return _cachedNews.value ?: readCachedNewsFromDisk().also {
            _cachedNews.value = it
        }
    }

    @Synchronized
    fun saveValidNews(rawJson: String, payload: NewsPayload) {
        val tempFile = File(context.filesDir, "$CACHE_FILE_NAME.tmp")
        tempFile.writeText(rawJson, Charsets.UTF_8)
        if (cacheFile.exists()) {
            cacheFile.delete()
        }
        val renamed = tempFile.renameTo(cacheFile)
        if (!renamed) {
            cacheFile.writeText(rawJson, Charsets.UTF_8)
            tempFile.delete()
        }
        _cachedNews.value = payload
    }

    @Synchronized
    fun clearCache() {
        if (cacheFile.exists()) {
            cacheFile.delete()
        }
        _cachedNews.value = null
    }

    @Synchronized
    private fun readCachedNewsFromDisk(): NewsPayload? {
        return try {
            if (!cacheFile.exists() || cacheFile.length() == 0L) {
                return null
            }
            val content = cacheFile.readText(Charsets.UTF_8)
            val parsed = json.decodeFromString(NewsPayload.serializer(), content)
            if (parsed.date.isBlank() || parsed.morningNote.isBlank()) {
                null
            } else {
                parsed
            }
        } catch (_: Exception) {
            null
        }
    }

    companion object {
        private const val CACHE_FILE_NAME = "cached_news.json"
    }
}
