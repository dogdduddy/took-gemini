package com.dd.took.presentation.buffer.components

import com.dd.took.util.RelativeDateFormatter
import com.dd.took.domain.later.LaterSuggestion
import androidx.compose.ui.Alignment
import androidx.compose.material3.TextButton
import androidx.compose.material3.Surface
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccessTime
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.toDisplayDateTime
import com.dd.took.util.tr

/** AI가 준비해 둔 시간 제안: 언제, 왜, 그리고 적용할지 말지 */
@Composable
private fun LaterSuggestionBox(
    suggestion: LaterSuggestion,
    onApply: () -> Unit,
    onDecline: () -> Unit,
) {
    val colors = LocalTookColors.current
    Surface(
        color = colors.accentLight,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.AutoAwesome,
                    contentDescription = null,
                    tint = colors.accent,
                    modifier = Modifier.size(14.dp),
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    text = tr(
                        "${RelativeDateFormatter.format(suggestion.scheduledAt)}에 할까요?",
                        "How about ${RelativeDateFormatter.format(suggestion.scheduledAt)}?",
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.accentDark,
                )
            }
            if (suggestion.reason.isNotBlank()) {
                Text(
                    text = suggestion.reason,
                    style = MaterialTheme.typography.bodySmall,
                    color = colors.textSec,
                    modifier = Modifier.padding(top = 2.dp, end = 8.dp),
                )
            }
            Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                TextButton(onClick = onDecline) {
                    Text(tr("괜찮아요", "No thanks"), color = colors.textMuted)
                }
                TextButton(onClick = onApply) {
                    Text(tr("이때로 등록", "Schedule it"), color = colors.accentDark)
                }
            }
        }
    }
}

@Composable
fun BufferTaskCard(
    task: Task,
    onSchedule: () -> Unit,
    onTomorrow: () -> Unit,
    onWeekend: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
    suggestion: LaterSuggestion? = null,
    onApplySuggestion: () -> Unit = {},
    onDeclineSuggestion: () -> Unit = {},
) {
    val colors = LocalTookColors.current

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = colors.bgCard),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, colors.border),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = task.parsedTitle,
                style = MaterialTheme.typography.bodyLarge,
                color = colors.text,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = tr("${task.createdAt.toDisplayDateTime()} 캡처", "Captured ${task.createdAt.toDisplayDateTime()}"),
                style = MaterialTheme.typography.labelMedium,
                color = colors.textMuted,
            )
            if (suggestion != null) {
                Spacer(Modifier.height(10.dp))
                LaterSuggestionBox(
                    suggestion = suggestion,
                    onApply = onApplySuggestion,
                    onDecline = onDeclineSuggestion,
                )
            }
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                AssistChip(
                    onClick = onSchedule,
                    label = { Text(tr("시간 선택", "Pick time")) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.AccessTime,
                            contentDescription = null,
                        )
                    },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = colors.bgMuted,
                        labelColor = colors.textSec,
                        leadingIconContentColor = colors.textSec,
                    ),
                    border = null,
                )
                AssistChip(
                    onClick = onTomorrow,
                    label = { Text(tr("내일 10시", "Tomorrow 10am")) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = colors.accentLight,
                        labelColor = colors.accentDark,
                    ),
                    border = null,
                )
                AssistChip(
                    onClick = onWeekend,
                    label = { Text(tr("주말", "Weekend")) },
                    colors = AssistChipDefaults.assistChipColors(
                        containerColor = colors.accentLight,
                        labelColor = colors.accentDark,
                    ),
                    border = null,
                )
                Spacer(Modifier.weight(1f))
                IconButton(onClick = onDelete) {
                    Icon(
                        Icons.Default.DeleteOutline,
                        contentDescription = tr("삭제", "Delete"),
                        tint = colors.danger,
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun BufferTaskCardPreview() {
    TookTheme {
        BufferTaskCard(
            task = Task(
                id = 1,
                rawInput = "뚜띠 간식",
                parsedTitle = "뚜띠 간식",
                status = TaskStatus.BUFFERED,
                createdAt = System.currentTimeMillis(),
            ),
            onSchedule = {},
            onTomorrow = {},
            onWeekend = {},
            onDelete = {},
        )
    }
}
