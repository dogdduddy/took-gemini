package com.dd.took.util

import com.dd.tookparser.RecurrenceRule
import com.dd.tookparser.RecurrenceType
import com.google.common.truth.Truth.assertThat
import kotlinx.datetime.DayOfWeek
import org.junit.After
import org.junit.Before
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Locale

/** 기기 언어가 한국어가 아닐 때의 문구 */
class EnglishLabelsTest {

    private val zone = ZoneId.systemDefault()
    private lateinit var savedLocale: Locale

    @Before
    fun useEnglish() {
        savedLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @After
    fun restoreLocale() {
        Locale.setDefault(savedLocale)
    }

    private fun at(year: Int, month: Int, day: Int, hour: Int, minute: Int = 0): Long =
        LocalDateTime.of(year, month, day, hour, minute).atZone(zone).toInstant().toEpochMilli()

    // 2026-11-23은 월요일
    private val now = at(2026, 11, 23, 10)

    @Test
    fun `tr은 영어 문구를 고른다`() {
        assertThat(tr("설정", "Settings")).isEqualTo("Settings")
    }

    @Test
    fun `날짜 칩`() {
        assertThat(CapturePreviewLabels.dateChip(at(2026, 11, 23, 15), now, zone)).isEqualTo("Today (Mon)")
        assertThat(CapturePreviewLabels.dateChip(at(2026, 11, 24, 15), now, zone)).isEqualTo("Tomorrow (Tue)")
        assertThat(CapturePreviewLabels.dateChip(at(2026, 11, 27, 15), now, zone)).isEqualTo("Fri, Nov 27")
        assertThat(CapturePreviewLabels.dateChip(at(2027, 1, 5, 15), now, zone)).isEqualTo("Tue, Jan 5, 2027")
    }

    @Test
    fun `시간 칩`() {
        assertThat(CapturePreviewLabels.timeChip(at(2026, 11, 23, 21), null, zone)).isEqualTo("9:00 PM")
        assertThat(CapturePreviewLabels.timeChip(at(2026, 11, 23, 14), 120, zone)).isEqualTo("2:00–4:00 PM")
        assertThat(CapturePreviewLabels.timeChip(at(2026, 11, 23, 11), 120, zone)).isEqualTo("11:00 AM–1:00 PM")
    }

    @Test
    fun `알림 오프셋과 제안 문구`() {
        assertThat(TaskTimeLabels.offsetLabel(-60)).isEqualTo("1 hr before")
        assertThat(TaskTimeLabels.offsetLabel(-90)).isEqualTo("1 hr 30 min before")
        assertThat(TaskTimeLabels.offsetLabel(10)).isEqualTo("10 min after")
        assertThat(TaskTimeLabels.clockLabel(at(2026, 11, 23, 13))).isEqualTo("1 PM")
        assertThat(TaskTimeLabels.clockLabel(at(2026, 11, 23, 9, 30))).isEqualTo("9:30 AM")
        assertThat(TaskTimeLabels.leadSuggestionLabel(at(2026, 11, 23, 14), -60))
            .isEqualTo("Remind you 1 hr before (1 PM)?")
    }

    @Test
    fun `반복 문구`() {
        fun weekly(vararg days: DayOfWeek, interval: Int = 1) = RecurrenceRule(
            type = RecurrenceType.WEEKLY, interval = interval, daysOfWeek = days.toSet(), hour = 9, minute = 0,
        )
        assertThat(RecurrenceLabels.describe(RecurrenceRule(type = RecurrenceType.DAILY, interval = 1, hour = 9, minute = 0)))
            .isEqualTo("Every day")
        assertThat(RecurrenceLabels.describe(weekly(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY))).isEqualTo("Every Mon, Wed")
        assertThat(RecurrenceLabels.describe(weekly(DayOfWeek.TUESDAY, interval = 2))).isEqualTo("Every other Tue")
        assertThat(RecurrenceLabels.describe(weekly(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY))).isEqualTo("Every weekend")
        assertThat(
            RecurrenceLabels.describe(
                RecurrenceRule(type = RecurrenceType.MONTHLY, interval = 1, dayOfMonth = 31, hour = 9, minute = 0),
            ),
        ).isEqualTo("Every month on the last day")
    }

    @Test
    fun `상대 날짜`() {
        assertThat(RelativeDateFormatter.format(at(2026, 11, 23, 14), now)).isEqualTo("Today 14:00")
        assertThat(RelativeDateFormatter.format(at(2026, 11, 24, 14), now)).isEqualTo("Tomorrow 14:00")
        assertThat(RelativeDateFormatter.format(at(2026, 11, 26, 14), now)).isEqualTo("Thursday 14:00")
        assertThat(RelativeDateFormatter.format(at(2026, 12, 25, 22), now)).isEqualTo("Fri, Dec 25 22:00")
        assertThat(RelativeDateFormatter.format(at(2027, 1, 5, 10), now)).isEqualTo("Tue, Jan 5, 2027 10:00")
    }
}
