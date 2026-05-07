package com.dd.took.data.remote.dto

import com.squareup.moshi.Json
import com.squareup.moshi.JsonClass

@JsonClass(generateAdapter = true)
data class LlmParseRequest(
    @Json(name = "input") val input: String,
    @Json(name = "hint") val hint: String,
    @Json(name = "now_epoch_ms") val nowEpochMs: Long = System.currentTimeMillis(),
)
