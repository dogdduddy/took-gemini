package com.dd.took.domain.usecase

sealed class CaptureResult {
    data object Empty : CaptureResult()

    data class Scheduled(
        val id: Long,
        val title: String,
        val scheduledAt: Long,
        val durationMinutes: Int? = null,
        /** 파서가 제안한 알림 오프셋(분). 저장하지 않고 UI에서 사용자 확인 후 적용 */
        val suggestedLeadOffsetMinutes: Int? = null,
    ) : CaptureResult()

    data class CompletedScheduled(val id: Long, val title: String, val scheduledAt: Long) : CaptureResult()

    data class Buffered(val id: Long, val title: String) : CaptureResult()

    /** 반복 태스크로 등록됨 (프리미엄) */
    data class ScheduledRecurring(
        val id: Long,
        val title: String,
        val scheduledAt: Long,
        val recurrenceDescription: String,
        val durationMinutes: Int? = null,
        val suggestedLeadOffsetMinutes: Int? = null,
    ) : CaptureResult()

    /** 다중 요일 입력으로 여러 task가 한 번에 등록됨 */
    data class MultiScheduled(
        val ids: List<Long>,
        val title: String,
        val scheduledTimes: List<Long>,
        val recurring: Boolean,
        val recurrenceDescription: String?,
        /** 일정별 제목 (앵커 분리 시 조각마다 다름). ids와 같은 순서 */
        val titles: List<String> = emptyList(),
        val durationMinutes: Int? = null,
        /** 알림 오프셋 제안은 미래 일정(ids와 같은 순서의 scheduledTimes 중 미래인 것)에 함께 적용 */
        val suggestedLeadOffsetMinutes: Int? = null,
    ) : CaptureResult()

    /** 반복 감지되었지만 프리미엄이 아니라 단발성으로 저장됨 */
    data class ScheduledWithPremiumHint(
        val id: Long,
        val title: String,
        val scheduledAt: Long,
        val hintMessage: String,
        val durationMinutes: Int? = null,
        val suggestedLeadOffsetMinutes: Int? = null,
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

    /** 한 번의 입력에서 서로 다른 할 일 여러 개가 등록됨 (AI가 나눈 경우). 각 항목은 Batch가 아닌 결과 */
    data class Batch(val results: List<CaptureResult>) : CaptureResult() {
        val scheduledCount: Int get() = results.count { it.scheduledTime() != null }
        val laterCount: Int get() = results.size - scheduledCount
    }
}

/** 결과의 제목. 제목이 없는 결과(Empty, Batch)는 null */
fun CaptureResult.title(): String? = when (this) {
    is CaptureResult.Scheduled -> title
    is CaptureResult.CompletedScheduled -> title
    is CaptureResult.Buffered -> title
    is CaptureResult.ScheduledRecurring -> title
    is CaptureResult.MultiScheduled -> title
    is CaptureResult.ScheduledWithPremiumHint -> title
    is CaptureResult.BufferedWithCalendarHint -> title
    is CaptureResult.BufferedWithPremiumCalendarHint -> title
    is CaptureResult.Batch, CaptureResult.Empty -> null
}

/** 일정으로 등록됐으면 그 (첫) 시각, "나중에"로 갔으면 null */
fun CaptureResult.scheduledTime(): Long? = when (this) {
    is CaptureResult.Scheduled -> scheduledAt
    is CaptureResult.CompletedScheduled -> scheduledAt
    is CaptureResult.ScheduledRecurring -> scheduledAt
    is CaptureResult.ScheduledWithPremiumHint -> scheduledAt
    is CaptureResult.MultiScheduled -> scheduledTimes.minOrNull()
    else -> null
}
