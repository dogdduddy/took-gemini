package com.dd.took.domain.later

import com.dd.took.data.ai.LaterPlanPrompt
import com.dd.took.domain.model.Task
import com.dd.tookparser.LifeSchedule
import com.dd.tookparser.LifeSegmentResolver
import com.dd.tookparser.TimeParser
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Test

/** 기준 시각: 2026-11-23(월) 21:45 Asia/Seoul (나이트 리뷰 15분 전). 퇴근 18:00 */
class LaterPlannerTest {

    private val tz = TimeZone.of("Asia/Seoul")
    private val now = LocalDateTime(2026, 11, 23, 21, 45).toInstant(tz)
    private val parser = TimeParser(nowProvider = { now }, timeZone = tz)
    private val segments = LifeSegmentResolver(LifeSchedule(isConfigured = true), true, { now }, tz)

    private fun at(month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime(2026, month, day, hour, minute).toInstant(tz).toEpochMilliseconds()

    private fun task(id: Long, title: String) = Task(id = id, rawInput = title, parsedTitle = title)

    private fun done(title: String, month: Int, day: Int, hour: Int, snoozes: Int = 0) =
        CompletedTaskRecord(title, at(month, day, hour), snoozes)

    private fun resolve(items: List<LaterPlanItem>, tasks: List<Task>) =
        LaterPlanner.resolve(items, tasks, parser, segments, now, tz)

    @Test
    fun `제목이 비슷한 과거 기록만 고른다`() {
        val tasks = listOf(task(1, "장보기"), task(2, "엄마한테 전화"))
        val completed = listOf(
            done("마트 장보기", 11, 21, 11),
            done("보고서 제출", 11, 20, 15),
            done("엄마한테 전화", 11, 19, 20),
            done("치과 예약", 11, 18, 10),
        )
        val picked = LaterPlanner.selectHistory(tasks, completed).map { it.title }

        assertThat(picked).containsExactly("마트 장보기", "엄마한테 전화")
    }

    @Test
    fun `비슷한 기록이 없으면 최근 기록 몇 개를 보여 준다`() {
        val completed = (1..8).map { done("일정$it", 11, it, 10) }
        val picked = LaterPlanner.selectHistory(listOf(task(1, "여권 갱신")), completed)

        assertThat(picked).hasSize(5)
        assertThat(picked.first().title).isEqualTo("일정1")
    }

    @Test
    fun `기록이 없으면 빈 목록`() {
        assertThat(LaterPlanner.selectHistory(listOf(task(1, "여권 갱신")), emptyList())).isEmpty()
    }

    @Test
    fun `일정 하나당 고르는 기록 수에 상한이 있다`() {
        val completed = (1..10).map { done("장보기 $it", 11, it, 10) }
        assertThat(LaterPlanner.selectHistory(listOf(task(1, "장보기")), completed)).hasSize(3)
    }

    @Test
    fun `기록 한 줄에는 끝낸 요일과 시각, 미룬 횟수가 들어간다`() {
        // 2026-11-21은 토요일
        assertThat(LaterPlanner.historyLine(done("장보기", 11, 21, 11, snoozes = 2), tz))
            .isEqualTo("장보기 | 토요일 오전 11시에 끝냄 | 미룸 2회")
        assertThat(LaterPlanner.historyLine(done("엄마한테 전화", 11, 19, 20), tz))
            .isEqualTo("엄마한테 전화 | 목요일 오후 8시에 끝냄 | 미룸 0회")
    }

    @Test
    fun `모델의 제안을 실제 시각으로 계산한다`() {
        val tasks = listOf(task(10, "장보기"), task(11, "엄마한테 전화"))
        val suggestions = resolve(
            listOf(
                LaterPlanItem(1, "이번주 토요일 오전 10시", "지난번에도 토요일 오전에 했어요"),
                LaterPlanItem(2, "내일 퇴근하고", "퇴근 후가 통화하기 좋아요"),
            ),
            tasks,
        )

        assertThat(suggestions.map { it.taskId }).containsExactly(10L, 11L).inOrder()
        assertThat(suggestions[0].scheduledAt).isEqualTo(at(11, 28, 10))
        assertThat(suggestions[0].reason).isEqualTo("지난번에도 토요일 오전에 했어요")
        assertThat(suggestions[1].scheduledAt).isEqualTo(at(11, 24, 18))
    }

    @Test
    fun `읽을 수 없거나 이미 지난 제안, 반복 제안, 없는 번호는 버린다`() {
        val tasks = listOf(task(10, "장보기"), task(11, "약 먹기"), task(12, "운동"), task(13, "청소"))
        val suggestions = resolve(
            listOf(
                LaterPlanItem(1, "언젠가 한가할 때", ""),
                LaterPlanItem(2, "오늘 오전 9시", ""),
                LaterPlanItem(3, "매주 월요일 오전 7시", ""),
                LaterPlanItem(9, "내일 오전 10시", ""),
                LaterPlanItem(4, "내일 오전 10시", "아침에 하면 좋아요"),
            ),
            tasks,
        )

        assertThat(suggestions.map { it.taskId }).containsExactly(13L)
    }

    @Test
    fun `같은 일정에 제안이 두 번 오면 첫 번째만 쓴다`() {
        val suggestions = resolve(
            listOf(LaterPlanItem(1, "내일 오전 10시", "a"), LaterPlanItem(1, "모레 오전 10시", "b")),
            listOf(task(10, "장보기")),
        )
        assertThat(suggestions.single().scheduledAt).isEqualTo(at(11, 24, 10))
    }

    @Test
    fun `프롬프트에는 일정 제목, 고른 기록, 오늘 요일만 들어간다`() {
        val prompt = LaterPlanPrompt.build(
            LaterPlanRequest(
                tasks = listOf("장보기", "엄마한테 전화"),
                history = listOf("마트 장보기 | 토요일 오전 11시에 끝냄 | 미룸 2회"),
                today = "월요일",
                reasonLanguage = "Korean",
            ),
        )

        assertThat(prompt).contains("1. 장보기")
        assertThat(prompt).contains("2. 엄마한테 전화")
        assertThat(prompt).contains("- 마트 장보기 | 토요일 오전 11시에 끝냄 | 미룸 2회")
        assertThat(prompt).contains("Today is 월요일.")
        assertThat(prompt).contains("Write each reason in Korean.")
    }
}
