package com.dd.took.domain.parser

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Calendar

class CalendarContextResolverTest {

    private fun futureEvent(title: String, startHour: Int, endHour: Int): CalendarEvent {
        val tomorrow = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, 1) }
        val start = (tomorrow.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, startHour); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }
        val end = (tomorrow.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, endHour); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0)
        }
        return CalendarEvent(
            id = 1L,
            title = title,
            startMillis = start.timeInMillis,
            endMillis = end.timeInMillis,
            location = null,
            calendarName = null,
        )
    }

    private fun resolverWith(event: CalendarEvent?) =
        CalendarContextResolver { _, _ -> event }

    // ── 매칭 성공 ─────────────────────────────────────────────────────────

    @Test
    fun `회의 전에 자료 준비 - 이벤트 시작 30분 전`() {
        val event = futureEvent("팀 주간 회의", 14, 15)
        val result = resolverWith(event).resolve("회의 전에 자료 준비")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("자료 준비")
        assertThat(result.scheduledAt).isNotNull()
        assertThat(result.scheduledAt).isEqualTo(event.startMillis - 30 * 60 * 1000)
        assertThat(result.calendarEvent!!.title).isEqualTo("팀 주간 회의")
        assertThat(result.failReason).isNull()
    }

    @Test
    fun `회의 끝나고 회의록 정리 - 이벤트 종료 시각`() {
        val event = futureEvent("팀 주간 회의", 14, 15)
        val result = resolverWith(event).resolve("회의 끝나고 회의록 정리")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("회의록 정리")
        assertThat(result.scheduledAt).isEqualTo(event.endMillis)
    }

    @Test
    fun `치과 가기 전에 양치 - 가기 전에 패턴`() {
        val event = futureEvent("치과 예약", 16, 17)
        val result = resolverWith(event).resolve("치과 가기 전에 양치")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("양치")
        assertThat(result.scheduledAt).isEqualTo(event.startMillis - 30 * 60 * 1000)
    }

    @Test
    fun `미팅 후에 보고서 작성 - 후에 패턴`() {
        val event = futureEvent("클라이언트 미팅", 10, 11)
        val result = resolverWith(event).resolve("미팅 후에 보고서 작성")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("보고서 작성")
        assertThat(result.scheduledAt).isEqualTo(event.endMillis)
    }

    @Test
    fun `수업 끝나면 도서관 - 끝나면 패턴`() {
        val event = futureEvent("알고리즘 수업", 13, 15)
        val result = resolverWith(event).resolve("수업 끝나면 도서관")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("도서관")
    }

    @Test
    fun `회의 시작 전에 PPT 검토 - 시작 전에 패턴`() {
        val event = futureEvent("전략 회의", 15, 16)
        val result = resolverWith(event).resolve("회의 시작 전에 PPT 검토")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("PPT 검토")
    }

    @Test
    fun `치과 다녀와서 처방전 - 다녀와서 패턴`() {
        val event = futureEvent("치과", 14, 15)
        val result = resolverWith(event).resolve("치과 다녀와서 처방전")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("처방전")
        assertThat(result.scheduledAt).isEqualTo(event.endMillis)
    }

    // ── 매칭 실패 ─────────────────────────────────────────────────────────

    @Test
    fun `캘린더에 이벤트 없으면 scheduledAt null`() {
        val result = resolverWith(null).resolve("회의 전에 자료 준비")

        assertThat(result).isNotNull()
        assertThat(result!!.scheduledAt).isNull()
        assertThat(result.failReason).contains("찾지 못했")
        assertThat(result.calendarEvent).isNull()
    }

    // ── 트리거 없는 입력 ──────────────────────────────────────────────────

    @Test
    fun `캘린더 트리거 없는 입력 - null 반환`() {
        assertThat(resolverWith(null).resolve("뚜띠 간식")).isNull()
    }

    @Test
    fun `일반 시간 표현 - null 반환`() {
        assertThat(resolverWith(null).resolve("7시 다이소")).isNull()
    }

    @Test
    fun `퇴근하고 마트 - 생활 구간 트리거, 캘린더 트리거 아님`() {
        assertThat(resolverWith(null).resolve("퇴근하고 마트")).isNull()
    }

    // ── 제목 추출 ─────────────────────────────────────────────────────────

    @Test
    fun `회의 시작하기 전에 PPT 검토하고 프린트 - 제목 정확히 추출`() {
        val event = futureEvent("팀 회의", 14, 15)
        val result = resolverWith(event).resolve("회의 시작하기 전에 PPT 검토하고 프린트")

        assertThat(result!!.title).isEqualTo("PPT 검토하고 프린트")
    }

    @Test
    fun `회의 끝나고 나서 회의록 - 끝나고 나서 패턴`() {
        val event = futureEvent("팀 회의", 14, 15)
        val result = resolverWith(event).resolve("회의 끝나고 나서 회의록")

        assertThat(result!!.title).isEqualTo("회의록")
    }

    // ── TimeParser 통합 ────────────────────────────────────────────────────

    @Test
    fun `명시적 시간이 있으면 캘린더보다 우선`() {
        val event = futureEvent("회의", 14, 15)
        val resolver = resolverWith(event)
        val result = TimeParser().parse("내일 3시 회의 자료 준비", null, resolver)

        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val scheduled = result as TimeParseResult.Scheduled
        val cal = Calendar.getInstance().apply { timeInMillis = scheduled.scheduledAt }
        assertThat(cal.get(Calendar.HOUR_OF_DAY)).isEqualTo(15)
    }

    @Test
    fun `calendarResolver null이면 회의 전에가 Buffered로 처리`() {
        val result = TimeParser().parse("회의 전에 자료 준비", null, null)
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }

    @Test
    fun `회의 끝나고 resolver null이면 기존과 동일하게 NeedsFallback`() {
        val result = TimeParser().parse("회의 끝나고 병선님께 보고", null, null)
        assertThat(result).isInstanceOf(TimeParseResult.NeedsFallback::class.java)
    }

    @Test
    fun `회의 끝나고 resolver 있으면 이벤트 종료 시각으로 Scheduled`() {
        val event = futureEvent("팀 회의", 14, 15)
        val result = TimeParser().parse("회의 끝나고 병선님께 보고", null, resolverWith(event))

        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val scheduled = result as TimeParseResult.Scheduled
        assertThat(scheduled.scheduledAt).isEqualTo(event.endMillis)
    }

    @Test
    fun `회의 끝나고 resolver 있지만 이벤트 없으면 BufferedWithHint`() {
        val result = TimeParser().parse("회의 끝나고 병선님께 보고", null, resolverWith(null))

        assertThat(result).isInstanceOf(TimeParseResult.BufferedWithHint::class.java)
        val buffered = result as TimeParseResult.BufferedWithHint
        assertThat(buffered.hint).contains("찾지 못했")
    }

    @Test
    fun `리그레션 - 뚜띠 간식 버퍼`() {
        val result = TimeParser().parse("뚜띠 간식", null, resolverWith(null))
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }

    @Test
    fun `리그레션 - 7시 다이소 그릇 Scheduled`() {
        val result = TimeParser().parse("7시 다이소 그릇", null, resolverWith(null))
        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
    }

    // ── 오프셋 테스트 ──────────────────────────────────────────────────────

    @Test
    fun `회의 15분 전에 PPT 확인 - 이벤트 시작 15분 전`() {
        val event = futureEvent("팀 주간 회의", 14, 15)
        val result = resolverWith(event).resolve("회의 15분 전에 PPT 확인")

        assertThat(result).isNotNull()
        assertThat(result!!.title).isEqualTo("PPT 확인")
        assertThat(result.scheduledAt).isEqualTo(event.startMillis - 15 * 60 * 1000)
    }

    @Test
    fun `회의 10분 전에 커피 - 이벤트 시작 10분 전`() {
        val event = futureEvent("스크럼", 10, 11)
        val result = resolverWith(event).resolve("회의 10분 전에 커피")

        assertThat(result).isNotNull()
        assertThat(result!!.scheduledAt).isEqualTo(event.startMillis - 10 * 60 * 1000)
    }

    @Test
    fun `치과 1시간 전에 양치 - 이벤트 시작 60분 전`() {
        val event = futureEvent("치과 예약", 16, 17)
        val result = resolverWith(event).resolve("치과 1시간 전에 양치")

        assertThat(result).isNotNull()
        assertThat(result!!.scheduledAt).isEqualTo(event.startMillis - 60 * 60 * 1000)
    }

    @Test
    fun `회의 끝나고 30분 후에 정리 - 이벤트 종료 30분 후`() {
        val event = futureEvent("팀 회의", 14, 15)
        val result = resolverWith(event).resolve("회의 끝나고 30분 후에 정리")

        assertThat(result).isNotNull()
        assertThat(result!!.scheduledAt).isEqualTo(event.endMillis + 30 * 60 * 1000)
    }

    @Test
    fun `오프셋 없는 회의 전에 - 기존 30분 전 유지`() {
        val event = futureEvent("팀 회의", 14, 15)
        val result = resolverWith(event).resolve("회의 전에 자료 준비")

        assertThat(result).isNotNull()
        assertThat(result!!.scheduledAt).isEqualTo(event.startMillis - 30 * 60 * 1000)
    }
}
