package com.happyday.alarm.data.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Serializable
data class NewsPayload(
    val date: String,
    @SerialName("morning_note")
    val morningNote: String,
    val items: List<NewsItem> = emptyList()
) {
    fun formattedDisplayDate(): String {
        return try {
            val parsed = LocalDate.parse(date.trim(), DateTimeFormatter.ISO_LOCAL_DATE)
            parsed.format(DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH))
        } catch (_: Exception) {
            date.trim()
        }
    }
}

@Serializable
data class NewsItem(
    val tag: String = "",
    val headline: String,
    val summary: String,
    val source: String,
    val link: String
)
