package com.took.presentation.capture

import com.took.domain.model.Task

data class CaptureUiState(
    val inputText: String = "",
    val isLoading: Boolean = false,
    val recentTasks: List<Task> = emptyList(),
    val feedback: CaptureFeedback? = null,
    val snoozeSheetTaskId: Long? = null,
    val rescheduleSheetTaskId: Long? = null,
)

sealed class CaptureFeedback {
    data class Scheduled(val title: String, val scheduledAt: Long) : CaptureFeedback()
    data class Buffered(val title: String) : CaptureFeedback()
}
