package com.dd.took.domain.usecase

sealed class CaptureResult {
    data object Empty : CaptureResult()

    data class Scheduled(val id: Long, val title: String, val scheduledAt: Long) : CaptureResult()

    data class CompletedScheduled(val id: Long, val title: String, val scheduledAt: Long) : CaptureResult()

    data class Buffered(val id: Long, val title: String) : CaptureResult()

    /** 반복 태스크로 등록됨 (프리미엄) */
    data class ScheduledRecurring(
        val id: Long,
        val title: String,
        val scheduledAt: Long,
        val recurrenceDescription: String,
    ) : CaptureResult()

    /** 다중 요일 입력으로 여러 task가 한 번에 등록됨 */
    data class MultiScheduled(
        val ids: List<Long>,
        val title: String,
        val scheduledTimes: List<Long>,
        val recurring: Boolean,
        val recurrenceDescription: String?,
    ) : CaptureResult()

    /** 반복 감지되었지만 프리미엄이 아니라 단발성으로 저장됨 */
    data class ScheduledWithPremiumHint(
        val id: Long,
        val title: String,
        val scheduledAt: Long,
        val hintMessage: String,
    ) : CaptureResult()

    /** 캘린더 트리거는 감지됐지만 해당 이벤트를 찾지 못해 버퍼에 저장됨 */
    data class BufferedWithCalendarHint(
        val id: Long,
        val title: String,
        val hint: String,
    ) : CaptureResult()

    /** 무료 사용자가 캘린더 트리거 표현을 사용함 → 프리미엄 안내와 함께 버퍼 저장 */
    data class BufferedWithPremiumCalendarHint(
        val id: Long,
        val title: String,
    ) : CaptureResult()
}
