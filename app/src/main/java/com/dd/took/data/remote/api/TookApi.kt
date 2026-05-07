package com.dd.took.data.remote.api

import com.dd.took.data.remote.dto.LlmParseRequest
import com.dd.took.data.remote.dto.LlmParseResponse
import com.dd.took.data.remote.dto.LogBatchRequest
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

interface TookApi {
    @POST("logs/batch")
    suspend fun uploadLogs(@Body logs: LogBatchRequest): Response<Unit>

    @POST("parse/llm")
    suspend fun parseWithLlm(@Body request: LlmParseRequest): LlmParseResponse
}
