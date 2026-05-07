package com.dd.took.presentation.buffer.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.toDisplayDateTime

@Composable
fun BufferTaskCard(
    task: Task,
    onSchedule: () -> Unit,
    onTomorrow: () -> Unit,
    onWeekend: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = task.parsedTitle,
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = task.createdAt.toDisplayDateTime(),
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(12.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                AssistChip(onClick = onSchedule, label = { Text("시간 선택") })
                AssistChip(onClick = onTomorrow, label = { Text("내일 10시") })
                AssistChip(onClick = onWeekend, label = { Text("주말") })
                AssistChip(
                    onClick = onDelete,
                    label = { Text("삭제", color = MaterialTheme.colorScheme.error) },
                )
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
