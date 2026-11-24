package com.dd.took.notification

import com.dd.took.domain.usecase.CaptureResult
import com.dd.took.util.tr

/** 알림·음성 입력에서 쓰는 한 줄 결과 문구 */
fun CaptureResult.toShortFeedback(): String = when (val result = this) {
    is CaptureResult.Scheduled -> tr("\"${result.title}\" 등록됨", "Added \"${result.title}\"")
    is CaptureResult.CompletedScheduled -> tr("\"${result.title}\" 등록됨 (과거)", "Added \"${result.title}\" (past)")
    is CaptureResult.Buffered -> tr("\"${result.title}\" 나중에로 옮겼어요", "Moved \"${result.title}\" to Later")
    is CaptureResult.ScheduledRecurring -> tr("\"${result.title}\" 반복 등록됨", "Added \"${result.title}\" as repeating")
    is CaptureResult.ScheduledWithPremiumHint -> tr("\"${result.title}\" 등록됨", "Added \"${result.title}\"")
    is CaptureResult.MultiScheduled -> tr("\"${result.title}\" 일정 ${result.scheduledTimes.size}개 등록됨", "Added \"${result.title}\" (${result.scheduledTimes.size} tasks)")
    is CaptureResult.BufferedWithCalendarHint -> tr("\"${result.title}\" 나중에로 옮겼어요", "Moved \"${result.title}\" to Later")
    is CaptureResult.BufferedWithPremiumCalendarHint -> tr("\"${result.title}\" 나중에로 옮겼어요", "Moved \"${result.title}\" to Later")
    is CaptureResult.Batch -> when {
        result.laterCount == 0 -> tr("일정 ${result.scheduledCount}개 등록됨", "Added ${result.scheduledCount} tasks")
        result.scheduledCount == 0 -> tr("나중에 ${result.laterCount}개 등록됨", "Added ${result.laterCount} to Later")
        else -> tr(
            "일정 ${result.scheduledCount}개, 나중에 ${result.laterCount}개 등록됨",
            "Added ${result.scheduledCount} tasks and ${result.laterCount} to Later",
        )
    }
    is CaptureResult.Empty -> tr("입력이 비어있어요", "The input is empty")
}
