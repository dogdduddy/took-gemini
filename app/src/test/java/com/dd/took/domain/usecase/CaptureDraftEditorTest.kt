package com.dd.took.domain.usecase

import com.dd.took.util.RecurrenceLabels
import com.dd.tookparser.RecurrenceRule
import com.dd.tookparser.RecurrenceType
import com.dd.tookparser.ScheduledOccurrence
import com.dd.tookparser.TimeParseResult
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Test

/** 기준 시각: 2026-11-05(목) 10:00 Asia/Seoul */
class CaptureDraftEditorTest {

    private val tz = TimeZone.of("Asia/Seoul")
    private val now = LocalDateTime(2026, 11, 5, 10, 0).toInstant(tz)

    private fun at(month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime(2026, month, day, hour, minute).toInstant(tz).toEpochMilliseconds()

    private fun weekly(day: DayOfWeek, hour: Int = 21, interval: Int = 1) = RecurrenceRule(
        type = RecurrenceType.WEEKLY, interval = interval, daysOfWeek = setOf(day), hour = hour, minute = 0,
    )

    private fun draft(vararg occurrences: DraftOccurrence, duration: Int? = null) = CaptureDraft(
        rawInput = "원문",
        title = "헬스장 가기",
        occurrences = occurrences.toList(),
        durationMinutes = duration,
    )

    @Test
    fun `매주 월 - 날짜를 화요일로 바꾸면 반복 요일도 화요일`() {
        val d = draft(DraftOccurrence(at(11, 9, 21), weekly(DayOfWeek.MONDAY)))

        val edited = CaptureDraftEditor.changeDate(d, 0, LocalDate(2026, 11, 10), now, tz)

        val occ = edited.occurrences.single()
        assertThat(occ.scheduledAt).isEqualTo(at(11, 10, 21))
        assertThat(occ.recurrenceRule?.daysOfWeek).containsExactly(DayOfWeek.TUESDAY)
        assertThat(edited.timeEdited).isTrue()
    }

    @Test
    fun `매주 월, 수 - 월 칩만 화로 바꾸면 매주 화·수`() {
        val d = draft(
            DraftOccurrence(at(11, 9, 21), weekly(DayOfWeek.MONDAY)),
            DraftOccurrence(at(11, 11, 21), weekly(DayOfWeek.WEDNESDAY)),
        )

        val edited = CaptureDraftEditor.changeDate(d, 0, LocalDate(2026, 11, 10), now, tz)

        assertThat(edited.occurrences.map { it.scheduledAt }).containsExactly(at(11, 10, 21), at(11, 11, 21)).inOrder()
        assertThat(RecurrenceLabels.describeAll(edited.recurrenceRules)).isEqualTo("매주 화·수요일")
    }

    @Test
    fun `격주 - 요일만 바뀌고 2주 간격 유지`() {
        val d = draft(DraftOccurrence(at(11, 9, 21), weekly(DayOfWeek.MONDAY, interval = 2)))

        val edited = CaptureDraftEditor.changeDate(d, 0, LocalDate(2026, 11, 13), now, tz)

        val rule = edited.occurrences.single().recurrenceRule!!
        assertThat(rule.interval).isEqualTo(2)
        assertThat(rule.daysOfWeek).containsExactly(DayOfWeek.FRIDAY)
        assertThat(RecurrenceLabels.describe(rule)).isEqualTo("격주 금요일")
    }

    @Test
    fun `매달 말일 - 날짜를 바꾸면 그 날짜로 고정`() {
        val rule = RecurrenceRule(type = RecurrenceType.MONTHLY, dayOfMonth = 31, hour = 10, minute = 0)
        val d = draft(DraftOccurrence(at(11, 30, 10), rule))

        val edited = CaptureDraftEditor.changeDate(d, 0, LocalDate(2026, 11, 10), now, tz)

        val occ = edited.occurrences.single()
        assertThat(occ.scheduledAt).isEqualTo(at(11, 10, 10))
        assertThat(occ.recurrenceRule?.dayOfMonth).isEqualTo(10)
        assertThat(RecurrenceLabels.describe(occ.recurrenceRule!!)).isEqualTo("매달 10일")
    }

    @Test
    fun `매일 - 시작 날짜만 바뀐다`() {
        val rule = RecurrenceRule(type = RecurrenceType.DAILY, hour = 9, minute = 0)
        val d = draft(DraftOccurrence(at(11, 6, 9), rule))

        val edited = CaptureDraftEditor.changeDate(d, 0, LocalDate(2026, 11, 8), now, tz)

        assertThat(edited.occurrences.single()).isEqualTo(DraftOccurrence(at(11, 8, 9), rule))
    }

    @Test
    fun `시간 변경 - 모든 날짜와 반복 규칙 시분에 적용, 소요 시간 유지`() {
        val d = draft(
            DraftOccurrence(at(11, 9, 21), weekly(DayOfWeek.MONDAY)),
            DraftOccurrence(at(11, 11, 21), weekly(DayOfWeek.WEDNESDAY)),
            duration = 60,
        )

        val edited = CaptureDraftEditor.changeTime(d, 19, 30, now, tz)

        assertThat(edited.occurrences.map { it.scheduledAt }).containsExactly(at(11, 9, 19, 30), at(11, 11, 19, 30)).inOrder()
        assertThat(edited.recurrenceRules.map { it.hour to it.minute }).containsExactly(19 to 30, 19 to 30)
        assertThat(edited.durationMinutes).isEqualTo(60)
    }

    @Test
    fun `반복 일정이 지난 시각이 되면 다음 회차로 넘긴다`() {
        // 오늘(목) 21시 매주 목 → 오전 8시로 바꾸면 이미 지났으므로 다음 주 목 8시
        val d = draft(DraftOccurrence(at(11, 5, 21), weekly(DayOfWeek.THURSDAY)))

        val edited = CaptureDraftEditor.changeTime(d, 8, 0, now, tz)

        assertThat(edited.occurrences.single().scheduledAt).isEqualTo(at(11, 12, 8))
        assertThat(edited.hasPastOccurrence(now.toEpochMilliseconds())).isFalse()
    }

    @Test
    fun `반복 아닌 일정은 지난 시각이어도 그대로 두고 완료 안내`() {
        val d = draft(DraftOccurrence(at(11, 5, 21)))

        val edited = CaptureDraftEditor.changeTime(d, 8, 0, now, tz)

        assertThat(edited.occurrences.single().scheduledAt).isEqualTo(at(11, 5, 8))
        assertThat(edited.hasPastOccurrence(now.toEpochMilliseconds())).isTrue()
    }

    @Test
    fun `같은 일정이 되면 하나로 합친다`() {
        val d = draft(DraftOccurrence(at(11, 9, 21)), DraftOccurrence(at(11, 11, 21)))

        val edited = CaptureDraftEditor.changeDate(d, 0, LocalDate(2026, 11, 11), now, tz)

        assertThat(edited.occurrences).containsExactly(DraftOccurrence(at(11, 11, 21)))
    }

    @Test
    fun `시간 없는 입력에 시간 추가`() {
        val d = CaptureDraft(rawInput = "뚜띠 간식", title = "뚜띠 간식", occurrences = emptyList(), calendarHint = "힌트")

        val edited = CaptureDraftEditor.setDateTime(d, at(11, 6, 15))

        assertThat(edited.occurrences).containsExactly(DraftOccurrence(at(11, 6, 15)))
        assertThat(edited.calendarHint).isNull()
        assertThat(edited.timeEdited).isTrue()
    }

    @Test
    fun `초안을 저장용 결과로 - 첫 일정과 나머지, 빈 제목은 원문`() {
        val d = draft(
            DraftOccurrence(at(11, 11, 21), weekly(DayOfWeek.WEDNESDAY)),
            DraftOccurrence(at(11, 9, 21), weekly(DayOfWeek.MONDAY)),
            duration = 30,
        ).copy(title = "  ")

        val result = d.toParseResult() as TimeParseResult.Scheduled

        assertThat(result.title).isEqualTo("원문")
        assertThat(result.scheduledAt).isEqualTo(at(11, 9, 21))
        assertThat(result.recurrenceRule).isEqualTo(weekly(DayOfWeek.MONDAY))
        assertThat(result.additionalOccurrences)
            .containsExactly(ScheduledOccurrence(at(11, 11, 21), weekly(DayOfWeek.WEDNESDAY)))
        assertThat(result.durationMinutes).isEqualTo(30)
    }

    @Test
    fun `시간 없는 초안은 Buffered, 캘린더 힌트가 있으면 BufferedWithHint`() {
        val d = CaptureDraft(rawInput = "회의 끝나고 정리", title = "정리", occurrences = emptyList())
        assertThat(d.toParseResult()).isEqualTo(TimeParseResult.Buffered("정리"))
        assertThat(d.copy(calendarHint = "회의를 못 찾았어요").toParseResult())
            .isEqualTo(TimeParseResult.BufferedWithHint("정리", "회의를 못 찾았어요"))
    }

    @Test
    fun `AI 해석이 필요한 입력은 원문 그대로 시간 없음`() {
        val draft = TimeParseResult.NeedsFallback("정리", "퇴근하고").toDraft("퇴근하고 정리")
        assertThat(draft.title).isEqualTo("퇴근하고 정리")
        assertThat(draft.hasTime).isFalse()
    }
}
