package com.dd.took.util

import com.dd.tookparser.RecurrenceRule
import com.dd.tookparser.RecurrenceType
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.DayOfWeek
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

/** 기준 시각: 2026-11-05(목) 10:00 Asia/Seoul */
class CapturePreviewLabelsTest {

    private val zone = ZoneId.of("Asia/Seoul")
    private val now = at(2026, 11, 5, 10)

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun `날짜 칩 - 가까운 날은 오늘·내일·모레`() {
        assertThat(CapturePreviewLabels.dateChip(at(2026, 11, 5, 21), now, zone)).isEqualTo("오늘(목)")
        assertThat(CapturePreviewLabels.dateChip(at(2026, 11, 6, 9), now, zone)).isEqualTo("내일(금)")
        assertThat(CapturePreviewLabels.dateChip(at(2026, 11, 7, 9), now, zone)).isEqualTo("모레(토)")
    }

    @Test
    fun `날짜 칩 - 먼 날은 월·일, 다른 해는 연도까지`() {
        assertThat(CapturePreviewLabels.dateChip(at(2026, 11, 9, 21), now, zone)).isEqualTo("11월 9일(월)")
        assertThat(CapturePreviewLabels.dateChip(at(2027, 1, 5, 9), now, zone)).isEqualTo("2027년 1월 5일(화)")
        assertThat(CapturePreviewLabels.dateChip(at(2026, 11, 4, 9), now, zone)).isEqualTo("11월 4일(수)")
    }

    @Test
    fun `시간 칩 - 오전 오후와 소요 시간`() {
        assertThat(CapturePreviewLabels.timeChip(at(2026, 11, 5, 21), null, zone)).isEqualTo("오후 9:00")
        assertThat(CapturePreviewLabels.timeChip(at(2026, 11, 5, 0, 30), null, zone)).isEqualTo("오전 12:30")
        assertThat(CapturePreviewLabels.timeChip(at(2026, 11, 5, 14), 120, zone)).isEqualTo("오후 2:00–4:00")
        assertThat(CapturePreviewLabels.timeChip(at(2026, 11, 5, 11), 120, zone)).isEqualTo("오전 11:00–오후 1:00")
    }

    @Test
    fun `반복 문구 - 요일별 규칙을 합친다`() {
        fun weekly(day: DayOfWeek, interval: Int = 1) = RecurrenceRule(
            RecurrenceType.WEEKLY, interval = interval, daysOfWeek = setOf(day), hour = 21, minute = 0,
        )
        assertThat(RecurrenceLabels.describeAll(listOf(weekly(DayOfWeek.WEDNESDAY), weekly(DayOfWeek.MONDAY))))
            .isEqualTo("매주 월·수요일")
        assertThat(RecurrenceLabels.describeAll(listOf(weekly(DayOfWeek.SATURDAY), weekly(DayOfWeek.SUNDAY))))
            .isEqualTo("매주 주말")
        assertThat(RecurrenceLabels.describeAll(listOf(weekly(DayOfWeek.TUESDAY, interval = 2))))
            .isEqualTo("격주 화요일")
        assertThat(
            RecurrenceLabels.describeAll(
                listOf(RecurrenceRule(RecurrenceType.MONTHLY, dayOfMonth = 31, hour = 10, minute = 0)),
            ),
        ).isEqualTo("매달 말일")
        assertThat(RecurrenceLabels.describeAll(listOf(RecurrenceRule(RecurrenceType.DAILY, hour = 9, minute = 0))))
            .isEqualTo("매일")
        assertThat(RecurrenceLabels.describeAll(emptyList())).isNull()
    }
}
