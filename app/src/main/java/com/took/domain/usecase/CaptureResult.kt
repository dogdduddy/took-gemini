package com.took.domain.usecase

sealed class CaptureResult {
    data object Empty : CaptureResult()
    data class Scheduled(val id: Long, val title: String, val scheduledAt: Long) : CaptureResult()
    data class Buffered(val id: Long, val title: String) : CaptureResult()
}
