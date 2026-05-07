package com.dd.took.util

import com.google.common.truth.Truth.assertThat
import org.junit.Test
import java.util.Calendar
import java.util.Locale

class RelativeDateFormatterTest {

    /** 2025-04-17 (목요일) 14:00:00 KST 고정 */
    private fun fixedNow(): Long = Calendar.getInstance(Locale.KOREA).apply {
        set(2025, Calendar.APRIL, 17, 14, 0, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis

    private fun dateAt(year: Int, month: Int, day: Int, hour: Int, minute: Int): Long =
        Calendar.getInstance(Locale.KOREA).apply {
            set(year, month - 1, day, hour, minute, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

    // ── 오늘 ──────────────────────────────────────────────────────────────

    @Test
    fun `오늘 같은 날 - 오늘 HH_mm 형식`() {
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 17, 22, 0), fixedNow())
        assertThat(result).isEqualTo("오늘 22:00")
    }

    @Test
    fun `오늘 자정 직전 - 오늘 표시`() {
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 17, 23, 59), fixedNow())
        assertThat(result).isEqualTo("오늘 23:59")
    }

    // ── 내일 ──────────────────────────────────────────────────────────────

    @Test
    fun `내일 - 내일 HH_mm 형식`() {
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 18, 15, 0), fixedNow())
        assertThat(result).isEqualTo("내일 15:00")
    }

    @Test
    fun `내일 새벽 - 내일 표시`() {
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 18, 0, 30), fixedNow())
        assertThat(result).isEqualTo("내일 00:30")
    }

    // ── 모레 ──────────────────────────────────────────────────────────────

    @Test
    fun `모레 - 모레 HH_mm 형식`() {
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 19, 10, 0), fixedNow())
        assertThat(result).isEqualTo("모레 10:00")
    }

    // ── 3~6일 뒤 (요일 표시) ─────────────────────────────────────────────

    @Test
    fun `3일 뒤 - 요일 표시`() {
        // 4/17(목) 기준 4/20(일)
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 20, 14, 0), fixedNow())
        assertThat(result).isEqualTo("일요일 14:00")
    }

    @Test
    fun `6일 뒤 - 요일 표시`() {
        // 4/17(목) 기준 4/23(수)
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 23, 9, 0), fixedNow())
        assertThat(result).isEqualTo("수요일 09:00")
    }

    // ── 7일 이상 (절대 날짜) ─────────────────────────────────────────────

    @Test
    fun `7일 뒤 - M_d_E HH_mm 형식`() {
        // 4/17(목) 기준 4/24(목) = 7일 뒤
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 24, 22, 0), fixedNow())
        assertThat(result).isEqualTo("4/24(목) 22:00")
    }

    @Test
    fun `한 달 뒤 - M_d_E HH_mm 형식`() {
        val result = RelativeDateFormatter.format(dateAt(2025, 5, 25, 18, 0), fixedNow())
        assertThat(result).isEqualTo("5/25(일) 18:00")
    }

    // ── 다른 해 ───────────────────────────────────────────────────────────

    @Test
    fun `내년 - yyyy_M_d_E HH_mm 형식`() {
        val result = RelativeDateFormatter.format(dateAt(2026, 1, 5, 10, 0), fixedNow())
        assertThat(result).isEqualTo("2026/1/5(월) 10:00")
    }

    // ── 과거 ──────────────────────────────────────────────────────────────

    @Test
    fun `어제 - 상대 표현 안 함, 절대 날짜`() {
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 16, 15, 0), fixedNow())
        assertThat(result).isEqualTo("4/16(수) 15:00")
    }

    @Test
    fun `작년 과거 - 연도 포함`() {
        val result = RelativeDateFormatter.format(dateAt(2024, 12, 25, 9, 0), fixedNow())
        assertThat(result).isEqualTo("2024/12/25(수) 09:00")
    }

    // ── 자정 경계 ─────────────────────────────────────────────────────────

    @Test
    fun `오늘 자정 직후의 now로 내일 판단`() {
        val now = dateAt(2025, 4, 17, 0, 1)
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 18, 12, 0), now)
        assertThat(result).isEqualTo("내일 12:00")
    }

    @Test
    fun `자정 직전 now로 오늘 판단`() {
        val now = dateAt(2025, 4, 17, 23, 59)
        val result = RelativeDateFormatter.format(dateAt(2025, 4, 17, 23, 30), now)
        assertThat(result).isEqualTo("오늘 23:30")
    }

    // ── 월/연 경계 ────────────────────────────────────────────────────────

    @Test
    fun `월말에서 다음 달로 넘어갈 때 내일 정상`() {
        val now = dateAt(2025, 4, 30, 14, 0)
        val result = RelativeDateFormatter.format(dateAt(2025, 5, 1, 10, 0), now)
        assertThat(result).isEqualTo("내일 10:00")
    }

    @Test
    fun `연말에서 다음 해로 넘어갈 때`() {
        val now = dateAt(2025, 12, 31, 14, 0)
        val result = RelativeDateFormatter.format(dateAt(2026, 1, 1, 0, 0), now)
        assertThat(result).isEqualTo("내일 00:00")
    }

    // ── formatWithSuffix ─────────────────────────────────────────────────

    @Test
    fun `formatWithSuffix - 등록됨 접미사`() {
        val result = RelativeDateFormatter.formatWithSuffix(
            dateAt(2025, 4, 18, 15, 0), "등록됨", fixedNow()
        )
        assertThat(result).isEqualTo("내일 15:00 등록됨")
    }

    @Test
    fun `formatWithSuffix - 배치됨 접미사`() {
        val result = RelativeDateFormatter.formatWithSuffix(
            dateAt(2025, 4, 20, 14, 0), "배치됨", fixedNow()
        )
        assertThat(result).isEqualTo("일요일 14:00 배치됨")
    }
}
