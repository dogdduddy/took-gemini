package com.dd.took.domain.later

import com.dd.took.domain.ai.AiScheduleResolver
import com.dd.took.domain.ai.AiSource
import com.dd.took.domain.ai.Interpretation
import com.dd.took.domain.model.Task
import com.dd.tookparser.LifeSegmentResolver
import com.dd.tookparser.TimeParseResult
import com.dd.tookparser.TimeParser
import kotlinx.datetime.DayOfWeek
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime

/**
 * "나중에" 정리 제안에서 기기 안에서 하는 일들.
 * 어떤 과거 기록을 모델에 보여 줄지 고르고, 모델이 준 시간 표현을 실제 시각으로 계산한다.
 */
object LaterPlanner {
    /** 한 번에 제안을 요청하는 일정 수 */
    const val MAX_TASKS = 10
    private const val MAX_HISTORY_PER_TASK = 3
    private const val MAX_HISTORY = 12
    private const val RECENT_WHEN_NO_MATCH = 5
    /** 이보다 가까운 시각은 제안으로 쓰지 않는다 (보자마자 지나가 버린다) */
    private const val MIN_LEAD_MS = 30L * 60 * 1000

    /**
     * 과거 완료 기록 중 지금 "나중에"에 있는 일정들과 제목이 비슷한 것을 고른다.
     * 비슷한 것이 하나도 없으면 최근 기록 몇 개를 보여 줘 평소 언제 일을 끝내는지만 알려 준다.
     * 고른 줄만 모델에 보낸다.
     */
    fun selectHistory(tasks: List<Task>, completed: List<CompletedTaskRecord>): List<CompletedTaskRecord> {
        val picked = LinkedHashSet<CompletedTaskRecord>()
        for (task in tasks) {
            val taskWords = words(task.parsedTitle)
            completed
                .map { it to similarity(taskWords, task.parsedTitle, it.title) }
                .filter { it.second > 0 }
                .sortedByDescending { it.second }
                .take(MAX_HISTORY_PER_TASK)
                .forEach { picked += it.first }
        }
        if (picked.isEmpty()) return completed.take(RECENT_WHEN_NO_MATCH)
        return picked.take(MAX_HISTORY)
    }

    private fun words(title: String): Set<String> =
        title.lowercase().split(Regex("""[\s,.·/()]+""")).filter { it.length >= 2 }.toSet()

    private fun similarity(taskWords: Set<String>, taskTitle: String, otherTitle: String): Int {
        val other = otherTitle.lowercase()
        val shared = taskWords.intersect(words(otherTitle)).size
        // 띄어쓰기가 달라도 잡히도록: "장보기" ↔ "마트 장보기"
        val contained = taskWords.count { other.contains(it) } + if (other.length >= 2 && taskTitle.lowercase().contains(other)) 1 else 0
        return shared * 2 + contained
    }

    /** 모델에 보여 줄 기록 한 줄. 예: "장보기 | 토요일 오전 11시에 끝냄 | 미룸 2회" */
    fun historyLine(record: CompletedTaskRecord, timeZone: TimeZone): String {
        val done = Instant.fromEpochMilliseconds(record.completedAt).toLocalDateTime(timeZone)
        val period = if (done.hour < 12) "오전" else "오후"
        val hour12 = when {
            done.hour == 0 -> 12
            done.hour > 12 -> done.hour - 12
            else -> done.hour
        }
        return "${record.title} | ${dayName(done.dayOfWeek)} $period ${hour12}시에 끝냄 | 미룸 ${record.snoozeCount}회"
    }

    fun dayName(day: DayOfWeek): String = when (day) {
        DayOfWeek.MONDAY -> "월요일"
        DayOfWeek.TUESDAY -> "화요일"
        DayOfWeek.WEDNESDAY -> "수요일"
        DayOfWeek.THURSDAY -> "목요일"
        DayOfWeek.FRIDAY -> "금요일"
        DayOfWeek.SATURDAY -> "토요일"
        DayOfWeek.SUNDAY -> "일요일"
        else -> ""
    }

    /**
     * 모델의 제안을 실제 시각으로 계산한다. 시각을 구하지 못했거나, 이미 지났거나, 반복 일정이 된 제안은 버린다.
     *
     * @param tasks 요청에 넣었던 순서 그대로의 일정들
     */
    fun resolve(
        items: List<LaterPlanItem>,
        tasks: List<Task>,
        parser: TimeParser,
        segmentResolver: LifeSegmentResolver?,
        now: Instant,
        timeZone: TimeZone,
    ): List<LaterSuggestion> {
        val earliest = now.toEpochMilliseconds() + MIN_LEAD_MS
        return items
            .distinctBy { it.taskNumber }
            .mapNotNull { item ->
                val task = tasks.getOrNull(item.taskNumber - 1) ?: return@mapNotNull null
                val resolved = AiScheduleResolver.resolve(
                    rawInput = task.parsedTitle,
                    interpretation = Interpretation(task.parsedTitle, item.timeExpression, AiSource.CLOUD),
                    parser = parser,
                    segmentResolver = segmentResolver,
                    // 캘린더 일정에 기대는 제안("회의 끝나고")은 받지 않는다
                    calendarResolver = null,
                    now = now,
                    timeZone = timeZone,
                ) as? TimeParseResult.Scheduled ?: return@mapNotNull null
                if (resolved.recurrenceRule != null || resolved.additionalOccurrences.isNotEmpty()) return@mapNotNull null
                if (resolved.scheduledAt < earliest) return@mapNotNull null
                LaterSuggestion(
                    taskId = task.id,
                    timeExpression = item.timeExpression.trim(),
                    scheduledAt = resolved.scheduledAt,
                    reason = item.reason.trim(),
                )
            }
    }
}
