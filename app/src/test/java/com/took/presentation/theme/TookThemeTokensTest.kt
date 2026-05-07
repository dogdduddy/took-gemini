package com.took.presentation.theme

import androidx.compose.ui.graphics.Color
import com.dd.took.presentation.common.theme.TookDarkColors
import com.dd.took.presentation.common.theme.TookLightColors
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class TookThemeTokensTest {

    @Test
    fun `light colors match design spec`() {
        assertThat(TookLightColors.bg).isEqualTo(Color(0xFFFAFAF7))
        assertThat(TookLightColors.bgCard).isEqualTo(Color(0xFFFFFFFF))
        assertThat(TookLightColors.bgMuted).isEqualTo(Color(0xFFF3F2EE))
        assertThat(TookLightColors.bgAccent).isEqualTo(Color(0xFFE8F5F0))
        assertThat(TookLightColors.accent).isEqualTo(Color(0xFF2B9E8A))
        assertThat(TookLightColors.accentLight).isEqualTo(Color(0xFFD4F0E9))
        assertThat(TookLightColors.accentDark).isEqualTo(Color(0xFF1D7A6A))
        assertThat(TookLightColors.text).isEqualTo(Color(0xFF1A1A1A))
        assertThat(TookLightColors.textSec).isEqualTo(Color(0xFF6B6B6B))
        assertThat(TookLightColors.textMuted).isEqualTo(Color(0xFFA0A0A0))
        assertThat(TookLightColors.border).isEqualTo(Color(0xFFE8E7E3))
        assertThat(TookLightColors.danger).isEqualTo(Color(0xFFE05454))
        assertThat(TookLightColors.dangerBg).isEqualTo(Color(0xFFFFF0F0))
    }

    @Test
    fun `dark colors match design spec`() {
        assertThat(TookDarkColors.bg).isEqualTo(Color(0xFF121212))
        assertThat(TookDarkColors.bgCard).isEqualTo(Color(0xFF1E1E1E))
        assertThat(TookDarkColors.bgMuted).isEqualTo(Color(0xFF2A2A2A))
        assertThat(TookDarkColors.bgAccent).isEqualTo(Color(0xFF1A2E28))
        assertThat(TookDarkColors.accent).isEqualTo(Color(0xFF4ECBB0))
        assertThat(TookDarkColors.accentLight).isEqualTo(Color(0xFF1A3A30))
        assertThat(TookDarkColors.accentDark).isEqualTo(Color(0xFF7EDDC6))
        assertThat(TookDarkColors.text).isEqualTo(Color(0xFFE8E8E8))
        assertThat(TookDarkColors.textSec).isEqualTo(Color(0xFFA0A0A0))
        assertThat(TookDarkColors.textMuted).isEqualTo(Color(0xFF666666))
        assertThat(TookDarkColors.border).isEqualTo(Color(0xFF333333))
        assertThat(TookDarkColors.danger).isEqualTo(Color(0xFFF06868))
    }
}
