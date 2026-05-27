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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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

@Composable
fun LockedSettingModal(
    settingName: String,
    inputExample: String? = null,
    convertedExample: String? = null,
    onNavigateToPaywall: () -> Unit,
    onDismiss: () -> Unit,
) {
    val colors = LocalTookColors.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
            .background(colors.bg)
            .padding(20.dp),
    ) {
        // 잠금 아이콘 + 제목
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.bgMuted),
                contentAlignment = Alignment.Center,
            ) {
                Text(text = "🔒", style = MaterialTheme.typography.bodyLarge)
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column {
                Text(
                    text = settingName,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                )
                Text(
                    text = "Plus 전용 기능이에요",
                    style = MaterialTheme.typography.labelSmall,
                    color = colors.textSec,
                )
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // 가치 카피
        Text(
            text = when (settingName) {
                "출근 시각", "퇴근 시각" -> "\"퇴근하고\"라고 적으면 퇴근 직후 알림으로 자동 설정돼요"
                "점심 시각" -> "\"점심쯤 팀장님께 보고\"라고 적으면 점심 시간에 딱 맞게 알림이 와요"
                "기상 시각", "취침 시각" -> "\"자기 전에 약 먹기\"라고 적으면 취침 전 알림으로 바꿔드려요"
                else -> "\"$settingName\" 설정으로 생활 속 표현이 정확한 알림으로 바뀌어요"
            },
            style = MaterialTheme.typography.bodyMedium,
            color = colors.text,
        )

        // 입력 → 변환 예시
        if (inputExample != null && convertedExample != null) {
            Spacer(modifier = Modifier.height(14.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(colors.bgMuted)
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(text = "입력", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(text = "\"$inputExample\"", style = MaterialTheme.typography.bodySmall, color = colors.text, fontWeight = FontWeight.SemiBold)
                }
                Text(text = "→", color = colors.accent, fontWeight = FontWeight.Bold)
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "변환", style = MaterialTheme.typography.labelSmall, color = colors.textMuted)
                    Text(text = convertedExample, style = MaterialTheme.typography.bodySmall, color = colors.accent, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        Button(
            onClick = onNavigateToPaywall,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            colors = ButtonDefaults.buttonColors(containerColor = AmberColor),
            shape = RoundedCornerShape(12.dp),
        ) {
            Text(text = "Plus 보러가기", fontWeight = FontWeight.Bold, color = Color.White)
        }

        Spacer(modifier = Modifier.height(8.dp))

        TextButton(
            onClick = onDismiss,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Text(text = "닫기", color = colors.textSec)
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
