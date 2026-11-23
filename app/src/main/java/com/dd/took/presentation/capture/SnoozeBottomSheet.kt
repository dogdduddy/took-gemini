package com.dd.took.presentation.capture

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SheetState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.dd.took.domain.model.Task
import com.dd.took.util.TaskTimeLabels
import com.dd.took.util.tr

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SnoozeBottomSheet(
    task: Task,
    sheetState: SheetState,
    onDismiss: () -> Unit,
    onSnooze: (minutes: Int) -> Unit,
    onComplete: () -> Unit,
    onStopRecurrence: () -> Unit = {},
    onDeleteRecurrenceGroup: () -> Unit = {},
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(bottom = 32.dp),
        ) {
            Text(
                text = task.parsedTitle,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 2,
            )
            // 알림 오프셋이나 소요 시간이 있으면 일정/알림 시각을 함께 표시
            if (task.leadOffsetMinutes != null || task.durationMinutes != null) {
                TaskTimeLabels.scheduleAndAlarm(task)?.let { label ->
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            if (task.snoozeCount > 0) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = tr("미루기 ${task.snoozeCount}회", "Snoozed ${task.snoozeCount} ${if (task.snoozeCount == 1) "time" else "times"}"),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            Spacer(Modifier.height(20.dp))

            when {
                task.snoozeCount >= 5 -> {
                    // 버퍼로 이동 / 유지
                    Text(
                        text = tr("몇 번이나 미뤘어요. 나중에 처리할까요?", "You have snoozed this a few times. Deal with it later?"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onSnooze(-1) }, // -1 = 버퍼로 이동 신호
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(tr("나중에로 옮기기", "Move to Later"))
                        }
                        FilledTonalButton(
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(tr("유지", "Keep"))
                        }
                    }
                }
                task.snoozeCount >= 3 -> {
                    // 시간 재설정 / 완료
                    Text(
                        text = tr("시간을 다시 정할까요?", "Pick a new time?"),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Spacer(Modifier.height(12.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onSnooze(-2) }, // -2 = 시간 재설정 신호
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(tr("시간 재설정", "Change time"))
                        }
                        FilledTonalButton(
                            onClick = onComplete,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(tr("완료", "Done"))
                        }
                    }
                }
                else -> {
                    // 30분 뒤 / 1시간 뒤 / 완료
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onSnooze(30) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(tr("30분 뒤", "In 30 min"))
                        }
                        OutlinedButton(
                            onClick = { onSnooze(60) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(tr("1시간 뒤", "In 1 hour"))
                        }
                        FilledTonalButton(
                            onClick = onComplete,
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(tr("완료", "Done"))
                        }
                    }
                }
            }

            // 반복 중단 옵션 (반복 태스크에만 표시)
            if (task.recurrenceRule != null) {
                HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                TextButton(
                    onClick = {
                        onStopRecurrence()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = tr("이번만 하고 반복 중단", "Do this one, then stop repeating"),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
                TextButton(
                    onClick = {
                        onDeleteRecurrenceGroup()
                        onDismiss()
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = tr("반복 일정 전체 삭제", "Delete all repeats"),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        }
    }
}
