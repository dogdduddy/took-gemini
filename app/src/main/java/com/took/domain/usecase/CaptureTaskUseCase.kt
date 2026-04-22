package com.took.domain.usecase

import com.took.data.local.UserPreferences
import com.took.domain.model.LogEvent
import com.took.domain.model.ParserType
import com.took.domain.parser.LifeSegmentResolver
import com.took.domain.parser.TimeParseResult
import com.took.domain.parser.TimeParser
import com.took.domain.repository.LlmParserRepository
import com.took.domain.repository.TaskRepository
import javax.inject.Inject

class CaptureTaskUseCase @Inject constructor(
    private val timeParser: TimeParser,
    private val llmParserRepository: LlmParserRepository,
    private val taskRepository: TaskRepository,
    private val logEventUseCase: LogEventUseCase,
    private val userPreferences: UserPreferences,
) {
    suspend operator fun invoke(rawInput: String): CaptureResult {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return CaptureResult.Empty

        val startTime = System.currentTimeMillis()

        // LifeSchedule 로드 + Resolver 생성 (설정된 경우에만)
        val schedule = userPreferences.getLifeScheduleSync()
        val segmentResolver = if (schedule.isConfigured) {
            val isPremium = userPreferences.getIsPremiumSync()
            LifeSegmentResolver(schedule, isPremium)
        } else {
            null
        }

        // 1. 로컬 파싱 (생활 구간 매칭 포함)
        var parseResult: TimeParseResult = timeParser.parse(trimmed, segmentResolver)
        var parserUsed = ParserType.LOCAL

        // 2. 필요 시 LLM 폴백
        if (parseResult is TimeParseResult.NeedsFallback) {
            val fallbackHint = (parseResult as TimeParseResult.NeedsFallback).hint
            logEventUseCase { ts, sid ->
                LogEvent.ParseFailure(
                    timestamp = ts,
                    sessionId = sid,
                    rawInput = trimmed,
                    hint = fallbackHint,
                )
            }
            parseResult = llmParserRepository.parseFallback(trimmed, fallbackHint)
            parserUsed = ParserType.LLM_FALLBACK
        }

        val parseDuration = System.currentTimeMillis() - startTime

        // 3. 저장
        val result: CaptureResult = when (val pr = parseResult) {
            is TimeParseResult.Scheduled -> {
                val id = taskRepository.saveScheduled(
                    rawInput = trimmed,
                    parsedTitle = pr.title,
                    scheduledAt = pr.scheduledAt,
                    parserType = parserUsed,
                )
                CaptureResult.Scheduled(id, pr.title, pr.scheduledAt)
            }
            is TimeParseResult.Buffered -> {
                val id = taskRepository.saveBuffered(
                    rawInput = trimmed,
                    parsedTitle = pr.title,
                    parserType = parserUsed,
                )
                CaptureResult.Buffered(id, pr.title)
            }
            is TimeParseResult.NeedsFallback -> {
                // LLM 폴백도 실패 → 버퍼
                val id = taskRepository.saveBuffered(
                    rawInput = trimmed,
                    parsedTitle = pr.title,
                    parserType = parserUsed,
                )
                CaptureResult.Buffered(id, pr.title)
            }
        }

        // 4. 로그 (fire-and-forget)
        logEventUseCase { ts, sid ->
            LogEvent.TaskCaptured(
                timestamp = ts,
                sessionId = sid,
                rawInput = trimmed,
                parsedTitle = when (result) {
                    is CaptureResult.Scheduled -> result.title
                    is CaptureResult.Buffered -> result.title
                    is CaptureResult.Empty -> ""
                },
                hadTimeInfo = result is CaptureResult.Scheduled,
                parserUsed = parserUsed,
                parseDurationMs = parseDuration,
            )
        }

        return result
    }
}
