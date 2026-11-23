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
        val expression = normalize(interpretation.timeExpression, now, timeZone)
        if (expression.isBlank()) return null
        val title = interpretation.title.trim().ifBlank { rawInput.trim() }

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
