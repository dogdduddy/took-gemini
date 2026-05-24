package com.dd.took.presentation.plus

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookColors

private val Amber = Color(0xFFD97706)
private val AmberBg = Color(0xFF2D1F00)   // dark 테마용 amber 배경
private val AmberLight = Color(0xFFFEF3C7) // light 테마용

@Composable
fun PlusPaywallScreen(
    onBack: () -> Unit,
    onPurchaseSuccess: () -> Unit,
    viewModel: PlusPaywallViewModel = hiltViewModel(),
) {
    val state by viewModel.paywallState.collectAsState()
    val colors = LocalTookColors.current
    val activity = LocalContext.current as? Activity

    LaunchedEffect(Unit) {
        viewModel.purchaseSuccessEvent.collect {
            onPurchaseSuccess()
        }
    }

    Scaffold(containerColor = colors.bg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
        ) {
            // ── 베타 배너 ──────────────────────────────────────────────
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Amber)
                    .padding(horizontal = 20.dp, vertical = 9.dp),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(Color.White),
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "Took Plus 베타 · 런칭 기념 한정 가격",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }

            // ── 뒤로가기 + 히어로 ───────────────────────────────────────
            Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                Spacer(Modifier.height(8.dp))
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "뒤로",
                        tint = colors.text,
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = "대충 말해도\n알아듣게 해드릴게요.",
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                    lineHeight = 34.sp,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "\"퇴근하고\", \"점심쯤\", \"매주 월요일\"\n같은 말도 그대로 인식해 알림을 잡아드려요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSec,
                    lineHeight = 22.sp,
                )
                Spacer(Modifier.height(24.dp))
            }

            // ── 카드 영역 ───────────────────────────────────────────────
            if (state.isLoading) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = colors.accent, strokeWidth = 2.dp)
                }
            } else {
                Column(modifier = Modifier.padding(horizontal = 20.dp)) {
                    FreeCard(colors = colors)
                    Spacer(Modifier.height(10.dp))
                    PlusCard(
                        state = state,
                        colors = colors,
                        onSelectMonthly = { viewModel.selectPlan(PlusPlan.MONTHLY) },
                        onSelectYearly = { viewModel.selectPlan(PlusPlan.YEARLY) },
                    )
                    Spacer(Modifier.height(24.dp))

                    // ── CTA ─────────────────────────────────────────────
                    Button(
                        onClick = { activity?.let { viewModel.launchPurchase(it) } },
                        enabled = !state.isPurchaseInProgress && state.pricingResult != null,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(56.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Amber),
                        shape = RoundedCornerShape(14.dp),
                    ) {
                        if (state.isPurchaseInProgress) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Text(
                                text = "7일 무료로 시작하기",
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                fontSize = 17.sp,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "결제 정보 없이 시작 · 7일 후 자동 결제되지 않아요",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textMuted,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    )
                    Spacer(Modifier.height(4.dp))
                    TextButton(
                        onClick = onBack,
                        modifier = Modifier.align(Alignment.CenterHorizontally),
                    ) {
                        Text(
                            text = "지금은 무료로",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSec,
                        )
                    }

                    AnimatedVisibility(visible = state.errorMessage != null) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 8.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(colors.dangerBg)
                                .padding(12.dp),
                        ) {
                            Text(
                                text = state.errorMessage ?: "",
                                style = MaterialTheme.typography.bodySmall,
                                color = colors.danger,
                            )
                        }
                    }
                    Spacer(Modifier.height(36.dp))
                }
            }
        }
    }
}

// ── 무료 카드 ──────────────────────────────────────────────────────────────────
@Composable
private fun FreeCard(colors: TookColors) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.bgCard)
            .padding(20.dp),
    ) {
        Text(
            text = "무료",
            style = MaterialTheme.typography.labelMedium,
            color = colors.textSec,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(4.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "₩0",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold,
                color = colors.text,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "· 영구 무료",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
                modifier = Modifier.padding(bottom = 3.dp),
            )
        }
        Spacer(Modifier.height(14.dp))
        FeatureRow("한 줄 캡처 · 보관함", enabled = true, colors = colors)
        FeatureRow("\"내일 3시\", \"오후 5시\" 시간 인식", enabled = true, colors = colors)
        FeatureRow(
            text = "생활 키워드",
            enabled = true,
            badge = "하루 3회 체험",
            badgeColor = colors.accent,
            colors = colors,
        )
        FeatureRow("반복 일정, 캘린더 동기화", enabled = false, colors = colors)
    }
}

// ── Plus 카드 ──────────────────────────────────────────────────────────────────
@Composable
private fun PlusCard(
    state: PlusPaywallUiState,
    colors: TookColors,
    onSelectMonthly: () -> Unit,
    onSelectYearly: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.bgCard)
            .padding(20.dp),
    ) {
        // 헤더: Plus [베타] ········ ✦ 무제한
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Plus",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = colors.text,
            )
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(5.dp))
                    .background(Amber)
                    .padding(horizontal = 7.dp, vertical = 2.dp),
            ) {
                Text(text = "베타", style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
            }
            Spacer(Modifier.weight(1f))
            Text(
                text = "✦ 무제한",
                style = MaterialTheme.typography.labelMedium,
                color = Amber,
                fontWeight = FontWeight.SemiBold,
            )
        }

        Spacer(Modifier.height(16.dp))

        // 월간 옵션
        PlanRow(
            label = "월간",
            priceMain = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, color = colors.text)) {
                    append(state.monthlyPriceDisplay)
                }
                withStyle(SpanStyle(fontSize = 13.sp, color = colors.textMuted)) {
                    append(" / 월  ")
                }
                withStyle(SpanStyle(fontSize = 13.sp, color = colors.textMuted, textDecoration = TextDecoration.LineThrough)) {
                    append(state.monthlyOriginalPrice)
                }
            },
            subText = if (state.isBeta) "베타 한정 가격" else null,
            badge = null,
            isSelected = state.selectedPlan == PlusPlan.MONTHLY,
            colors = colors,
            onClick = onSelectMonthly,
        )

        Spacer(Modifier.height(8.dp))

        // 연간 옵션 (기본 선택, amber 강조)
        PlanRow(
            label = "연간",
            priceMain = buildAnnotatedString {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp, color = colors.text)) {
                    append(state.yearlyPriceDisplay)
                }
                withStyle(SpanStyle(fontSize = 13.sp, color = colors.textMuted)) {
                    append(" / 년 (월 ${state.monthlyPerMonthDisplay})")
                }
            },
            subText = buildAnnotatedString {
                withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough, color = colors.textMuted, fontSize = 12.sp)) {
                    append(state.yearlyOriginalPrice)
                }
                withStyle(SpanStyle(color = colors.textMuted, fontSize = 12.sp)) {
                    append(" · 2개월 무료")
                }
            },
            badge = "추천 · 17% 할인",
            isSelected = state.selectedPlan == PlusPlan.YEARLY,
            colors = colors,
            onClick = onSelectYearly,
        )

        Spacer(Modifier.height(20.dp))
        HorizontalDivider(color = colors.border)
        Spacer(Modifier.height(16.dp))

        // 기능 리스트
        FeatureRow("무료 기능 전체", enabled = true, isMuted = true, colors = colors)
        FeatureRow("\"퇴근하고\", \"점심쯤\" 무제한", enabled = true, colors = colors)
        FeatureRow("\"매주 월요일\", \"격주\" 반복 인식", enabled = true, colors = colors)
        FeatureRow("생활 패턴 7개 (퇴근, 점심, 취침...)", enabled = true, colors = colors)
        FeatureRow("Google 캘린더 양방향 동기화", enabled = true, colors = colors)

        Spacer(Modifier.height(16.dp))

        // 베타 영구가 박스
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.bgMuted)
                .padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Text(text = "✦", color = Amber, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 1.dp))
            Spacer(Modifier.width(8.dp))
            Column {
                Text(
                    text = "지금 가입하면 베타 가격을 영구히 유지해요.",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                )
                Text(
                    text = "베타 종료 후에도 인상 없이 이 가격 그대로",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSec,
                )
            }
        }
    }
}

@Composable
private fun PlanRow(
    label: String,
    priceMain: androidx.compose.ui.text.AnnotatedString,
    subText: Any?,
    badge: String?,
    isSelected: Boolean,
    colors: TookColors,
    onClick: () -> Unit,
) {
    val borderColor = if (isSelected) Amber else colors.border
    val bgColor = if (isSelected) AmberBg.copy(alpha = 0.6f) else colors.bg

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(bgColor)
            .border(1.5.dp, borderColor, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            RadioButton(
                selected = isSelected,
                onClick = onClick,
                colors = RadioButtonDefaults.colors(
                    selectedColor = Amber,
                    unselectedColor = colors.border,
                ),
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                // 라벨 + 뱃지
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSec,
                        fontWeight = FontWeight.SemiBold,
                    )
                    if (badge != null) {
                        Spacer(Modifier.width(7.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(4.dp))
                                .background(Amber)
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                        ) {
                            Text(text = badge, style = MaterialTheme.typography.labelSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                // 가격
                Text(text = priceMain)
                // 서브텍스트
                if (subText is String) {
                    Text(text = subText, style = MaterialTheme.typography.labelSmall, color = colors.textSec)
                } else if (subText is androidx.compose.ui.text.AnnotatedString) {
                    Text(text = subText, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun FeatureRow(
    text: String,
    enabled: Boolean,
    badge: String? = null,
    badgeColor: Color? = null,
    isMuted: Boolean = false,
    colors: TookColors,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = if (enabled) "✓" else "—",
            style = MaterialTheme.typography.bodySmall,
            color = if (enabled) colors.accent else colors.textMuted,
            fontWeight = if (enabled) FontWeight.Bold else FontWeight.Normal,
            modifier = Modifier.width(20.dp),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = if (!enabled || isMuted) colors.textMuted else colors.text,
        )
        if (badge != null && badgeColor != null) {
            Spacer(Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(badgeColor.copy(alpha = 0.18f))
                    .padding(horizontal = 5.dp, vertical = 2.dp),
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall,
                    color = badgeColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}
