package com.dd.took.presentation.capture

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Send
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.dd.took.presentation.buffer.components.DateTimePickerSheet
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.RelativeDateFormatter
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureScreen(
    viewModel: CaptureViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(Unit) {
        delay(100)
        runCatching { focusRequester.requestFocus() }
    }

    LaunchedEffect(uiState.feedback) {
        if (uiState.feedback != null) {
            delay(1500)
            viewModel.clearFeedback()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 16.dp),
    ) {
        AnimatedVisibility(
            visible = uiState.feedback != null,
            enter = fadeIn(),
            exit = fadeOut(),
        ) {
            uiState.feedback?.let { feedback ->
                FeedbackBanner(feedback)
                Spacer(Modifier.height(8.dp))
            }
        }

        Spacer(Modifier.height(16.dp))

        UpcomingCard(
            tasks = uiState.upcomingTasks,
            beyondCount = uiState.upcomingBeyondCount,
            isExpanded = uiState.isUpcomingExpanded,
            onToggle = viewModel::toggleUpcoming,
            onTaskTap = { viewModel.showSnoozeSheet(it) },
        )

        if (uiState.upcomingTasks.isNotEmpty() || uiState.upcomingBeyondCount > 0) {
            Spacer(Modifier.height(12.dp))
        }

        if (uiState.recentTasks.isNotEmpty()) {
            Text(
                text = "오늘의 캡처",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.height(8.dp))

            val listState = rememberLazyListState()
            LazyColumn(
                state = listState,
                reverseLayout = true,
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(uiState.recentTasks, key = { it.id }) { task ->
                    RecentTaskItem(
                        task = task,
                        onTap = { viewModel.showSnoozeSheet(task.id) },
                        onReschedule = { viewModel.showRescheduleSheet(task.id) },
                        onEdit = { viewModel.startEditing(task) },
                    )
                }
            }
        } else {
            Spacer(Modifier.weight(1f))
        }

        // 스누즈 바텀시트
        uiState.snoozeSheetTaskId?.let { taskId ->
            val sheetState = rememberModalBottomSheetState()
            val snoozeTask = (uiState.recentTasks + uiState.upcomingTasks).find { it.id == taskId }
            if (snoozeTask != null) {
                SnoozeBottomSheet(
                    task = snoozeTask,
                    sheetState = sheetState,
                    onDismiss = viewModel::dismissSnoozeSheet,
                    onSnooze = { minutes -> viewModel.snoozeTask(taskId, minutes) },
                    onComplete = { viewModel.completeTask(taskId) },
                    onStopRecurrence = { viewModel.stopRecurrence(taskId) },
                    onDeleteRecurrenceGroup = { viewModel.deleteRecurrenceGroup(taskId) },
                )
            }
        }

        // 시간 재설정 바텀시트
        uiState.rescheduleSheetTaskId?.let { taskId ->
            DateTimePickerSheet(
                onDismiss = viewModel::dismissRescheduleSheet,
                onConfirm = { ms -> viewModel.rescheduleTask(taskId, ms) },
            )
        }

        // 편집 다이얼로그
        if (uiState.editingTask != null) {
            AlertDialog(
                onDismissRequest = viewModel::cancelEdit,
                title = { Text("내용 수정") },
                text = {
                    OutlinedTextField(
                        value = uiState.editingText,
                        onValueChange = viewModel::onEditTextChange,
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = false,
                        maxLines = 4,
                    )
                },
                confirmButton = {
                    TextButton(
                        onClick = viewModel::submitEdit,
                        enabled = uiState.editingText.isNotBlank(),
                    ) {
                        Text("저장")
                    }
                },
                dismissButton = {
                    TextButton(onClick = viewModel::cancelEdit) {
                        Text("취소")
                    }
                },
            )
        }

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = uiState.inputText,
            onValueChange = viewModel::onInputChange,
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(focusRequester),
            placeholder = { Text("지금 머릿속에 있는 것을 입력하세요…") },
            trailingIcon = {
                IconButton(
                    onClick = viewModel::onSubmit,
                    enabled = uiState.inputText.isNotBlank(),
                ) {
                    Icon(Icons.Default.Send, contentDescription = "저장")
                }
            },
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { viewModel.onSubmit() }),
            singleLine = true,
            shape = MaterialTheme.shapes.large,
        )

        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun FeedbackBanner(feedback: CaptureFeedback) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = when (feedback) {
                is CaptureFeedback.Scheduled -> MaterialTheme.colorScheme.secondaryContainer
                is CaptureFeedback.Buffered -> MaterialTheme.colorScheme.tertiaryContainer
                is CaptureFeedback.ScheduledRecurring -> MaterialTheme.colorScheme.secondaryContainer
                is CaptureFeedback.ScheduledWithPremiumHint -> MaterialTheme.colorScheme.secondaryContainer
                is CaptureFeedback.BufferedWithCalendarHint -> MaterialTheme.colorScheme.tertiaryContainer
                is CaptureFeedback.BufferedWithPremiumCalendarHint -> MaterialTheme.colorScheme.tertiaryContainer
            }
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = when (feedback) {
                is CaptureFeedback.Scheduled ->
                    "✅ ${feedback.title} — ${RelativeDateFormatter.format(feedback.scheduledAt)}"
                is CaptureFeedback.Buffered ->
                    "📋 ${feedback.title} — 버퍼에 저장"
                is CaptureFeedback.ScheduledRecurring ->
                    "🔁 ${feedback.title} · ${feedback.recurrenceDescription} · 첫 알림 ${RelativeDateFormatter.format(feedback.scheduledAt)}"
                is CaptureFeedback.ScheduledWithPremiumHint ->
                    "✅ ${feedback.title} — ${RelativeDateFormatter.format(feedback.scheduledAt)}\n${feedback.hintMessage}"
                is CaptureFeedback.BufferedWithCalendarHint ->
                    "📋 ${feedback.title} — 버퍼에 저장\n${feedback.hint}"
                is CaptureFeedback.BufferedWithPremiumCalendarHint ->
                    "📋 ${feedback.title} — 버퍼에 저장\n프리미엄이면 캘린더에서 일정을 찾아 자동 등록해줘요"
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

@Composable
private fun RecentTaskItem(
    task: Task,
    onTap: () -> Unit = {},
    onReschedule: () -> Unit = {},
    onEdit: () -> Unit = {},
) {
    val prefix = when (task.status) {
        TaskStatus.SCHEDULED -> if (task.recurrenceRule != null) "🔁 " else "🗓 "
        TaskStatus.BUFFERED -> "📋 "
        TaskStatus.COMPLETED -> "✅ "
        TaskStatus.DELETED -> "🗑 "
    }
    val timeLabel = task.scheduledAt?.let { RelativeDateFormatter.format(it) } ?: ""
    val snoozeLabel = if (task.snoozeCount > 0) " (미룸 ${task.snoozeCount}회)" else ""
    val subtitle = buildString {
        if (timeLabel.isNotEmpty()) append(timeLabel)
        if (snoozeLabel.isNotEmpty()) append(snoozeLabel)
    }

    val canReschedule = task.status == TaskStatus.SCHEDULED || task.status == TaskStatus.BUFFERED
    val canEdit = task.status != TaskStatus.DELETED

    Surface(
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable(
                        enabled = task.status == TaskStatus.SCHEDULED,
                        onClick = onTap,
                    )
                    .padding(vertical = 4.dp),
            ) {
                Text(
                    text = "$prefix${task.parsedTitle}",
                    style = MaterialTheme.typography.bodyMedium,
                    maxLines = 3,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.secondary,
                    )
                }
            }

            if (canReschedule) {
                IconButton(onClick = onReschedule, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Schedule,
                        contentDescription = "시간 설정",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.primary,
                    )
                }
            }

            if (canEdit) {
                IconButton(onClick = onEdit, modifier = Modifier.size(36.dp)) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "수정",
                        modifier = Modifier.size(18.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun CaptureScreenPreview() {
    TookTheme {
        Surface {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
            ) {
                Text("캡처 화면 Preview")
            }
        }
    }
}
