package com.dd.took.domain.repository

import com.dd.took.domain.model.ParserType

interface ParserAnalyticsRepository {

    /** 시간 힌트 감지됐지만 파싱 실패한 케이스 (100% 수집) */
    suspend fun logParseFailure(
        rawInput: String,
        failureReason: String,
        matchedHint: String? = null,
    )

    /** 성공 케이스 (10% 샘플링) */
    suspend fun logParseSuccess(
        rawInput: String,
        parsedTitle: String,
        matchedSegment: String?,
        matchedPattern: String?,
        scheduledAt: Long?,
        hasRecurrence: Boolean,
    )

    /** 캘린더 컨텍스트 매칭 결과 (100% 수집) */
    suspend fun logCalendarContext(
        rawInput: String,
        matchedPattern: String,
        success: Boolean,
        failReason: String?,
    )

    /** 빠른 완료 = 사용자 불만족 시그널 (100% 수집) */
    suspend fun logSuspiciousQuickComplete(
        rawInput: String,
        parsedTitle: String,
        scheduledAt: Long?,
        parserUsed: ParserType,
        completionLatencyMs: Long,
        nagCount: Int,
    )

    /** 어떤 segment도 매칭 안 된 케이스 (100% 수집) */
    suspend fun logParserUnmatched(
        rawInput: String,
    )
}
