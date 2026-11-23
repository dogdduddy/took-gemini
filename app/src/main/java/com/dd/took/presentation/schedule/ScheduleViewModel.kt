package com.dd.took.presentation.schedule

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.dd.took.domain.model.LogEvent
import com.dd.took.domain.model.Task
import com.dd.took.domain.repository.TaskRepository
import com.dd.took.domain.usecase.CompleteTaskUseCase
import com.dd.took.domain.usecase.DeleteTaskUseCase
import com.dd.took.domain.usecase.LogEventUseCase
import com.dd.took.util.RelativeDateFormatter
import com.dd.took.util.tr
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ScheduleUiState(
    val tasks: List<Task> = emptyList(),
    val sections: List<ScheduleSection> = emptyList(),
    val isLoaded: Boolean = false,
    val actionSheetTaskId: Long? = null,
    val rescheduleSheetTaskId: Long? = null,
    val pendingDelete: PendingDelete? = null,
) {
    fun findTask(taskId: Long?): Task? = taskId?.let { id -> tasks.find { it.id == id } }
}

/** 삭제 확인 대기 중인 일정. [wholeRecurrence]면 반복 그룹 전체를 지운다. */
data class PendingDelete(val taskId: Long, val wholeRecurrence: Boolean)

@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val taskRepository: TaskRepository,
    private val completeTaskUseCase: CompleteTaskUseCase,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val logEventUseCase: LogEventUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ScheduleUiState())
    val uiState: StateFlow<ScheduleUiState> = _uiState

    private val _messages = MutableSharedFlow<String>()
    val messages: SharedFlow<String> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            taskRepository.getScheduledTasks().collect { tasks ->
                _uiState.update {
                    it.copy(tasks = tasks, sections = buildScheduleSections(tasks), isLoaded = true)
                }
            }
        }
        viewModelScope.launch {
            logEventUseCase { ts, sid ->
                LogEvent.ScreenViewed(timestamp = ts, sessionId = sid, screenName = "schedule")
            }
        }
    }

    fun showActionSheet(taskId: Long) {
        _uiState.update { it.copy(actionSheetTaskId = taskId) }
    }

    fun dismissActionSheet() {
        _uiState.update { it.copy(actionSheetTaskId = null) }
    }

    fun showRescheduleSheet(taskId: Long) {
        _uiState.update { it.copy(actionSheetTaskId = null, rescheduleSheetTaskId = taskId) }
    }

    fun dismissRescheduleSheet() {
        _uiState.update { it.copy(rescheduleSheetTaskId = null) }
    }

    fun rescheduleTask(taskId: Long, scheduledAt: Long) {
        dismissRescheduleSheet()
        viewModelScope.launch {
            taskRepository.reschedule(taskId, scheduledAt)
            _messages.emit(tr("일정을 옮겼어요 · ${RelativeDateFormatter.format(scheduledAt)}", "Task moved · ${RelativeDateFormatter.format(scheduledAt)}"))
        }
    }

    fun completeTask(taskId: Long) {
        val task = _uiState.value.findTask(taskId) ?: return
        dismissActionSheet()
        viewModelScope.launch {
            completeTaskUseCase(taskId, task.nagCount)
            _messages.emit(tr("완료했어요", "Done"))
        }
    }

    fun stopRecurrence(taskId: Long) {
        dismissActionSheet()
        viewModelScope.launch {
            taskRepository.stopRecurrence(taskId)
            _messages.emit(tr("반복을 멈췄어요. 이번 일정은 그대로 남아요", "Stopped repeating. This task stays"))
        }
    }

    fun requestDelete(taskId: Long, wholeRecurrence: Boolean) {
        _uiState.update {
            it.copy(actionSheetTaskId = null, pendingDelete = PendingDelete(taskId, wholeRecurrence))
        }
    }

    fun cancelDelete() {
        _uiState.update { it.copy(pendingDelete = null) }
    }

    fun confirmDelete() {
        val pending = _uiState.value.pendingDelete ?: return
        _uiState.update { it.copy(pendingDelete = null) }
        viewModelScope.launch {
            if (pending.wholeRecurrence) {
                taskRepository.deleteRecurrenceGroup(pending.taskId)
            } else {
                deleteTaskUseCase(pending.taskId)
            }
            _messages.emit(tr("일정을 삭제했어요", "Task deleted"))
        }
    }
}
