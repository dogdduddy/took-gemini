package com.dd.took.domain.usecase

import com.dd.took.data.local.UserPreferences
import com.dd.took.domain.repository.TaskRepository
import kotlinx.coroutines.flow.first
import javax.inject.Inject

class ShouldShowConsentPromptUseCase @Inject constructor(
    private val userPreferences: UserPreferences,
    private val taskRepository: TaskRepository,
) {
    companion object {
        private const val MIN_TASK_COUNT_THRESHOLD = 15
        private const val RE_PROMPT_INTERVAL_MS = 14L * 24 * 60 * 60 * 1000
    }

    suspend operator fun invoke(): Boolean {
        val settings = userPreferences.settings.first()

        if (settings.anonymousLogCollectionEnabled) return false
        if (settings.consentPromptDismissedPermanently) return false

        val totalTaskCount = taskRepository.getTotalTaskCount()
        if (totalTaskCount < MIN_TASK_COUNT_THRESHOLD) return false

        val now = System.currentTimeMillis()
        val lastDeclined = settings.consentPromptLastDeclinedAt
        if (lastDeclined > 0 && (now - lastDeclined) < RE_PROMPT_INTERVAL_MS) return false

        return true
    }
}
