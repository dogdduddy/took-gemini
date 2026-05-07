package com.dd.took.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LlmParseResponse(
    @Json(name = "title") val title: String,
    @Json(name = "has_time") val hasTime: Boolean,
    @Json(name = "scheduled_at") val scheduledAt: Long? = null,
    @Json(name = "confidence") val confidence: Float = 0.8f,
)
