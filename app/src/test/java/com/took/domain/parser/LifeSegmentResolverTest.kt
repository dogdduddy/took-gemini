package com.dd.took.domain.parser

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Calendar

class LifeSegmentResolverTest {

    private fun testSchedule() = LifeSchedule(
        workStartHour = 10,
        workStartMinute = 0,
        workEndHour = 19,
        workEndMinute = 0,
        isConfigured = true,
        commuteMinutes = 75,
        lunchHour = 12,
        lunchMinute = 0,
        dinnerHour = 20,
        dinnerMinute = 45,
        wakeUpHour = 8,
        wakeUpMinute = 20,
        bedtimeHour = 23,
        bedtimeMinute = 30,
    )

    private fun fixedNow(): Calendar =
        Calendar.getInstance().apply {
            set(2026, Calendar.MAY, 7, 15, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }

    private fun resolvedHour(scheduledAt: Long): Int =
        Calendar.getInstance().apply { timeInMillis = scheduledAt }.get(Calendar.HOUR_OF_DAY)

    private fun resolvedMinute(scheduledAt: Long): Int =
        Calendar.getInstance().apply { timeInMillis = scheduledAt }.get(Calendar.MINUTE)

    // ── 무료 계층 ──────────────────────────────────────────────────────────

    @Test
    fun `기본 미설정 스케줄 - 출근해서 메일 확인이 기본 출근 시각으로 파싱`() {
        val resolver = LifeSegmentResolver(LifeSchedule(isConfigured = false), isPremium = false)
        val result = resolver.resolve("출근해서 메일 확인")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("메일 확인")
        assertThat(result.segment).isEqualTo(LifeSegment.WORK_START)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(9)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(0)
    }

    @Test
    fun `오늘 15시 기준 출근때 뚜띠 목욕은 오늘 9시 제목 뚜띠 목욕으로 파싱`() {
        val resolver = LifeSegmentResolver(
            LifeSchedule(isConfigured = false),
            isPremium = false,
            nowProvider = ::fixedNow,
        )
        val result = resolver.resolve("출근때 뚜띠 목욕")
        val cal = Calendar.getInstance().apply { timeInMillis = result!!.scheduledAt }

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("뚜띠 목욕")
        assertThat(result.segment).isEqualTo(LifeSegment.WORK_START)
        assertThat(cal.get(Calendar.YEAR)).isEqualTo(2026)
        assertThat(cal.get(Calendar.MONTH)).isEqualTo(Calendar.MAY)
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(7)
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(9)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(0)
    }

    @Test
    fun `오늘 15시 기준 TimeParser 출근때 뚜띠 목욕은 오늘 9시로 파싱`() {
        val resolver = LifeSegmentResolver(
            LifeSchedule(isConfigured = false),
            isPremium = false,
            nowProvider = ::fixedNow,
        )
        val result = TimeParser(::fixedNow).parse("출근때 뚜띠 목욕", resolver) as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }

        assertThat(result.title).isEqualTo("뚜띠 목욕")
        assertThat(cal.get(Calendar.YEAR)).isEqualTo(2026)
        assertThat(cal.get(Calendar.MONTH)).isEqualTo(Calendar.MAY)
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(7)
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(9)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(0)
    }

    @Test
    fun `기본 미설정 스케줄 - 퇴근하고 밥 먹기가 무료 폴백 시각으로 파싱`() {
        val resolver = LifeSegmentResolver(LifeSchedule(isConfigured = false), isPremium = false)
        val result = resolver.resolve("퇴근하고 밥 먹기")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("밥 먹기")
        assertThat(result.segment).isEqualTo(LifeSegment.ARRIVE_HOME)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(18)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(30)
    }

    @Test
    fun `기본 미설정 스케줄 - TimeParser도 생활 구간을 Scheduled로 파싱`() {
        val resolver = LifeSegmentResolver(LifeSchedule(isConfigured = false), isPremium = false)
        val result = TimeParser().parse("퇴근하고 밥 먹기", resolver)

        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val scheduled = result as TimeParseResult.Scheduled
        assertThat(scheduled.title).isEqualTo("밥 먹기")
        assertThat(resolvedHour(scheduled.scheduledAt)).isEqualTo(18)
        assertThat(resolvedMinute(scheduled.scheduledAt)).isEqualTo(30)
    }

    @Test
    fun `출근해서 메일 확인 - 무료, 출근 시각으로 파싱`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = false)
        val result = resolver.resolve("출근해서 메일 확인")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("메일 확인")
        assertThat(result.segment).isEqualTo(LifeSegment.WORK_START)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(10)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(0)
    }

    @Test
    fun `퇴근하고 마트 - 무료, 퇴근+30분 폴백`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = false)
        val result = resolver.resolve("퇴근하고 마트")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("마트")
        assertThat(result.segment).isEqualTo(LifeSegment.ARRIVE_HOME)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(19)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(30)
    }

    @Test
    fun `오전에 보고서 작성 - 무료, 오전 매칭`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = false)
        val result = resolver.resolve("오전에 보고서 작성")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("보고서 작성")
        assertThat(result.segment).isEqualTo(LifeSegment.MORNING)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(11)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(0)
    }

    @Test
    fun `오후에 회의 준비 - 무료, 오후 매칭`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = false)
        val result = resolver.resolve("오후에 회의 준비")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("회의 준비")
        assertThat(result.segment).isEqualTo(LifeSegment.AFTERNOON)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(14)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(0)
    }

    // ── 프리미엄 계층 ──────────────────────────────────────────────────────

    @Test
    fun `퇴근하고 운동 - 프리미엄, 퇴근+통근으로 정밀 계산`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        val result = resolver.resolve("퇴근하고 운동")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("운동")
        assertThat(result.segment).isEqualTo(LifeSegment.ARRIVE_HOME)
        assertThat(result.isPremiumAccuracy).isTrue()
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(20)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(15)
    }

    @Test
    fun `출근길에 커피 사기 - 프리미엄, 출근-통근`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        val result = resolver.resolve("출근길에 커피 사기")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("커피 사기")
        assertThat(result.segment).isEqualTo(LifeSegment.COMMUTE_TO_WORK)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(8)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(45)
    }

    @Test
    fun `자기 전에 스트레칭 - 프리미엄, 취침 시각`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        val result = resolver.resolve("자기 전에 스트레칭")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("스트레칭")
        assertThat(result.segment).isEqualTo(LifeSegment.BEDTIME)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(23)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(30)
    }

    @Test
    fun `점심 먹고 은행 - 프리미엄, 점심 시각`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        val result = resolver.resolve("점심 먹고 은행")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("은행")
        assertThat(result.segment).isEqualTo(LifeSegment.LUNCH)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(12)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(0)
    }

    @Test
    fun `집 가서 운동 - 프리미엄, 집 도착 시각`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        val result = resolver.resolve("집 가서 운동")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("운동")
        assertThat(result.segment).isEqualTo(LifeSegment.ARRIVE_HOME)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(20)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(15)
    }

    @Test
    fun `저녁 먹고 설거지 - 프리미엄, 저녁 식사 시각`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        val result = resolver.resolve("저녁 먹고 설거지")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("설거지")
        assertThat(result.segment).isEqualTo(LifeSegment.DINNER)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(20)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(45)
    }

    @Test
    fun `일어나서 스트레칭 - 프리미엄, 기상 시각`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        val result = resolver.resolve("일어나서 스트레칭")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("스트레칭")
        assertThat(result.segment).isEqualTo(LifeSegment.WAKE_UP)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(8)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(20)
    }

    // ── 매칭 안 되는 케이스 ────────────────────────────────────────────────

    @Test
    fun `생활 구간 키워드 없는 입력 - null 반환`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        assertThat(resolver.resolve("뚜띠 간식")).isNull()
    }

    @Test
    fun `빈 입력 - null 반환`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        assertThat(resolver.resolve("")).isNull()
    }

    // ── stripTrigger ───────────────────────────────────────────────────────

    @Test
    fun `stripTrigger - 퇴근하고 마트에서 퇴근하고 제거`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        assertThat(resolver.stripTrigger("퇴근하고 마트")).isEqualTo("마트")
    }

    @Test
    fun `stripTrigger - 트리거 없는 입력은 원본 반환`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        assertThat(resolver.stripTrigger("마트")).isEqualTo("마트")
    }

    // ── TimeParser 통합 테스트 ─────────────────────────────────────────────

    @Test
    fun `명시적 시간이 있으면 구간보다 우선 - 퇴근하고 7시에 마트`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        val parser = TimeParser()
        val result = parser.parse("퇴근하고 7시에 마트", resolver) as TimeParseResult.Scheduled

        assertThat(result.title).isEqualTo("마트")
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(19)
    }

    @Test
    fun `리그레션 - 7시 다이소 그릇`() {
        val result = TimeParser().parse("7시 다이소 그릇") as TimeParseResult.Scheduled
        assertThat(result.title).isEqualTo("다이소 그릇")
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(19)
    }

    @Test
    fun `리그레션 - 뚜띠 간식 버퍼`() {
        val result = TimeParser().parse("뚜띠 간식")
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }

    @Test
    fun `리그레션 - 점심 먹고 은행 resolver null이면 NeedsFallback`() {
        val result = TimeParser().parse("점심 먹고 은행")
        assertThat(result).isInstanceOf(TimeParseResult.NeedsFallback::class.java)
    }

    @Test
    fun `리그레션 - 퇴근 후 마트 resolver null이면 NeedsFallback`() {
        val result = TimeParser().parse("퇴근 후 마트")
        assertThat(result).isInstanceOf(TimeParseResult.NeedsFallback::class.java)
    }

    @Test
    fun `resolver 있으면 점심 먹고 은행이 Scheduled로 파싱`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        val result = TimeParser().parse("점심 먹고 은행", resolver) as TimeParseResult.Scheduled

        assertThat(result.title).isEqualTo("은행")
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(12)
    }

    // ── 오프셋 테스트 ──────────────────────────────────────────────────────

    @Test
    fun `퇴근 30분 전에 보고서 - 퇴근 시각 30분 전`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = false)
        val result = resolver.resolve("퇴근 30분 전에 보고서 마감")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("보고서 마감")
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(18)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(30)
    }

    @Test
    fun `퇴근 1시간 전에 정리 - 퇴근 시각 1시간 전`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = false)
        val result = resolver.resolve("퇴근 1시간 전에 정리")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("정리")
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(18)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(0)
    }

    @Test
    fun `점심 10분 전에 손 씻기 - 프리미엄, 점심 10분 전`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = true)
        val result = resolver.resolve("점심 10분 전에 손 씻기")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("손 씻기")
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(11)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(50)
    }

    @Test
    fun `출근 20분 전에 커피 - 출근 20분 전`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = false)
        val result = resolver.resolve("출근 20분 전에 커피")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("커피")
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(9)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(40)
    }

    @Test
    fun `오프셋 없는 기존 표현 리그레션 - 퇴근하고 마트`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = false)
        val result = resolver.resolve("퇴근하고 마트")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("마트")
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(19)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(30)
    }

    @Test
    fun `오프셋 없는 기존 표현 리그레션 - 출근해서 메일`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = false)
        val result = resolver.resolve("출근해서 메일 확인")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("메일 확인")
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(10)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(0)
    }

    @Test
    fun `퇴근 30분 전 resolver 있으면 Scheduled`() {
        val resolver = LifeSegmentResolver(testSchedule(), isPremium = false)
        val result = TimeParser().parse("퇴근 30분 전에 보고서 마감", resolver)

        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val scheduled = result as TimeParseResult.Scheduled
        assertThat(scheduled.title).isEqualTo("보고서 마감")
    }

    @Test
    fun `리그레션 - 30분 뒤 세탁기 퇴근 키워드 없으면 기존 상대시간`() {
        val result = TimeParser().parse("30분 뒤 세탁기 돌리기")

        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val scheduled = result as TimeParseResult.Scheduled
        assertThat(scheduled.title).contains("세탁기 돌리기")
    }

    // ── 날짜 + 생활구간 복합 표현 ──────────────────────────────────────────

    @Test
    fun `내일 출근전에 강아지 약 먹이기 - 내일 날짜 + 출근전 시간 결합`() {
        val resolver = LifeSegmentResolver(
            testSchedule(),
            isPremium = true,
            nowProvider = ::fixedNow,
        )
        val parser = TimeParser(::fixedNow)
        val result = parser.parse("내일 출근전에 강아지 약 먹이기", resolver) as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }

        assertThat(result.title).isEqualTo("강아지 약 먹이기")
        assertThat(cal.get(Calendar.YEAR)).isEqualTo(2026)
        assertThat(cal.get(Calendar.MONTH)).isEqualTo(Calendar.MAY)
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(8) // 내일
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(8)  // 출근(10시) - 통근(75분) = 8:45
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(45)
    }

    @Test
    fun `모레 출근전 산책 - 모레 날짜 + 출근전 시간 결합`() {
        val resolver = LifeSegmentResolver(
            testSchedule(),
            isPremium = true,
            nowProvider = ::fixedNow,
        )
        val parser = TimeParser(::fixedNow)
        val result = parser.parse("모레 출근전 산책", resolver) as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }

        assertThat(result.title).isEqualTo("산책")
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(9) // 모레
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(8)
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(45)
    }

    @Test
    fun `내일 출근 메일 확인 - 내일 날짜 + 출근 시간 결합`() {
        val resolver = LifeSegmentResolver(
            testSchedule(),
            isPremium = false,
            nowProvider = ::fixedNow,
        )
        val parser = TimeParser(::fixedNow)
        val result = parser.parse("내일 출근 메일 확인", resolver) as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }

        assertThat(result.title).isEqualTo("메일 확인")
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(8) // 내일
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(10) // WORK_START
        assertThat(cal.get(Calendar.MINUTE)).isEqualTo(0)
    }

    @Test
    fun `리그레션 - 내일 치과는 기본시간 10시`() {
        val parser = TimeParser(::fixedNow)
        val result = parser.parse("내일 치과") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }

        assertThat(result.title).isEqualTo("치과")
        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(8) // 내일
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(10) // 기본시간
    }

    @Test
    fun `리그레션 - 모레 점심 약속은 extractTime이 점심 인식`() {
        val parser = TimeParser(::fixedNow)
        val result = parser.parse("모레 점심 약속") as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = result.scheduledAt }

        assertThat(cal.get(Calendar.DAY_OF_MONTH)).isEqualTo(9) // 모레
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(12) // 점심
    }

    @Test
    fun `출근전에 강아지 약 - 날짜 없이 세그먼트만`() {
        val resolver = LifeSegmentResolver(
            testSchedule(),
            isPremium = true,
            nowProvider = ::fixedNow,
        )
        val result = resolver.resolve("출근전에 강아지 약")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("강아지 약")
        assertThat(result.segment).isEqualTo(LifeSegment.COMMUTE_TO_WORK)
        assertThat(resolvedHour(result.scheduledAt)).isEqualTo(8)
        assertThat(resolvedMinute(result.scheduledAt)).isEqualTo(45)
    }
}
