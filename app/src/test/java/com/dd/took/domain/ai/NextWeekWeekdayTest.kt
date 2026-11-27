package com.dd.took.domain.ai

import com.dd.tookparser.LifeSchedule
import com.dd.tookparser.LifeSegmentResolver
import com.dd.tookparser.TimeParseResult
import com.dd.tookparser.TimeParser
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.Instant
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import kotlinx.datetime.toLocalDateTime
import org.junit.Test

/**
 * "다음주 ○요일"은 월요일에 시작하는 다음 주의 그 요일이다.
 * 파서만 쓰면 오늘보다 앞선 요일일 때 한 주 늦게 나온다 (수요일에 "다음주 월요일" → 12일 뒤).
 */
class NextWeekWeekdayTest {

    private val tz = TimeZone.of("Asia/Seoul")

    private fun resolve(today: LocalDate, expression: String): LocalDateTime {
        val now = LocalDateTime(today.year, today.monthNumber, today.dayOfMonth, 10, 0).toInstant(tz)
        val result = AiScheduleResolver.resolve(
            rawInput = "원문",
            interpretation = Interpretation("제목", expression, AiSource.CLOUD),
            parser = TimeParser(nowProvider = { now }, timeZone = tz),
            segmentResolver = LifeSegmentResolver(LifeSchedule(isConfigured = true), true, { now }, tz),
            calendarResolver = null,
            now = now,
            timeZone = tz,
        ) as? TimeParseResult.Scheduled ?: error("'$expression' 는 일정으로 해석되지 않았다")
        return Instant.fromEpochMilliseconds(result.scheduledAt).toLocalDateTime(tz)
    }

    private fun dateOf(today: LocalDate, expression: String): LocalDate = resolve(today, expression).date

    private val saturday = LocalDate(2026, 11, 28)
    private val sunday = LocalDate(2026, 11, 29)
    private val monday = LocalDate(2026, 11, 30)
    private val wednesday = LocalDate(2026, 12, 2)

    @Test
    fun `토요일에 말한 다음주 월요일은 이틀 뒤다`() {
        assertThat(dateOf(saturday, "다음주 월요일 오후 3시")).isEqualTo(LocalDate(2026, 11, 30))
        assertThat(dateOf(saturday, "다음주 화요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 1))
        assertThat(dateOf(saturday, "다음주 금요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 4))
        assertThat(dateOf(saturday, "다음주 토요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 5))
        assertThat(dateOf(saturday, "다음주 일요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 6))
    }

    @Test
    fun `수요일에 말한 다음주 월요일과 화요일은 닷새, 엿새 뒤다`() {
        assertThat(dateOf(wednesday, "다음주 월요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 7))
        assertThat(dateOf(wednesday, "다음주 화요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 8))
        assertThat(dateOf(wednesday, "다음주 수요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 9))
        assertThat(dateOf(wednesday, "다음주 일요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 13))
    }

    @Test
    fun `월요일에 말한 다음주 월요일은 일주일 뒤다`() {
        assertThat(dateOf(monday, "다음주 월요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 7))
        assertThat(dateOf(monday, "다음주 일요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 13))
    }

    @Test
    fun `일요일은 그 주의 마지막 날이다`() {
        assertThat(dateOf(sunday, "다음주 월요일 오후 3시")).isEqualTo(LocalDate(2026, 11, 30))
        assertThat(dateOf(sunday, "다음주 일요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 6))
    }

    @Test
    fun `띄어 쓴 다음 주도 같다`() {
        assertThat(dateOf(wednesday, "다음 주 월요일 오후 3시")).isEqualTo(LocalDate(2026, 12, 7))
    }

    @Test
    fun `시각과 생활 표현, 시간 범위가 뒤에 와도 날짜가 맞다`() {
        val clock = resolve(wednesday, "다음주 월요일 오후 3시")
        assertThat(clock.hour).isEqualTo(15)

        val afterWork = resolve(wednesday, "다음주 월요일 퇴근하고")
        assertThat(afterWork.date).isEqualTo(LocalDate(2026, 12, 7))
        assertThat(afterWork.hour).isEqualTo(18)

        val range = resolve(wednesday, "다음주 화요일 오후 2시부터 4시까지")
        assertThat(range.date).isEqualTo(LocalDate(2026, 12, 8))
        assertThat(range.hour).isEqualTo(14)
    }

    @Test
    fun `해가 바뀌어도 다음 주로 간다`() {
        assertThat(dateOf(LocalDate(2026, 12, 30), "다음주 월요일 오후 3시")).isEqualTo(LocalDate(2027, 1, 4))
    }

    @Test
    fun `요일만 쓰거나 이번주를 붙이면 다가오는 그 요일이다`() {
        assertThat(dateOf(saturday, "이번주 월요일 오전 9시")).isEqualTo(LocalDate(2026, 11, 30))
        assertThat(dateOf(wednesday, "이번주 금요일 오전 9시")).isEqualTo(LocalDate(2026, 12, 4))
    }
}
