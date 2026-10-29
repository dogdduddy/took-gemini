package com.dd.took.data.mapper

import com.dd.took.data.local.entity.TaskEntity
import com.dd.took.domain.model.Task

fun TaskEntity.toDomain(): Task = Task(
    id = id,
    rawInput = rawInput,
    parsedTitle = parsedTitle,
    status = status,
    scheduledAt = scheduledAt,
    calendarEventId = calendarEventId,
    createdAt = createdAt,
    completedAt = completedAt,
    nagCount = nagCount,
    lastNagAt = lastNagAt,
    parserType = parserType,
    snoozeCount = snoozeCount,
    lastSnoozedAt = lastSnoozedAt,
    snoozeUntil = snoozeUntil,
    recurrenceRule = recurrenceRule,
    recurrenceGroupId = recurrenceGroupId,
    leadOffsetMinutes = leadOffsetMinutes,
    durationMinutes = durationMinutes,
)

fun Task.toEntity(): TaskEntity = TaskEntity(
    id = id,
    rawInput = rawInput,
    parsedTitle = parsedTitle,
    status = status,
    scheduledAt = scheduledAt,
    calendarEventId = calendarEventId,
    createdAt = createdAt,
    completedAt = completedAt,
    nagCount = nagCount,
    lastNagAt = lastNagAt,
    parserType = parserType,
    snoozeCount = snoozeCount,
    lastSnoozedAt = lastSnoozedAt,
    snoozeUntil = snoozeUntil,
    recurrenceRule = recurrenceRule,
    recurrenceGroupId = recurrenceGroupId,
    leadOffsetMinutes = leadOffsetMinutes,
    durationMinutes = durationMinutes,
)
