package com.dd.took.presentation.common.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

@Immutable
data class TookColors(
    val bg: Color,
    val bgCard: Color,
    val bgMuted: Color,
    val bgAccent: Color,
    val accent: Color,
    val accentLight: Color,
    val accentDark: Color,
    val text: Color,
    val textSec: Color,
    val textMuted: Color,
    val border: Color,
    val danger: Color,
    val dangerBg: Color,
    val white: Color,
    val black: Color,
    val overlay: Color,
    val badgePlusBg: Color,
    val badgePlusText: Color,
)

val TookLightColors = TookColors(
    bg = Color(0xFFFAFAF7),
    bgCard = Color(0xFFFFFFFF),
    bgMuted = Color(0xFFF3F2EE),
    bgAccent = Color(0xFFE8F5F0),
    accent = Color(0xFF2B9E8A),
    accentLight = Color(0xFFD4F0E9),
    accentDark = Color(0xFF1D7A6A),
    text = Color(0xFF1A1A1A),
    textSec = Color(0xFF6B6B6B),
    textMuted = Color(0xFFA0A0A0),
    border = Color(0xFFE8E7E3),
    danger = Color(0xFFE05454),
    dangerBg = Color(0xFFFFF0F0),
    white = Color(0xFFFFFFFF),
    black = Color(0xFF1A1A1A),
    overlay = Color(0x66000000),
    badgePlusBg = Color(0xFFFDF4E0),
    badgePlusText = Color(0xFFB8821F),

    )

val TookDarkColors = TookColors(
    bg = Color(0xFF121212),
    bgCard = Color(0xFF1E1E1E),
    bgMuted = Color(0xFF2A2A2A),
    bgAccent = Color(0xFF1A2E28),
    accent = Color(0xFF4ECBB0),
    accentLight = Color(0xFF1A3A30),
    accentDark = Color(0xFF7EDDC6),
    text = Color(0xFFE8E8E8),
    textSec = Color(0xFFA0A0A0),
    textMuted = Color(0xFF666666),
    border = Color(0xFF333333),
    danger = Color(0xFFF06868),
    dangerBg = Color(0xFF2A1616),
    white = Color(0xFFE8E8E8),
    black = Color(0xFF0A0A0A),
    overlay = Color(0x99000000),
    badgePlusBg = Color(0xFF3A2E1A),
    badgePlusText = Color(0xFFE8B547),
)

val StatusBuffered = Color(0xFFA0A0A0)
val StatusScheduled = TookLightColors.accent
val StatusCompleted = Color(0xFF2B9E8A)
