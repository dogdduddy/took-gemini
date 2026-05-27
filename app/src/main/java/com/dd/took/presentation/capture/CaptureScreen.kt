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
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.AlertDialog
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.dd.took.presentation.buffer.components.DateTimePickerSheet
import com.dd.took.presentation.buffer.components.HintChip
import com.dd.took.presentation.buffer.components.HintItemData
import com.dd.took.presentation.capture.components.CheatSheetBottomSheet
import com.dd.took.presentation.capture.components.ConsentPromptDialog
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.presentation.plus.DailyPreviewBottomSheet
import com.dd.took.presentation.plus.PlusPaywallViewModel
import com.dd.took.presentation.plus.PlusPromoCard
import com.dd.took.presentation.plus.TrialExpiryCardHost
import com.dd.took.util.RelativeDateFormatter
import com.dd.took.util.toDisplayTime
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptureScreen(
    onNavigateToPaywall: () -> Unit = {},
    viewModel: CaptureViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusRequester = remember { FocusRequester() }
    val colors = LocalTookColors.current
    val snackbarHostState = remember { SnackbarHostState() }
    var showCheatSheet by remember { mutableStateOf(false) }

    val plusVm: PlusPaywallViewModel = hiltViewModel()
    val trialCardState by plusVm.trialCardState.collectAsState()
    val plusCardsState by plusVm.plusCardsState.collectAsState()

    LaunchedEffect(Unit) {
        plusVm.loadPromoCardState()
    }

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

    LaunchedEffect(Unit) {
        viewModel.consentAcceptedEvent.collect {
            snackbarHostState.showSnackbar(
                message = "고마워요! 설정에서 언제든 끌 수 있어요",
                duration = SnackbarDuration.Short,
            )
        }
    }

    LaunchedEffect(Unit) {
        viewModel.navigateToPaywallEvent.collect {
            onNavigateToPaywall()
        }
    }

    // 동의 권유 다이얼로그
    if (uiState.showConsentPrompt) {
        ConsentPromptDialog(
            onAccept = viewModel::onConsentAccepted,
            onDecline = viewModel::onConsentDeclined,
        )
    }

    // DailyPreview 바텀시트
    uiState.pendingPlusInput?.let { input ->
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = viewModel::onPreviewDismiss,
            sheetState = sheetState,
        ) {
            DailyPreviewBottomSheet(
                rawInput = input,
                todayCount = uiState.pendingPlusPreviewCount,
                exceeded = uiState.pendingPlusExceeded,
                onTryOnce = viewModel::onPreviewTryOnce,
                onSaveToBuffer = viewModel::onPreviewSaveToBuffer,
                onNavigateToPaywall = viewModel::onNavigateToPaywallFromPreview,
            )
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 12.dp),
    ) {
        // PromoCard: 트라이얼 카드가 표시 중이 아닐 때만 노출
        val showTrialCard = trialCardState.showD1Card || trialCardState.showD3Card
        val listState = rememberLazyListState()

        // 모든 스크롤 콘텐츠를 단일 LazyColumn으로 통합
        // → UpcomingCard가 확장돼도 LazyColumn이 스크롤로 흡수, 입력 바는 항상 고정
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
                        FeedbackBanner(feedback)
                    }
                }
            }

            // PromoCard
            if (!showTrialCard && plusCardsState.showPromoCard) {
                item(key = "promo") {
                    PlusPromoCard(
                        onDismiss = plusVm::dismissPromoCard,
                        onNavigateToPaywall = onNavigateToPaywall,
                    )
                }
            }

            // TrialExpiryCard (D-3 / D-1)
            if (showTrialCard) {
                item(key = "trial") {
                    TrialExpiryCardHost(
                        onNavigateToPaywall = onNavigateToPaywall,
                        viewModel = plusVm,
                    )
                }
            }

            // 다가오는 일정 카드 — LazyColumn 안으로 이동하여 확장 시 스크롤 가능
            item(key = "upcoming") {
                UpcomingCard(
                    tasks = uiState.upcomingTasks,
                    beyondCount = uiState.upcomingBeyondCount,
                    isExpanded = uiState.isUpcomingExpanded,
                    onToggle = viewModel::toggleUpcoming,
                    onTaskTap = { viewModel.showSnoozeSheet(it) },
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
                HintItemData("예시 보기", isActionFlag = true),
                HintItemData("\"퇴근 전에 보고서 작성\"", isActionFlag = false),
                HintItemData("\"내일 4시 미팅\"", isActionFlag = false),
                HintItemData("\"퇴근하고 마트\"", isActionFlag = false)
            )
        }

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
                BasicTextField(
                    value = uiState.inputText,
                    onValueChange = viewModel::onInputChange,
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusRequester(focusRequester)
                        .padding(horizontal = 16.dp),
                    textStyle = MaterialTheme.typography.bodyMedium.merge(
                        TextStyle(color = colors.text),
                    ),
                    cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                    keyboardActions = KeyboardActions(onSend = { viewModel.onSubmit() }),
                    singleLine = true,
                    decorationBox = { innerTextField ->
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            if (uiState.inputText.text.isBlank()) {
                                Text(
                                    text = "지금 생각나는 것을 툭 던지세요!",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = colors.textMuted,
                                )
                            }
                            innerTextField()
                        }
                    },
                )
            }

            Surface(
                modifier = Modifier.size(40.dp),
                shape = CircleShape,
                color = colors.accent.copy(alpha = if (uiState.inputText.text.isNotBlank()) 1f else 0.4f),
            ) {
                IconButton(
                    onClick = viewModel::onSubmit,
                    enabled = uiState.inputText.text.isNotBlank(),
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.Send,
                        contentDescription = "저장",
                        tint = colors.white,
                        modifier = Modifier.size(20.dp),
                    )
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
        DateTimePickerSheet(
            onDismiss = viewModel::dismissRescheduleSheet,
            onConfirm = { ms -> viewModel.rescheduleTask(taskId, ms) },
        )
    }

    // 오버레이: 편집 다이얼로그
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
private fun FeedbackBanner(feedback: CaptureFeedback) {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = when (feedback) {
                is CaptureFeedback.Scheduled -> MaterialTheme.colorScheme.secondaryContainer
                is CaptureFeedback.CompletedScheduled -> MaterialTheme.colorScheme.tertiaryContainer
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
                is CaptureFeedback.CompletedScheduled ->
                    "✅ ${feedback.title} — ${RelativeDateFormatter.formatWithSuffix(feedback.scheduledAt, "완료 처리됨")}"
                is CaptureFeedback.Buffered ->
                    "📋 ${feedback.title} — 나중에로 옮겼어요"
                is CaptureFeedback.ScheduledRecurring ->
                    "🔁 ${feedback.title} · ${feedback.recurrenceDescription} · 첫 알림 ${RelativeDateFormatter.format(feedback.scheduledAt)}"
                is CaptureFeedback.ScheduledWithPremiumHint ->
                    "✅ ${feedback.title} — ${RelativeDateFormatter.format(feedback.scheduledAt)}\n${feedback.hintMessage}"
                is CaptureFeedback.BufferedWithCalendarHint ->
                    "📋 ${feedback.title} — 나중에로 옮겼어요\n${feedback.hint}"
                is CaptureFeedback.BufferedWithPremiumCalendarHint ->
                    "📋 ${feedback.title} — 나중에로 옮겼어요\n프리미엄이면 캘린더에서 일정을 찾아 자동 등록해줘요"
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
    onDelete: () -> Unit = {},
) {
    val colors = LocalTookColors.current
    val timeLabel = when (task.status) {
        TaskStatus.COMPLETED -> task.scheduledAt?.let { "오늘 ${it.toDisplayTime()} 완료 처리됨" }
            ?: "완료됨"
        else -> task.scheduledAt?.let { "오늘 ${it.toDisplayTime()} 등록됨" }
            ?: "'나중에' 탭에 있음"
    }
    val snoozeLabel = if (task.snoozeUntil != null) " · 오늘 ${task.snoozeUntil.toDisplayTime()} 재알림 예정" else ""
    val nagLabel = if (task.nagCount > 0) " · ${task.nagCount}회 미룸" else ""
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
                                contentDescription = "시간 설정",
                                modifier = Modifier.size(18.dp),
                                tint = colors.accent,
                            )
                        }
                    }
                    if (canDelete) {
                        IconButton(onClick = onDelete, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.DeleteOutline,
                                contentDescription = "삭제",
                                modifier = Modifier.size(18.dp),
                                tint = colors.danger,
                            )
                        }
                    }
                    if (canEdit) {
                        IconButton(onClick = onEdit, modifier = Modifier.size(32.dp)) {
                            Icon(
                                Icons.Default.Edit,
                                contentDescription = "수정",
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
            text = "머릿속에 떠오르는 것을\n아래에 입력해 보세요",
            style = MaterialTheme.typography.bodyMedium,
            color = colors.textMuted,
        )
        Spacer(Modifier.height(10.dp))
        listOf("\"7시 다이소 그릇\"", "\"퇴근하고 마트\"", "\"뚜띠 간식\"").forEach { hint ->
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
