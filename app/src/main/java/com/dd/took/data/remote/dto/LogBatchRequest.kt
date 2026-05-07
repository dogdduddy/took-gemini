package com.dd.took.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LogBatchRequest(
    @Json(name = "logs") val logs: List<LogDto>,
)

@JsonClass(generateAdapter = true)
data class LogDto(
    @Json(name = "event_type") val eventType: String,
    @Json(name = "event_data") val eventData: String,
    @Json(name = "session_id") val sessionId: String,
    @Json(name = "timestamp") val timestamp: Long,
)
