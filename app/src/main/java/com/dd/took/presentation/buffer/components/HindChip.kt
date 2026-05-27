package com.dd.took.presentation.buffer.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dd.took.presentation.common.theme.LocalTookColors

data class HintItemData(
    val text: String,
    val isActionFlag: Boolean = false
)

@Composable
fun HintChip(
    item: HintItemData,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val colors = LocalTookColors.current

    // 상태와 flag에 따른 동적 색상 정의
    val containerColor = if (item.isActionFlag) {
        if (isPressed) colors.accent else colors.accent.copy(alpha = 0.1f)
    } else {
        colors.bgCard
    }

    val borderColor = if (item.isActionFlag) {
        colors.accent
    } else {
        if (isPressed) colors.accent else colors.border
    }

    val contentColor = if (item.isActionFlag) {
        if (isPressed) colors.white else colors.accent
    } else {
        colors.text
    }

    Surface(
        shape = CircleShape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.clickable(
            interactionSource = interactionSource,
            indication = null, // 눌림 색상 변화가 뚜렷하므로 안드로이드 기본 리플 이펙트 제거
            onClick = onClick
        )
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            // Action 칩일 경우에만 아이콘 표시
            if (item.isActionFlag) {
                val iconBgColor = if (isPressed) colors.white else colors.accent
                val iconTextColor = if (isPressed) colors.accent else colors.white

                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .background(color = iconBgColor, shape = CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "?",
                        color = iconTextColor,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp
                        )
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
            }
            Text(
                text = item.text,
                color = contentColor,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}