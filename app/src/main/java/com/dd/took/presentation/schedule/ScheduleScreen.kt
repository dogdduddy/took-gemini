package com.dd.took.presentation.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.dd.took.domain.model.alarmAt
import com.dd.took.presentation.capture.AlarmTimeBadge
import com.dd.took.presentation.buffer.components.DateTimePickerSheet
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.RelativeDateFormatter
import com.dd.took.util.TaskTimeLabels
import com.dd.took.util.toDisplayTime
import com.dd.took.util.tr

/**
 * 예약된 모든 일정을 날짜별로 보여준다.
 * 홈의 '다가오는 일정' 카드는 7일 이내만 보여주므로, 그 이후 일정은 여기서 확인·변경한다.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ScheduleScreen(
    onNavigateUp: () -> Unit,
    viewModel: ScheduleViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val colors = LocalTookColors.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.messages.collect { message ->
            snackbarHostState.showSnackbar(message = message, duration = SnackbarDuration.Short)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.bg),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onNavigateUp) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = tr("뒤로가기", "Back"),
                        tint = colors.text,
                    )
                }
                Text(
                    text = tr("전체 일정", "All tasks"),
                    style = MaterialTheme.typography.titleMedium,
                    color = colors.text,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                )
                Spacer(Modifier.size(48.dp))
            }

            when {
                !uiState.isLoaded -> Unit
                uiState.sections.isEmpty() -> EmptyScheduleView(modifier = Modifier.fillMaxSize())
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    uiState.sections.forEach { section ->
                        stickyHeader(key = section.key) {
                            SectionHeader(section = section)
                        }
                        items(section.days, key = { it.key }) { day ->
                            ScheduleDayCard(
                                day = day,
                                isPast = section.isPast,
                                onTaskTap = viewModel::showActionSheet,
                                onReschedule = viewModel::showRescheduleSheet,
                            )
                        }
                    }
                }
            }
        }

        SnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter),
        )
    }

    // 오버레이: 일정 액션 바텀시트
    uiState.findTask(uiState.actionSheetTaskId)?.let { task ->
        ScheduleActionSheet(
            task = task,
            onDismiss = viewModel::dismissActionSheet,
            onReschedule = { viewModel.showRescheduleSheet(task.id) },
            onComplete = { viewModel.completeTask(task.id) },
            onDelete = { viewModel.requestDelete(task.id, wholeRecurrence = false) },
            onStopRecurrence = { viewModel.stopRecurrence(task.id) },
            onDeleteRecurrenceGroup = { viewModel.requestDelete(task.id, wholeRecurrence = true) },
        )
    }

    // 오버레이: 시간 변경 바텀시트 (현재 일정 시각에서 시작)
    uiState.findTask(uiState.rescheduleSheetTaskId)?.let { task ->
        DateTimePickerSheet(
            initialMillis = task.scheduledAt,
            onDismiss = viewModel::dismissRescheduleSheet,
            onConfirm = { ms -> viewModel.rescheduleTask(task.id, ms) },
        )
    }

    // 오버레이: 삭제 확인
    uiState.pendingDelete?.let { pending ->
        val task = uiState.findTask(pending.taskId)
        AlertDialog(
            onDismissRequest = viewModel::cancelDelete,
            title = { Text(if (pending.wholeRecurrence) tr("반복 일정을 모두 삭제할까요?", "Delete all repeats of this task?") else tr("일정을 삭제할까요?", "Delete this task?")) },
            text = {
                Text(
                    buildString {
                        task?.let { append("'${it.parsedTitle}'") }
                        if (pending.wholeRecurrence) {
                            append(tr("\n이후 반복되는 일정도 모두 사라져요.", "\nAll future repeats will be removed too."))
                        } else if (task?.calendarEventId != null) {
                            append(tr("\n연동된 구글 캘린더 일정도 함께 삭제돼요.", "\nThe linked Google Calendar event will be deleted too."))
                        }
                    }
                )
            },
            confirmButton = {
                TextButton(onClick = viewModel::confirmDelete) {
                    Text(tr("삭제", "Delete"), color = colors.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelDelete) {
                    Text(tr("취소", "Cancel"))
                }
            },
        )
    }
}

@Composable
private fun SectionHeader(section: ScheduleSection) {
    val colors = LocalTookColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.bg)
            .padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = section.title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
            color = if (section.isPast) colors.danger else colors.text,
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text = if (section.isPast) {
                tr("완료하지 않은 ${section.taskCount}개", "${section.taskCount} not done")
            } else {
                tr("${section.taskCount}개", "${section.taskCount} ${if (section.taskCount == 1) "task" else "tasks"}")
            },
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
        )
    }
}

@Composable
private fun ScheduleDayCard(
    day: ScheduleDay,
    isPast: Boolean,
    onTaskTap: (Long) -> Unit,
    onReschedule: (Long) -> Unit,
) {
    val colors = LocalTookColors.current
    Surface(
        color = colors.bgCard,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, colors.border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 6.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, top = 6.dp, bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = day.label,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = colors.text,
                    modifier = Modifier.weight(1f),
                )
                day.caption?.let { caption ->
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                    )
                }
            }
            day.tasks.forEach { task ->
                ScheduleTaskRow(
                    task = task,
                    isPast = isPast,
                    onTap = { onTaskTap(task.id) },
                    onReschedule = { onReschedule(task.id) },
                )
            }
        }
    }
}

@Composable
private fun ScheduleTaskRow(
    task: Task,
    isPast: Boolean,
    onTap: () -> Unit,
    onReschedule: () -> Unit,
) {
    val colors = LocalTookColors.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTap)
            .padding(start = 14.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = task.scheduledAt?.let { TaskTimeLabels.timeRange(it, task.durationMinutes) }.orEmpty(),
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = if (isPast) colors.danger else colors.accentDark,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.widthIn(min = 44.dp),
        )
        Spacer(Modifier.width(8.dp))
        if (task.recurrenceRule != null) {
            Icon(
                Icons.Default.Repeat,
                contentDescription = tr("반복", "Repeats"),
                tint = colors.accent,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
        }
        Text(
            text = task.parsedTitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.text,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 8.dp),
        )
        if (task.leadOffsetMinutes != null) {
            task.alarmAt()?.let { AlarmTimeBadge(it) }
        }
        IconButton(onClick = onReschedule, modifier = Modifier.size(40.dp)) {
            Icon(
                Icons.Default.Schedule,
                contentDescription = tr("시간 변경", "Change time"),
                modifier = Modifier.size(18.dp),
                tint = colors.accent,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ScheduleActionSheet(
    task: Task,
    onDismiss: () -> Unit,
    onReschedule: () -> Unit,
    onComplete: () -> Unit,
    onDelete: () -> Unit,
    onStopRecurrence: () -> Unit,
    onDeleteRecurrenceGroup: () -> Unit,
) {
    val colors = LocalTookColors.current
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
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
                overflow = TextOverflow.Ellipsis,
            )
            task.scheduledAt?.let { scheduledAt ->
                Spacer(Modifier.height(4.dp))
                // 일정 시각(+소요 시간)과, 알림 오프셋이 있으면 알림 시각을 함께 보여준다
                val scheduleText = TaskTimeLabels.relativeRange(scheduledAt, task.durationMinutes)
                val alarmAt = task.alarmAt()
                Text(
                    text = if (task.leadOffsetMinutes != null && alarmAt != null) {
                        tr("일정 $scheduleText · 알림 ${alarmAt.toDisplayTime()}", "Task $scheduleText · Reminder ${alarmAt.toDisplayTime()}")
                    } else {
                        scheduleText
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textSec,
                )
            }

            Spacer(Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedButton(
                    onClick = onReschedule,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(tr("시간 변경", "Change time"))
                }
                FilledTonalButton(
                    onClick = onComplete,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(tr("완료", "Done"))
                }
            }

            HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))

            if (task.recurrenceRule != null) {
                TextButton(onClick = onStopRecurrence, modifier = Modifier.fillMaxWidth()) {
                    Text(text = tr("이번만 하고 반복 중단", "Do this one, then stop repeating"), color = MaterialTheme.colorScheme.error)
                }
                TextButton(onClick = onDeleteRecurrenceGroup, modifier = Modifier.fillMaxWidth()) {
                    Text(text = tr("반복 일정 전체 삭제", "Delete all repeats"), color = MaterialTheme.colorScheme.error)
                }
            } else {
                TextButton(onClick = onDelete, modifier = Modifier.fillMaxWidth()) {
                    Text(text = tr("일정 삭제", "Delete task"), color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun EmptyScheduleView(modifier: Modifier = Modifier) {
    val colors = LocalTookColors.current
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "🗓️",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = 48.sp),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = tr("예정된 일정이 없어요", "No upcoming tasks"),
            style = MaterialTheme.typography.titleMedium,
            color = colors.text,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = tr("시간이 정해진 일정을 입력하면\n날짜별로 여기에 모여요", "Add tasks with a time and\nthey show up here by date"),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
            textAlign = TextAlign.Center,
        )
    }
}

@PreviewLightDark
@Composable
private fun ScheduleDayCardPreview() {
    TookTheme {
        Surface {
            ScheduleDayCard(
                day = ScheduleDay(
                    key = "day-preview",
                    label = "10월 15일 (목)",
                    caption = "D-19",
                    tasks = listOf(
                        Task(
                            id = 1,
                            rawInput = "10월 15일 3시 치과",
                            parsedTitle = "치과",
                            status = TaskStatus.SCHEDULED,
                            scheduledAt = System.currentTimeMillis(),
                        ),
                    ),
                ),
                isPast = false,
                onTaskTap = {},
                onReschedule = {},
            )
        }
    }
}
