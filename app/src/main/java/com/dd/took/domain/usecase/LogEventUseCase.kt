package com.dd.took.domain.usecase

import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.repository.LogRepository
import com.dd.took.util.SessionTracker
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class LogEventUseCase @Inject constructor(
    private val logRepository: LogRepository,
    private val sessionTracker: SessionTracker,
) {
    /** 로그 저장은 fire-and-forget — UX를 절대 지연시키지 않음 */
    suspend operator fun invoke(build: (timestamp: Long, sessionId: String) -> LogEvent) {
        try {
            val event = build(System.currentTimeMillis(), sessionTracker.currentSessionId)
            logRepository.log(event)
        } catch (_: Exception) {
            // 로그 실패는 앱 동작에 영향 없음
        }
    }
}
