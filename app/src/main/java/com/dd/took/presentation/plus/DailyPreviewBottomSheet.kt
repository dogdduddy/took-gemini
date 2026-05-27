package com.dd.took.presentation.plus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dd.took.presentation.common.theme.LocalTookColors

private val AmberColor = Color(0xFFD97706)
private val AmberBgColor = Color(0xFFFEF3C7)
private val AmberDarkColor = Color(0xFF92400E)

/**
 * 무료 사용자가 생활 키워드 입력 시 표시되는 바텀시트.
 * [exceeded]가 false일 때: 미리보기 제안 (일일 3회 이하)
 * [exceeded]가 true일 때: 잠금 상태 (일일 3회 초과)
 */
@Composable
fun DailyPreviewBottomSheet(
    rawInput: String,
    todayCount: Int,
    maxCount: Int = 3,
    exceeded: Boolean,
    onTryOnce: () -> Unit,
    onSaveToBuffer: () -> Unit,
    onNavigateToPaywall: () -> Unit,
) {
    val colors = LocalTookColors.current
    val remaining = (maxCount - todayCount).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(colors.bg)
            .padding(20.dp),
    ) {
        // 핸들바
        Box(
            modifier = Modifier
                .width(40.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.border)
                .align(Alignment.CenterHorizontally),
        )
        Spacer(modifier = Modifier.height(16.dp))

        if (!exceeded) {
            // 미리보기 모드
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = "한 번 써보고 결정해요",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                )
                Spacer(modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.bgMuted)
                        .padding(horizontal = 8.dp, vertical = 3.dp),
                ) {
                    Text(
                        text = "오늘 남은 체험 $remaining/$maxCount 회",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSec,
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 입력 미리보기
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bgMuted)
                    .padding(12.dp),
            ) {
                Text(
                    text = rawInput.ifBlank { "입력한 내용" },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.text,
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onTryOnce,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(text = "한 번 써보기", fontWeight = FontWeight.Bold, color = Color.White)
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onSaveToBuffer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = "나중에로 옮길게요", color = colors.textSec)
            }
        } else {
            // 초과 모드
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(AmberBgColor)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "오늘 체험을 다 썼어요",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberDarkColor,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "오늘 체험 횟수를 모두 사용했어요.\n7일 무료 체험으로 제한 없이 써볼 수 있어요.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.text,
            )

            Spacer(modifier = Modifier.height(16.dp))

            Button(
                onClick = onNavigateToPaywall,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                colors = ButtonDefaults.buttonColors(containerColor = AmberColor),
                shape = RoundedCornerShape(12.dp),
            ) {
                Text(text = "7일 무료 체험 시작하기", fontWeight = FontWeight.Bold, color = Color.White)
            }

            Spacer(modifier = Modifier.height(8.dp))

            TextButton(
                onClick = onSaveToBuffer,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(text = "나중에로 옮길게요", color = colors.textSec)
            }
        }

        Spacer(modifier = Modifier.height(4.dp))
        HorizontalDivider(color = colors.border)
        Spacer(modifier = Modifier.height(4.dp))

        TextButton(
            onClick = onNavigateToPaywall,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(
                text = "Plus 자세히 보기 →",
                style = MaterialTheme.typography.labelMedium,
                color = colors.accent,
            )
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
