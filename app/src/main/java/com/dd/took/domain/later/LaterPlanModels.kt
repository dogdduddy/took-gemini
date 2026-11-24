package com.dd.took.domain.later

import com.dd.took.domain.model.Task
import kotlinx.coroutines.flow.Flow

/** "나중에"에 있는 일정 하나에 대한 시간 제안 */
data class LaterSuggestion(
    val taskId: Long,
    /** 모델이 준 한국어 시간 표현. 기기 안의 파서가 [scheduledAt]으로 계산했다 */
    val timeExpression: String,
    val scheduledAt: Long,
    /** 왜 이 시각인지 한 줄 설명 */
    val reason: String,
)

/** 과거에 끝낸 일정 한 건. 모델에게 "비슷한 일을 실제로 언제 했는지" 알려 주는 데 쓴다 */
data class CompletedTaskRecord(
    val title: String,
    val completedAt: Long,
    val snoozeCount: Int,
)

/** 모델에 보내는 정리 요청. 캘린더와 생활 패턴은 들어가지 않는다 */
data class LaterPlanRequest(
    /** "나중에"에 있는 일정 제목들. 번호는 목록 순서(1부터) */
    val tasks: List<String>,
    /** 비슷한 과거 일정 기록. 한 줄에 "제목 | 실제로 끝낸 때 | 미룬 횟수" */
    val history: List<String>,
    /** 오늘 요일 (예: 월요일) */
    val today: String,
    /** 이유를 쓸 언어 (Korean 또는 English) */
    val reasonLanguage: String,
)

/** 모델이 돌려준 제안 한 건 */
data class LaterPlanItem(
    /** [LaterPlanRequest.tasks]에서의 번호(1부터) */
    val taskNumber: Int,
    val timeExpression: String,
    val reason: String,
)

interface LaterPlanRepository {
    fun observePending(): Flow<List<LaterSuggestion>>
    /** "나중에"에 있고 아직 제안한 적도 거절한 적도 없는 일정 */
    suspend fun tasksNeedingSuggestion(limit: Int): List<Task>
    suspend fun recentCompleted(limit: Int): List<CompletedTaskRecord>
    suspend fun save(suggestions: List<LaterSuggestion>)
    /** 모델이 제안하지 못한 일정. 하루 동안은 다시 묻지 않는다 */
    suspend fun markSkipped(taskIds: List<Long>)
    /** 거절: 이 일정은 다시 제안하지 않는다 */
    suspend fun decline(taskId: Long)
    suspend fun remove(taskId: Long)
    suspend fun clearStale(now: Long)
    suspend fun pendingCount(): Int
}
