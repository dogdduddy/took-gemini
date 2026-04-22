package com.took.domain.usecase

sealed class CaptureResult {
    data object Empty : CaptureResult()

    data class Scheduled(val id: Long, val title: String, val scheduledAt: Long) : CaptureResult()

    data class Buffered(val id: Long, val title: String) : CaptureResult()

    /** 반복 태스크로 등록됨 (프리미엄) */
    data class ScheduledRecurring(
        val id: Long,
        val title: String,
        val scheduledAt: Long,
        val recurrenceDescription: String,
    ) : CaptureResult()

    /** 반복 감지되었지만 프리미엄이 아니라 단발성으로 저장됨 */
    data class ScheduledWithPremiumHint(
        val id: Long,
        val title: String,
        val scheduledAt: Long,
        val hintMessage: String,
    ) : CaptureResult()
}
