package com.dd.took.presentation.capture

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.dd.took.presentation.buffer.components.DateTimePickerMode
import com.dd.took.presentation.buffer.components.DateTimePickerSheet
import com.dd.took.presentation.buffer.components.HintChip
import com.dd.took.presentation.buffer.components.HintItemData
import com.dd.took.presentation.capture.components.CheatSheetBottomSheet
import com.dd.took.presentation.capture.components.ConsentPromptDialog
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.RelativeDateFormatter
import com.dd.took.util.TaskTimeLabels
import com.dd.took.util.toDisplayTime
import com.dd.took.presentation.voice.VoiceCaptureActivity
import com.dd.took.util.tr
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureScreen(
    onNavigateToSchedule: () -> Unit = {},
    viewModel: CaptureViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val colors = LocalTookColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showCheatSheet by remember { mutableStateOf(false) }

    val focusManager = LocalFocusManager.current

    // 처음 들어왔을 때, 그리고 미리보기 잠금이 풀리면(✕ 또는 전송) 원문 입력창에 다시 포커스
    LaunchedEffect(uiState.isDraftLocked) {
        if (!uiState.isDraftLocked) {
            delay(100)
            runCatching { focusRequester.requestFocus() }
        }
    }

    LaunchedEffect(uiState.feedback, uiState.leadSuggestion) {
        if (uiState.feedback != null) {
            // 알림 시각 제안이 있으면 탭할 시간을 주고, 적용 후에는 확정 문구를 잠깐 보여준다
            val suggestion = uiState.leadSuggestion
            delay(
                when {
                    suggestion == null -> 1500
                    suggestion.confirmed -> 2000
                    else -> 8000
                }
            )
            viewModel.clearFeedback()
        }
    }

    LaunchedEffect(Unit) {
        viewModel.consentAcceptedEvent.collect {
            snackbarHostState.showSnackbar(
                message = tr("고마워요! 설정에서 언제든 끌 수 있어요", "Thank you! You can turn this off in Settings anytime"),
                duration = SnackbarDuration.Short,
            )
        }
    }

    // 동의 권유 다이얼로그
    if (uiState.showConsentPrompt) {
        ConsentPromptDialog(
            onAccept = viewModel::onConsentAccepted,
            onDecline = viewModel::onConsentDeclined,
        )
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp),
    ) {
        val listState = rememberLazyListState()

        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(top = 8.dp, bottom = 4.dp),
        ) {
            // 피드백 배너
            item(key = "feedback") {
                AnimatedVisibility(
                    visible = uiState.feedback != null,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    uiState.feedback?.let { feedback ->
                        FeedbackBanner(
                            feedback = feedback,
                            leadSuggestion = uiState.leadSuggestion,
                            onApplyLeadSuggestion = viewModel::applyLeadSuggestion,
                            onDeclineLeadSuggestion = viewModel::clearFeedback,
                        )
                    }
                }
            }

            // 다가오는 일정 카드
            item(key = "upcoming") {
                UpcomingCard(
                    tasks = uiState.upcomingTasks,
                    beyondCount = uiState.upcomingBeyondCount,
                    isExpanded = uiState.isUpcomingExpanded,
                    onToggle = viewModel::toggleUpcoming,
                    onTaskTap = { viewModel.showSnoozeSheet(it) },
                    onViewAll = onNavigateToSchedule,
                )
            }

            // 오늘의 기록 또는 빈 화면 힌트
            if (uiState.recentTasks.isNotEmpty()) {
                items(uiState.recentTasks, key = { it.id }) { task ->
                    RecentTaskItem(
                        task = task,
                        onTap = { viewModel.showSnoozeSheet(task.id) },
                        onReschedule = { viewModel.showRescheduleSheet(task.id) },
                        onEdit = { viewModel.startEditing(task) },
                        onDelete = { viewModel.deleteTask(task.id) },
                    )
                }
            } else {
                item(key = "empty") {
                    EmptyCaptureLog(onHintTap = viewModel::onChipClick)
                }
            }
        }

        val hintItems = remember {
            listOf(
                HintItemData(tr("예시 보기", "See examples"), isActionFlag = true),
                HintItemData(tr("\"매주 월, 수, 금 헬스\"", "\"gym every Mon, Wed, Fri\""), isActionFlag = false),
                HintItemData(tr("\"출근하면 보고서 작성\"", "\"write the report when I get to work\""), isActionFlag = false),
                HintItemData(tr("\"내일 4시 미팅\"", "\"meeting tomorrow 4pm\""), isActionFlag = false),
                HintItemData(tr("\"퇴근하고 마트\"", "\"groceries after work\""), isActionFlag = false)
            )
        }

        val draft = uiState.draft
        if (uiState.splitDrafts.isNotEmpty()) {
            // AI가 여러 할 일로 나눈 미리보기. 보내면 목록 그대로 등록된다
            SplitPreviewCard(
                drafts = uiState.splitDrafts,
                onMerge = viewModel::onMergeSplit,
                modifier = Modifier.padding(top = 8.dp),
            )
        } else if (draft != null) {
            // 입력 미리보기: 떠 있는 동안 예시 칩 줄은 숨긴다
            CapturePreviewCard(
                draft = draft,
                isLocked = uiState.isDraftLocked,
                onDateClick = { index ->
                    focusManager.clearFocus()
                    viewModel.onDraftDateClick(index)
                },
                onTimeClick = {
                    focusManager.clearFocus()
                    viewModel.onDraftTimeClick()
                },
                onAddTimeClick = {
                    focusManager.clearFocus()
                    viewModel.onDraftAddTimeClick()
                },
                onTitleFocused = viewModel::onDraftTitleFocused,
                onTitleChange = viewModel::onDraftTitleChange,
                onDiscard = viewModel::discardDraftEdits,
                onSubmit = viewModel::onSubmit,
                modifier = Modifier.padding(top = 8.dp),
                isAiInterpreting = uiState.isAiInterpreting,
            )
        } else {
            LazyRow(
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(horizontal = 4.dp) // 좌우 여백 미세조정
            ) {
                items(hintItems) { item ->
                    HintChip(
                        item = item,
                        onClick = {
                            if (item.isActionFlag) {
                                showCheatSheet = true // 첫 번째 칩 액션: 예시 다이얼로그/바텀시트 열기
                            } else {
                                viewModel.onChipClick(item.text.trim('"')) // 나머지 칩 액션: 따옴표 제거 후 텍스트 필드에 삽입
                            }
                        }
                    )
                }
            }
        }

        Spacer(Modifier.height(12.dp))

        // 입력 바 — LazyColumn 밖, Column 하단에 고정
        // weight(1f) 레이아웃의 영향을 받지 않아 항상 40dp 높이 보장
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(40.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Surface(
                modifier = Modifier
                    .weight(1f)
                    .height(40.dp),
                shape = CircleShape,
                color = colors.bgCard,
                border = BorderStroke(1.5.dp, colors.border),
            ) {
                // 미리보기를 고치는 중에는 원문 입력창을 잠근다
                BasicTextField(
                    value = uiState.inputText,
                    onValueChange = viewModel::onInputChange,
                    enabled = !uiState.isDraftLocked,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .padding(horizontal = 16.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.merge(
                        TextStyle(color = if (uiState.isDraftLocked) colors.textMuted else colors.text),
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { viewModel.onSubmit() }),
                    singleLine = true,
                    decorationBox = { innerTextField ->
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier.weight(1f),
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                if (uiState.inputText.text.isBlank()) {
                                    Text(
                                        text = tr("지금 생각나는 것을 툭 던지세요!", "Toss in whatever is on your mind!"),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = colors.textMuted,
                                    )
                                }
                                innerTextField()
                            }
                            if (uiState.isDraftLocked) {
                                Icon(
                                    Icons.Default.Lock,
                                    contentDescription = tr("원문 잠김", "Original text locked"),
                                    tint = colors.textMuted,
                                    modifier = Modifier
                                        .padding(start = 6.dp)
                                        .size(14.dp),
                                )
                            }
                        }
                    },
                )
            }

            // 입력창이 비어 있으면 마이크(음성 입력), 글자가 있으면 보내기
            val showMic = uiState.inputText.text.isBlank() && !uiState.isDraftLocked
            val voiceContext = LocalContext.current
            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = colors.accent,
            ) {
                if (showMic) {
                    IconButton(onClick = { voiceContext.startActivity(VoiceCaptureActivity.intent(voiceContext)) }) {
                        Icon(
                            Icons.Default.Mic,
                            contentDescription = tr("음성으로 입력", "Speak"),
                            tint = colors.white,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                } else {
                    IconButton(onClick = viewModel::onSubmit) {
                        Icon(
                            Icons.AutoMirrored.Filled.Send,
                            contentDescription = tr("저장", "Save"),
                            tint = colors.white,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
    }

    // 오버레이: 스누즈 바텀시트
    uiState.snoozeSheetTaskId?.let { taskId ->
        val sheetState = rememberModalBottomSheetState()
        val snoozeTask = (uiState.recentTasks + uiState.upcomingTasks).find { it.id == taskId }
        if (snoozeTask != null) {
            SnoozeBottomSheet(
                task = snoozeTask,
                sheetState = sheetState,
                onDismiss = viewModel::dismissSnoozeSheet,
                onSnooze = { minutes -> viewModel.snoozeTask(taskId, minutes) },
                onComplete = { viewModel.completeTask(taskId, snoozeTask.nagCount) },
                onStopRecurrence = { viewModel.stopRecurrence(taskId) },
                onDeleteRecurrenceGroup = { viewModel.deleteRecurrenceGroup(taskId) },
            )
        }
    }

    // 오버레이: 시간 재설정 바텀시트
    uiState.rescheduleSheetTaskId?.let { taskId ->
        val rescheduleTask = (uiState.recentTasks + uiState.upcomingTasks).find { it.id == taskId }
        DateTimePickerSheet(
            initialMillis = rescheduleTask?.scheduledAt,
            onDismiss = viewModel::dismissRescheduleSheet,
            onConfirm = { ms -> viewModel.rescheduleTask(taskId, ms) },
        )
    }

    // 오버레이: 미리보기 날짜·시간 시트
    val sheetDraft = uiState.draft
    when (val sheet = uiState.draftSheet) {
        is DraftSheet.Date -> sheetDraft?.occurrences?.getOrNull(sheet.index)?.let { occ ->
            DateTimePickerSheet(
                initialMillis = occ.scheduledAt,
                mode = DateTimePickerMode.DATE_ONLY,
                // 반복 일정은 오늘 이전 날짜로 옮길 수 없다
                minDateMillis = if (occ.recurrenceRule != null) System.currentTimeMillis() else null,
                onDismiss = viewModel::dismissDraftSheet,
                onConfirm = { ms -> viewModel.onDraftDateSelected(sheet.index, ms) },
            )
        }
        DraftSheet.Time -> sheetDraft?.occurrences?.firstOrNull()?.let { occ ->
            DateTimePickerSheet(
                initialMillis = occ.scheduledAt,
                mode = DateTimePickerMode.TIME_ONLY,
                onDismiss = viewModel::dismissDraftSheet,
                onConfirm = viewModel::onDraftTimeSelected,
            )
        }
        DraftSheet.DateTime -> DateTimePickerSheet(
            onDismiss = viewModel::dismissDraftSheet,
            onConfirm = viewModel::onDraftDateTimeSelected,
        )
        null -> Unit
    }

    // 오버레이: 편집 다이얼로그
    if (uiState.editingTask != null) {
        AlertDialog(
            onDismissRequest = viewModel::cancelEdit,
            title = { Text(tr("내용 수정", "Edit text")) },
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
                    Text(tr("저장", "Save"))
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::cancelEdit) {
                    Text(tr("취소", "Cancel"))
                }
            },
        )
    }

    // 오버레이: 치트시트
    if (showCheatSheet) {
        CheatSheetBottomSheet(
            onDismiss = { showCheatSheet = false },
            onPickExample = { text ->
                viewModel.onChipClick(text)
                showCheatSheet = false
            },
        )
    }

    SnackbarHost(
        hostState = snackbarHostState,
        modifier = Modifier.align(Alignment.BottomCenter),
    )
    } // Box
}

@Composable
private fun FeedbackBanner(
    feedback: CaptureFeedback,
    leadSuggestion: LeadSuggestionUi? = null,
    onApplyLeadSuggestion: () -> Unit = {},
    onDeclineLeadSuggestion: () -> Unit = {},
) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = when (feedback) {
                is CaptureFeedback.Scheduled -> MaterialTheme.colorScheme.secondaryContainer
                is CaptureFeedback.CompletedScheduled -> MaterialTheme.colorScheme.tertiaryContainer
                is CaptureFeedback.Buffered -> MaterialTheme.colorScheme.tertiaryContainer
                is CaptureFeedback.ScheduledRecurring -> MaterialTheme.colorScheme.secondaryContainer
                is CaptureFeedback.ScheduledWithPremiumHint -> MaterialTheme.colorScheme.secondaryContainer
                is CaptureFeedback.MultiScheduled -> MaterialTheme.colorScheme.secondaryContainer
                is CaptureFeedback.BufferedWithCalendarHint -> MaterialTheme.colorScheme.tertiaryContainer
                is CaptureFeedback.BufferedWithPremiumCalendarHint -> MaterialTheme.colorScheme.tertiaryContainer
                is CaptureFeedback.Batch -> MaterialTheme.colorScheme.secondaryContainer
            }
        ),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Text(
            text = when (feedback) {
                is CaptureFeedback.Scheduled ->
                    "✅ ${feedback.title} — ${TaskTimeLabels.relativeRange(feedback.scheduledAt, feedback.durationMinutes)}"
                is CaptureFeedback.CompletedScheduled ->
                    "✅ ${feedback.title} — ${RelativeDateFormatter.formatWithSuffix(feedback.scheduledAt, tr("완료 처리됨", "marked done"))}"
                is CaptureFeedback.Buffered ->
                    tr("📋 ${feedback.title} — 나중에로 옮겼어요", "📋 ${feedback.title} · moved to Later")
                is CaptureFeedback.ScheduledRecurring ->
                    tr(
                        "🔁 ${feedback.title} · ${feedback.recurrenceDescription} · 첫 일정 ${TaskTimeLabels.relativeRange(feedback.scheduledAt, feedback.durationMinutes)}",
                        "🔁 ${feedback.title} · ${feedback.recurrenceDescription} · first one ${TaskTimeLabels.relativeRange(feedback.scheduledAt, feedback.durationMinutes)}",
                    )
                is CaptureFeedback.ScheduledWithPremiumHint ->
                    "✅ ${feedback.title} — ${TaskTimeLabels.relativeRange(feedback.scheduledAt, feedback.durationMinutes)}\n${feedback.hintMessage}"
                is CaptureFeedback.MultiScheduled ->
                    if (feedback.distinctItems.isNotEmpty()) {
                        // 한 문장에서 나뉜 서로 다른 일정들
                        tr("✅ 일정 ${feedback.count}개 등록했어요\n", "✅ Added ${feedback.count} tasks\n") + feedback.distinctItems.joinToString(" · ") { (title, at) ->
                            "$title ${RelativeDateFormatter.format(at)}"
                        }
                    } else {
                        tr(
                            "🔁 ${feedback.recurrenceDescription ?: "여러 요일"} 일정 ${feedback.count}개 등록했어요",
                            "🔁 Added ${feedback.count} tasks · ${feedback.recurrenceDescription ?: "several days"}",
                        )
                    }
                is CaptureFeedback.BufferedWithCalendarHint ->
                    tr("📋 ${feedback.title} — 나중에로 옮겼어요\n${feedback.hint}", "📋 ${feedback.title} · moved to Later\n${feedback.hint}")
                is CaptureFeedback.BufferedWithPremiumCalendarHint ->
                    tr(
                        "📋 ${feedback.title} — 나중에로 옮겼어요\n프리미엄이면 캘린더에서 일정을 찾아 자동 등록해줘요",
                        "📋 ${feedback.title} · moved to Later\nWith Premium, Took finds it in your calendar and adds it automatically",
                    )
                is CaptureFeedback.Batch -> {
                    val summary = when {
                        feedback.laterCount == 0 ->
                            tr("✅ 일정 ${feedback.scheduledCount}개 등록했어요", "✅ Added ${feedback.scheduledCount} tasks")
                        feedback.scheduledCount == 0 ->
                            tr("📋 나중에 ${feedback.laterCount}개 등록했어요", "📋 Added ${feedback.laterCount} to Later")
                        else -> tr(
                            "✅ 일정 ${feedback.scheduledCount}개 · 📋 나중에 ${feedback.laterCount}개 등록했어요",
                            "✅ Added ${feedback.scheduledCount} tasks · 📋 ${feedback.laterCount} to Later",
                        )
                    }
                    summary + "\n" + feedback.items.joinToString(" · ") { (title, at) ->
                        if (at != null) "$title ${RelativeDateFormatter.format(at)}" else title
                    }
                }
            },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            style = MaterialTheme.typography.bodyMedium,
        )
        if (leadSuggestion != null) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(start = 12.dp, end = 12.dp, bottom = 10.dp),
            ) {
                LeadSuggestionChip(
                    suggestion = leadSuggestion,
                    onClick = onApplyLeadSuggestion,
                )
                // 제안을 거절하면 일정 시각에 그대로 알리고 결과 카드를 닫는다
                if (!leadSuggestion.confirmed) {
                    LeadDeclineChip(onClick = onDeclineLeadSuggestion)
                }
            }
        }
    }
}

/** "1시간 전(오후 1시)에 알릴까요?" 칩. 탭하면 확정 상태("오후 1시에 알려드릴게요")로 바뀐다 */
@Composable
private fun LeadSuggestionChip(
    suggestion: LeadSuggestionUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTookColors.current
    AssistChip(
        onClick = onClick,
        enabled = !suggestion.confirmed,
        label = {
            Text(
                if (suggestion.confirmed) {
                    TaskTimeLabels.leadConfirmedLabel(suggestion.scheduledAt, suggestion.offsetMinutes)
                } else {
                    TaskTimeLabels.leadSuggestionLabel(suggestion.scheduledAt, suggestion.offsetMinutes)
                }
            )
        },
        leadingIcon = {
            Icon(
                imageVector = if (suggestion.confirmed) Icons.Default.Check else Icons.Default.NotificationsNone,
                contentDescription = null,
                modifier = Modifier.size(AssistChipDefaults.IconSize),
            )
        },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = colors.accentLight,
            labelColor = colors.accentDark,
            leadingIconContentColor = colors.accentDark,
            disabledContainerColor = colors.bgCard,
            disabledLabelColor = colors.accentDark,
            disabledLeadingIconContentColor = colors.accent,
        ),
        border = null,
        modifier = modifier,
    )
}

/** 알림 시각 제안 옆의 "아니요" 칩. 제안 칩과 같은 높이 */
@Composable
private fun LeadDeclineChip(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LocalTookColors.current
    AssistChip(
        onClick = onClick,
        label = { Text(tr("아니요", "No")) },
        colors = AssistChipDefaults.assistChipColors(
            containerColor = colors.bgCard,
            labelColor = colors.accentDark,
        ),
        border = null,
        modifier = modifier,
    )
}

@Composable
private fun RecentTaskItem(
    task: Task,
    onTap: () -> Unit = {},
    onReschedule: () -> Unit = {},
    onEdit: () -> Unit = {},
    onDelete: () -> Unit = {},
) {
    val colors = LocalTookColors.current
    val timeLabel = when (task.status) {
        TaskStatus.COMPLETED -> task.scheduledAt?.let { tr("오늘 ${it.toDisplayTime()} 완료 처리됨", "Marked done today ${it.toDisplayTime()}") }
            ?: tr("완료됨", "Done")
        else -> task.scheduledAt?.let {
            // 알림 오프셋이 있으면 "오늘 일정 14:00 · 알림 13:00", 소요 시간이 있으면 "14:00–15:00"
            if (task.leadOffsetMinutes != null) {
                tr("오늘 ${TaskTimeLabels.scheduleAndAlarm(task)}", "Today ${TaskTimeLabels.scheduleAndAlarm(task)}")
            } else {
                tr(
                    "오늘 ${TaskTimeLabels.timeRange(it, task.durationMinutes)} 등록됨",
                    "Added for today ${TaskTimeLabels.timeRange(it, task.durationMinutes)}",
                )
            }
        } ?: tr("'나중에' 탭에 있음", "In the Later tab")
    }
    val snoozeLabel = if (task.snoozeUntil != null) tr(" · 오늘 ${task.snoozeUntil.toDisplayTime()} 재알림 예정", " · reminder again today ${task.snoozeUntil.toDisplayTime()}") else ""
    val nagLabel = if (task.nagCount > 0) tr(" · ${task.nagCount}회 미룸", " · snoozed ${task.nagCount} ${if (task.nagCount == 1) "time" else "times"}") else ""
    val subtitle = buildString {
        append(timeLabel)
        append(snoozeLabel)
        append(nagLabel)
    }

    val canReschedule = task.status == TaskStatus.SCHEDULED || task.status == TaskStatus.BUFFERED
    val canDelete = task.status == TaskStatus.COMPLETED
    val canEdit = task.status != TaskStatus.DELETED && !canDelete

    Surface(
        color = colors.bgCard,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, colors.border),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(
                    enabled = task.status == TaskStatus.SCHEDULED,
                    onClick = onTap,
                )
                .padding(start = 14.dp, top = 10.dp, bottom = 10.dp, end = 8.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = when (task.status) {
                    TaskStatus.SCHEDULED -> Icons.Default.CalendarToday
                    TaskStatus.BUFFERED -> Icons.Default.Inbox
                    TaskStatus.COMPLETED -> Icons.Default.CalendarToday
                    TaskStatus.DELETED -> Icons.Default.Inbox
                },
                contentDescription = null,
                tint = if (task.status == TaskStatus.SCHEDULED) colors.accent else colors.textMuted,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(18.dp),
            )
            Spacer(Modifier.size(10.dp))
            Column(
                modifier = Modifier
                    .weight(1f),
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (task.recurrenceRule != null) {
                        Icon(
                            Icons.Default.Repeat,
                            contentDescription = null,
                            tint = colors.accent,
                            modifier = Modifier.size(14.dp),
                        )
                        Spacer(Modifier.size(4.dp))
                    }
                    Text(
                        text = task.parsedTitle,
                        style = MaterialTheme.typography.bodyLarge,
                        color = colors.text,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = if (task.snoozeUntil != null || task.nagCount > 0) colors.accent else colors.textMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(top = 2.dp),
                )
            }

            if (canReschedule || canEdit || canDelete) {
                Row {
                    if (canReschedule) {
                        IconButton(onClick = onReschedule, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Schedule,
                                contentDescription = tr("시간 설정", "Set time"),
                                modifier = Modifier.size(18.dp),
                                tint = colors.accent,
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = tr("삭제", "Delete"),
                                modifier = Modifier.size(18.dp),
                                tint = colors.danger,
                            )
                        }
                    }
                    if (canEdit) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = tr("수정", "Edit"),
                                modifier = Modifier.size(18.dp),
                                tint = colors.textMuted,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyCaptureLog(
    modifier: Modifier = Modifier,
    onHintTap: (String) -> Unit,
) {
    val colors = LocalTookColors.current
    Column(
        modifier = modifier
            .fillMaxWidth()
            .defaultMinSize(minHeight = 320.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(text = "\uD83D\uDCA1", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(8.dp))
        Text(
            text = tr("머릿속에 떠오르는 것을\n아래에 입력해 보세요", "Type whatever comes to mind\nin the box below"),
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
        )
        Spacer(Modifier.height(10.dp))
        listOf(
            tr("\"7시 다이소 그릇\"", "\"buy bowls at Daiso at 7\""),
            tr("\"퇴근하고 마트\"", "\"groceries after work\""),
            tr("\"뚜띠 간식\"", "\"treats for Tutti\""),
        ).forEach { hint ->
            Surface(
                color = colors.bgMuted,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier
                    .padding(vertical = 3.dp)
                    .clickable { onHintTap(hint.trim('"')) },
            ) {
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Normal),
                    color = colors.textMuted,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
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
