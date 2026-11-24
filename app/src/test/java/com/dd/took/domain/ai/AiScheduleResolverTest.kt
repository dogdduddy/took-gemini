package com.dd.took.domain.ai

import com.dd.took.data.ai.SchedulePrompt
import com.dd.tookparser.CalendarContextResolver
import com.dd.tookparser.CalendarEvent
import com.dd.tookparser.LifeSchedule
import com.dd.tookparser.LifeSegmentResolver
import com.dd.tookparser.RecurrenceType
import com.dd.tookparser.TimeParseResult
import com.dd.tookparser.TimeParser
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.junit.Test

/** 기준 시각: 2026-11-23(월) 10:00 Asia/Seoul. 퇴근 18:00, 저녁 19:30, 취침 23:00 */
class AiScheduleResolverTest {

    private val tz = TimeZone.of("Asia/Seoul")
    private val now = LocalDateTime(2026, 11, 23, 10, 0).toInstant(tz)
    private val parser = TimeParser(nowProvider = { now }, timeZone = tz)
    private val segments = LifeSegmentResolver(LifeSchedule(isConfigured = true), true, { now }, tz)

    // 13:00~14:00 회의가 캘린더에 있다
    private val meeting = CalendarEvent(
        id = 1, title = "주간 회의",
        startMillis = at(11, 23, 13), endMillis = at(11, 23, 14),
        location = null, calendarName = null,
    )
    private val calendar = CalendarContextResolver({ _, _ -> meeting }, { now }, tz)
    private val emptyCalendar = CalendarContextResolver({ _, _ -> null }, { now }, tz)

    private fun at(month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime(2026, month, day, hour, minute).toInstant(tz).toEpochMilliseconds()

    private fun resolve(
        expression: String,
        title: String = "제목",
        cal: CalendarContextResolver = calendar,
    ): TimeParseResult? = AiScheduleResolver.resolve(
        rawInput = "원문",
        interpretation = Interpretation(title, expression, AiSource.ON_DEVICE),
        parser = parser,
        segmentResolver = segments,
        calendarResolver = cal,
        now = now,
        timeZone = tz,
    )

    private fun scheduled(expression: String): TimeParseResult.Scheduled =
        resolve(expression) as? TimeParseResult.Scheduled
            ?: error("'$expression' 는 일정으로 해석되지 않았다: ${resolve(expression)}")

    private fun Long.local(): LocalDateTime = Instant.fromEpochMilliseconds(this).toLocalDateTime(tz)

    @Test
    fun `프롬프트 예시의 시간 표현은 모두 파서가 해석한다`() {
        SchedulePrompt.EXAMPLES.forEach { example ->
            example.items.forEach { (title, expression) ->
                val result = resolve(expression, title)
                if (expression.isEmpty()) {
                    assertThat(result).isNull()
                } else {
                    val s = result as? TimeParseResult.Scheduled
                        ?: error("예시 '${example.note}' → '$expression' 해석 실패: $result")
                    assertThat(s.title).isEqualTo(title)
                }
            }
        }
    }

    @Test
    fun `프롬프트 예시는 검증을 통과한다`() {
        SchedulePrompt.EXAMPLES.forEach { example ->
            val interpretation = Interpretation(
                example.items.map { (title, expression) -> InterpretedItem(title, expression) },
                AiSource.ON_DEVICE,
            )
            assertThat(evaluate(interpretation).verified).isTrue()
        }
    }

    private fun evaluate(
        interpretation: Interpretation,
        local: TimeParseResult? = TimeParseResult.Buffered("원문"),
    ) = AiScheduleResolver.evaluate(
        rawInput = "원문",
        interpretation = interpretation,
        local = local,
        parser = parser,
        segmentResolver = segments,
        calendarResolver = calendar,
        now = now,
        timeZone = tz,
    )

    private fun items(vararg pairs: Pair<String, String>) =
        Interpretation(pairs.map { InterpretedItem(it.first, it.second) }, AiSource.ON_DEVICE)

    @Test
    fun `할 일 하나 - 시간 표현을 읽으면 결과 하나에 검증 통과`() {
        val e = evaluate(items("치과" to "내일 오후 3시"))
        assertThat(e.verified).isTrue()
        assertThat((e.results!!.single() as TimeParseResult.Scheduled).scheduledAt).isEqualTo(at(11, 24, 15))
    }

    @Test
    fun `할 일 하나 - 문법 밖의 시간 표현이면 결과 없음에 검증 실패`() {
        val e = evaluate(items("치과" to "조만간 시간 날 때"))
        assertThat(e.results).isNull()
        assertThat(e.verified).isFalse()
    }

    @Test
    fun `할 일 하나 - 모델이 시간이 없다고 하면 기본 파서 결과에 맡긴다`() {
        val e = evaluate(items("우유 사기" to ""))
        assertThat(e.results).isNull()
        assertThat(e.verified).isTrue()
    }

    @Test
    fun `기본 파서가 시간 힌트를 봤는데 모델이 시간이 없다고 하면 검증 실패`() {
        val local = TimeParseResult.NeedsFallback("퇴근 후 마트", "퇴근 후")
        val e = evaluate(items("마트" to ""), local = local)
        assertThat(e.results).isNull()
        assertThat(e.verified).isFalse()
    }

    @Test
    fun `여러 할 일 - 각각 계산하고 시간 없는 것은 나중에로`() {
        val e = evaluate(items("치과" to "내일 오후 3시", "장보기" to "내일 퇴근하고", "엄마한테 전화" to ""))
        assertThat(e.verified).isTrue()
        val results = e.results!!
        assertThat(results).hasSize(3)
        assertThat((results[0] as TimeParseResult.Scheduled).scheduledAt).isEqualTo(at(11, 24, 15))
        assertThat((results[1] as TimeParseResult.Scheduled).scheduledAt).isEqualTo(at(11, 24, 18))
        assertThat((results[1] as TimeParseResult.Scheduled).title).isEqualTo("장보기")
        assertThat(results[2]).isEqualTo(TimeParseResult.Buffered("엄마한테 전화"))
    }

    @Test
    fun `여러 할 일 - 하나라도 문법 밖이면 검증 실패하고 그 항목은 나중에로`() {
        val e = evaluate(items("치과" to "내일 오후 3시", "장보기" to "언젠가 한가할 때"))
        assertThat(e.verified).isFalse()
        assertThat(e.results!![1]).isEqualTo(TimeParseResult.Buffered("장보기"))
    }

    @Test
    fun `여러 할 일 - 제목 없는 조각은 버린다`() {
        val e = evaluate(items("치과" to "내일 오후 3시", "" to "내일 오후 5시"))
        // 남은 것이 하나면 할 일 하나로 다룬다
        assertThat(e.results).hasSize(1)
        assertThat((e.results!!.single() as TimeParseResult.Scheduled).title).isEqualTo("치과")
    }

    @Test
    fun `할 일 수에는 상한이 있다`() {
        val many = (1..20).map { "할일$it" to "내일 오후 3시" }.toTypedArray()
        assertThat(evaluate(items(*many)).results).hasSize(AiScheduleResolver.MAX_ITEMS)
    }

    @Test
    fun `제목은 모델이 준 그대로 쓰고 임시 제목은 남지 않는다`() {
        val s = scheduled("내일 오후 3시")
        assertThat(s.title).isEqualTo("제목")
        assertThat(s.scheduledAt).isEqualTo(at(11, 24, 15))
    }

    @Test
    fun `제목이 비면 원문을 제목으로 쓴다`() {
        val s = resolve("내일 오후 3시", title = " ") as TimeParseResult.Scheduled
        assertThat(s.title).isEqualTo("원문")
    }

    @Test
    fun `시간 표현이 없으면 null`() {
        assertThat(resolve("")).isNull()
        assertThat(resolve("   ")).isNull()
    }

    @Test
    fun `파서가 모르는 표현이면 null`() {
        assertThat(resolve("언젠가 한가할 때")).isNull()
    }

    @Test
    fun `생활 표현은 설정한 생활 패턴으로 계산한다`() {
        assertThat(scheduled("퇴근하고").scheduledAt).isEqualTo(at(11, 23, 18))
        assertThat(scheduled("자기 전에").scheduledAt).isEqualTo(at(11, 23, 23))
    }

    @Test
    fun `날짜와 생활 표현이 함께 오면 날짜를 지킨다`() {
        assertThat(scheduled("내일 퇴근하고").scheduledAt).isEqualTo(at(11, 24, 18))
        assertThat(scheduled("이번주 금요일 퇴근하고").scheduledAt).isEqualTo(at(11, 27, 18))
        assertThat(scheduled("12월 5일 점심 먹고").scheduledAt).isEqualTo(at(12, 5, 12))
        val evening = scheduled("이번주 금요일 저녁").scheduledAt.local()
        assertThat(evening.dayOfMonth).isEqualTo(27)
        assertThat(evening.hour).isEqualTo(19)
    }

    @Test
    fun `반복과 생활 표현이 함께 오면 반복 규칙에 생활 시각이 들어간다`() {
        val s = scheduled("매주 금요일 퇴근하고")
        assertThat(s.recurrenceRule?.type).isEqualTo(RecurrenceType.WEEKLY)
        assertThat(s.recurrenceRule?.hour).isEqualTo(18)
        assertThat(s.scheduledAt).isEqualTo(at(11, 27, 18))
        assertThat(s.matchedSegment).isNotNull()
    }

    @Test
    fun `오늘 퇴근하고는 그대로 오늘`() {
        assertThat(scheduled("오늘 퇴근하고").scheduledAt).isEqualTo(at(11, 23, 18))
    }

    @Test
    fun `캘린더 일정 기준 표현은 기기 캘린더로 계산한다`() {
        assertThat(scheduled("회의 끝나고").scheduledAt).isEqualTo(at(11, 23, 14))
        assertThat(scheduled("standup 전에").scheduledAt).isEqualTo(at(11, 23, 12, 30))
    }

    @Test
    fun `캘린더에 일정이 없으면 안내와 함께 나중에로 간다`() {
        val result = resolve("회의 끝나고", cal = emptyCalendar)
        assertThat(result).isInstanceOf(TimeParseResult.BufferedWithHint::class.java)
        assertThat((result as TimeParseResult.BufferedWithHint).title).isEqualTo("제목")
    }

    @Test
    fun `몇 시간 몇 분 뒤는 분으로 바꿔 계산한다`() {
        assertThat(scheduled("1시간 30분 뒤").scheduledAt).isEqualTo(at(11, 23, 11, 30))
        assertThat(scheduled("90분 뒤").scheduledAt).isEqualTo(at(11, 23, 11, 30))
    }

    @Test
    fun `며칠 뒤와 몇 주 뒤는 날짜로 바꿔 계산한다`() {
        assertThat(scheduled("3일 뒤").scheduledAt.local().date.toString()).isEqualTo("2026-11-26")
        assertThat(scheduled("일주일 뒤").scheduledAt.local().date.toString()).isEqualTo("2026-11-30")
        assertThat(scheduled("2주 뒤 오후 3시").scheduledAt).isEqualTo(at(12, 7, 15))
        // 해가 넘어가는 경우
        assertThat(scheduled("45일 뒤").scheduledAt.local().date.toString()).isEqualTo("2027-01-07")
    }

    @Test
    fun `정오와 자정`() {
        assertThat(scheduled("내일 정오").scheduledAt).isEqualTo(at(11, 24, 12))
        assertThat(scheduled("자정").scheduledAt.local().hour).isEqualTo(0)
    }

    @Test
    fun `여러 요일 반복`() {
        val s = scheduled("매주 월,수,금 오전 7시")
        assertThat(s.additionalOccurrences).hasSize(2)
        assertThat(s.recurrenceRule?.type).isEqualTo(RecurrenceType.WEEKLY)
    }

    @Test
    fun `시간 범위는 소요 시간으로 남는다`() {
        val s = scheduled("다음주 화요일 오후 2시부터 4시까지")
        assertThat(s.scheduledAt).isEqualTo(at(12, 1, 14))
        assertThat(s.durationMinutes).isEqualTo(120)
    }
}
