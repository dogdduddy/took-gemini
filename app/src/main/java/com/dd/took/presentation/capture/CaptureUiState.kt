package com.dd.took.presentation.capture

import androidx.compose.ui.text.input.TextFieldValue
import com.dd.took.domain.model.Task
import com.dd.took.domain.usecase.CaptureDraft

data class CaptureUiState(
    val inputText: TextFieldValue = TextFieldValue(""),
    val isLoading: Boolean = false,
    val recentTasks: List<Task> = emptyList(),
    val feedback: CaptureFeedback? = null,
    val snoozeSheetTaskId: Long? = null,
    val rescheduleSheetTaskId: Long? = null,
    val editingTask: Task? = null,
    val editingText: String = "",
    val isUpcomingExpanded: Boolean = false,
    val upcomingTasks: List<Task> = emptyList(),
    val upcomingBeyondCount: Int = 0,
    val showConsentPrompt: Boolean = false,
    /** 파서가 제안한 알림 시각(예: 1시간 전). 칩을 탭하면 적용 */
    val leadSuggestion: LeadSuggestionUi? = null,
    /** 입력 미리보기. 입력 중 파싱 결과이거나, 잠금 상태면 사용자가 고친 값 */
    val draft: CaptureDraft? = null,
    /** 기본 파서 미리보기를 띄운 뒤 AI가 같은 문장을 다시 해석하는 중 */
    val isAiInterpreting: Boolean = false,
    /** 미리보기를 고치는 중: 원문 입력창은 잠기고 미리보기와 전송 버튼만 쓸 수 있다 */
    val isDraftLocked: Boolean = false,
    /** 미리보기에서 연 날짜·시간 선택 시트 */
    val draftSheet: DraftSheet? = null,
)

sealed interface DraftSheet {
    /** [index]번째 일정의 날짜만 바꾼다 */
    data class Date(val index: Int) : DraftSheet
    /** 모든 일정의 시각을 바꾼다 */
    data object Time : DraftSheet
    /** 시간 없는 입력에 날짜·시간을 넣는다 */
    data object DateTime : DraftSheet
}

data class LeadSuggestionUi(
    val taskIds: List<Long>,
    val offsetMinutes: Int,
    /** 칩 문구 기준이 되는 첫 일정 시각 */
    val scheduledAt: Long,
    val confirmed: Boolean = false,
)

sealed class CaptureFeedback {
    data class Scheduled(
        val title: String,
        val scheduledAt: Long,
        val durationMinutes: Int? = null,
    ) : CaptureFeedback()
    data class CompletedScheduled(val title: String, val scheduledAt: Long) : CaptureFeedback()
    data class Buffered(val title: String) : CaptureFeedback()
    data class ScheduledRecurring(
        val title: String,
        val scheduledAt: Long,
        val recurrenceDescription: String,
        val durationMinutes: Int? = null,
    ) : CaptureFeedback()
    data class ScheduledWithPremiumHint(
        val title: String,
        val scheduledAt: Long,
        val hintMessage: String,
        val durationMinutes: Int? = null,
    ) : CaptureFeedback()

    /** 다중 요일 입력으로 여러 일정이 한 번에 등록됨 */
    data class MultiScheduled(
        val title: String,
        val count: Int,
        val recurrenceDescription: String?,
        /** 앵커 분리로 제목이 서로 다른 일정들: (제목, 시각) */
        val distinctItems: List<Pair<String, Long>> = emptyList(),
    ) : CaptureFeedback()

    data class BufferedWithCalendarHint(
        val title: String,
        val hint: String,
    ) : CaptureFeedback()

    data class BufferedWithPremiumCalendarHint(
        val title: String,
    ) : CaptureFeedback()
}
