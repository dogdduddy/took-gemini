package com.dd.took.domain.later

import com.dd.took.data.local.UserPreferences
import com.dd.took.domain.ai.ScheduleInterpreter
import com.dd.took.domain.analytics.AnalyticsEvents
import com.dd.took.domain.analytics.AnalyticsLogger
import com.dd.took.domain.repository.PremiumEntitlementRepository
import com.dd.took.util.AppLanguage
import com.dd.tookparser.LifeSegmentResolver
import com.dd.tookparser.TimeParser
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.Clock
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import javax.inject.Inject
import javax.inject.Singleton

/**
 * "나중에"에 쌓인 일정들에 대한 시간 제안을 준비해 저장한다.
 *
 * 나이트 리뷰 알림 직전에 백그라운드에서 미리 돌리고, 그때 준비하지 못했으면 "나중에"를 열 때 돌린다.
 * 이미 제안했거나 사용자가 거절한 일정은 다시 묻지 않는다.
 */
@Singleton
class PrepareLaterSuggestionsUseCase @Inject constructor(
    private val repository: LaterPlanRepository,
    private val interpreter: ScheduleInterpreter,
    private val timeParser: TimeParser,
    private val userPreferences: UserPreferences,
    private val premiumEntitlementRepository: PremiumEntitlementRepository,
    private val analyticsLogger: AnalyticsLogger,
) {
    // 백그라운드 준비와 화면에서의 준비가 겹쳐도 모델을 두 번 부르지 않는다
    private val mutex = Mutex()

    /**
     * @param inForeground 화면이 떠 있는지. 백그라운드에서는 클라우드 모델만 쓸 수 있다
     * @return 새로 준비한 제안 수
     */
    suspend operator fun invoke(inForeground: Boolean): Int = mutex.withLock {
        val now = Clock.System.now()
        val timeZone = TimeZone.currentSystemDefault()
        repository.clearStale(now.toEpochMilliseconds())

        val tasks = repository.tasksNeedingSuggestion(LaterPlanner.MAX_TASKS)
        if (tasks.isEmpty()) return@withLock 0

        val history = LaterPlanner.selectHistory(tasks, repository.recentCompleted(HISTORY_POOL))
        val request = LaterPlanRequest(
            tasks = tasks.map { it.parsedTitle },
            history = history.map { LaterPlanner.historyLine(it, timeZone) },
            today = LaterPlanner.dayName(now.toLocalDateTime(timeZone).dayOfWeek),
            reasonLanguage = if (AppLanguage.isKorean) "Korean" else "English",
        )
        // 모델을 쓸 수 없거나 실패했으면 아무것도 기록하지 않는다. 다음 기회에 다시 시도한다
        val items = withTimeoutOrNull(TIMEOUT_MS) { interpreter.planLater(request, inForeground) }
            ?: return@withLock 0

        val isPremium = premiumEntitlementRepository.isPremiumNow()
        val suggestions = LaterPlanner.resolve(
            items = items,
            tasks = tasks,
            parser = timeParser,
            segmentResolver = LifeSegmentResolver(userPreferences.getLifeScheduleSync(), isPremium),
            now = now,
            timeZone = timeZone,
        )
        repository.save(suggestions)
        // 모델이 제안하지 못한 일정은 하루 동안 다시 묻지 않는다
        val suggested = suggestions.map { it.taskId }.toSet()
        repository.markSkipped(tasks.map { it.id }.filterNot { it in suggested })

        analyticsLogger.logEvent(
            AnalyticsEvents.LATER_PLAN_PREPARED,
            mapOf(
                AnalyticsEvents.Param.COUNT to suggestions.size.toString(),
                AnalyticsEvents.Param.SOURCE to if (inForeground) "foreground" else "background",
            ),
        )
        suggestions.size
    }

    private companion object {
        const val HISTORY_POOL = 200
        const val TIMEOUT_MS = 40_000L
    }
}
