package com.dd.took.presentation.capture

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.dd.took.domain.repository.TaskRepository
import com.dd.took.domain.usecase.CaptureResult
import com.dd.took.domain.usecase.CaptureTaskUseCase
import com.dd.took.domain.usecase.CompleteTaskUseCase
import com.dd.took.domain.usecase.DeleteTaskUseCase
import com.dd.took.domain.usecase.LogEventUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CaptureViewModel @Inject constructor(
    private val captureTaskUseCase: CaptureTaskUseCase,
    private val completeTaskUseCase: CompleteTaskUseCase,
    private val taskRepository: TaskRepository,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val logEventUseCase: LogEventUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(CaptureUiState())
    val uiState: StateFlow<CaptureUiState> = _uiState

    init {
        viewModelScope.launch {
            taskRepository.getRecentCaptured().collect { tasks ->
                _uiState.update { it.copy(recentTasks = tasks) }
            }
        }
        viewModelScope.launch {
            taskRepository.getUpcomingTasks().collect { tasks ->
                _uiState.update { it.copy(upcomingTasks = tasks) }
            }
        }
        viewModelScope.launch {
            taskRepository.getUpcomingCountBeyond().collect { count ->
                _uiState.update { it.copy(upcomingBeyondCount = count) }
            }
        }
        viewModelScope.launch {
            logEventUseCase { ts, sid ->
                LogEvent.ScreenViewed(timestamp = ts, sessionId = sid, screenName = "capture")
            }
        }
    }

    fun onInputChange(text: String) {
        _uiState.update { it.copy(inputText = text) }
    }

    fun onSubmit() {
        val text = _uiState.value.inputText.trim()
        if (text.isBlank()) return

        _uiState.update { it.copy(inputText = "", isLoading = true, feedback = null) }

        viewModelScope.launch {
            val result = captureTaskUseCase(text)
            _uiState.update { state ->
                state.copy(
                    isLoading = false,
                    feedback = when (result) {
                        is CaptureResult.Scheduled ->
                            CaptureFeedback.Scheduled(result.title, result.scheduledAt)
                        is CaptureResult.CompletedScheduled ->
                            CaptureFeedback.CompletedScheduled(result.title, result.scheduledAt)
                        is CaptureResult.Buffered ->
                            CaptureFeedback.Buffered(result.title)
                        is CaptureResult.ScheduledRecurring ->
                            CaptureFeedback.ScheduledRecurring(
                                result.title, result.scheduledAt, result.recurrenceDescription,
                            )
                        is CaptureResult.ScheduledWithPremiumHint ->
                            CaptureFeedback.ScheduledWithPremiumHint(
                                result.title, result.scheduledAt, result.hintMessage,
                            )
                        is CaptureResult.BufferedWithCalendarHint ->
                            CaptureFeedback.BufferedWithCalendarHint(result.title, result.hint)
                        is CaptureResult.BufferedWithPremiumCalendarHint ->
                            CaptureFeedback.BufferedWithPremiumCalendarHint(result.title)
                        is CaptureResult.Empty -> null
                    },
                )
            }
        }
    }

    fun clearFeedback() {
        _uiState.update { it.copy(feedback = null) }
    }

    fun toggleUpcoming() {
        _uiState.update { it.copy(isUpcomingExpanded = !it.isUpcomingExpanded) }
    }

    fun showSnoozeSheet(taskId: Long) {
        _uiState.update { it.copy(snoozeSheetTaskId = taskId) }
    }

    fun dismissSnoozeSheet() {
        _uiState.update { it.copy(snoozeSheetTaskId = null) }
    }

    fun snoozeTask(taskId: Long, minutes: Int) {
        dismissSnoozeSheet()
        when {
            minutes == -2 -> {
                _uiState.update { it.copy(rescheduleSheetTaskId = taskId) }
            }
            minutes == -1 -> {
                viewModelScope.launch {
                    taskRepository.moveToBuffered(taskId)
                }
            }
            minutes > 0 -> {
                viewModelScope.launch {
                    taskRepository.snoozeTask(taskId, minutes)
                }
            }
        }
    }

    fun completeTask(taskId: Long, nagCount: Int = 0) {
        dismissSnoozeSheet()
        viewModelScope.launch {
            completeTaskUseCase(taskId, nagCount)
        }
    }

    fun deleteTask(taskId: Long) {
        viewModelScope.launch {
            deleteTaskUseCase(taskId)
        }
    }

    fun showRescheduleSheet(taskId: Long) {
        _uiState.update { it.copy(rescheduleSheetTaskId = taskId) }
    }

    fun dismissRescheduleSheet() {
        _uiState.update { it.copy(rescheduleSheetTaskId = null) }
    }

    fun rescheduleTask(taskId: Long, scheduledAt: Long) {
        dismissRescheduleSheet()
        viewModelScope.launch {
            val task = (uiState.value.recentTasks + uiState.value.upcomingTasks)
                .find { it.id == taskId }
            if (task?.status == TaskStatus.BUFFERED) {
                taskRepository.updateToScheduled(taskId, scheduledAt)
            } else {
                taskRepository.reschedule(taskId, scheduledAt)
            }
        }
    }

    fun stopRecurrence(taskId: Long) {
        viewModelScope.launch {
            taskRepository.stopRecurrence(taskId)
        }
    }

    fun deleteRecurrenceGroup(taskId: Long) {
        viewModelScope.launch {
            taskRepository.deleteRecurrenceGroup(taskId)
        }
    }

    fun startEditing(task: Task) {
        _uiState.update { it.copy(editingTask = task, editingText = task.parsedTitle) }
    }

    fun onEditTextChange(text: String) {
        _uiState.update { it.copy(editingText = text) }
    }

    fun submitEdit() {
        val task = _uiState.value.editingTask ?: return
        val newTitle = _uiState.value.editingText.trim()
        if (newTitle.isBlank()) return
        _uiState.update { it.copy(editingTask = null, editingText = "") }
        viewModelScope.launch {
            taskRepository.updateTitle(task.id, newTitle)
        }
    }

    fun cancelEdit() {
        _uiState.update { it.copy(editingTask = null, editingText = "") }
    }
}
