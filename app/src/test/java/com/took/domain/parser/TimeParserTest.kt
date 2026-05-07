package com.dd.took.domain.parser

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test
import java.util.Calendar

class TimeParserTest {

    private lateinit var parser: TimeParser

    @Before
    fun setup() {
        parser = TimeParser()
    }

    private fun fixedNow(): Calendar =
        Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 7, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

    // ── 스케줄됨 (Scheduled) ──────────────────────────────────────────────

    @Test
    fun `7시 → 오늘 19시`() {
        val result = parser.parse("7시 다이소 그릇") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(19)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(0)
        assertThat(result.title).contains("다이소 그릇")
    }

    @Test
    fun `내일 3시 → 내일 15시`() {
        val result = parser.parse("내일 3시 치과") as TimeParseResult.Scheduled
        val now = Calendar.getInstance()
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        val expectedDay = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1) }
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(expectedDay.get(Calendar.DAY_OF_MONTH))
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(15)
        assertThat(result.title.trim()).isEqualTo("치과")
    }

    @Test
    fun `금요일까지 → 이번 주 금요일 10시`() {
        val result = parser.parse("금요일까지 PR 올리기") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.DAY_OF_WEEK)).isEqualTo(Calendar.FRIDAY)
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(10)
        assertThat(result.title).contains("PR 올리기")
    }

    @Test
    fun `다음주 수요일 → 다음 주 수요일 10시`() {
        val result = parser.parse("다음주 수요일 미팅") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.DAY_OF_WEEK)).isEqualTo(Calendar.WEDNESDAY)
        // 다음 주이므로 7일 이상 이후
        val daysFromNow = ((result.scheduledAt - System.currentTimeMillis()) / (24 * 60 * 60 * 1000)).toInt()
        assertThat(daysFromNow).isAtLeast(7)
        assertThat(result.title.trim()).isEqualTo("미팅")
    }

    @Test
    fun `30분 뒤 → 현재+30분`() {
        val before = System.currentTimeMillis()
        val result = parser.parse("30분 뒤 세탁기 돌리기") as TimeParseResult.Scheduled
        val after = System.currentTimeMillis()
        val expected30 = before + 30 * 60_000L
        assertThat(result.scheduledAt).isAtLeast(expected30 - 2000)
        assertThat(result.scheduledAt).isAtMost(after + 30 * 60_000L + 2000)
        assertThat(result.title).contains("세탁기 돌리기")
    }

    @Test
    fun `25일 3시 할머니 - D일 단독 매칭`() {
        val result = parser.parse("25일 3시에 할머니 만나러 가기") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(25)
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(15)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(0)
        assertThat(result.title).isEqualTo("할머니 만나러 가기")
    }

    @Test
    fun `25일 - D일 단독, 기본 10시`() {
        val result = parser.parse("25일 할머니 생신") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(25)
        assertThat(result.title).isEqualTo("할머니 생신")
    }

    @Test
    fun `다음 달 5일 - 다음달 5일로 설정`() {
        val result = parser.parse("다음 달 5일 결제") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        val thisMonth = Calendar.getInstance().get(Calendar.MONTH)
        val nextMonth = (thisMonth + 1) % 12
        assertThat(cal.get(Calendar.MONTH)).isEqualTo(nextMonth)
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(5)
        assertThat(result.title).isEqualTo("결제")
    }

    @Test
    fun `5일간 여행 - 일간 은 날짜로 매칭되지 않음`() {
        val result = parser.parse("5일간 여행")
        // "5일간"은 기간 표현이라 날짜로 잡히면 안 됨 → 버퍼
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }

    @Test
    fun `4월 25일 엄마 생신 → 4월 25일 10시`() {
        val result = parser.parse("4월 25일 엄마 생신") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.MONTH)).isEqualTo(Calendar.APRIL)
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(25)
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(10)
        assertThat(result.title).contains("엄마 생신")
    }

    @Test
    fun `오후 3시 회의 → 오늘 15시`() {
        val result = parser.parse("오후 3시 회의") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(15)
        assertThat(result.title.trim()).isEqualTo("회의")
    }

    @Test
    fun `저녁에 운동 → 오늘 19시`() {
        val result = parser.parse("저녁에 운동") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(19)
        assertThat(result.title.trim()).isEqualTo("운동")
    }

    @Test
    fun `모레 점심 약속 → 모레 12시`() {
        val result = parser.parse("모레 점심 약속") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        val expectedDay = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 2) }
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(expectedDay.get(Calendar.DAY_OF_MONTH))
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(12)
    }

    @Test
    fun `2시간 뒤 → 현재+2시간`() {
        val before = System.currentTimeMillis()
        val result = parser.parse("2시간 뒤 약 먹기") as TimeParseResult.Scheduled
        val after = System.currentTimeMillis()
        val expected2h = before + 2 * 60 * 60_000L
        assertThat(result.scheduledAt).isAtLeast(expected2h - 2000)
        assertThat(result.scheduledAt).isAtMost(after + 2 * 60 * 60_000L + 2000)
        assertThat(result.title).contains("약 먹기")
    }

    @Test
    fun `오전 10시 30분 미팅 → 10시 30분`() {
        val result = parser.parse("오전 10시 30분 미팅") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(10)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(30)
    }

    @Test
    fun `오늘 15시 기준 오전 9시 약은 오늘 9시로 파싱`() {
        val fixedParser = TimeParser(::fixedNow)
        val result = fixedParser.parse("오전 9시 약") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }

        assertThat(cal.get(Calendar.YEAR)).isEqualTo(2026)
        assertThat(cal.get(Calendar.MONTH)).isEqualTo(Calendar.MAY)
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(7)
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(9)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(0)
        assertThat(result.title).isEqualTo("약")
    }

    @Test
    fun `오늘 15시 기준 내일 오전 9시 약은 내일 9시로 파싱`() {
        val fixedParser = TimeParser(::fixedNow)
        val result = fixedParser.parse("내일 오전 9시 약") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }

        assertThat(cal.get(Calendar.YEAR)).isEqualTo(2026)
        assertThat(cal.get(Calendar.MONTH)).isEqualTo(Calendar.MAY)
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(8)
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(9)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(0)
        assertThat(result.title).isEqualTo("약")
    }

    @Test
    fun `7시반 → 7시 30분 (PM)`() {
        val result = parser.parse("7시반 저녁 약속") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(19)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(30)
    }

    @Test
    fun `내일 오전 8시 약 → 내일 8시`() {
        val result = parser.parse("내일 오전 8시 약") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1) }
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(tomorrow.get(Calendar.DAY_OF_MONTH))
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(8)
    }

    @Test
    fun `이번주 금요일 → 이번 주 금요일`() {
        val result = parser.parse("이번주 금요일 보고서") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.DAY_OF_WEEK)).isEqualTo(Calendar.FRIDAY)
    }

    @Test
    fun `글피 미팅 → 3일 후`() {
        val result = parser.parse("글피 미팅") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        val expected = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 3) }
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(expected.get(Calendar.DAY_OF_MONTH))
    }

    // ── 버퍼 (Buffered) ────────────────────────────────────────────────────

    @Test
    fun `뚜띠 간식 → 버퍼`() {
        val result = parser.parse("뚜띠 간식")
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }

    @Test
    fun `블로그 글 쓰기 → 버퍼`() {
        val result = parser.parse("블로그 글 쓰기")
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }

    @Test
    fun `아빠 혈압약 OO약국 → 버퍼`() {
        val result = parser.parse("아빠 혈압약 OO약국")
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }

    @Test
    fun `카드값 확인 → 버퍼`() {
        val result = parser.parse("카드값 확인")
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }

    @Test
    fun `빈 문자열 → 버퍼`() {
        val result = parser.parse("")
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }

    @Test
    fun `공백만 → 버퍼`() {
        val result = parser.parse("   ")
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }

    // ── 조사 제거 (Particle stripping) ───────────────────────────────────

    @Test
    fun `5분 뒤에 회의 시작 - 에 제거`() {
        val result = parser.parse("5분 뒤에 회의 시작") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("회의 시작")
    }

    @Test
    fun `30분 후에 세탁기 - 후에 제거`() {
        val result = parser.parse("30분 후에 세탁기") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("세탁기")
    }

    @Test
    fun `30분 후 세탁기 - 후 인식`() {
        val before = System.currentTimeMillis()
        val result = parser.parse("30분 후 세탁기") as TimeParseResult.Scheduled
        val after = System.currentTimeMillis()
        assertThat(result.scheduledAt).isAtLeast(before + 30 * 60_000L - 2000)
        assertThat(result.scheduledAt).isAtMost(after + 30 * 60_000L + 2000)
        assertThat(result.title).isEqualTo("세탁기")
    }

    @Test
    fun `7시에 다이소 그릇 - 에 제거`() {
        val result = parser.parse("7시에 다이소 그릇") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("다이소 그릇")
    }

    @Test
    fun `내일 오후 3시에 치과 - 에 제거`() {
        val result = parser.parse("내일 오후 3시에 치과") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("치과")
    }

    @Test
    fun `금요일까지 PR 올리기 - 까지 제거`() {
        val result = parser.parse("금요일까지 PR 올리기") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("PR 올리기")
    }

    @Test
    fun `3시부터 회의 - 부터 제거`() {
        val result = parser.parse("3시부터 회의") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("회의")
    }

    @Test
    fun `내일까지 보고서 - 내일까지 제거`() {
        val result = parser.parse("내일까지 보고서") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("보고서")
    }

    @Test
    fun `오늘 안에 마감 - 안에 제거`() {
        val result = parser.parse("오늘 안에 마감") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("마감")
    }

    @Test
    fun `다음 주에 미팅 - 에 제거`() {
        val result = parser.parse("다음 주에 미팅") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("미팅")
    }

    @Test
    fun `7시 다이소 그릇 - 조사 없을 때 정상 동작`() {
        val result = parser.parse("7시 다이소 그릇") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("다이소 그릇")
    }

    @Test
    fun `5분 뒤에만 있는 경우 - 원본 fallback`() {
        val result = parser.parse("5분 뒤에") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("5분 뒤에")
    }

    @Test
    fun `연속 공백 정리`() {
        val result = parser.parse("내일  오후 3시에   치과") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("치과")
    }

    // ── LLM 폴백 필요 (NeedsFallback) ────────────────────────────────────

    @Test
    fun `퇴근 후 마트 → NeedsFallback`() {
        val result = parser.parse("퇴근 후 마트") as TimeParseResult.NeedsFallback
        assertThat(result.hint).contains("퇴근")
    }

    @Test
    fun `점심 먹고 은행 → NeedsFallback`() {
        val result = parser.parse("점심 먹고 은행") as TimeParseResult.NeedsFallback
        assertThat(result.hint).contains("점심")
    }

    @Test
    fun `회의 끝나고 병선님께 보고 → NeedsFallback`() {
        val result = parser.parse("회의 끝나고 병선님께 보고") as TimeParseResult.NeedsFallback
        assertThat(result.hint).contains("회의")
    }
}
