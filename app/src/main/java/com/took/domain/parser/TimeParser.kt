package com.took.domain.parser

import java.util.Calendar
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TimeParser @Inject constructor() {

    companion object {
        // 시간대 키워드 → 기본 시각 (시)
        private val TIME_KEYWORD_HOUR = mapOf(
            "새벽" to 3,
            "아침" to 8,
            "오전" to 10,   // 오전 단독은 10시 기본
            "점심" to 12,
            "낮" to 13,
            "오후" to 15,   // 오후 단독은 15시 기본
            "저녁" to 19,
            "밤" to 21,
        )

        // LLM 폴백이 필요한 상대적 이벤트 표현
        private val FALLBACK_PATTERNS = listOf(
            Regex("""퇴근\s*후"""),
            Regex("""퇴근하고"""),
            Regex("""점심\s*먹고"""),
            Regex("""밥\s*먹고"""),
            Regex("""식사\s*후"""),
            Regex("""회의\s*끝나고"""),
            Regex("""회의\s*후"""),
            Regex("""수업\s*끝나고"""),
            Regex("""수업\s*후"""),
            Regex("""일\s*끝나고"""),
            Regex("""업무\s*후"""),
        )

        private val DAY_OF_WEEK_MAP = mapOf(
            "월" to Calendar.MONDAY,
            "화" to Calendar.TUESDAY,
            "수" to Calendar.WEDNESDAY,
            "목" to Calendar.THURSDAY,
            "금" to Calendar.FRIDAY,
            "토" to Calendar.SATURDAY,
            "일" to Calendar.SUNDAY,
        )

        private const val DEFAULT_HOUR = 10
        private const val DEFAULT_MINUTE = 0
        private const val MAX_NAG_RESCHEDULE_DAYS = 7
    }

    fun parse(input: String): TimeParseResult {
        val trimmed = input.trim()
        if (trimmed.isBlank()) return TimeParseResult.Buffered("")

        // 0. LLM 폴백 필요한 패턴 먼저 확인
        for (pattern in FALLBACK_PATTERNS) {
            val match = pattern.find(trimmed)
            if (match != null) {
                return TimeParseResult.NeedsFallback(trimmed, match.value)
            }
        }

        val now = Calendar.getInstance()

        // 날짜와 시간을 순서대로 추출
        val dateExtraction = extractDate(trimmed, now)
        val timeExtraction = extractTime(trimmed)

        val hasDate = dateExtraction != null
        val hasTime = timeExtraction != null

        if (!hasDate && !hasTime) {
            return TimeParseResult.Buffered(trimmed)
        }

        // 날짜와 시간을 결합
        val resultCal = Calendar.getInstance()

        if (hasDate) {
            val (targetCal, _) = dateExtraction!!
            resultCal.set(Calendar.YEAR, targetCal.get(Calendar.YEAR))
            resultCal.set(Calendar.MONTH, targetCal.get(Calendar.MONTH))
            resultCal.set(Calendar.DAY_OF_MONTH, targetCal.get(Calendar.DAY_OF_MONTH))
        }

        if (hasTime) {
            val (hour, minute) = timeExtraction!!
            resultCal.set(Calendar.HOUR_OF_DAY, hour)
            resultCal.set(Calendar.MINUTE, minute)
            resultCal.set(Calendar.SECOND, 0)
            resultCal.set(Calendar.MILLISECOND, 0)
        } else {
            // 시간 없이 날짜만 → 기본 10:00
            resultCal.set(Calendar.HOUR_OF_DAY, DEFAULT_HOUR)
            resultCal.set(Calendar.MINUTE, DEFAULT_MINUTE)
            resultCal.set(Calendar.SECOND, 0)
            resultCal.set(Calendar.MILLISECOND, 0)
        }

        // 날짜 없이 시간만 → 이미 지났으면 내일
        if (!hasDate && hasTime) {
            if (resultCal.timeInMillis <= now.timeInMillis) {
                resultCal.add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        val title = extractTitle(trimmed, dateExtraction?.second, timeExtraction?.let { (h, m) ->
            findTimeMatchInInput(trimmed, h, m)
        })

        return TimeParseResult.Scheduled(
            title = title.ifBlank { trimmed },
            scheduledAt = resultCal.timeInMillis,
        )
    }

    /** 날짜 표현 추출. Pair<목표Calendar, 매치된 문자열> */
    private fun extractDate(input: String, now: Calendar): Pair<Calendar, String>? {
        // Priority 1: 절대 날짜 "4월 25일" 또는 "4/25"
        val absoluteMonthDay = Regex("""(\d{1,2})월\s*(\d{1,2})일""")
        absoluteMonthDay.find(input)?.let { m ->
            val month = m.groupValues[1].toInt() - 1
            val day = m.groupValues[2].toInt()
            val cal = Calendar.getInstance()
            cal.set(Calendar.MONTH, month)
            cal.set(Calendar.DAY_OF_MONTH, day)
            if (cal.before(now)) cal.add(Calendar.YEAR, 1)
            return Pair(cal, m.value)
        }

        val slashDate = Regex("""(\d{1,2})/(\d{1,2})""")
        slashDate.find(input)?.let { m ->
            val month = m.groupValues[1].toInt() - 1
            val day = m.groupValues[2].toInt()
            val cal = Calendar.getInstance()
            cal.set(Calendar.MONTH, month)
            cal.set(Calendar.DAY_OF_MONTH, day)
            if (cal.before(now)) cal.add(Calendar.YEAR, 1)
            return Pair(cal, m.value)
        }

        // Priority 2: 상대 날짜
        val relativeDatePattern = Regex("""(글피|모레|내일|오늘)""")
        relativeDatePattern.find(input)?.let { m ->
            val cal = Calendar.getInstance()
            when (m.value) {
                "오늘" -> { /* 오늘 그대로 */ }
                "내일" -> cal.add(Calendar.DAY_OF_MONTH, 1)
                "모레" -> cal.add(Calendar.DAY_OF_MONTH, 2)
                "글피" -> cal.add(Calendar.DAY_OF_MONTH, 3)
            }
            return Pair(cal, m.value)
        }

        // Priority 3: 요일 + "이번주"/"다음주"
        val dayOfWeekPattern = Regex("""(다음\s*주|다음주|이번\s*주|이번주)?\s*(월|화|수|목|금|토|일)요일?(까지)?""")
        dayOfWeekPattern.find(input)?.let { m ->
            val prefix = m.groupValues[1].trim()
            val dayKor = m.groupValues[2]
            val targetDow = DAY_OF_WEEK_MAP[dayKor] ?: return@let

            val cal = Calendar.getInstance()
            val todayDow = cal.get(Calendar.DAY_OF_WEEK)

            var daysToAdd = (targetDow - todayDow + 7) % 7
            when {
                prefix.contains("다음") -> {
                    // 다음주: 최소 7일 후
                    if (daysToAdd == 0) daysToAdd = 7
                    else daysToAdd += 7
                }
                prefix.contains("이번") -> {
                    // 이번주: 이번 주 내, 이미 지났으면 다음주
                    if (daysToAdd == 0) daysToAdd = 7
                }
                else -> {
                    // 그냥 "금요일": 가장 가까운 미래의 해당 요일
                    if (daysToAdd == 0) daysToAdd = 7
                }
            }

            cal.add(Calendar.DAY_OF_MONTH, daysToAdd)
            return Pair(cal, m.value)
        }

        return null
    }

    /** 시간 표현 추출. Pair<hour, minute> */
    private fun extractTime(input: String): Pair<Int, Int>? {
        // Priority: 상대 시간 "N분/시간 뒤"
        val relativeTimePattern = Regex("""(\d+)\s*(분|시간)\s*뒤""")
        relativeTimePattern.find(input)?.let { m ->
            val amount = m.groupValues[1].toInt()
            val unit = m.groupValues[2]
            val cal = Calendar.getInstance()
            when (unit) {
                "분" -> cal.add(Calendar.MINUTE, amount)
                "시간" -> cal.add(Calendar.HOUR_OF_DAY, amount)
            }
            return Pair(cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE))
        }

        // 오전/오후/시간대 키워드 + 숫자 시각
        val contextHourPattern = Regex("""(새벽|아침|오전|점심|낮|오후|저녁|밤)?\s*(\d{1,2})\s*시\s*(반|(\d{1,2})\s*분)?""")
        contextHourPattern.find(input)?.let { m ->
            val context = m.groupValues[1]
            val hour = m.groupValues[2].toInt()
            val minutePart = m.groupValues[3]
            val minute = when {
                minutePart == "반" -> 30
                m.groupValues[4].isNotEmpty() -> m.groupValues[4].toInt()
                else -> 0
            }
            val adjustedHour = adjustHour(hour, context)
            return Pair(adjustedHour, minute)
        }

        // 시간대 키워드만 ("저녁에 운동", "아침에 약")
        val contextOnlyPattern = Regex("""(새벽|아침|오전|점심|낮|오후|저녁|밤)에?\s""")
        contextOnlyPattern.find(input)?.let { m ->
            val context = m.groupValues[1]
            val hour = TIME_KEYWORD_HOUR[context] ?: return@let
            return Pair(hour, 0)
        }

        return null
    }

    /**
     * 시간대 컨텍스트와 숫자를 결합해 24시간제 시각 반환.
     * "7시" 단독 → 19시 (PM 우선)
     */
    private fun adjustHour(hour: Int, context: String): Int {
        return when {
            hour >= 13 -> hour  // 이미 24시간제
            context in listOf("오후", "저녁", "밤", "낮") -> {
                if (hour == 12) 12 else hour + 12
            }
            context in listOf("오전", "아침", "새벽") -> {
                if (hour == 12) 0 else hour
            }
            context == "점심" -> 12
            context.isEmpty() -> {
                // 컨텍스트 없음: 1~9시는 PM 우선
                if (hour in 1..9) hour + 12 else hour
            }
            else -> hour
        }
    }

    /** 입력에서 시간/날짜 표현을 제거하고 제목만 반환 */
    private fun extractTitle(input: String, dateMatch: String?, timeMatchStr: String?): String {
        var result = input
        val patternsToRemove = mutableListOf<String>()

        if (dateMatch != null) patternsToRemove.add(Regex.escapeReplacement(dateMatch))
        if (timeMatchStr != null) patternsToRemove.add(Regex.escapeReplacement(timeMatchStr))

        // 상대 시간 패턴
        val relTime = Regex("""(\d+)\s*(분|시간)\s*뒤""")
        result = relTime.replace(result, "")

        // 컨텍스트 + 시각 패턴
        val contextHour = Regex("""(새벽|아침|오전|점심|낮|오후|저녁|밤)?\s*(\d{1,2})\s*시\s*(반|(\d{1,2})\s*분)?""")
        result = contextHour.replace(result, "")

        // 시간대 키워드 단독
        val contextOnly = Regex("""(새벽|아침|오전|점심|낮|오후|저녁|밤)에?\s""")
        result = contextOnly.replace(result, "")

        // 날짜 패턴 제거
        val datePat = Regex("""(\d{1,2})월\s*(\d{1,2})일|(\d{1,2})/(\d{1,2})|(글피|모레|내일|오늘)|(다음\s*주|이번\s*주)?\s*(월|화|수|목|금|토|일)요일?(까지)?""")
        result = datePat.replace(result, "")

        return result.trim().trimStart('-', '~').trim()
    }

    /** 시간 추출 결과와 매치된 원본 문자열 */
    private fun findTimeMatchInInput(input: String, hour: Int, minute: Int): String? {
        val contextHour = Regex("""(새벽|아침|오전|점심|낮|오후|저녁|밤)?\s*(\d{1,2})\s*시\s*(반|(\d{1,2})\s*분)?""")
        return contextHour.find(input)?.value
    }
}
