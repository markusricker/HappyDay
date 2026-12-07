package com.happyday.alarm.data.model

import kotlinx.serialization.Serializable

@Serializable
data class NewsItem(
    val tag: String = "",
    val headline: String,
    val summary: String,
    val source: String,
    val link: String
)
