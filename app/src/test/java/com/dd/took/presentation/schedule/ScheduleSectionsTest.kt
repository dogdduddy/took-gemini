package com.dd.took.presentation.schedule

import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

class ScheduleSectionsTest {

    private val zone = ZoneId.of("Asia/Seoul")

    /** 2026-09-26 (토) 14:00 KST 고정 */
    private val now = at(2026, 9, 26, 14, 0)

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        ZonedDateTime.of(year, month, day, hour, minute, 0, 0, zone).toInstant().toEpochMilli()

    private var nextId = 1L

    private fun task(title: String, scheduledAt: Long?): Task = Task(
        id = nextId++,
        rawInput = title,
        parsedTitle = title,
        status = TaskStatus.SCHEDULED,
        scheduledAt = scheduledAt,
    )

    private fun build(vararg tasks: Task) = buildScheduleSections(tasks.toList(), now, zone)

    @Test
    fun `일정이 없으면 빈 목록`() {
        assertThat(build()).isEmpty()
    }

    @Test
    fun `시각 없는 태스크는 제외`() {
        assertThat(build(task("시각 없음", null))).isEmpty()
    }

    @Test
    fun `오늘 이전 날짜는 지난 일정 섹션으로 맨 앞에 묶인다`() {
        val sections = build(
            task("다음 주", at(2026, 10, 5, 9, 0)),
            task("지난 주", at(2026, 9, 20, 10, 0)),
        )

        assertThat(sections.map { it.title }).containsExactly("지난 일정", "10월").inOrder()
        val past = sections.first()
        assertThat(past.isPast).isTrue()
        assertThat(past.days.single().label).isEqualTo("9월 20일 (일)")
        assertThat(past.days.single().caption).isNull()
    }

    @Test
    fun `오늘 이미 지난 시각도 오늘로 묶인다`() {
        val sections = build(task("오전 일정", at(2026, 9, 26, 9, 0)))

        assertThat(sections.single().isPast).isFalse()
        assertThat(sections.single().days.single().label).isEqualTo("오늘")
    }

    @Test
    fun `가까운 날은 상대 표현과 날짜를 함께 보여준다`() {
        val days = build(
            task("오늘", at(2026, 9, 26, 20, 0)),
            task("내일", at(2026, 9, 27, 8, 0)),
            task("모레", at(2026, 9, 28, 8, 0)),
        ).single().days

        assertThat(days.map { it.label }).containsExactly("오늘", "내일", "모레").inOrder()
        assertThat(days.map { it.caption })
            .containsExactly("9월 26일 (토)", "9월 27일 (일)", "9월 28일 (월)").inOrder()
    }

    @Test
    fun `3일 이후는 날짜와 D-day를 보여준다`() {
        val day = build(task("3일 뒤", at(2026, 9, 29, 8, 0))).single().days.single()

        assertThat(day.label).isEqualTo("9월 29일 (화)")
        assertThat(day.caption).isEqualTo("D-3")
    }

    @Test
    fun `월별로 섹션을 나누고 다른 해는 연도를 붙인다`() {
        val sections = build(
            task("내년", at(2027, 1, 5, 10, 0)),
            task("10월", at(2026, 10, 15, 10, 0)),
            task("9월", at(2026, 9, 30, 10, 0)),
        )

        assertThat(sections.map { it.title }).containsExactly("9월", "10월", "2027년 1월").inOrder()
        val nextYearDay = sections.last().days.single()
        assertThat(nextYearDay.label).isEqualTo("2027년 1월 5일 (화)")
        assertThat(nextYearDay.caption).isEqualTo("D-101")
    }

    @Test
    fun `같은 날 일정은 시간순으로 정렬된다`() {
        val sections = build(
            task("저녁", at(2026, 10, 1, 19, 0)),
            task("아침", at(2026, 10, 1, 7, 30)),
        )

        val day = sections.single().days.single()
        assertThat(day.tasks.map { it.parsedTitle }).containsExactly("아침", "저녁").inOrder()
        assertThat(sections.single().taskCount).isEqualTo(2)
    }
}
