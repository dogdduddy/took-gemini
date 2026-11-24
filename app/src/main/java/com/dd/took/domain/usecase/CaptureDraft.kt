package com.dd.took.domain.usecase

import com.dd.took.domain.ai.AiTrace
import com.dd.took.domain.model.ParserType
import com.dd.tookparser.LifeSegment
import com.dd.tookparser.PlusFeature
import com.dd.tookparser.RecurrenceCalculator
import com.dd.tookparser.RecurrenceRule
import com.dd.tookparser.RecurrenceType
import com.dd.tookparser.ScheduledOccurrence
import com.dd.tookparser.TimeParseResult
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.LocalTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime

/**
 * 입력 미리보기 = 저장 전 일정 초안.
 * 입력 중 파서가 만든 결과이고, 사용자가 미리보기에서 날짜·시간·제목을 고치면 고친 값이 담긴다.
 * 잠금 상태에서 전송하면 원문을 다시 파싱하지 않고 이 초안 그대로 저장한다.
 */
data class CaptureDraft(
    /** 사용자가 입력한 원문 (trim) */
    val rawInput: String,
    val title: String,
    /** 비어 있으면 시간 없음 → "나중에"로 저장. 여러 개면 날짜만 다른 같은 일정 */
    val occurrences: List<DraftOccurrence>,
    val durationMinutes: Int? = null,
    val suggestedLeadOffsetMinutes: Int? = null,
    /** 캘린더 표현은 있었지만 일정을 못 찾았을 때의 안내 */
    val calendarHint: String? = null,
    val matchedSegment: LifeSegment? = null,
    val plusFeatures: Set<PlusFeature> = emptySet(),
    /** 사용자가 미리보기에서 날짜·시간을 직접 고쳤는지 */
    val timeEdited: Boolean = false,
    /** 이 초안을 만든 해석기. 기본 파서, 온디바이스 AI, 클라우드 AI 중 하나 */
    val source: ParserType = ParserType.LOCAL,
    /** AI가 만든 초안이면 그 해석의 기록 (로그용, 화면에 보이지 않음) */
    val aiTrace: AiTrace? = null,
) {
    val hasTime: Boolean get() = occurrences.isNotEmpty()

    val recurrenceRules: List<RecurrenceRule> get() = occurrences.mapNotNull { it.recurrenceRule }

    /** 반복이 아닌 일정 중 이미 지난 것이 있으면 true. 저장하면 완료로 기록된다 */
    fun hasPastOccurrence(now: Long): Boolean =
        occurrences.any { it.recurrenceRule == null && it.scheduledAt <= now }
}

data class DraftOccurrence(
    val scheduledAt: Long,
    val recurrenceRule: RecurrenceRule? = null,
)

/** 파서 결과 → 미리보기 초안 */
fun TimeParseResult.toDraft(rawInput: String, source: ParserType = ParserType.LOCAL): CaptureDraft =
    toLocalDraft(rawInput).copy(source = source)

private fun TimeParseResult.toLocalDraft(rawInput: String): CaptureDraft = when (this) {
    is TimeParseResult.Scheduled -> CaptureDraft(
        rawInput = rawInput,
        title = title,
        occurrences = (
            listOf(DraftOccurrence(scheduledAt, recurrenceRule)) +
                additionalOccurrences.map { DraftOccurrence(it.scheduledAt, it.recurrenceRule) }
            ).sortedBy { it.scheduledAt },
        durationMinutes = durationMinutes,
        suggestedLeadOffsetMinutes = suggestedLeadOffsetMinutes,
        matchedSegment = matchedSegment,
        plusFeatures = triggeredPlusFeatures,
    )
    is TimeParseResult.Buffered -> CaptureDraft(
        rawInput = rawInput,
        title = title,
        occurrences = emptyList(),
        plusFeatures = triggeredPlusFeatures,
    )
    is TimeParseResult.BufferedWithHint -> CaptureDraft(
        rawInput = rawInput,
        title = title,
        occurrences = emptyList(),
        calendarHint = hint,
        plusFeatures = triggeredPlusFeatures,
    )
    // 기본 파서가 포기한 문장. AI 해석이 오기 전까지는 원문 그대로 "나중에"로 보여 준다
    is TimeParseResult.NeedsFallback -> CaptureDraft(
        rawInput = rawInput,
        title = rawInput,
        occurrences = emptyList(),
        plusFeatures = triggeredPlusFeatures,
    )
}

/** 미리보기 초안 → 저장 경로가 쓰는 파서 결과 형태 */
fun CaptureDraft.toParseResult(): TimeParseResult {
    val finalTitle = title.trim().ifBlank { rawInput.trim() }
    if (occurrences.isEmpty()) {
        return if (calendarHint != null) {
            TimeParseResult.BufferedWithHint(finalTitle, calendarHint, plusFeatures)
        } else {
            TimeParseResult.Buffered(finalTitle, plusFeatures)
        }
    }
    val sorted = occurrences.sortedBy { it.scheduledAt }
    val first = sorted.first()
    return TimeParseResult.Scheduled(
        title = finalTitle,
        scheduledAt = first.scheduledAt,
        recurrenceRule = first.recurrenceRule,
        matchedSegment = matchedSegment,
        triggeredPlusFeatures = plusFeatures,
        additionalOccurrences = sorted.drop(1).map { ScheduledOccurrence(it.scheduledAt, it.recurrenceRule) },
        suggestedLeadOffsetMinutes = suggestedLeadOffsetMinutes,
        durationMinutes = durationMinutes,
    )
}

/**
 * 미리보기에서 날짜·시간을 고칠 때의 규칙.
 * 반복 일정은 바꾼 날짜·시각을 기준으로 반복 규칙도 함께 고친다.
 */
object CaptureDraftEditor {

    /**
     * [index]번째 일정의 날짜를 [date]로 바꾼다. 시각은 유지.
     * - 매주·격주: 요일을 새 날짜의 요일로 교체
     * - 매달: 새 날짜의 일(日)로 교체 ("말일"이었어도 그 날짜로 고정)
     * - 매일: 시작 날짜만 바뀜
     */
    fun changeDate(
        draft: CaptureDraft,
        index: Int,
        date: LocalDate,
        now: Instant = Clock.System.now(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): CaptureDraft {
        val occ = draft.occurrences.getOrNull(index) ?: return draft
        val current = Instant.fromEpochMilliseconds(occ.scheduledAt).toLocalDateTime(timeZone)
        val scheduledAt = LocalDateTime(date, current.time).toInstant(timeZone).toEpochMilliseconds()
        val rule = occ.recurrenceRule?.let { rule ->
            when (rule.type) {
                RecurrenceType.WEEKLY -> {
                    val days = if (rule.daysOfWeek.size <= 1) {
                        setOf(date.dayOfWeek)
                    } else {
                        rule.daysOfWeek - current.dayOfWeek + date.dayOfWeek
                    }
                    rule.copy(daysOfWeek = days)
                }
                RecurrenceType.MONTHLY -> rule.copy(dayOfMonth = date.dayOfMonth)
                RecurrenceType.DAILY -> rule
            }
        }
        val updated = DraftOccurrence(scheduledAt, rule).rolledForward(now, timeZone)
        val occurrences = draft.occurrences.toMutableList().apply { set(index, updated) }
        return draft.copy(occurrences = normalize(occurrences), timeEdited = true)
    }

    /** 모든 일정의 시각을 [hour]:[minute]로 바꾼다. 반복 규칙의 시·분도 함께, 소요 시간은 유지 */
    fun changeTime(
        draft: CaptureDraft,
        hour: Int,
        minute: Int,
        now: Instant = Clock.System.now(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): CaptureDraft {
        if (draft.occurrences.isEmpty()) return draft
        val time = LocalTime(hour, minute)
        val occurrences = draft.occurrences.map { occ ->
            val date = Instant.fromEpochMilliseconds(occ.scheduledAt).toLocalDateTime(timeZone).date
            DraftOccurrence(
                scheduledAt = LocalDateTime(date, time).toInstant(timeZone).toEpochMilliseconds(),
                recurrenceRule = occ.recurrenceRule?.copy(hour = hour, minute = minute),
            ).rolledForward(now, timeZone)
        }
        return draft.copy(occurrences = normalize(occurrences), timeEdited = true)
    }

    /** 시간 없는 입력에 날짜·시간을 직접 넣는다 */
    fun setDateTime(draft: CaptureDraft, scheduledAt: Long): CaptureDraft =
        draft.copy(
            occurrences = listOf(DraftOccurrence(scheduledAt)),
            calendarHint = null,
            timeEdited = true,
        )

    /** 반복 일정이 지난 시각이 되면 규칙상 다음 회차로 옮긴다 (반복은 완료로 기록하지 않음) */
    private fun DraftOccurrence.rolledForward(now: Instant, timeZone: TimeZone): DraftOccurrence {
        val rule = recurrenceRule ?: return this
        if (scheduledAt > now.toEpochMilliseconds()) return this
        return copy(scheduledAt = RecurrenceCalculator.nextOccurrence(rule, now, timeZone))
    }

    /** 같은 일정이 겹치면 하나만 두고 날짜순으로 정렬 */
    private fun normalize(occurrences: List<DraftOccurrence>): List<DraftOccurrence> =
        occurrences.distinctBy { it.scheduledAt to it.recurrenceRule }.sortedBy { it.scheduledAt }
}
