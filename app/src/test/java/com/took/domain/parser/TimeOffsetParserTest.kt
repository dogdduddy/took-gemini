package com.dd.took.domain.parser

import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TimeOffsetParserTest {

    @Test
    fun `30분 전에 - 음수 30분`() {
        val result = TimeOffsetParser.parse("퇴근 30분 전에 보고서 마감")
        assertThat(result).isNotNull()
        assertThat(result!!.offsetMinutes).isEqualTo(-30)
        assertThat(result.matchedText).isEqualTo("30분 전에")
    }

    @Test
    fun `1시간 전에 - 음수 60분`() {
        val result = TimeOffsetParser.parse("퇴근 1시간 전에 정리")
        assertThat(result).isNotNull()
        assertThat(result!!.offsetMinutes).isEqualTo(-60)
    }

    @Test
    fun `20분 전 - 조사 없이`() {
        val result = TimeOffsetParser.parse("출근 20분 전 커피")
        assertThat(result).isNotNull()
        assertThat(result!!.offsetMinutes).isEqualTo(-20)
    }

    @Test
    fun `15분 전에 - 캘린더 컨텍스트`() {
        val result = TimeOffsetParser.parse("회의 15분 전에 PPT 확인")
        assertThat(result).isNotNull()
        assertThat(result!!.offsetMinutes).isEqualTo(-15)
    }

    @Test
    fun `30분 후에 - 양수 30분`() {
        val result = TimeOffsetParser.parse("회의 끝나고 30분 후에 정리")
        assertThat(result).isNotNull()
        assertThat(result!!.offsetMinutes).isEqualTo(30)
    }

    @Test
    fun `1시간 후에 - 양수 60분`() {
        val result = TimeOffsetParser.parse("퇴근 1시간 후에 헬스장")
        assertThat(result).isNotNull()
        assertThat(result!!.offsetMinutes).isEqualTo(60)
    }

    @Test
    fun `오프셋 없는 입력 - null`() {
        assertThat(TimeOffsetParser.parse("퇴근하고 마트")).isNull()
        assertThat(TimeOffsetParser.parse("회의 전에 자료")).isNull()
        assertThat(TimeOffsetParser.parse("뚜띠 간식")).isNull()
    }

    @Test
    fun `오프셋 텍스트 제거`() {
        val result = TimeOffsetParser.removeOffset("30분 전에 보고서 마감", "30분 전에")
        assertThat(result).isEqualTo("보고서 마감")
    }

    @Test
    fun `오프셋 텍스트 제거 후 공백 정리`() {
        val result = TimeOffsetParser.removeOffset("1시간 전에  정리", "1시간 전에")
        assertThat(result).isEqualTo("정리")
    }
}
