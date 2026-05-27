package com.dd.took.presentation.plus

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.sp
import com.dd.took.presentation.common.theme.LocalTookColors

private val AmberPromo = Color(0xFFD97706)
private val AmberBgPromo = Color(0xFF2D1F00)

/**
 * 무료 사용자에게 Plus 기능을 소개하는 인라인 프로모 카드.
 * 체험 카드(TrialExpiryCard)가 표시 중이면 숨겨야 한다 (CaptureScreen에서 제어).
 */
@Composable
fun PlusPromoCard(
    onDismiss: () -> Unit,
    onNavigateToPaywall: () -> Unit,
) {
    val colors = LocalTookColors.current

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(colors.bgCard)
            .border(1.dp, colors.border, RoundedCornerShape(14.dp))
            .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        // Amber 강조 아이콘
        Text(
            text = "✦",
            color = AmberPromo,
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(top = 2.dp),
        )
        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Took Plus가 30초 도와드릴까요?",
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                color = colors.text,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = "퇴근하고, 점심에 같은 표현을 자동으로 시간으로 바꿔드려요",
                style = MaterialTheme.typography.bodySmall,
                color = colors.textSec,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(6.dp))
            TextButton(
                onClick = onNavigateToPaywall,
                contentPadding = PaddingValues(0.dp),
            ) {
                Text(
                    text = "둘러보기 →",
                    style = MaterialTheme.typography.labelMedium,
                    color = AmberPromo,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }

        // 닫기 버튼
        IconButton(
            onClick = onDismiss,
            modifier = Modifier.size(28.dp),
        ) {
            Text(
                text = "×",
                style = MaterialTheme.typography.bodyLarge,
                color = colors.textMuted,
                fontWeight = FontWeight.Light,
            )
        }
    }
}
