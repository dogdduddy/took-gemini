package com.took.presentation.buffer

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.took.data.remote.calendar.CalendarApiClient
import com.took.domain.model.LogEvent
import com.took.domain.model.Task
import com.took.domain.usecase.DeleteTaskUseCase
import com.took.domain.usecase.GetBufferedTasksUseCase
import com.took.domain.usecase.LogEventUseCase
import com.took.domain.usecase.ScheduleTaskUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.Calendar
import javax.inject.Inject

data class BufferUiState(
    val tasks: List<Task> = emptyList(),
    val isLoading: Boolean = false,
    val selectedTaskForPicker: Task? = null,
)

@HiltViewModel
class BufferViewModel @Inject constructor(
    private val getBufferedTasks: GetBufferedTasksUseCase,
    private val scheduleTaskUseCase: ScheduleTaskUseCase,
    private val deleteTaskUseCase: DeleteTaskUseCase,
    private val calendarApiClient: CalendarApiClient,
    private val logEventUseCase: LogEventUseCase,
) : ViewModel() {

    private val _uiState = MutableStateFlow(BufferUiState())
    val uiState: StateFlow<BufferUiState> = _uiState

    private val _scheduleEvent = MutableSharedFlow<Pair<Long, Long>>()
    val scheduleEvent = _scheduleEvent.asSharedFlow()

    private val _deletedTask = MutableSharedFlow<Task>()
    val deletedTask = _deletedTask.asSharedFlow()

    init {
        viewModelScope.launch {
            getBufferedTasks().collect { tasks ->
                _uiState.update { it.copy(tasks = tasks) }
            }
        }
        viewModelScope.launch {
            logEventUseCase { ts, sid ->
                LogEvent.ScreenViewed(timestamp = ts, sessionId = sid, screenName = "buffer")
            }
        }
    }

    fun openDateTimePicker(task: Task) {
        _uiState.update { it.copy(selectedTaskForPicker = task) }
    }

    fun closeDateTimePicker() {
        _uiState.update { it.copy(selectedTaskForPicker = null) }
    }

    fun scheduleWithTime(taskId: Long, scheduledAtMs: Long) {
        _uiState.update { it.copy(selectedTaskForPicker = null) }
        viewModelScope.launch {
            val calendarEventId = if (calendarApiClient.isConnected()) {
                val task = _uiState.value.tasks.find { it.id == taskId }
                task?.let { calendarApiClient.createEvent(it.parsedTitle, scheduledAtMs) }
            } else null

            scheduleTaskUseCase(taskId, scheduledAtMs, calendarEventId)
            _scheduleEvent.emit(Pair(taskId, scheduledAtMs))
        }
    }

    fun scheduleTomorrow10(task: Task) {
        val cal = Calendar.getInstance().apply {
            add(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        scheduleWithTime(task.id, cal.timeInMillis)
    }

    fun scheduleWeekend(task: Task) {
        val cal = Calendar.getInstance()
        val todayDow = cal.get(Calendar.DAY_OF_WEEK)
        val daysToSat = (Calendar.SATURDAY - todayDow + 7) % 7
        val add = if (daysToSat == 0) 7 else daysToSat
        cal.add(Calendar.DAY_OF_MONTH, add)
        cal.set(Calendar.HOUR_OF_DAY, 10)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        scheduleWithTime(task.id, cal.timeInMillis)
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            deleteTaskUseCase(task.id)
            _deletedTask.emit(task)
        }
    }

    fun restoreTask(taskId: Long) {
        viewModelScope.launch {
            deleteTaskUseCase.restore(taskId)
        }
    }
}
