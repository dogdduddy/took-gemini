package com.dd.took.data.repository

import com.dd.took.BuildConfig
import com.dd.took.domain.parser.TimeParseResult
import com.dd.took.domain.repository.LlmParserRepository
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LlmParserRepositoryImpl @Inject constructor(
    // private val api: TookApi,  // TODO: 서버 준비 시 주입
) : LlmParserRepository {

    override suspend fun parseFallback(input: String, hint: String): TimeParseResult {
        if (!BuildConfig.ENABLE_SERVER_SYNC) {
            // 서버 미연결: 버퍼로 저장
            return TimeParseResult.Buffered(input)
        }

        // TODO: 서버 준비되면 구현
        // return try {
        //     val response = api.parseWithLlm(LlmParseRequest(input, hint))
        //     if (response.hasTime && response.scheduledAt != null) {
        //         TimeParseResult.Scheduled(
        //             title = response.title,
        //             scheduledAt = response.scheduledAt,
        //             confidence = 0.8f,
        //         )
        //     } else {
        //         TimeParseResult.Buffered(response.title)
        //     }
        // } catch (e: Exception) {
        //     TimeParseResult.Buffered(input)
        // }

        return TimeParseResult.Buffered(input)
    }
}
