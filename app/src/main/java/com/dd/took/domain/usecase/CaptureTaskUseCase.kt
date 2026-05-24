package com.dd.took.domain.usecase

import com.dd.took.data.local.UserPreferences
import com.dd.took.data.local.calendar.CalendarProviderClient
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.model.ParserType
import com.dd.took.domain.model.PlusUsageEventType
import com.dd.took.domain.repository.LlmParserRepository
import com.dd.took.domain.repository.ParserAnalyticsRepository
import com.dd.took.domain.repository.PlusSubscriptionRepository
import com.dd.took.domain.repository.PremiumEntitlementRepository
import com.dd.took.domain.repository.TaskRepository
import com.dd.took.util.PlusUsageEvaluator
import com.dd.tookparser.CalendarContextResolver
import com.dd.tookparser.LifeSegmentResolver
import com.dd.tookparser.RecurrenceRule
import com.dd.tookparser.RecurrenceType
import com.dd.tookparser.TimeParseResult
import com.dd.tookparser.TimeParser
import java.util.UUID
import kotlinx.datetime.DayOfWeek
import javax.inject.Inject

class CaptureTaskUseCase @Inject constructor(
    private val timeParser: TimeParser,
    private val llmParserRepository: LlmParserRepository,
    private val taskRepository: TaskRepository,
    private val logEventUseCase: LogEventUseCase,
    private val userPreferences: UserPreferences,
    private val premiumEntitlementRepository: PremiumEntitlementRepository,
    private val calendarProviderClient: CalendarProviderClient,
    private val parserAnalyticsRepository: ParserAnalyticsRepository,
    private val plusSubscriptionRepository: PlusSubscriptionRepository,
) {
    suspend operator fun invoke(rawInput: String): CaptureResult {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return CaptureResult.Empty

        val startTime = System.currentTimeMillis()

        val schedule = userPreferences.getLifeScheduleSync()
        val isPremium = premiumEntitlementRepository.isPremiumNow()
        val segmentResolver = LifeSegmentResolver(schedule, isPremium)

        val calendarResolver = if (isPremium) {
            CalendarContextResolver(calendarProviderClient::findNearestEventByKeywords)
        } else null

        var parseResult: TimeParseResult = timeParser.parse(trimmed, segmentResolver, calendarResolver)
        var parserUsed = ParserType.LOCAL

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
            parserAnalyticsRepository.logParseFailure(
                rawInput = trimmed,
                failureReason = "needs_fallback",
                matchedHint = fallbackHint?.toString(),
            )
            parseResult = llmParserRepository.parseFallback(trimmed, fallbackHint)
            parserUsed = ParserType.LLM_FALLBACK
        }

        val parseDuration = System.currentTimeMillis() - startTime

        val hasCalendarTrigger = !isPremium && containsCalendarTrigger(trimmed)

        val detectedRule = (parseResult as? TimeParseResult.Scheduled)?.recurrenceRule
        val effectiveRule = if (detectedRule != null && !isPremium) null else detectedRule

        val result: CaptureResult = when (val pr = parseResult) {
            is TimeParseResult.Scheduled -> {
                val isPast = pr.scheduledAt <= System.currentTimeMillis()
                val recurrenceGroupId = if (effectiveRule != null) UUID.randomUUID().toString() else null
                val id = if (isPast) {
                    taskRepository.saveCompletedScheduled(
                        rawInput = trimmed,
                        parsedTitle = pr.title,
                        scheduledAt = pr.scheduledAt,
                        parserType = parserUsed,
                        recurrenceRule = effectiveRule,
                        recurrenceGroupId = recurrenceGroupId,
                    )
                } else {
                    taskRepository.saveScheduled(
                        rawInput = trimmed,
                        parsedTitle = pr.title,
                        scheduledAt = pr.scheduledAt,
                        parserType = parserUsed,
                        recurrenceRule = effectiveRule,
                        recurrenceGroupId = recurrenceGroupId,
                    )
                }

                parserAnalyticsRepository.logParseSuccess(
                    rawInput = trimmed,
                    parsedTitle = pr.title,
                    matchedSegment = null,
                    matchedPattern = null,
                    scheduledAt = pr.scheduledAt,
                    hasRecurrence = effectiveRule != null,
                )

                when {
                    isPast ->
                        CaptureResult.CompletedScheduled(id, pr.title, pr.scheduledAt)
                    detectedRule != null && effectiveRule == null ->
                        CaptureResult.ScheduledWithPremiumHint(
                            id = id,
                            title = pr.title,
                            scheduledAt = pr.scheduledAt,
                            hintMessage = "반복 일정은 프리미엄 기능이에요. 이번만 단발성으로 등록했어요.",
                        )
                    effectiveRule != null ->
                        CaptureResult.ScheduledRecurring(
                            id = id,
                            title = pr.title,
                            scheduledAt = pr.scheduledAt,
                            recurrenceDescription = describeRecurrence(effectiveRule),
                        )
                    else ->
                        CaptureResult.Scheduled(id, pr.title, pr.scheduledAt)
                }
            }
            is TimeParseResult.BufferedWithHint -> {
                val id = taskRepository.saveBuffered(
                    rawInput = trimmed,
                    parsedTitle = pr.title,
                    parserType = parserUsed,
                )
                parserAnalyticsRepository.logCalendarContext(
                    rawInput = trimmed,
                    matchedPattern = pr.hint.toString(),
                    success = false,
                    failReason = "buffered_with_hint",
                )
                CaptureResult.BufferedWithCalendarHint(id, pr.title, pr.hint)
            }
            is TimeParseResult.Buffered -> {
                val id = taskRepository.saveBuffered(
                    rawInput = trimmed,
                    parsedTitle = pr.title,
                    parserType = parserUsed,
                )
                if (hasCalendarTrigger) {
                    CaptureResult.BufferedWithPremiumCalendarHint(id, pr.title)
                } else {
                    parserAnalyticsRepository.logParserUnmatched(rawInput = trimmed)
                    CaptureResult.Buffered(id, pr.title)
                }
            }
            is TimeParseResult.NeedsFallback -> {
                val id = taskRepository.saveBuffered(
                    rawInput = trimmed,
                    parsedTitle = pr.title,
                    parserType = parserUsed,
                )
                parserAnalyticsRepository.logParseFailure(
                    rawInput = trimmed,
                    failureReason = "llm_also_failed",
                    matchedHint = pr.hint?.toString(),
                )
                CaptureResult.Buffered(id, pr.title)
            }
        }

        logEventUseCase { ts, sid ->
            LogEvent.TaskCaptured(
                timestamp = ts,
                sessionId = sid,
                rawInput = trimmed,
                parsedTitle = when (result) {
                    is CaptureResult.Scheduled -> result.title
                    is CaptureResult.CompletedScheduled -> result.title
                    is CaptureResult.Buffered -> result.title
                    is CaptureResult.ScheduledRecurring -> result.title
                    is CaptureResult.ScheduledWithPremiumHint -> result.title
                    is CaptureResult.BufferedWithCalendarHint -> result.title
                    is CaptureResult.BufferedWithPremiumCalendarHint -> result.title
                    is CaptureResult.Empty -> ""
                },
                hadTimeInfo = result is CaptureResult.Scheduled
                    || result is CaptureResult.CompletedScheduled
                    || result is CaptureResult.ScheduledRecurring
                    || result is CaptureResult.ScheduledWithPremiumHint,
                parserUsed = parserUsed,
                parseDurationMs = parseDuration,
            )
        }

        // Plus 사용량 이벤트 기록 (프리미엄 사용자만)
        if (isPremium) {
            recordPlusUsageEvents(trimmed, result, effectiveRule)
        }

        return result
    }

    private suspend fun recordPlusUsageEvents(
        input: String,
        result: CaptureResult,
        effectiveRule: RecurrenceRule?,
    ) {
        when (result) {
            is CaptureResult.Scheduled, is CaptureResult.CompletedScheduled -> {
                plusSubscriptionRepository.recordPlusUsageEvent(
                    type = PlusUsageEventType.TIME_PARSED_SUCCESS,
                )
                if (effectiveRule != null) {
                    plusSubscriptionRepository.recordPlusUsageEvent(
                        type = PlusUsageEventType.RECURRING_EVENT_ADDED,
                    )
                } else if (PlusUsageEvaluator.isPlusFeatureInput(input)) {
                    val keyword = PlusUsageEvaluator.getMatchedLifestyleKeyword(input)
                    val scheduledAt = when (result) {
                        is CaptureResult.Scheduled -> result.scheduledAt
                        is CaptureResult.CompletedScheduled -> result.scheduledAt
                        else -> null
                    }
                    plusSubscriptionRepository.recordPlusUsageEvent(
                        type = PlusUsageEventType.LIFESTYLE_KEYWORD_CONVERTED,
                        expression = keyword,
                        mappedTime = scheduledAt?.let { formatScheduledTime(it) },
                    )
                }
            }
            is CaptureResult.ScheduledRecurring -> {
                plusSubscriptionRepository.recordPlusUsageEvent(
                    type = PlusUsageEventType.TIME_PARSED_SUCCESS,
                )
                plusSubscriptionRepository.recordPlusUsageEvent(
                    type = PlusUsageEventType.RECURRING_EVENT_ADDED,
                )
            }
            is CaptureResult.Buffered, is CaptureResult.BufferedWithCalendarHint -> {
                plusSubscriptionRepository.recordPlusUsageEvent(
                    type = PlusUsageEventType.TIME_PARSED_FAIL,
                )
            }
            else -> Unit
        }
    }

    private fun formatScheduledTime(millis: Long): String {
        val formatter = java.time.format.DateTimeFormatter.ofPattern("M/d HH:mm")
        return java.time.Instant.ofEpochMilli(millis)
            .atZone(java.time.ZoneId.systemDefault())
            .format(formatter)
    }

    private fun containsCalendarTrigger(input: String): Boolean {
        val triggers = listOf("전에", "끝나고", "끝나면", "후에", "다녀와서", "다녀오고")
        val contexts = listOf("회의", "미팅", "치과", "병원", "면접", "수업", "학원", "만나기", "가기")
        return triggers.any { input.contains(it) } && contexts.any { input.contains(it) }
    }

    private fun describeRecurrence(rule: RecurrenceRule): String {
        return when (rule.type) {
            RecurrenceType.DAILY -> "매일"
            RecurrenceType.WEEKLY -> {
                val dayNames = rule.daysOfWeek.sortedBy { it.value }.map { dow ->
                    when (dow) {
                        DayOfWeek.MONDAY -> "월"
                        DayOfWeek.TUESDAY -> "화"
                        DayOfWeek.WEDNESDAY -> "수"
                        DayOfWeek.THURSDAY -> "목"
                        DayOfWeek.FRIDAY -> "금"
                        DayOfWeek.SATURDAY -> "토"
                        DayOfWeek.SUNDAY -> "일"
                        else -> ""
                    }
                }
                val prefix = if (rule.interval == 1) "매주" else "격주"
                val nameSet = dayNames.toSet()
                when {
                    nameSet == setOf("토", "일") -> "${prefix} 주말"
                    nameSet == setOf("월", "화", "수", "목", "금") -> "${prefix} 평일"
                    else -> "$prefix ${dayNames.joinToString("·")}요일"
                }
            }
            RecurrenceType.MONTHLY -> "매달 ${rule.dayOfMonth}일"
        }
    }
}
