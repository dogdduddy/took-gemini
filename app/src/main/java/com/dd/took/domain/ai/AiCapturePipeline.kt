package com.dd.took.domain.ai

import com.dd.tookparser.CalendarContextResolver
import com.dd.tookparser.LifeSegmentResolver
import com.dd.tookparser.TimeParseResult
import com.dd.tookparser.TimeParser
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import javax.inject.Inject

/** AI 해석 한 번의 기록. 화면에 보이지 않고 로그로만 남긴다 */
data class AiTrace(
    /** 온디바이스 답이 검증을 통과하지 못해 클라우드에 다시 물었는지 */
    val escalated: Boolean,
    val latencyMs: Long,
    /** 기본 파서 결과와 비교한 변화. [AiTrace.Change] */
    val change: Change,
) {
    enum class Change {
        /** 기본 파서는 시각을 못 구했는데 AI가 일정으로 만들었다 */
        RESCUED,
        /** 둘 다 같은 시각을 냈다 */
        SAME,
        /** 둘 다 시각을 냈지만 서로 다르다 */
        CHANGED,
        /** AI가 여러 할 일로 나눴다 */
        SPLIT,
        /** AI가 시각 없이 "나중에"로 보냈다 (캘린더 안내 포함) */
        NO_TIME,
    }
}

/**
 * 문장 하나를 AI로 해석하는 전체 과정.
 *
 * 1. 온디바이스 모델(없으면 클라우드)이 문장을 "제목 + 시간 표현"들로 바꾼다.
 * 2. 기기 안의 파서가 그 시간 표현을 계산하면서 답을 검증한다.
 * 3. 온디바이스 답이 검증에 실패하면 클라우드 모델에 다시 묻는다.
 *
 * SDK의 PREFER_ON_DEVICE는 온디바이스 모델이 "없을 때"만 클라우드로 넘어간다.
 * 여기서는 온디바이스 모델이 "틀렸을 때"도 넘어간다. 틀렸는지는 파서가 판정한다.
 */
class AiCapturePipeline @Inject constructor(
    private val interpreter: ScheduleInterpreter,
    private val parser: TimeParser,
) {
    data class Outcome(
        /** 등록할 할 일들. 1개 이상 */
        val results: List<TimeParseResult>,
        val source: AiSource,
        val trace: AiTrace,
    )

    /**
     * @param local 같은 문장에 대한 기본 파서의 결과
     * @param inForeground 앱이 화면에 떠 있는지. 온디바이스 추론은 포그라운드에서만 되므로,
     *   백그라운드(상단 알림바 입력)에서는 온디바이스를 시도하지 않고 클라우드에 묻는다
     * @return AI가 쓸 만한 답을 내지 못했으면 null. 그때는 [local]을 쓴다
     */
    suspend fun run(
        input: String,
        local: TimeParseResult,
        segmentResolver: LifeSegmentResolver?,
        calendarResolver: CalendarContextResolver?,
        inForeground: Boolean = true,
        now: Instant = Clock.System.now(),
        timeZone: TimeZone = TimeZone.currentSystemDefault(),
    ): Outcome? {
        val startedAt = System.currentTimeMillis()
        fun evaluate(interpretation: Interpretation) = AiScheduleResolver.evaluate(
            rawInput = input,
            interpretation = interpretation,
            local = local,
            parser = parser,
            segmentResolver = segmentResolver,
            calendarResolver = calendarResolver,
            now = now,
            timeZone = timeZone,
        )
        fun outcome(results: List<TimeParseResult>, source: AiSource, escalated: Boolean) = Outcome(
            results = results,
            source = source,
            trace = AiTrace(
                escalated = escalated,
                latencyMs = System.currentTimeMillis() - startedAt,
                change = compare(local, results),
            ),
        )

        val route = if (inForeground) InferenceRoute.HYBRID else InferenceRoute.CLOUD_ONLY
        val first = interpreter.interpret(input, route) ?: return null
        val firstEvaluation = evaluate(first)

        if (first.source == AiSource.ON_DEVICE && !firstEvaluation.verified) {
            val second = interpreter.interpret(input, InferenceRoute.CLOUD_ONLY)
            val secondResults = second?.let { evaluate(it).results }
            if (secondResults != null) return outcome(secondResults, AiSource.CLOUD, escalated = true)
        }
        return firstEvaluation.results?.let { outcome(it, first.source, escalated = false) }
    }

    internal companion object {
        fun compare(local: TimeParseResult, results: List<TimeParseResult>): AiTrace.Change {
            if (results.size > 1) return AiTrace.Change.SPLIT
            val ai = results.single() as? TimeParseResult.Scheduled ?: return AiTrace.Change.NO_TIME
            val localScheduled = local as? TimeParseResult.Scheduled ?: return AiTrace.Change.RESCUED
            return if (localScheduled.scheduledAt == ai.scheduledAt) AiTrace.Change.SAME else AiTrace.Change.CHANGED
        }
    }
}
