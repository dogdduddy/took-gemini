package com.dd.took.presentation.plus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dd.took.billing.BillingConstants
import com.dd.took.domain.model.TrialCardType
import com.dd.took.domain.model.UsageStatsResult
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookColors
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

private val Amber = Color(0xFFD97706)
private val AmberBgDark = Color(0xFF2D1F00)

@Composable
fun TrialExpiryCardHost(
    onNavigateToPaywall: () -> Unit,
    viewModel: PlusPaywallViewModel = hiltViewModel(),
) {
    val state by viewModel.trialCardState.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.loadTrialCardState()
    }

    when {
        state.showD1Card -> TrialD1Card(
            state = state,
            onDismiss = { viewModel.dismissTrialCard(TrialCardType.D1) },
            onStartBeta = onNavigateToPaywall,
            onContinueFree = { viewModel.dismissTrialCard(TrialCardType.D1) },
        )
        state.showD3Card -> TrialD3Card(
            state = state,
            onDismiss = { viewModel.dismissTrialCard(TrialCardType.D3) },
            onViewDetails = onNavigateToPaywall,
        )
    }
}

// ── C-D-3 카드 ─────────────────────────────────────────────────────────────────
@Composable
fun TrialD3Card(
    state: TrialCardUiState,
    onDismiss: () -> Unit,
    onViewDetails: () -> Unit,
) {
    val colors = LocalTookColors.current
    val count = state.usageStats.lifestyleKeywordConversions7Days

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.bgCard)
            .padding(20.dp),
    ) {
        // 헤더 칩 + X
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DotChip(label = "체험 종료 3일 전", dotColor = colors.accent, textColor = colors.textSec, bgColor = colors.bgMuted)
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.padding(0.dp),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp),
            ) {
                Text(text = "×", fontSize = 18.sp, color = colors.textMuted, fontWeight = FontWeight.Light)
            }
        }

        Spacer(Modifier.height(14.dp))

        // 메인 헤드라인
        Text(
            text = buildAnnotatedString {
                append("이번 주, Plus가\n")
                withStyle(SpanStyle(color = colors.accent, fontWeight = FontWeight.ExtraBold, fontSize = 26.sp)) {
                    append("${count}번의")
                }
                append(" 알림을 잡아냈어요")
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colors.text,
            lineHeight = 32.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "\"퇴근하고\", \"점심쯤\" 같은 입력을\n본인 시간에 맞춰 변환한 횟수에요.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSec,
            lineHeight = 18.sp,
        )

        Spacer(Modifier.height(18.dp))

        // 2×2 통계 그리드
        StatsGrid(stats = state.usageStats, colors = colors)

        // 자주 쓴 표현 박스
        if (state.usageStats.topExpression != null) {
            Spacer(Modifier.height(12.dp))
            TopExpressionBox(
                expression = state.usageStats.topExpression,
                mappedTime = state.usageStats.topExpressionMappedTime,
                colors = colors,
            )
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "지금까지의 가격 ₩${"%,d".format(BillingConstants.BETA_MONTHLY_PRICE_WON)}/월은 구독을 유지하는 한 그대로예요.",
            style = MaterialTheme.typography.bodySmall,
            color = colors.textSec,
            lineHeight = 18.sp,
        )

        Spacer(Modifier.height(18.dp))

        // "자세히 보기" — 버튼 스타일 없이 굵은 텍스트
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            TextButton(onClick = onViewDetails) {
                Text(
                    text = "자세히 보기",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.text,
                )
            }
        }
    }
}

// ── C-D-1 카드 ─────────────────────────────────────────────────────────────────
@Composable
fun TrialD1Card(
    state: TrialCardUiState,
    onDismiss: () -> Unit,
    onStartBeta: () -> Unit,
    onContinueFree: () -> Unit,
) {
    val colors = LocalTookColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.bgCard)
            .border(1.5.dp, Amber, RoundedCornerShape(16.dp))
            .padding(20.dp),
    ) {
        // 헤더 칩 + X
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            DotChip(label = "체험 종료 1일 전", dotColor = Amber, textColor = Amber, bgColor = AmberBgDark)
            Spacer(Modifier.weight(1f))
            TextButton(
                onClick = onDismiss,
                contentPadding = androidx.compose.foundation.layout.PaddingValues(4.dp),
            ) {
                Text(text = "×", fontSize = 18.sp, color = colors.textMuted, fontWeight = FontWeight.Light)
            }
        }

        Spacer(Modifier.height(14.dp))

        // 헤드라인
        Text(
            text = buildAnnotatedString {
                append("내일이면 ")
                withStyle(SpanStyle(color = Amber, fontWeight = FontWeight.ExtraBold)) {
                    append("베타 가격이")
                }
                append("\n고정되는 마지막 날이에요")
            },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = colors.text,
            lineHeight = 32.sp,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            text = "7일 동안 Plus가 잘 도와줬다면\n이 가격은 영구히 그대로예요.",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textSec,
            lineHeight = 22.sp,
        )

        Spacer(Modifier.height(18.dp))

        // 수평 막대 차트
        Text(
            text = "최근 7일 · Plus 사용량",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        HorizontalWeeklyBar(
            dailyCounts = state.usageStats.dailyUsageCounts,
            colors = colors,
        )

        Spacer(Modifier.height(16.dp))

        // 베타 영구가 박스
        BetaLockBox(colors = colors)

        Spacer(Modifier.height(20.dp))

        // 메인 CTA
        Button(
            onClick = onStartBeta,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Amber),
            shape = RoundedCornerShape(14.dp),
        ) {
            Text(
                text = "베타 가격으로 시작",
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 16.sp,
            )
        }
        Spacer(Modifier.height(4.dp))
        TextButton(
            onClick = onContinueFree,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "무료 플랜으로 계속 쓸게요",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.textSec,
            )
        }
    }
}

// ── 공통 컴포넌트 ───────────────────────────────────────────────────────────────

@Composable
private fun DotChip(
    label: String,
    dotColor: Color,
    textColor: Color,
    bgColor: Color,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bgColor)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(dotColor),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = textColor,
                fontWeight = FontWeight.SemiBold,
            )
        }
    }
}

@Composable
private fun StatsGrid(stats: UsageStatsResult, colors: TookColors) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatCell(
            value = "${stats.lifestyleKeywordConversions7Days}회",
            label = "생활 키워드\n자동 변환",
            colors = colors,
            modifier = Modifier.weight(1f),
        )
        StatCell(
            value = "${stats.recurringEventCount}개",
            label = "반복 일정\n등록",
            colors = colors,
            modifier = Modifier.weight(1f),
        )
    }
    Spacer(Modifier.height(10.dp))
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        StatCell(
            value = "${stats.calendarSyncCount}건",
            label = "캘린더\n동기화",
            colors = colors,
            modifier = Modifier.weight(1f),
        )
        StatCell(
            value = "${(stats.timeParsingAccuracy * 100).toInt()}%",
            label = "시간 인식\n정확도",
            colors = colors,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun StatCell(
    value: String,
    label: String,
    colors: TookColors,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bgMuted)
            .padding(14.dp),
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.ExtraBold,
            color = colors.accent,
            fontSize = 22.sp,
        )
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = colors.textSec,
            lineHeight = 16.sp,
        )
    }
}

@Composable
private fun TopExpressionBox(
    expression: String,
    mappedTime: String?,
    colors: TookColors,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(colors.bgAccent)
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(text = "✦", color = colors.accent, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 1.dp))
        Spacer(Modifier.width(8.dp))
        Text(
            text = buildAnnotatedString {
                append("가장 자주 쓴 표현은 ")
                withStyle(SpanStyle(color = colors.accent, fontWeight = FontWeight.Bold)) {
                    append("\"$expression\"")
                }
                if (mappedTime != null) {
                    append("예요. $mappedTime 을 자동으로 잡아드렸어요.")
                } else {
                    append("예요.")
                }
            },
            style = MaterialTheme.typography.bodySmall,
            color = colors.text,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun HorizontalWeeklyBar(
    dailyCounts: Map<Int, Int>,
    colors: TookColors,
) {
    val maxCount = (dailyCounts.values.maxOrNull() ?: 1).coerceAtLeast(1)
    val days = listOf(1, 2, 3, 4, 5, 6, 7) // MON=1 ... SUN=7

    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        days.forEach { dow ->
            val count = dailyCounts[dow] ?: 0
            val fraction = count.toFloat() / maxCount
            val label = when (dow) {
                1 -> "월"
                2 -> "화"
                3 -> "수"
                4 -> "목"
                5 -> "금"
                6 -> "토"
                else -> "일"
            }
            val isMax = count == maxCount && count > 0
            val barColor = if (isMax) Amber else colors.accent

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                // 요일 라벨
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textMuted,
                    modifier = Modifier.width(20.dp),
                )
                Spacer(Modifier.width(8.dp))
                // 막대
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(colors.bgMuted),
                ) {
                    if (count > 0) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction)
                                .height(8.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(barColor),
                        )
                    }
                }
                Spacer(Modifier.width(10.dp))
                // 횟수
                Text(
                    text = if (count > 0) "${count}회" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMax) Amber else colors.textSec,
                    fontWeight = if (isMax) FontWeight.SemiBold else FontWeight.Normal,
                    modifier = Modifier.width(28.dp),
                )
            }
        }
    }
}

@Composable
private fun BetaLockBox(colors: TookColors) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(AmberBgDark)
            .padding(14.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(text = "✦", color = Amber, style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.width(6.dp))
            Text(
                text = "베타 영구가",
                style = MaterialTheme.typography.labelMedium,
                color = Amber,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = "지금 결정하면 ₩${"%,d".format(BillingConstants.BETA_MONTHLY_PRICE_WON)}/월이 영구히 유지돼요. 베타 종료 후 신규 가입자는 ₩${"%,d".format(BillingConstants.REGULAR_MONTHLY_PRICE_WON)}으로 결제하게 돼요.",
            style = MaterialTheme.typography.bodySmall,
            color = Color(0xFFD4A000),
            lineHeight = 18.sp,
        )
    }
}
