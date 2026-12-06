package com.happyday.alarm.data.remote

import android.net.Uri
import com.happyday.alarm.data.model.NewsPayload
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL

object GitHubUrlUtils {

    fun normalizeToRawUrl(input: String): String {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return ""

        val blobRegex = Regex(
            pattern = "^https?://(?:www\\.)?github\\.com/([^/]+)/([^/]+)/blob/(.+)$",
            option = RegexOption.IGNORE_CASE
        )
        val blobMatch = blobRegex.find(trimmed)
        if (blobMatch != null) {
            val owner = blobMatch.groupValues[1]
            val repo = blobMatch.groupValues[2]
            val rest = blobMatch.groupValues[3]
            return "https://raw.githubusercontent.com/$owner/$repo/$rest"
        }

        val rawAliasRegex = Regex(
            pattern = "^https?://raw\\.github\\.com/(.+)$",
            option = RegexOption.IGNORE_CASE
        )
        val rawAliasMatch = rawAliasRegex.find(trimmed)
        if (rawAliasMatch != null) {
            return "https://raw.githubusercontent.com/${rawAliasMatch.groupValues[1]}"
        }

        return trimmed
    }

    fun buildCacheBustedUrl(inputUrl: String, timestampMillis: Long = System.currentTimeMillis()): String {
        val rawUrl = normalizeToRawUrl(inputUrl)
        val uri = Uri.parse(rawUrl)
        val builder = uri.buildUpon().clearQuery()
        for (name in uri.queryParameterNames) {
            if (name != "t") {
                for (value in uri.getQueryParameters(name)) {
                    builder.appendQueryParameter(name, value)
                }
            }
        }
        builder.appendQueryParameter("t", timestampMillis.toString())
        return builder.build().toString()
    }
}

sealed interface NewsFetchResult {
    data class Success(
        val payload: NewsPayload,
        val rawJson: String
    ) : NewsFetchResult

    data class Failure(
        val message: String
    ) : NewsFetchResult
}

class GitHubNewsFetcher {

    private val json = Json {
        ignoreUnknownKeys = true
        isLenient = false
    }

    suspend fun fetchNews(configuredUrl: String): NewsFetchResult = withContext(Dispatchers.IO) {
        val normalizedUrl = GitHubUrlUtils.normalizeToRawUrl(configuredUrl)
        if (!normalizedUrl.startsWith("https://", ignoreCase = true) &&
            !normalizedUrl.startsWith("http://", ignoreCase = true)
        ) {
            return@withContext NewsFetchResult.Failure("Invalid JSON URL")
        }

        val requestUrl = GitHubUrlUtils.buildCacheBustedUrl(normalizedUrl)
        var connection: HttpURLConnection? = null
        try {
            val url = URL(requestUrl)
            connection = (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15_000
                readTimeout = 15_000
                useCaches = false
                instanceFollowRedirects = true
                setRequestProperty("Cache-Control", "no-cache, no-store, must-revalidate")
                setRequestProperty("Pragma", "no-cache")
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "HappyDayAlarm-Android/1.0")
            }

            val responseCode = connection.responseCode
            if (responseCode !in 200..299) {
                return@withContext NewsFetchResult.Failure("HTTP $responseCode while fetching news")
            }

            val rawJson = BufferedReader(
                InputStreamReader(connection.inputStream, Charsets.UTF_8)
            ).use { reader ->
                reader.readText()
            }

            if (rawJson.isBlank()) {
                return@withContext NewsFetchResult.Failure("Received empty response")
            }

            val parsed = json.decodeFromString(NewsPayload.serializer(), rawJson)
            if (parsed.date.isBlank() || parsed.morningNote.isBlank()) {
                return@withContext NewsFetchResult.Failure("Missing required JSON fields")
            }

            val sanitizedItems = parsed.items.filter { item ->
                item.headline.isNotBlank() && item.summary.isNotBlank()
            }

            val validatedPayload = parsed.copy(items = sanitizedItems)
            NewsFetchResult.Success(payload = validatedPayload, rawJson = rawJson)
        } catch (e: kotlinx.serialization.SerializationException) {
            NewsFetchResult.Failure("Invalid JSON format")
        } catch (e: Exception) {
            val reason = e.localizedMessage?.takeIf { it.isNotBlank() } ?: "Network unavailable"
            NewsFetchResult.Failure("Fetch failed: $reason")
        } finally {
            connection?.disconnect()
        }
    }
}
