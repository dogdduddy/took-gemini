package com.dd.took.domain.usecase

import com.dd.took.domain.model.Task
import com.dd.took.domain.repository.TaskRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetBufferedTasksUseCase @Inject constructor(
    private val taskRepository: TaskRepository,
) {
    operator fun invoke(): Flow<List<Task>> = taskRepository.getBufferedTasks()
}
