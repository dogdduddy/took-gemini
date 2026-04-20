package com.took.domain.model

sealed class LogEvent {
    abstract val timestamp: Long
    abstract val sessionId: String

    data class TaskCaptured(
        override val timestamp: Long,
        override val sessionId: String,
        val rawInput: String,
        val parsedTitle: String,
        val hadTimeInfo: Boolean,
        val parserUsed: ParserType,
        val parseDurationMs: Long,
    ) : LogEvent()

    data class TaskScheduled(
        override val timestamp: Long,
        override val sessionId: String,
        val taskId: Long,
        val scheduledAt: Long,
        val source: String = "buffer_screen",
    ) : LogEvent()

    data class TaskCompleted(
        override val timestamp: Long,
        override val sessionId: String,
        val taskId: Long,
    ) : LogEvent()

    data class TaskDeleted(
        override val timestamp: Long,
        override val sessionId: String,
        val taskId: Long,
        val wasScheduled: Boolean,
    ) : LogEvent()

    data class BufferReviewed(
        override val timestamp: Long,
        override val sessionId: String,
        val bufferCount: Int,
    ) : LogEvent()

    data class NagDismissed(
        override val timestamp: Long,
        override val sessionId: String,
        val taskId: Long,
        val nagCount: Int,
    ) : LogEvent()

    data class NagCompleted(
        override val timestamp: Long,
        override val sessionId: String,
        val taskId: Long,
        val nagCount: Int,
    ) : LogEvent()

    data class TaskSnoozed(
        override val timestamp: Long,
        override val sessionId: String,
        val taskId: Long,
        val snoozeCount: Int,
        val snoozeMinutes: Int,
    ) : LogEvent()

    data class ParseFailure(
        override val timestamp: Long,
        override val sessionId: String,
        val rawInput: String,
        val hint: String,
    ) : LogEvent()

    data class AppOpened(
        override val timestamp: Long,
        override val sessionId: String,
    ) : LogEvent()

    data class ScreenViewed(
        override val timestamp: Long,
        override val sessionId: String,
        val screenName: String,
    ) : LogEvent()
}
