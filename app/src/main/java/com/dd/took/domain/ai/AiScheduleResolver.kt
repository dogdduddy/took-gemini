package com.dd.took.domain.ai

import com.dd.tookparser.CalendarContextResolver
import com.dd.tookparser.LifeSegmentResolver
import com.dd.tookparser.PlusFeature
import com.dd.tookparser.TimeParseResult
import com.dd.tookparser.TimeParser
import kotlinx.datetime.Clock
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.isoDayNumber
import kotlinx.datetime.plus
import kotlinx.datetime.toLocalDateTime

/**
 * 모델의 해석을 took-parser로 다시 돌려 실제 일정으로 바꾼다.
 * 생활 패턴("퇴근하고")과 캘린더("회의 끝나고") 계산은 전부 여기(기기 안)에서 일어난다.
 */
object AiScheduleResolver {
    /** 시간 표현만 파싱하기 위해 붙이는 임시 제목. 결과 제목은 모델이 준 제목으로 바꾼다 */
    internal const val PLACEHOLDER_TITLE = "할일"

    private val HOURS_AND_MINUTES_LATER = Regex("""(\d+)\s*시간\s*(\d+)\s*분\s*(?:뒤|후)""")
    private val DAYS_LATER = Regex("""(\d+)\s*일\s*(?:뒤|후)""")
    private val WEEKS_LATER = Regex("""(\d+|일)\s*주일?\s*(?:뒤|후)""")
    private val NEXT_WEEK_WEEKDAY = Regex("""다음\s*주\s*([월화수목금토일])요일""")
    private const val WEEKDAYS = "월화수목금토일"

    /** 한 번에 등록하는 할 일 수의 상한. 모델이 지나치게 잘게 나누는 것을 막는다 */
    internal const val MAX_ITEMS = 8

    /**
     * 모델의 해석을 평가한 결과.
     *
     * @param results 등록할 할 일들(1개 이상). 모델이 쓸 만한 답을 내지 못했으면 null이고, 그때는 기본 파서 결과를 쓴다
     * @param verified 모델의 답이 검증을 통과했는지. 통과하지 못한 온디바이스 답은 클라우드에 다시 묻는다
     */
    data class Evaluation(
        val results: List<TimeParseResult>?,
        val verified: Boolean,
    )

    /**
     * 모델의 해석을 파서로 계산하고, 동시에 그 답을 검증한다. 파서가 계산기이자 심판이다.
     *
     * 검증에 실패하는 경우:
     * - 모델이 시간 표현을 썼는데 파서가 읽지 못한다 (약속한 문법을 벗어났다)
     * - 모델은 시간이 없다고 했는데 기본 파서는 시간 표현을 봤다 ([local]이 NeedsFallback)
     *
     * @param local 같은 문장에 대한 기본 파서의 결과. 음성·이미지처럼 비교할 것이 없으면 null
     */
    fun evaluate(
        rawInput: String,
        interpretation: Interpretation,
        local: TimeParseResult?,
        parser: TimeParser,
        segmentResolver: LifeSegmentResolver?,
        calendarResolver: CalendarContextResolver?,
        now: Instant = Clock.System.now(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Evaluation {
        val nonEmpty = interpretation.items
            .filter { it.title.isNotBlank() || it.timeExpression.isNotBlank() }
            .take(MAX_ITEMS)
        // 여러 개로 나뉜 경우 제목 없는 조각은 버린다 (시간만 있는 조각은 할 일이 아니다)
        val items = if (nonEmpty.size > 1) nonEmpty.filter { it.title.isNotBlank() } else nonEmpty
        val localSawTime = local is TimeParseResult.NeedsFallback

        fun resolveItem(item: InterpretedItem): TimeParseResult? =
            resolve(rawInput, item, parser, segmentResolver, calendarResolver, now, timeZone)

        if (items.size <= 1) {
            val item = items.firstOrNull()
            if (item == null || item.timeExpression.isBlank()) {
                return Evaluation(results = null, verified = !localSawTime)
            }
            val resolved = resolveItem(item)
            return Evaluation(results = resolved?.let { listOf(it) }, verified = resolved != null)
        }

        // 할 일이 여러 개: 시각을 못 구한 항목은 제목만 가지고 "나중에"로 간다
        var verified = true
        val results = items.map { item ->
            val resolved = if (item.timeExpression.isBlank()) null else resolveItem(item)
            if (resolved == null && item.timeExpression.isNotBlank()) verified = false
            resolved ?: TimeParseResult.Buffered(item.title.trim().ifBlank { item.timeExpression.trim() })
        }
        return Evaluation(results = results, verified = verified)
    }

    /**
     * @return 모델의 시간 표현으로 일정을 만들 수 있으면 그 결과, 아니면 null(기존 파서 결과를 쓴다)
     */
    fun resolve(
        rawInput: String,
        interpretation: Interpretation,
        parser: TimeParser,
        segmentResolver: LifeSegmentResolver?,
        calendarResolver: CalendarContextResolver?,
        now: Instant = Clock.System.now(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): TimeParseResult? {
        val item = interpretation.items.firstOrNull() ?: return null
        return resolve(rawInput, item, parser, segmentResolver, calendarResolver, now, timeZone)
    }

    private fun resolve(
        rawInput: String,
        item: InterpretedItem,
        parser: TimeParser,
        segmentResolver: LifeSegmentResolver?,
        calendarResolver: CalendarContextResolver?,
        now: Instant,
        timeZone: TimeZone,
    ): TimeParseResult? {
        val expression = normalize(item.timeExpression, now, timeZone)
        if (expression.isBlank()) return null
        val title = item.title.trim().ifBlank { rawInput.trim() }

        withDayPrefix(expression, parser, segmentResolver, timeZone)?.let { return it.copy(title = title) }

        val parsed = parser.parse("$expression $PLACEHOLDER_TITLE", segmentResolver, calendarResolver)
        return when (parsed) {
            is TimeParseResult.Scheduled -> parsed.copy(title = title)
            is TimeParseResult.BufferedWithHint -> parsed.copy(title = title)
            is TimeParseResult.Buffered, is TimeParseResult.NeedsFallback -> null
        }
    }

    /** 파서가 잘못 읽는 표현을 파서가 확실히 아는 형태로 바꾼다 */
    internal fun normalize(expression: String, now: Instant, timeZone: TimeZone): String {
        val today = now.toLocalDateTime(timeZone).date
        fun dateAfter(days: Int): String = today.plus(DatePeriod(days = days)).let { "${it.monthNumber}월 ${it.dayOfMonth}일" }

        return expression.trim()
            // "1시간 30분 뒤" → "90분 뒤"
            .replace(HOURS_AND_MINUTES_LATER) { m ->
                "${m.groupValues[1].toInt() * 60 + m.groupValues[2].toInt()}분 뒤"
            }
            // "2주 뒤", "일주일 뒤" → 날짜
            .replace(WEEKS_LATER) { m ->
                dateAfter((m.groupValues[1].toIntOrNull() ?: 1) * 7)
            }
            // "3일 뒤" → 날짜
            .replace(DAYS_LATER) { m -> dateAfter(m.groupValues[1].toInt()) }
            // "다음주 월요일" → 날짜. 파서는 오늘보다 앞선 요일이면 한 주 더 뒤로 계산한다 (수요일에 "다음주 월요일" → 12일 뒤).
            // 주는 월요일에 시작한다: 다음 주 월요일을 구하고 거기서 요일만큼 더한다
            .replace(NEXT_WEEK_WEEKDAY) { m ->
                val daysToNextMonday = 8 - today.dayOfWeek.isoDayNumber
                dateAfter(daysToNextMonday + WEEKDAYS.indexOf(m.groupValues[1]))
            }
            .replace("정오", "오후 12시")
            .replace("자정", "0시 0분")
    }

    /**
     * 파서는 "내일 퇴근하고", "매주 금요일 퇴근하고"처럼 날짜·반복 뒤에 생활 표현이 오면 날짜·반복을 놓친다.
     * 생활 표현에서 시각만 얻은 뒤 "내일 18시 0분"처럼 다시 파싱한다.
     * 생활 표현으로 끝나는 경우만 다룬다 ("저녁 7시"처럼 뒤에 시각이 더 있으면 파서에 맡긴다).
     */
    private fun withDayPrefix(
        expression: String,
        parser: TimeParser,
        segmentResolver: LifeSegmentResolver?,
        timeZone: TimeZone,
    ): TimeParseResult.Scheduled? {
        val match = segmentResolver?.resolve(expression)?.takeUnless { it.isBlocked } ?: return null
        val prefix = expression.substring(0, match.matchRange.first).trim()
        val suffix = expression.substring(match.matchRange.last + 1).trim()
        if (prefix.isBlank() || prefix == "오늘" || suffix.isNotBlank()) return null

        val time = Instant.fromEpochMilliseconds(match.scheduledAt).toLocalDateTime(timeZone).time
        val reparsed = parser.parse("$prefix ${time.hour}시 ${time.minute}분 $PLACEHOLDER_TITLE")
            as? TimeParseResult.Scheduled ?: return null
        val features = if (match.segment.isPremium) {
            reparsed.triggeredPlusFeatures + PlusFeature.LIFESTYLE_SEGMENT
        } else {
            reparsed.triggeredPlusFeatures
        }
        return reparsed.copy(matchedSegment = match.segment, triggeredPlusFeatures = features)
    }
}
