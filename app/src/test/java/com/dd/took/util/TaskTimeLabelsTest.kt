package com.dd.took.util

import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.dd.took.domain.model.alarmAt
import com.dd.took.domain.model.endAt
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class TaskTimeLabelsTest {

    private fun at(hour: Int, minute: Int = 0): Long = Calendar.getInstance(Locale.KOREA).apply {
        set(2026, Calendar.NOVEMBER, 1, hour, minute, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun task(
        scheduledAt: Long? = at(14),
        leadOffsetMinutes: Int? = null,
        durationMinutes: Int? = null,
    ) = Task(
        rawInput = "핸드폰 수리",
        parsedTitle = "핸드폰 수리",
        status = TaskStatus.SCHEDULED,
        scheduledAt = scheduledAt,
        leadOffsetMinutes = leadOffsetMinutes,
        durationMinutes = durationMinutes,
    )

    // ── 알림 시각 ───────────────────────────────────────────────────────

    @Test
    fun `알림 오프셋이 없으면 알림 시각은 일정 시각`() {
        assertThat(task().alarmAt()).isEqualTo(at(14))
    }

    @Test
    fun `알림 오프셋 -60이면 1시간 전`() {
        assertThat(task(leadOffsetMinutes = -60).alarmAt()).isEqualTo(at(13))
    }

    @Test
    fun `일정 시각이 없으면 알림 시각도 없음`() {
        assertThat(task(scheduledAt = null, leadOffsetMinutes = -60).alarmAt()).isNull()
    }

    @Test
    fun `소요 시간이 있으면 종료 시각`() {
        assertThat(task(durationMinutes = 90).endAt()).isEqualTo(at(15, 30))
        assertThat(task().endAt()).isNull()
    }

    // ── 문구 ────────────────────────────────────────────────────────────

    @Test
    fun `오프셋 문구`() {
        assertThat(TaskTimeLabels.offsetLabel(-60)).isEqualTo("1시간 전")
        assertThat(TaskTimeLabels.offsetLabel(-30)).isEqualTo("30분 전")
        assertThat(TaskTimeLabels.offsetLabel(-90)).isEqualTo("1시간 30분 전")
        assertThat(TaskTimeLabels.offsetLabel(10)).isEqualTo("10분 후")
    }

    @Test
    fun `시각 문구 - 오전 오후`() {
        assertThat(TaskTimeLabels.clockLabel(at(13))).isEqualTo("오후 1시")
        assertThat(TaskTimeLabels.clockLabel(at(9, 30))).isEqualTo("오전 9시 30분")
        assertThat(TaskTimeLabels.clockLabel(at(0))).isEqualTo("오전 12시")
        assertThat(TaskTimeLabels.clockLabel(at(12))).isEqualTo("오후 12시")
    }

    @Test
    fun `알림 제안 칩 문구`() {
        assertThat(TaskTimeLabels.leadSuggestionLabel(at(14), -60))
            .isEqualTo("1시간 전(오후 1시)에 알릴까요?")
        assertThat(TaskTimeLabels.leadConfirmedLabel(at(14), -60))
            .isEqualTo("오후 1시에 알려드릴게요")
    }

    @Test
    fun `일정 범위 문구`() {
        assertThat(TaskTimeLabels.timeRange(at(14), 60)).isEqualTo("14:00–15:00")
        assertThat(TaskTimeLabels.timeRange(at(14), null)).isEqualTo("14:00")
    }

    @Test
    fun `일정과 알림 분리 문구`() {
        assertThat(TaskTimeLabels.scheduleAndAlarm(task(leadOffsetMinutes = -60)))
            .isEqualTo("일정 14:00 · 알림 13:00")
        assertThat(TaskTimeLabels.scheduleAndAlarm(task(leadOffsetMinutes = -60, durationMinutes = 60)))
            .isEqualTo("일정 14:00–15:00 · 알림 13:00")
        assertThat(TaskTimeLabels.scheduleAndAlarm(task(durationMinutes = 60)))
            .isEqualTo("14:00–15:00")
    }
}
