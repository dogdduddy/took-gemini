package com.dd.took.domain.parser

import com.dd.took.domain.model.RecurrenceType
import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Calendar

class TimeParserRecurrenceTest {

    private val parser = TimeParser()

    @Test
    fun `매일 스트레칭 - DAILY 반복`() {
        val result = parser.parse("매일 스트레칭")
        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val s = result as TimeParseResult.Scheduled
        assertThat(s.title).isEqualTo("스트레칭")
        assertThat(s.recurrenceRule).isNotNull()
        assertThat(s.recurrenceRule!!.type).isEqualTo(RecurrenceType.DAILY)
    }

    @Test
    fun `주말마다 청소 - WEEKLY 토일`() {
        val result = parser.parse("주말마다 청소")
        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val s = result as TimeParseResult.Scheduled
        assertThat(s.title).isEqualTo("청소")
        assertThat(s.recurrenceRule).isNotNull()
        assertThat(s.recurrenceRule!!.type).isEqualTo(RecurrenceType.WEEKLY)
        assertThat(s.recurrenceRule!!.daysOfWeek).containsExactly(Calendar.SATURDAY, Calendar.SUNDAY)
    }

    @Test
    fun `매주 금요일 보고서 - WEEKLY 금`() {
        val result = parser.parse("매주 금요일 보고서")
        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val s = result as TimeParseResult.Scheduled
        assertThat(s.title).isEqualTo("보고서")
        assertThat(s.recurrenceRule).isNotNull()
        assertThat(s.recurrenceRule!!.type).isEqualTo(RecurrenceType.WEEKLY)
        assertThat(s.recurrenceRule!!.daysOfWeek).containsExactly(Calendar.FRIDAY)
    }

    @Test
    fun `격주 수요일 미팅 - interval 2`() {
        val result = parser.parse("격주 수요일 미팅")
        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val s = result as TimeParseResult.Scheduled
        assertThat(s.title).isEqualTo("미팅")
        assertThat(s.recurrenceRule).isNotNull()
        assertThat(s.recurrenceRule!!.interval).isEqualTo(2)
        assertThat(s.recurrenceRule!!.daysOfWeek).containsExactly(Calendar.WEDNESDAY)
    }

    @Test
    fun `평일마다 출근 보고 - 월~금`() {
        val result = parser.parse("평일마다 출근 보고")
        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val s = result as TimeParseResult.Scheduled
        assertThat(s.recurrenceRule).isNotNull()
        assertThat(s.recurrenceRule!!.daysOfWeek).hasSize(5)
        assertThat(s.recurrenceRule!!.daysOfWeek).containsExactly(
            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
            Calendar.THURSDAY, Calendar.FRIDAY,
        )
    }

    @Test
    fun `매달 1일 월세 - MONTHLY`() {
        val result = parser.parse("매달 1일 월세")
        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val s = result as TimeParseResult.Scheduled
        assertThat(s.title).isEqualTo("월세")
        assertThat(s.recurrenceRule).isNotNull()
        assertThat(s.recurrenceRule!!.type).isEqualTo(RecurrenceType.MONTHLY)
        assertThat(s.recurrenceRule!!.dayOfMonth).isEqualTo(1)
    }

    @Test
    fun `매일 아침 7시 스트레칭 - 반복 + 명시적 시간`() {
        val result = parser.parse("매일 아침 7시 스트레칭")
        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val s = result as TimeParseResult.Scheduled
        assertThat(s.title).isEqualTo("스트레칭")
        assertThat(s.recurrenceRule).isNotNull()
        assertThat(s.recurrenceRule!!.type).isEqualTo(RecurrenceType.DAILY)
        assertThat(s.recurrenceRule!!.hour).isEqualTo(7)
        assertThat(s.recurrenceRule!!.minute).isEqualTo(0)
    }

    @Test
    fun `반복 키워드 없는 일반 입력 - recurrenceRule null`() {
        val result = parser.parse("7시 다이소 그릇")
        assertThat(result).isInstanceOf(TimeParseResult.Scheduled::class.java)
        val s = result as TimeParseResult.Scheduled
        assertThat(s.recurrenceRule).isNull()
    }

    @Test
    fun `반복 키워드 없는 버퍼 입력 - 기존과 동일`() {
        val result = parser.parse("뚜띠 간식")
        assertThat(result).isInstanceOf(TimeParseResult.Buffered::class.java)
    }
}
