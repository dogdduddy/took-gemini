package com.dd.took.presentation.capture

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import com.dd.took.domain.model.ParserType
import com.dd.took.domain.usecase.CaptureDraft
import com.dd.took.domain.usecase.DraftOccurrence
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.CapturePreviewLabels
import com.dd.took.util.RecurrenceLabels
import com.dd.took.util.tr
import com.dd.tookparser.RecurrenceRule
import com.dd.tookparser.RecurrenceType
import kotlinx.datetime.DayOfWeek

/**
 * 입력창 위 미리보기: ① 날짜 ② 시간(반복이면 반복 규칙) ③ 제목.
 * 어느 하나를 건드리면 잠금 상태가 되고(원문 입력창 비활성), ✕로 수정을 버린다.
 */
@Composable
fun CapturePreviewCard(
    draft: CaptureDraft,
    isLocked: Boolean,
    onDateClick: (index: Int) -> Unit,
    onTimeClick: () -> Unit,
    onAddTimeClick: () -> Unit,
    onTitleFocused: () -> Unit,
    onTitleChange: (String) -> Unit,
    onDiscard: () -> Unit,
    onSubmit: () -> Unit,
    modifier: Modifier = Modifier,
    isAiInterpreting: Boolean = false,
    now: Long = System.currentTimeMillis(),
) {
    val colors = LocalTookColors.current
    Surface(
        color = colors.bgCard,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(if (isLocked) 1.5.dp else 1.dp, if (isLocked) colors.accent else colors.border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            // ① 날짜 (잠금 시 ✕)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(32.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (draft.hasTime) {
                        DateChipsRow(draft = draft, now = now, onDateClick = onDateClick)
                    } else {
                        NoTimeRow(onAddTimeClick = onAddTimeClick)
                    }
                }
                if (isLocked) {
                    IconButton(onClick = onDiscard, modifier = Modifier.size(32.dp)) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = tr("수정 취소", "Discard edits"),
                            tint = colors.textMuted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            // ② 시간
            if (draft.hasTime) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    PreviewChip(
                        label = CapturePreviewLabels.timeChip(
                            draft.occurrences.first().scheduledAt,
                            draft.durationMinutes,
                        ),
                        icon = Icons.Default.Schedule,
                        onClick = onTimeClick,
                    )
                    // 반복이면 시간 옆에 반복 규칙 (날짜 칩이 많아도 가려지지 않게)
                    RecurrenceLabels.describeAll(draft.recurrenceRules)?.let { recurrence ->
                        RecurrenceLabel(text = tr("$recurrence 반복", recurrence))
                    }
                    if (draft.hasPastOccurrence(now)) {
                        Text(
                            text = tr("지난 시간이라 완료로 기록돼요", "Past time, so it is saved as done"),
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accentDark,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            draft.calendarHint?.takeIf { it.isNotBlank() && !draft.hasTime }?.let { hint ->
                Text(
                    text = hint,
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.textMuted,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(end = 8.dp),
                )
            }

            // ③ 제목
            TitleField(
                title = draft.title,
                onTitleFocused = onTitleFocused,
                onTitleChange = onTitleChange,
                onSubmit = onSubmit,
            )

            // ④ 누가 해석했는지: 기기 안의 모델인지, 클라우드인지
            aiSourceLabel(draft.source, isAiInterpreting, draft.aiTrace?.escalated == true)?.let { label ->
                AiSourceRow(text = label, isWorking = isAiInterpreting)
            }
        }
    }
}

/** AI가 만든 미리보기이거나 AI가 해석 중일 때만 표시한다. 사용자가 시간을 고친 뒤에도 출처는 남긴다 */
internal fun aiSourceLabel(
    source: ParserType,
    isAiInterpreting: Boolean,
    escalated: Boolean = false,
): String? = when {
    isAiInterpreting -> tr("Gemini가 읽는 중", "Gemini is reading")
    // 기기 안의 모델이 낸 답이 검증을 통과하지 못해 클라우드 모델에 다시 물은 경우
    escalated -> "Gemini Nano → Gemini"
    source == ParserType.AI_ON_DEVICE -> tr("Gemini Nano · 기기 안에서 해석", "Gemini Nano · interpreted on device")
    source == ParserType.AI_CLOUD -> "Gemini"
    else -> null
}

/**
 * AI가 입력을 서로 다른 할 일 여러 개로 나눴을 때의 미리보기.
 * 보내면 목록 그대로 한 번에 등록된다. "하나로 등록"을 누르면 입력 전체를 일정 하나로 되돌린다.
 */
@Composable
fun SplitPreviewCard(
    drafts: List<CaptureDraft>,
    onMerge: () -> Unit,
    modifier: Modifier = Modifier,
    now: Long = System.currentTimeMillis(),
) {
    val colors = LocalTookColors.current
    Surface(
        color = colors.bgCard,
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, colors.border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = tr("할 일 ${drafts.size}개로 나눴어요", "Split into ${drafts.size} tasks"),
                    style = MaterialTheme.typography.labelMedium,
                    color = colors.accentDark,
                    modifier = Modifier.weight(1f),
                )
                TextButton(
                    onClick = onMerge,
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier.height(28.dp),
                ) {
                    Text(
                        text = tr("하나로 등록", "Keep as one"),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                    )
                }
            }
            drafts.forEach { draft ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(end = 8.dp),
                ) {
                    Text(
                        text = draft.title,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.size(8.dp))
                    Text(
                        text = splitTimeLabel(draft, now),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (draft.hasTime) colors.accentDark else colors.textMuted,
                        maxLines = 1,
                    )
                }
            }
            drafts.firstOrNull()?.let { first ->
                aiSourceLabel(first.source, isAiInterpreting = false, escalated = first.aiTrace?.escalated == true)
                    ?.let { label -> AiSourceRow(text = label, isWorking = false) }
            }
        }
    }
}

/** 나눈 할 일 한 줄의 시간 문구. 시간이 없으면 "나중에" */
internal fun splitTimeLabel(draft: CaptureDraft, now: Long): String {
    val first = draft.occurrences.firstOrNull() ?: return tr("나중에", "Later")
    val time = "${CapturePreviewLabels.dateChip(first.scheduledAt, now)} " +
        CapturePreviewLabels.timeChip(first.scheduledAt, draft.durationMinutes)
    val recurrence = RecurrenceLabels.describeAll(draft.recurrenceRules)
    return if (recurrence != null) "$recurrence · $time" else time
}

@Composable
private fun AiSourceRow(text: String, isWorking: Boolean) {
    val colors = LocalTookColors.current
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(end = 8.dp)) {
        if (isWorking) {
            // 해석 중에는 돌아가는 원으로 지금 일하고 있음을 보여 준다
            CircularProgressIndicator(
                color = colors.accent,
                strokeWidth = 1.5.dp,
                modifier = Modifier.size(12.dp),
            )
        } else {
            Icon(
                Icons.Default.AutoAwesome,
                contentDescription = null,
                tint = colors.accent,
                modifier = Modifier.size(12.dp),
            )
        }
        Spacer(Modifier.size(6.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = if (isWorking) colors.accentDark else colors.textMuted,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun DateChipsRow(
    draft: CaptureDraft,
    now: Long,
    onDateClick: (Int) -> Unit,
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
        contentPadding = PaddingValues(end = 8.dp),
    ) {
        itemsIndexed(draft.occurrences) { index, occ ->
            PreviewChip(
                label = CapturePreviewLabels.dateChip(occ.scheduledAt, now),
                icon = Icons.Default.CalendarToday,
                onClick = { onDateClick(index) },
            )
        }
    }
}

@Composable
private fun RecurrenceLabel(text: String) {
    val colors = LocalTookColors.current
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
            Icons.Default.Repeat,
            contentDescription = null,
            tint = colors.accent,
            modifier = Modifier.size(14.dp),
        )
        Spacer(Modifier.size(3.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            color = colors.accentDark,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun NoTimeRow(onAddTimeClick: () -> Unit) {
    val colors = LocalTookColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = tr("날짜 없음 · 나중에로 저장", "No date · saves to Later"),
            style = MaterialTheme.typography.labelMedium,
            color = colors.textMuted,
            maxLines = 1,
        )
        PreviewChip(
            label = tr("시간 추가", "Add time"),
            icon = Icons.Default.Add,
            onClick = onAddTimeClick,
        )
    }
}

@Composable
private fun TitleField(
    title: String,
    onTitleFocused: () -> Unit,
    onTitleChange: (String) -> Unit,
    onSubmit: () -> Unit,
) {
    val colors = LocalTookColors.current
    Column(modifier = Modifier.padding(end = 8.dp)) {
        BasicTextField(
            value = title,
            onValueChange = onTitleChange,
            modifier = Modifier
                .fillMaxWidth()
                .onFocusChanged { if (it.isFocused) onTitleFocused() },
            textStyle = MaterialTheme.typography.bodyMedium.merge(TextStyle(color = colors.text)),
            cursorBrush = SolidColor(colors.accent),
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
            keyboardActions = KeyboardActions(onSend = { onSubmit() }),
            decorationBox = { innerTextField ->
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 4.dp),
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = null,
                        tint = colors.textMuted,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.size(6.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (title.isEmpty()) {
                            Text(
                                text = tr("제목", "Title"),
                                style = MaterialTheme.typography.bodyMedium,
                                color = colors.textMuted,
                            )
                        }
                        innerTextField()
                    }
                }
            },
        )
        HorizontalDivider(color = colors.border)
    }
}

@Composable
private fun PreviewChip(
    label: String,
    icon: ImageVector,
    onClick: () -> Unit,
) {
    val colors = LocalTookColors.current
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = colors.accentLight,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = colors.accentDark,
                modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.size(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = colors.accentDark,
                maxLines = 1,
            )
        }
    }
}

@PreviewLightDark
@Composable
private fun CapturePreviewCardPreview() {
    val now = System.currentTimeMillis()
    val day = 24 * 60 * 60 * 1000L
    TookTheme {
        Column(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.padding(12.dp),
        ) {
            CapturePreviewCard(
                draft = CaptureDraft(
                    rawInput = "매주 월, 수 오후 9시 헬스장 가기",
                    title = "헬스장 가기",
                    occurrences = listOf(
                        DraftOccurrence(
                            now + day,
                            RecurrenceRule(RecurrenceType.WEEKLY, daysOfWeek = setOf(DayOfWeek.MONDAY), hour = 21, minute = 0),
                        ),
                        DraftOccurrence(
                            now + 3 * day,
                            RecurrenceRule(RecurrenceType.WEEKLY, daysOfWeek = setOf(DayOfWeek.WEDNESDAY), hour = 21, minute = 0),
                        ),
                    ),
                ),
                isLocked = true,
                onDateClick = {}, onTimeClick = {}, onAddTimeClick = {},
                onTitleFocused = {}, onTitleChange = {}, onDiscard = {}, onSubmit = {},
            )
            CapturePreviewCard(
                draft = CaptureDraft(rawInput = "뚜띠 간식", title = "뚜띠 간식", occurrences = emptyList()),
                isLocked = false,
                onDateClick = {}, onTimeClick = {}, onAddTimeClick = {},
                onTitleFocused = {}, onTitleChange = {}, onDiscard = {}, onSubmit = {},
            )
        }
    }
}
