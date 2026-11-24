package com.dd.took.domain.ai

import com.dd.tookparser.LifeSchedule
import com.dd.tookparser.LifeSegmentResolver
import com.dd.tookparser.TimeParseResult
import com.dd.tookparser.TimeParser
import com.google.common.truth.Truth.assertThat
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDateTime
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toInstant
import org.junit.Test

/**
 * 기준 시각: 2026-11-23(월) 10:00 Asia/Seoul.
 * runTest 람다가 테스트 이름으로 클래스 파일을 만들기 때문에, 파일 이름이 로캘에 걸리지 않도록 이름은 영어로 쓴다.
 */
class AiCapturePipelineTest {

    private val tz = TimeZone.of("Asia/Seoul")
    private val now = LocalDateTime(2026, 11, 23, 10, 0).toInstant(tz)
    private val parser = TimeParser(nowProvider = { now }, timeZone = tz)
    private val segments = LifeSegmentResolver(LifeSchedule(isConfigured = true), true, { now }, tz)

    private fun at(month: Int, day: Int, hour: Int): Long =
        LocalDateTime(2026, month, day, hour, 0).toInstant(tz).toEpochMilliseconds()

    /** 경로별로 정해 둔 답을 돌려주고, 어떤 경로가 불렸는지 기록하는 가짜 모델 */
    private class FakeInterpreter(
        private val hybrid: Interpretation?,
        private val cloud: Interpretation?,
    ) : ScheduleInterpreter {
        val routes = mutableListOf<InferenceRoute>()

        override suspend fun interpret(input: String, route: InferenceRoute): Interpretation? {
            routes += route
            return when (route) {
                InferenceRoute.HYBRID -> hybrid
                InferenceRoute.CLOUD_ONLY -> cloud
            }
        }

        override suspend fun interpretAudio(audio: ByteArray, mimeType: String): MediaInterpretation? = null
        override suspend fun interpretImage(image: ByteArray, mimeType: String): MediaInterpretation? = null
    }

    private fun onDevice(title: String, expression: String) = Interpretation(title, expression, AiSource.ON_DEVICE)
    private fun cloud(title: String, expression: String) = Interpretation(title, expression, AiSource.CLOUD)

    private suspend fun run(
        interpreter: FakeInterpreter,
        local: TimeParseResult = TimeParseResult.Buffered("원문"),
        inForeground: Boolean = true,
    ) = AiCapturePipeline(interpreter, parser).run(
        input = "원문",
        local = local,
        segmentResolver = segments,
        calendarResolver = null,
        inForeground = inForeground,
        now = now,
        timeZone = tz,
    )

    /** 온디바이스 답이 검증을 통과하면 클라우드에 묻지 않는다 */
    @Test
    fun `verified on-device answer does not call the cloud`() = runTest {
        val interpreter = FakeInterpreter(hybrid = onDevice("치과", "내일 오후 3시"), cloud = cloud("치과", "모레 오후 3시"))
        val outcome = run(interpreter)!!

        assertThat(interpreter.routes).containsExactly(InferenceRoute.HYBRID)
        assertThat(outcome.source).isEqualTo(AiSource.ON_DEVICE)
        assertThat(outcome.trace.escalated).isFalse()
        assertThat((outcome.results.single() as TimeParseResult.Scheduled).scheduledAt).isEqualTo(at(11, 24, 15))
    }

    /** 온디바이스 답이 문법을 벗어나면 클라우드에 다시 묻고 그 답을 쓴다 */
    @Test
    fun `on-device answer outside the grammar escalates to the cloud`() = runTest {
        val interpreter = FakeInterpreter(hybrid = onDevice("치과", "조만간 한가할 때"), cloud = cloud("치과", "내일 오후 3시"))
        val outcome = run(interpreter)!!

        assertThat(interpreter.routes).containsExactly(InferenceRoute.HYBRID, InferenceRoute.CLOUD_ONLY).inOrder()
        assertThat(outcome.source).isEqualTo(AiSource.CLOUD)
        assertThat(outcome.trace.escalated).isTrue()
        assertThat((outcome.results.single() as TimeParseResult.Scheduled).scheduledAt).isEqualTo(at(11, 24, 15))
    }

    /** 온디바이스 모델이 시간을 놓쳤고 기본 파서는 시간 힌트를 봤으면 클라우드에 다시 묻는다 */
    @Test
    fun `missed time that the parser hinted at escalates to the cloud`() = runTest {
        val interpreter = FakeInterpreter(hybrid = onDevice("마트", ""), cloud = cloud("마트", "퇴근하고"))
        val outcome = run(interpreter, local = TimeParseResult.NeedsFallback("퇴근 후 마트", "퇴근 후"))!!

        assertThat(outcome.trace.escalated).isTrue()
        assertThat(outcome.trace.change).isEqualTo(AiTrace.Change.RESCUED)
        assertThat((outcome.results.single() as TimeParseResult.Scheduled).scheduledAt).isEqualTo(at(11, 23, 18))
    }

    /** 클라우드를 쓸 수 없으면 검증에 실패한 답은 버리고 기본 파서에 맡긴다 */
    @Test
    fun `failed answer is dropped when the cloud is unavailable`() = runTest {
        val interpreter = FakeInterpreter(hybrid = onDevice("치과", "조만간 한가할 때"), cloud = null)

        assertThat(run(interpreter)).isNull()
        assertThat(interpreter.routes).containsExactly(InferenceRoute.HYBRID, InferenceRoute.CLOUD_ONLY).inOrder()
    }

    /** 처음부터 클라우드가 답했으면 다시 묻지 않는다 */
    @Test
    fun `cloud answer is not asked again`() = runTest {
        val interpreter = FakeInterpreter(hybrid = cloud("치과", "조만간 한가할 때"), cloud = cloud("치과", "내일 오후 3시"))

        assertThat(run(interpreter)).isNull()
        assertThat(interpreter.routes).containsExactly(InferenceRoute.HYBRID)
    }

    /** 백그라운드에서는 온디바이스를 시도하지 않고 클라우드에만 묻는다 */
    @Test
    fun `background capture goes to the cloud only`() = runTest {
        val interpreter = FakeInterpreter(hybrid = onDevice("치과", "내일 오후 3시"), cloud = cloud("치과", "모레 오후 3시"))
        val outcome = run(interpreter, inForeground = false)!!

        assertThat(interpreter.routes).containsExactly(InferenceRoute.CLOUD_ONLY)
        assertThat(outcome.source).isEqualTo(AiSource.CLOUD)
        assertThat(outcome.trace.escalated).isFalse()
        assertThat((outcome.results.single() as TimeParseResult.Scheduled).scheduledAt).isEqualTo(at(11, 25, 15))
    }

    /** 모델이 답하지 못하면 null */
    @Test
    fun `no answer returns null`() = runTest {
        assertThat(run(FakeInterpreter(hybrid = null, cloud = null))).isNull()
    }

    /** 여러 할 일로 나누면 결과도 여러 개이고 변화는 SPLIT */
    @Test
    fun `split note returns several results`() = runTest {
        val split = Interpretation(
            listOf(
                InterpretedItem("치과", "내일 오후 3시"),
                InterpretedItem("장보기", "내일 퇴근하고"),
                InterpretedItem("엄마한테 전화", ""),
            ),
            AiSource.ON_DEVICE,
        )
        val outcome = run(FakeInterpreter(hybrid = split, cloud = null))!!

        assertThat(outcome.results).hasSize(3)
        assertThat(outcome.trace.change).isEqualTo(AiTrace.Change.SPLIT)
        assertThat(outcome.results[2]).isEqualTo(TimeParseResult.Buffered("엄마한테 전화"))
    }

    /** 기본 파서와 비교한 변화를 기록한다 */
    @Test
    fun `records the change against the parser result`() {
        val scheduled = TimeParseResult.Scheduled("치과", at(11, 24, 15))
        val other = TimeParseResult.Scheduled("치과", at(11, 25, 15))
        val buffered = TimeParseResult.Buffered("치과")

        assertThat(AiCapturePipeline.compare(buffered, listOf(scheduled))).isEqualTo(AiTrace.Change.RESCUED)
        assertThat(AiCapturePipeline.compare(scheduled, listOf(scheduled))).isEqualTo(AiTrace.Change.SAME)
        assertThat(AiCapturePipeline.compare(scheduled, listOf(other))).isEqualTo(AiTrace.Change.CHANGED)
        assertThat(AiCapturePipeline.compare(scheduled, listOf(buffered))).isEqualTo(AiTrace.Change.NO_TIME)
        assertThat(AiCapturePipeline.compare(buffered, listOf(scheduled, other))).isEqualTo(AiTrace.Change.SPLIT)
    }
}
