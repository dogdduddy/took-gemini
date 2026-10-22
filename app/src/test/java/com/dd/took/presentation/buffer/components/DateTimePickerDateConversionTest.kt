package com.dd.took.presentation.buffer.components

import com.google.common.truth.Truth.assertThat
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.ZoneId
import java.time.ZoneOffset
import java.time.ZonedDateTime
import java.util.Calendar
import java.util.TimeZone

class DateTimePickerDateConversionTest {

    private lateinit var originalZone: TimeZone

    @Before
    fun setUp() {
        originalZone = TimeZone.getDefault()
    }

    @After
    fun tearDown() {
        TimeZone.setDefault(originalZone)
    }

    private fun localCalendar(year: Int, month: Int, day: Int, hour: Int, minute: Int): Calendar =
        Calendar.getInstance().apply {
            clear()
            set(year, month - 1, day, hour, minute)
        }

    private fun utcMidnight(year: Int, month: Int, day: Int): Long =
        ZonedDateTime.of(year, month, day, 0, 0, 0, 0, ZoneOffset.UTC).toInstant().toEpochMilli()

    @Test
    fun `KST 이른 아침 일정도 같은 날짜로 선택된다`() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"))
        // UTC로는 10/4 23:00
        val earlyMorning = localCalendar(2026, 10, 5, 8, 0)

        assertThat(earlyMorning.toDatePickerMillis()).isEqualTo(utcMidnight(2026, 10, 5))
    }

    @Test
    fun `선택한 날짜에 시분을 붙이면 로컬 시각이 된다`() {
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Seoul"))

        val result = combineDateAndTime(utcMidnight(2026, 10, 5), 8, 30)

        val expected = ZonedDateTime.of(2026, 10, 5, 8, 30, 0, 0, ZoneId.of("Asia/Seoul"))
        assertThat(result).isEqualTo(expected.toInstant().toEpochMilli())
    }

    @Test
    fun `UTC보다 늦은 시간대에서도 날짜와 시각이 그대로 돌아온다`() {
        TimeZone.setDefault(TimeZone.getTimeZone("America/Los_Angeles"))
        // UTC로는 10/6 05:00
        val lateEvening = localCalendar(2026, 10, 5, 22, 0)

        val pickerMillis = lateEvening.toDatePickerMillis()

        assertThat(pickerMillis).isEqualTo(utcMidnight(2026, 10, 5))
        assertThat(combineDateAndTime(pickerMillis, 22, 0)).isEqualTo(lateEvening.timeInMillis)
    }
}
