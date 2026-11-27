package com.dd.took.domain.usecase

import com.dd.took.data.local.UserPreferences
import com.dd.took.data.local.calendar.CalendarProviderClient
import com.dd.took.domain.ai.AiCapturePipeline
import com.dd.took.domain.ai.AiScheduleResolver
import com.dd.took.domain.ai.AiSource
import com.dd.took.domain.ai.AiTrace
import com.dd.took.domain.ai.MediaInterpretation
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.domain.analytics.aiLatencyBucket
import com.dd.took.domain.analytics.dayOfWeek
import com.dd.took.domain.analytics.hourOfDay
import com.dd.took.domain.analytics.inputLengthBucket
import com.dd.took.domain.analytics.scheduledOffsetBucket
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.model.ParserType
import com.dd.took.domain.model.PlusUsageEventType
import com.dd.took.domain.repository.ParserAnalyticsRepository
import com.dd.took.domain.repository.PlusSubscriptionRepository
import com.dd.took.domain.repository.PremiumEntitlementRepository
import com.dd.took.domain.repository.TaskRepository
import com.dd.took.util.RecurrenceLabels
import com.dd.took.util.tr
import com.dd.tookparser.CalendarContextResolver
import com.dd.tookparser.LifeSegment
import com.dd.tookparser.LifeSegmentResolver
import com.dd.tookparser.PlusFeature
import com.dd.tookparser.RecurrenceRule
import com.dd.tookparser.ScheduledOccurrence
import com.dd.tookparser.TimeParseResult
import com.dd.tookparser.TimeParser
import com.dd.tookparser.triggeredPlusFeatures
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import javax.inject.Inject

class CaptureTaskUseCase @Inject constructor(
    private val timeParser: TimeParser,
    private val aiCapturePipeline: AiCapturePipeline,
    private val taskRepository: TaskRepository,
    private val logEventUseCase: LogEventUseCase,
    private val userPreferences: UserPreferences,
    private val premiumEntitlementRepository: PremiumEntitlementRepository,
    private val calendarProviderClient: CalendarProviderClient,
    private val parserAnalyticsRepository: ParserAnalyticsRepository,
    private val plusSubscriptionRepository: PlusSubscriptionRepository,
    private val analyticsLogger: AnalyticsLogger,
) {
    /**
     * 입력을 파싱만 하고 결과를 반환. 저장은 commit()에서 처리.
     * 무료 유저의 Plus 트리거를 ViewModel이 감지하고 바텀시트를 띄울 수 있도록 한다.
     */
    suspend fun preview(rawInput: String): PreviewResult {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return PreviewResult.Empty

        val schedule = userPreferences.getLifeScheduleSync()
        val isPremium = premiumEntitlementRepository.isPremiumNow()

        val segmentResolver = LifeSegmentResolver(schedule, isPremium)
        val calendarResolver = if (isPremium) {
            CalendarContextResolver(calendarProviderClient::findNearestEventByKeywords)
        } else null

        val parseResult = timeParser.parse(trimmed, segmentResolver, calendarResolver)

        return PreviewResult.Parsed(
            rawInput = trimmed,
            parseResult = parseResult,
            isPremium = isPremium,
            triggeredPlusFeatures = parseResult.triggeredPlusFeatures(),
        )
    }

    /** 입력 중 미리보기용 초안. 저장하지 않고, AI도 부르지 않아 바로 나온다. 입력이 비면 null */
    suspend fun previewDraft(rawInput: String): CaptureDraft? =
        when (val preview = preview(rawInput)) {
            PreviewResult.Empty -> null
            is PreviewResult.Parsed -> preview.parseResult.toDraft(preview.rawInput)
        }

    /**
     * 입력이 멈췄을 때 AI(온디바이스 우선, 필요하면 클라우드)로 다시 해석한 초안들.
     * 할 일이 하나면 초안도 하나, AI가 여러 할 일로 나눴으면 여러 개다.
     * AI를 쓸 수 없거나 AI가 쓸 만한 답을 내지 못하면 null이고, 그때는 기본 파서의 미리보기를 그대로 둔다.
     */
    suspend fun previewDraftsWithAi(rawInput: String): List<CaptureDraft>? {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return null

        val isPremium = premiumEntitlementRepository.isPremiumNow()
        val segmentResolver = LifeSegmentResolver(userPreferences.getLifeScheduleSync(), isPremium)
        val calendarResolver = calendarResolverFor(isPremium)
        val local = timeParser.parse(trimmed, segmentResolver, calendarResolver)
        val ai = withTimeoutOrNull(AI_PREVIEW_TIMEOUT_MS) {
            aiCapturePipeline.run(trimmed, local, segmentResolver, calendarResolver)
        } ?: return null
        return ai.results.map { it.toDraft(trimmed, ai.source.toParserType()).copy(aiTrace = ai.trace) }
    }

    /**
     * 음성 메모나 이미지에서 읽은 일정을 저장한다. 모델이 적어 준 문장을 원문으로 쓰고, 시각은 기기 안의 파서가 계산한다.
     * 모델이 시간 표현을 주지 않았으면 그 문장을 기본 파서로 한 번 더 본다.
     *
     * @param source 분석용 출처. [AnalyticsEvents.Source.VOICE] 또는 [AnalyticsEvents.Source.SHARE]
     */
    suspend fun commitMedia(
        media: MediaInterpretation,
        source: String,
    ): CaptureResult {
        val trimmed = media.text.trim()
            .ifBlank { media.interpretation.items.joinToString(", ") { it.title.trim() } }
        if (trimmed.isBlank()) return CaptureResult.Empty

        val startTime = System.currentTimeMillis()
        val isPremium = premiumEntitlementRepository.isPremiumNow()
        val segmentResolver = LifeSegmentResolver(userPreferences.getLifeScheduleSync(), isPremium)
        val calendarResolver = calendarResolverFor(isPremium)

        // 음성·이미지는 이미 클라우드 모델이 해석했다. 시각 계산과 검증만 기기에서 한다
        val aiResults = AiScheduleResolver.evaluate(
            rawInput = trimmed,
            interpretation = media.interpretation,
            local = null,
            parser = timeParser,
            segmentResolver = segmentResolver,
            calendarResolver = calendarResolver,
        ).results
        val results = aiResults ?: listOf(timeParser.parse(trimmed, segmentResolver, calendarResolver))

        return saveAll(
            trimmed = trimmed,
            results = results,
            parserUsed = if (aiResults != null) ParserType.AI_CLOUD else ParserType.LOCAL,
            isPremium = isPremium,
            parseDuration = System.currentTimeMillis() - startTime,
            source = source,
            previewEdited = false,
            aiTrace = null,
        )
    }

    /** 결과가 하나면 그대로, 여러 개면 하나씩 저장해 [CaptureResult.Batch]로 묶는다 */
    private suspend fun saveAll(
        trimmed: String,
        results: List<TimeParseResult>,
        parserUsed: ParserType,
        isPremium: Boolean,
        parseDuration: Long,
        source: String,
        previewEdited: Boolean,
        aiTrace: AiTrace?,
    ): CaptureResult {
        val saved = results.map { result ->
            save(
                trimmed = trimmed,
                parseResult = result,
                parserUsed = parserUsed,
                isPremium = isPremium,
                accumulatedPlusFeatures = result.triggeredPlusFeatures(),
                parseDuration = parseDuration,
                source = source,
                previewEdited = previewEdited,
                aiTrace = aiTrace,
            )
        }
        return saved.singleOrNull() ?: CaptureResult.Batch(saved)
    }

    /** 쉼표, 줄바꿈, "그리고"로 이어 쓴 입력은 할 일이 여러 개일 가능성이 높다 */
    private fun looksLikeSeveralTasks(input: String): Boolean =
        SEVERAL_TASKS_HINT.containsMatchIn(input)

    /** AI 해석 기록은 화면에 보이지 않고 분석 이벤트로만 남는다. 문장 내용은 들어가지 않는다 */
    private fun AiTrace?.toAnalyticsParams(): Map<String, String> =
        if (this == null) {
            emptyMap()
        } else {
            mapOf(
                AnalyticsEvents.Param.AI_ESCALATED to escalated.toString(),
                AnalyticsEvents.Param.AI_LATENCY to aiLatencyBucket(latencyMs),
                AnalyticsEvents.Param.AI_CHANGE to change.name.lowercase(),
            )
        }

    private fun calendarResolverFor(isPremium: Boolean): CalendarContextResolver? =
        if (isPremium) CalendarContextResolver(calendarProviderClient::findNearestEventByKeywords) else null

    private fun AiSource.toParserType(): ParserType = when (this) {
        AiSource.ON_DEVICE -> ParserType.AI_ON_DEVICE
        AiSource.CLOUD -> ParserType.AI_CLOUD
    }

    /**
     * 미리보기 초안을 그대로 저장한다. 원문을 다시 파싱하지 않는다.
     * 날짜·시간을 직접 고쳤으면 parserType = MANUAL, 아니면 초안을 만든 해석기.
     *
     * @param edited 사용자가 미리보기를 고쳤는지. AI 미리보기를 고치지 않고 보낸 경우는 false
     */
    suspend fun commitDraft(
        draft: CaptureDraft,
        source: String = AnalyticsEvents.Source.APP,
        edited: Boolean = true,
    ): CaptureResult {
        val trimmed = draft.rawInput.trim()
        if (trimmed.isBlank()) return CaptureResult.Empty

        val parseResult = draft.toParseResult()
        return save(
            trimmed = trimmed,
            parseResult = parseResult,
            parserUsed = if (draft.timeEdited) ParserType.MANUAL else draft.source,
            isPremium = premiumEntitlementRepository.isPremiumNow(),
            accumulatedPlusFeatures = parseResult.triggeredPlusFeatures(),
            parseDuration = draft.aiTrace?.latencyMs ?: 0L,
            source = source,
            previewEdited = edited,
            aiTrace = draft.aiTrace.takeUnless { draft.timeEdited },
        )
    }

    /**
     * AI가 여러 할 일로 나눈 미리보기를 본 그대로 한 번에 저장한다.
     */
    suspend fun commitDrafts(
        drafts: List<CaptureDraft>,
        source: String = AnalyticsEvents.Source.APP,
    ): CaptureResult {
        val first = drafts.firstOrNull() ?: return CaptureResult.Empty
        val trimmed = first.rawInput.trim()
        if (trimmed.isBlank()) return CaptureResult.Empty
        return saveAll(
            trimmed = trimmed,
            results = drafts.map { it.toParseResult() },
            parserUsed = first.source,
            isPremium = premiumEntitlementRepository.isPremiumNow(),
            parseDuration = first.aiTrace?.latencyMs ?: 0L,
            source = source,
            previewEdited = false,
            aiTrace = first.aiTrace,
        )
    }

    /**
     * 실제 저장.
     * usePremiumOverride=true: 무료 유저가 "한 번 써보기"로 진행할 때.
     */
    suspend fun commit(
        rawInput: String,
        usePremiumOverride: Boolean = false,
        source: String = AnalyticsEvents.Source.APP,
        inForeground: Boolean = true,
    ): CaptureResult {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return CaptureResult.Empty

        val startTime = System.currentTimeMillis()

        val schedule = userPreferences.getLifeScheduleSync()
        val isPremium = premiumEntitlementRepository.isPremiumNow() || usePremiumOverride
        val segmentResolver = LifeSegmentResolver(schedule, isPremium)

        val calendarResolver = if (isPremium) {
            CalendarContextResolver(calendarProviderClient::findNearestEventByKeywords)
        } else null

        var parseResult: TimeParseResult = timeParser.parse(trimmed, segmentResolver, calendarResolver)
        var parserUsed = ParserType.LOCAL
        // NeedsFallback에서 감지된 features를 누적: 폴백 후 덮어쓰이지 않도록
        var accumulatedPlusFeatures: Set<PlusFeature> = parseResult.triggeredPlusFeatures()

        if (parseResult is TimeParseResult.NeedsFallback) {
            val needsFallbackResult = parseResult as TimeParseResult.NeedsFallback
            val fallbackHint = needsFallbackResult.hint
            accumulatedPlusFeatures = needsFallbackResult.triggeredPlusFeatures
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
                matchedHint = fallbackHint.toString(),
            )
            analyticsLogger.logEvent(
                AnalyticsEvents.PARSE_FAILED,
                mapOf(
                    AnalyticsEvents.Param.HOUR_OF_DAY to hourOfDay(),
                    AnalyticsEvents.Param.REASON to "needs_fallback",
                    AnalyticsEvents.Param.INPUT_LENGTH to inputLengthBucket(trimmed.length),
                ),
            )
        }

        // AI 해석이 기본이다. 기본 파서가 이미 일정을 만들었으면 짧게만 기다려 즉시성을 지키고,
        // 못 만들었으면 더 기다린다. AI가 일정을 만들지 못하면 기본 파서 결과를 쓴다.
        // 한 번에 여러 할 일을 적은 것 같으면 기본 파서는 첫 번째만 읽으므로 AI를 끝까지 기다린다.
        val aiTimeoutMs = aiCommitTimeoutMs(
            scheduledByParser = parseResult is TimeParseResult.Scheduled,
            severalTasks = looksLikeSeveralTasks(trimmed),
            input = trimmed,
            inForeground = inForeground,
        )
        val localResult = parseResult
        val ai = withTimeoutOrNull(aiTimeoutMs) {
            aiCapturePipeline.run(trimmed, localResult, segmentResolver, calendarResolver, inForeground)
        }
        if (ai != null && ai.results.size > 1) {
            // AI가 서로 다른 할 일 여러 개로 나눴다
            return saveAll(
                trimmed = trimmed,
                results = ai.results,
                parserUsed = ai.source.toParserType(),
                isPremium = isPremium,
                parseDuration = System.currentTimeMillis() - startTime,
                source = source,
                previewEdited = false,
                aiTrace = ai.trace,
            )
        }
        if (ai != null) {
            parseResult = ai.results.single()
            parserUsed = ai.source.toParserType()
            accumulatedPlusFeatures = accumulatedPlusFeatures + parseResult.triggeredPlusFeatures()
        }

        val parseDuration = System.currentTimeMillis() - startTime

        return save(
            trimmed = trimmed,
            parseResult = parseResult,
            parserUsed = parserUsed,
            isPremium = isPremium,
            accumulatedPlusFeatures = accumulatedPlusFeatures,
            parseDuration = parseDuration,
            source = source,
            previewEdited = false,
            aiTrace = ai?.trace,
        )
    }

    /** 파싱(또는 미리보기에서 고친) 결과를 저장하고 로그·분석 이벤트를 남긴다 */
    private suspend fun save(
        trimmed: String,
        parseResult: TimeParseResult,
        parserUsed: ParserType,
        isPremium: Boolean,
        accumulatedPlusFeatures: Set<PlusFeature>,
        parseDuration: Long,
        source: String,
        previewEdited: Boolean,
        aiTrace: AiTrace? = null,
    ): CaptureResult {
        // 캘린더 트리거: 파서가 감지한 CALENDAR_CONTEXT feature로 판단
        val hasCalendarTrigger = !isPremium &&
            accumulatedPlusFeatures.contains(PlusFeature.CALENDAR_CONTEXT)

        val detectedRule = (parseResult as? TimeParseResult.Scheduled)?.recurrenceRule
        val effectiveRule = if (detectedRule != null && !isPremium) null else detectedRule

        val result: CaptureResult = when (val pr = parseResult) {
            is TimeParseResult.Scheduled -> if (pr.additionalOccurrences.isEmpty()) {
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
                        durationMinutes = pr.durationMinutes,
                    )
                } else {
                    taskRepository.saveScheduled(
                        rawInput = trimmed,
                        parsedTitle = pr.title,
                        scheduledAt = pr.scheduledAt,
                        parserType = parserUsed,
                        recurrenceRule = effectiveRule,
                        recurrenceGroupId = recurrenceGroupId,
                        durationMinutes = pr.durationMinutes,
                    )
                }
                // 알림 오프셋은 저장하지 않고 제안만 전달 (지난 일정이면 제안하지 않음)
                val leadSuggestion = pr.suggestedLeadOffsetMinutes.takeIf { !isPast }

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
                            hintMessage = tr("반복 일정은 프리미엄 기능이에요. 이번만 단발성으로 등록했어요.", "Repeating tasks are a premium feature. Added as a one-time task this time."),
                            durationMinutes = pr.durationMinutes,
                            suggestedLeadOffsetMinutes = leadSuggestion,
                        )
                    effectiveRule != null ->
                        CaptureResult.ScheduledRecurring(
                            id = id,
                            title = pr.title,
                            scheduledAt = pr.scheduledAt,
                            recurrenceDescription = RecurrenceLabels.describe(effectiveRule),
                            durationMinutes = pr.durationMinutes,
                            suggestedLeadOffsetMinutes = leadSuggestion,
                        )
                    else ->
                        CaptureResult.Scheduled(
                            id = id,
                            title = pr.title,
                            scheduledAt = pr.scheduledAt,
                            durationMinutes = pr.durationMinutes,
                            suggestedLeadOffsetMinutes = leadSuggestion,
                        )
                }
            } else {
                // 앵커 분리 일정은 조각마다 제목이 있다 (null이면 부모 제목)
                val allOccurrences = listOf(
                    ScheduledOccurrence(pr.scheduledAt, pr.recurrenceRule, pr.title)
                ) + pr.additionalOccurrences

                val recurring = allOccurrences.any { it.recurrenceRule != null }
                val groupId = if (recurring) UUID.randomUUID().toString() else null

                val createdIds = allOccurrences.map { occ ->
                    val isPast = occ.scheduledAt <= System.currentTimeMillis()
                    val occTitle = occ.title ?: pr.title
                    if (isPast) {
                        taskRepository.saveCompletedScheduled(
                            rawInput = trimmed,
                            parsedTitle = occTitle,
                            scheduledAt = occ.scheduledAt,
                            parserType = parserUsed,
                            recurrenceRule = occ.recurrenceRule,
                            recurrenceGroupId = groupId,
                            durationMinutes = pr.durationMinutes,
                        )
                    } else {
                        taskRepository.saveScheduled(
                            rawInput = trimmed,
                            parsedTitle = occTitle,
                            scheduledAt = occ.scheduledAt,
                            parserType = parserUsed,
                            recurrenceRule = occ.recurrenceRule,
                            recurrenceGroupId = groupId,
                            durationMinutes = pr.durationMinutes,
                        )
                    }
                }

                parserAnalyticsRepository.logParseSuccess(
                    rawInput = trimmed,
                    parsedTitle = pr.title,
                    matchedSegment = null,
                    matchedPattern = null,
                    scheduledAt = allOccurrences.minOf { it.scheduledAt },
                    hasRecurrence = recurring,
                )

                val recurrenceDescription =
                    RecurrenceLabels.describeAll(allOccurrences.mapNotNull { it.recurrenceRule })

                CaptureResult.MultiScheduled(
                    ids = createdIds,
                    title = pr.title,
                    scheduledTimes = allOccurrences.map { it.scheduledAt },
                    recurring = recurring,
                    recurrenceDescription = recurrenceDescription,
                    titles = allOccurrences.map { it.title ?: pr.title },
                    durationMinutes = pr.durationMinutes,
                    suggestedLeadOffsetMinutes = pr.suggestedLeadOffsetMinutes,
                )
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
                    matchedHint = pr.hint.toString(),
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
                    is CaptureResult.MultiScheduled -> result.title
                    is CaptureResult.BufferedWithCalendarHint -> result.title
                    is CaptureResult.BufferedWithPremiumCalendarHint -> result.title
                    is CaptureResult.Empty, is CaptureResult.Batch -> ""
                },
                hadTimeInfo = result is CaptureResult.Scheduled
                    || result is CaptureResult.CompletedScheduled
                    || result is CaptureResult.ScheduledRecurring
                    || result is CaptureResult.ScheduledWithPremiumHint
                    || result is CaptureResult.MultiScheduled,
                parserUsed = parserUsed,
                parseDurationMs = parseDuration,
            )
        }

        // Firebase Analytics: 입력 1건당 유형/상황 (PII 없이 버킷·카테고리만)
        run {
            val now = System.currentTimeMillis()
            val scheduledAt: Long? = when (result) {
                is CaptureResult.Scheduled -> result.scheduledAt
                is CaptureResult.CompletedScheduled -> result.scheduledAt
                is CaptureResult.ScheduledRecurring -> result.scheduledAt
                is CaptureResult.ScheduledWithPremiumHint -> result.scheduledAt
                is CaptureResult.MultiScheduled -> result.scheduledTimes.minOrNull()
                else -> null
            }
            val resultType = when (result) {
                is CaptureResult.Scheduled -> "scheduled"
                is CaptureResult.CompletedScheduled -> "scheduled_past"
                is CaptureResult.ScheduledRecurring -> "recurring"
                is CaptureResult.ScheduledWithPremiumHint -> "premium_hint"
                is CaptureResult.MultiScheduled -> if (result.recurring) "recurring_multi" else "multi"
                is CaptureResult.Buffered -> "buffered"
                is CaptureResult.BufferedWithCalendarHint -> "calendar_hint"
                is CaptureResult.BufferedWithPremiumCalendarHint -> "premium_calendar_hint"
                is CaptureResult.Empty -> "empty"
                is CaptureResult.Batch -> "batch"
            }
            val lifeSegment = (parseResult as? TimeParseResult.Scheduled)
                ?.matchedSegment?.triggerPatterns?.firstOrNull() ?: "none"
            analyticsLogger.logEvent(
                AnalyticsEvents.TASK_CAPTURED,
                mapOf(
                    AnalyticsEvents.Param.HOUR_OF_DAY to hourOfDay(now),
                    AnalyticsEvents.Param.DAY_OF_WEEK to dayOfWeek(now),
                    AnalyticsEvents.Param.RESULT_TYPE to resultType,
                    AnalyticsEvents.Param.HAS_TIME_INFO to (scheduledAt != null).toString(),
                    AnalyticsEvents.Param.PARSER_USED to parserUsed.name,
                    AnalyticsEvents.Param.LIFE_SEGMENT to lifeSegment,
                    AnalyticsEvents.Param.SCHEDULED_HOUR to (scheduledAt?.let { hourOfDay(it) } ?: "none"),
                    AnalyticsEvents.Param.SCHEDULED_OFFSET to scheduledOffsetBucket(now, scheduledAt),
                    AnalyticsEvents.Param.SOURCE to source,
                    AnalyticsEvents.Param.PREVIEW_EDITED to previewEdited.toString(),
                ) + aiTrace.toAnalyticsParams(),
            )
        }

        // Plus 사용량 이벤트 기록 (프리미엄 사용자만)
        if (isPremium) {
            recordPlusUsageEvents(
                result = result,
                effectiveRule = effectiveRule,
                triggeredPlusFeatures = accumulatedPlusFeatures,
                matchedSegment = (parseResult as? TimeParseResult.Scheduled)?.matchedSegment,
            )
        }

        return result
    }

    internal companion object {
        private val SEVERAL_TASKS_HINT = Regex("""[,\n]|\s그리고\s|\sand\s""")
        private val HANGUL = Regex("[가-힣ㄱ-ㅎㅏ-ㅣ]")

        /** 입력이 멈춘 뒤 미리보기를 AI로 다시 해석할 때 */
        const val AI_PREVIEW_TIMEOUT_MS = 8_000L
        /** 저장 시, 기본 파서가 일정을 만들지 못했을 때 */
        const val AI_COMMIT_TIMEOUT_MS = 5_000L
        /** 저장 시, 기본 파서가 이미 일정을 만들었을 때 */
        const val AI_COMMIT_TIMEOUT_WHEN_PARSED_MS = 1_500L
        /** 저장 시, 한글이 없어 기본 파서가 읽지 못하는 입력일 때. AI가 유일한 해석기다 */
        const val AI_COMMIT_TIMEOUT_UNREADABLE_MS = 10_000L

        /**
         * 저장할 때 AI 해석을 얼마나 기다릴지.
         *
         * 기본 파서는 한국어만 읽는다. 한글이 없는 입력("dentist tomorrow 3pm")은 AI가 답하지 못하면
         * 시간 없이 "나중에"로 간다. 설치 직후 첫 호출이나 느린 네트워크에서 그렇게 되지 않도록 더 기다린다.
         * 상단 알림바 입력(백그라운드)은 브로드캐스트 처리 시간 제한이 있어 늘리지 않는다.
         */
        fun aiCommitTimeoutMs(
            scheduledByParser: Boolean,
            severalTasks: Boolean,
            input: String,
            inForeground: Boolean,
        ): Long = when {
            scheduledByParser && !severalTasks -> AI_COMMIT_TIMEOUT_WHEN_PARSED_MS
            inForeground && !HANGUL.containsMatchIn(input) -> AI_COMMIT_TIMEOUT_UNREADABLE_MS
            else -> AI_COMMIT_TIMEOUT_MS
        }
    }

    /** 하위 호환: 기존 invoke()는 commit으로 위임 */
    suspend operator fun invoke(rawInput: String): CaptureResult = commit(rawInput)

    private suspend fun recordPlusUsageEvents(
        result: CaptureResult,
        effectiveRule: RecurrenceRule?,
        triggeredPlusFeatures: Set<PlusFeature>,
        matchedSegment: LifeSegment?,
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
                } else if (triggeredPlusFeatures.contains(PlusFeature.LIFESTYLE_SEGMENT)) {
                    val scheduledAt = when (result) {
                        is CaptureResult.Scheduled -> result.scheduledAt
                        is CaptureResult.CompletedScheduled -> result.scheduledAt
                        else -> null
                    }
                    plusSubscriptionRepository.recordPlusUsageEvent(
                        type = PlusUsageEventType.LIFESTYLE_KEYWORD_CONVERTED,
                        expression = matchedSegment?.triggerPatterns?.firstOrNull(),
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
            is CaptureResult.MultiScheduled -> {
                plusSubscriptionRepository.recordPlusUsageEvent(
                    type = PlusUsageEventType.TIME_PARSED_SUCCESS,
                )
                if (result.recurring) {
                    plusSubscriptionRepository.recordPlusUsageEvent(
                        type = PlusUsageEventType.RECURRING_EVENT_ADDED,
                    )
                }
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
}
