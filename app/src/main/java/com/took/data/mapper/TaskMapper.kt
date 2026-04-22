package com.took.data.mapper

import com.took.data.local.entity.TaskEntity
import com.took.domain.model.Task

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
)
