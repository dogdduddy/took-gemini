package com.dd.took.presentation.plus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dd.took.billing.BillingConstants
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookColors
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Amber = Color(0xFFD97706)
private val Gold = Color(0xFFD4AF37)
private val GoldBg = Color(0xFF2A2000)

@Composable
fun PlusCelebrationScreen(
    onFinish: () -> Unit,
    viewModel: PlusPaywallViewModel = hiltViewModel(),
) {
    val state by viewModel.celebrationState.collectAsState()
    val colors = LocalTookColors.current

    Scaffold(containerColor = colors.bg) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // ── 상단 배너 ────────────────────────────────────────────────
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Amber)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(Color.White),
                )
                Spacer(Modifier.width(7.dp))
                Text(
                    text = "Plus 베타 · 영구가 보장됨",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White,
                    fontWeight = FontWeight.SemiBold,
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = today(),
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.8f),
                )
            }

            Spacer(Modifier.height(36.dp))

            // ── 메달 ───────────────────────────────────────────────────
            FounderMedal(colors = colors)

            Spacer(Modifier.height(28.dp))

            // ── 축하 텍스트 ────────────────────────────────────────────
            Column(
                modifier = Modifier.padding(horizontal = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "축하해요!",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.ExtraBold,
                    color = colors.text,
                    fontSize = 26.sp,
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = buildAnnotatedString {
                        append("베타 가격 ")
                        withStyle(SpanStyle(color = Amber, fontWeight = FontWeight.ExtraBold)) {
                            append("₩${"%,d".format(BillingConstants.BETA_MONTHLY_PRICE_WON)}을")
                        }
                        append("\n영구히 유지하게 됐어요")
                    },
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = colors.text,
                    textAlign = TextAlign.Center,
                    lineHeight = 34.sp,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Took Plus 베타 사용자로 등록됐어요.\n이 가격은 구독을 유지하는 한 그대로예요.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSec,
                    textAlign = TextAlign.Center,
                    lineHeight = 22.sp,
                )

                Spacer(Modifier.height(28.dp))

                // ── 구독 정보 카드 ─────────────────────────────────────
                SubscriptionInfoCard(state = state, colors = colors)

                Spacer(Modifier.height(16.dp))

                // ── 가격 비교 (참고) ───────────────────────────────────
                PriceComparisonCard(colors = colors)

                Spacer(Modifier.height(28.dp))

                Button(
                    onClick = onFinish,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(56.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    shape = RoundedCornerShape(14.dp),
                ) {
                    Text(
                        text = "Took 시작하기",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 17.sp,
                    )
                }
                Spacer(Modifier.height(36.dp))
            }
        }
    }
}

@Composable
private fun FounderMedal(colors: TookColors) {
    Box(
        modifier = Modifier
            .size(108.dp)
            .clip(CircleShape)
            .background(GoldBg)
            .border(2.5.dp, Gold, CircleShape),
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "✦",
                fontSize = 32.sp,
                color = Gold,
                fontWeight = FontWeight.Bold,
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = "BETA",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Gold,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
            )
            Text(
                text = "FOUNDER",
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.ExtraBold,
                color = Gold,
                fontSize = 9.sp,
                letterSpacing = 2.sp,
            )
        }
    }
}

@Composable
private fun SubscriptionInfoCard(
    state: PlusCelebrationUiState,
    colors: TookColors,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.bgCard)
            .padding(horizontal = 20.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        InfoRow(
            icon = "📅",
            label = "결제 주기",
            value = if (state.billingCycleLabel.isNotBlank()) {
                "${state.billingCycleLabel} · 매월 ${billingDay()}"
            } else {
                "월간 · 매월 ${billingDay()}"
            },
            valueColor = colors.text,
            colors = colors,
        )
        HorizontalDivider(color = colors.border)
        InfoRow(
            icon = "₩",
            label = "유지되는 가격",
            value = "₩${"%,d".format(BillingConstants.BETA_MONTHLY_PRICE_WON)} / 월",
            valueColor = Amber,
            colors = colors,
        )
        HorizontalDivider(color = colors.border)
        InfoRow(
            icon = "○",
            label = "7일 무료 체험 종료 후",
            value = if (state.subscriptionState.nextBillingMillis > 0L) {
                dateFormat(state.subscriptionState.nextBillingMillis)
            } else {
                "Play 스토어에서 확인"
            },
            valueColor = colors.textSec,
            colors = colors,
        )
    }
}

@Composable
private fun PriceComparisonCard(colors: TookColors) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(colors.bgCard)
            .padding(horizontal = 20.dp, vertical = 16.dp),
    ) {
        Text(
            text = "참고",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            fontWeight = FontWeight.SemiBold,
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "내 유지 가격", style = MaterialTheme.typography.bodySmall, color = colors.textSec)
            Text(
                text = "₩${"%,d".format(BillingConstants.BETA_MONTHLY_PRICE_WON)} / 월",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.Bold,
                color = Amber,
            )
        }
        Spacer(Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text = "베타 종료 후 신규 가입자", style = MaterialTheme.typography.bodySmall, color = colors.textMuted)
            Text(
                text = buildAnnotatedString {
                    withStyle(SpanStyle(textDecoration = TextDecoration.LineThrough)) {
                        append("₩${"%,d".format(BillingConstants.REGULAR_MONTHLY_PRICE_WON)} / 월")
                    }
                },
                style = MaterialTheme.typography.bodySmall,
                color = colors.textMuted,
            )
        }
        Spacer(Modifier.height(12.dp))
        Text(
            text = "구독 취소 후 재가입할 때도 조건은 '자주 묻는 질문'에서 확인이 가능해요.",
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            lineHeight = 18.sp,
        )
    }
}

@Composable
private fun InfoRow(
    icon: String,
    label: String,
    value: String,
    valueColor: Color,
    colors: TookColors,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(32.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(colors.bgMuted),
            contentAlignment = Alignment.Center,
        ) {
            Text(text = icon, fontSize = 14.sp)
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(text = label, style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
            Text(
                text = value,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = valueColor,
            )
        }
    }
}

private fun today(): String = SimpleDateFormat("yyyy.MM.dd 가입", Locale.KOREA).format(Date())
private fun billingDay(): String = SimpleDateFormat("d일", Locale.KOREA).format(Date())
private fun dateFormat(millis: Long): String = SimpleDateFormat("yyyy.MM.dd", Locale.KOREA).format(Date(millis))
