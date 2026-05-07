package com.dd.took.domain.repository

import com.dd.took.domain.parser.TimeParseResult

interface LlmParserRepository {
    /**
     * LLM 기반 시간 파싱.
     * ENABLE_SERVER_SYNC = false 인 지금은 항상 Buffered 반환.
     */
    suspend fun parseFallback(input: String, hint: String): TimeParseResult
}
