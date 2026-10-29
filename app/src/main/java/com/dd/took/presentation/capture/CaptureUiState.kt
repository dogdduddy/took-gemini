package com.dd.took.presentation.capture

import androidx.compose.ui.text.input.TextFieldValue
import com.dd.took.domain.model.Task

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
)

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
