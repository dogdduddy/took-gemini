package com.dd.took.util

import com.google.common.truth.Truth.assertThat
import org.junit.Before
import org.junit.Test

class PiiMaskerTest {

    private lateinit var masker: PiiMasker

    @Before
    fun setUp() {
        masker = PiiMasker()
    }

    @Test
    fun `전화번호 마스킹 - 010-1234-5678`() {
        assertThat(masker.mask("010-1234-5678로 전화")).isEqualTo("[전화번호]로 전화")
    }

    @Test
    fun `전화번호 마스킹 - 01012345678`() {
        assertThat(masker.mask("01012345678 저장해줘")).isEqualTo("[전화번호] 저장해줘")
    }

    @Test
    fun `전화번호 마스킹 - 010 1234 5678`() {
        assertThat(masker.mask("010 1234 5678 메모")).isEqualTo("[전화번호] 메모")
    }

    @Test
    fun `이메일 마스킹`() {
        assertThat(masker.mask("user@example.com으로 보내기")).isEqualTo("[이메일]으로 보내기")
    }

    @Test
    fun `카드번호 마스킹`() {
        assertThat(masker.mask("1234-5678-9012-3456 결제")).isEqualTo("[카드번호] 결제")
    }

    @Test
    fun `카드번호 마스킹 - 공백 구분`() {
        assertThat(masker.mask("1234 5678 9012 3456")).isEqualTo("[카드번호]")
    }

    @Test
    fun `주민번호 마스킹`() {
        assertThat(masker.mask("990101-1234567 확인")).isEqualTo("[주민번호] 확인")
    }

    @Test
    fun `정상 텍스트는 그대로 통과`() {
        val input = "내일 오후 3시에 팀 미팅"
        assertThat(masker.mask(input)).isEqualTo(input)
    }

    @Test
    fun `여러 PII가 섞인 경우 모두 마스킹`() {
        val result = masker.mask("010-1234-5678 user@test.com")
        assertThat(result).isEqualTo("[전화번호] [이메일]")
    }

    @Test
    fun `빈 문자열은 그대로 반환`() {
        assertThat(masker.mask("")).isEmpty()
    }
}
