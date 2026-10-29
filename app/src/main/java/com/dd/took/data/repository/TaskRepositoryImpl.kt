package com.dd.took.data.repository

import android.content.Context
import com.dd.took.data.local.dao.TaskDao
import com.dd.took.data.local.entity.TaskEntity
import com.dd.took.data.mapper.toDomain
import com.dd.took.data.remote.calendar.CalendarApiClient
import com.dd.took.di.ApplicationScope
import com.dd.took.domain.model.CalendarSyncStatus
import com.dd.took.domain.model.ParserType
import com.dd.took.domain.model.PlusUsageEventType
import com.dd.took.domain.model.Task
import com.dd.took.domain.model.TaskStatus
import com.dd.took.domain.model.alarmTimeOf
import com.dd.took.domain.repository.PlusSubscriptionRepository
import com.dd.took.domain.repository.TaskRepository
import com.dd.took.notification.NagScheduler
import com.dd.tookparser.RecurrenceCalculator
import com.dd.tookparser.RecurrenceRule
import com.dd.took.widget.WidgetUpdater
import kotlinx.datetime.Clock
import kotlinx.datetime.Instant
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class TaskRepositoryImpl @Inject constructor(
    private val taskDao: TaskDao,
    private val calendarApiClient: CalendarApiClient,
    @ApplicationContext private val context: Context,
    @ApplicationScope private val externalScope: CoroutineScope,
    private val plusSubscriptionRepository: PlusSubscriptionRepository,
) : TaskRepository {

    override suspend fun saveBuffered(
        rawInput: String,
        parsedTitle: String,
        parserType: ParserType,
    ): Long {
        val id = taskDao.insert(
            TaskEntity(
                rawInput = rawInput,
                parsedTitle = parsedTitle,
                parserType = parserType,
                calendarSyncStatus = CalendarSyncStatus.DISABLED,
            )
        )
        WidgetUpdater.update(context)
        return id
    }

    override suspend fun saveScheduled(
        rawInput: String,
        parsedTitle: String,
        scheduledAt: Long,
        parserType: ParserType,
        recurrenceRule: RecurrenceRule?,
        recurrenceGroupId: String?,
        durationMinutes: Int?,
        leadOffsetMinutes: Int?,
    ): Long {
        // 1단계: 로컬 DB INSERT (동기, 즉시)
        val taskId = taskDao.insert(
            TaskEntity(
                rawInput = rawInput,
                parsedTitle = parsedTitle,
                scheduledAt = scheduledAt,
                parserType = parserType,
                status = TaskStatus.SCHEDULED,
                calendarSyncStatus = CalendarSyncStatus.PENDING,
                recurrenceRule = recurrenceRule,
                recurrenceGroupId = recurrenceGroupId,
                durationMinutes = durationMinutes,
                leadOffsetMinutes = leadOffsetMinutes,
            )
        )

        // 2단계: 내부 집요한 알림 예약 (동기, AlarmManager 즉시 등록) — 알림 오프셋 반영
        NagScheduler.scheduleNag(context, taskId, alarmTimeOf(scheduledAt, leadOffsetMinutes))

        // 3단계: Google Calendar 이벤트 생성 (비동기, 실패 허용) — 캘린더는 일정 시각 기준
        externalScope.launch {
            syncToCalendar(taskId, parsedTitle, scheduledAt, durationMinutes)
        }

        WidgetUpdater.update(context)
        return taskId
    }

    override suspend fun saveCompletedScheduled(
        rawInput: String,
        parsedTitle: String,
        scheduledAt: Long,
        parserType: ParserType,
        recurrenceRule: RecurrenceRule?,
        recurrenceGroupId: String?,
        durationMinutes: Int?,
    ): Long {
        val taskId = taskDao.insert(
            TaskEntity(
                rawInput = rawInput,
                parsedTitle = parsedTitle,
                scheduledAt = scheduledAt,
                parserType = parserType,
                status = TaskStatus.COMPLETED,
                completedAt = System.currentTimeMillis(),
                calendarSyncStatus = CalendarSyncStatus.DISABLED,
                recurrenceRule = recurrenceRule,
                recurrenceGroupId = recurrenceGroupId,
                durationMinutes = durationMinutes,
            )
        )

        WidgetUpdater.update(context)
        return taskId
    }

    override fun getBufferedTasks(): Flow<List<Task>> =
        taskDao.getBufferedTasks().map { list -> list.map { it.toDomain() } }

    override fun getScheduledTasks(): Flow<List<Task>> =
        taskDao.getScheduledTasks().map { list -> list.map { it.toDomain() } }

    override fun getRecentCaptured(limit: Int): Flow<List<Task>> {
        val todayStart = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        val tomorrowStart = todayStart + 24 * 60 * 60 * 1000L
        return taskDao.getRecentTasks(limit, todayStart, tomorrowStart)
            .map { list -> list.map { it.toDomain() } }
    }

    override suspend fun getById(id: Long): Task? =
        taskDao.getById(id)?.toDomain()

    override suspend fun getActiveScheduledTasks(): List<Task> =
        taskDao.getActiveScheduledTasks().map { it.toDomain() }

    override suspend fun updateToScheduled(id: Long, scheduledAt: Long) {
        // 1단계: DB 상태 업데이트 (BUFFERED → SCHEDULED, calendarSyncStatus = PENDING)
        taskDao.updateToScheduled(id, scheduledAt)
        val task = taskDao.getById(id)

        // 2단계: 내부 집요한 알림 예약 (동기, 즉시) — 알림 오프셋 반영
        NagScheduler.scheduleNag(context, id, alarmTimeOf(scheduledAt, task?.leadOffsetMinutes))

        // 3단계: Google Calendar 이벤트 생성 (비동기, 실패 허용)
        externalScope.launch {
            task?.let { syncToCalendar(id, it.parsedTitle, scheduledAt, it.durationMinutes) }
        }

        WidgetUpdater.update(context)
    }

    override suspend fun reschedule(id: Long, scheduledAt: Long) {
        taskDao.rescheduleTask(id, scheduledAt)
        val task = taskDao.getById(id)

        NagScheduler.scheduleNag(context, id, alarmTimeOf(scheduledAt, task?.leadOffsetMinutes))

        externalScope.launch {
            task?.let { syncToCalendar(id, it.parsedTitle, scheduledAt, it.durationMinutes) }
        }

        WidgetUpdater.update(context)
    }

    override suspend fun complete(id: Long) {
        val task = taskDao.getById(id)
        taskDao.complete(id)
        NagScheduler.cancelNag(context, id)

        // 반복 태스크면 다음 인스턴스 자동 생성
        if (task?.recurrenceRule != null) {
            val nowInstant = Clock.System.now()
            val anchor = task.scheduledAt
                ?.let { maxOf(Instant.fromEpochMilliseconds(it), nowInstant) }
                ?: nowInstant
            val nextScheduledAt = RecurrenceCalculator.nextOccurrence(
                task.recurrenceRule,
                anchor,
            )
            val nextId = taskDao.insert(
                TaskEntity(
                    rawInput = task.rawInput,
                    parsedTitle = task.parsedTitle,
                    status = TaskStatus.SCHEDULED,
                    scheduledAt = nextScheduledAt,
                    parserType = task.parserType,
                    recurrenceRule = task.recurrenceRule,
                    recurrenceGroupId = task.recurrenceGroupId,
                    calendarSyncStatus = CalendarSyncStatus.PENDING,
                    leadOffsetMinutes = task.leadOffsetMinutes,
                    durationMinutes = task.durationMinutes,
                )
            )
            NagScheduler.scheduleNag(
                context, nextId, alarmTimeOf(nextScheduledAt, task.leadOffsetMinutes),
            )
            externalScope.launch {
                syncToCalendar(nextId, task.parsedTitle, nextScheduledAt, task.durationMinutes)
            }
        }

        WidgetUpdater.update(context)
    }

    override suspend fun softDelete(id: Long) {
        val calendarEventId = taskDao.getById(id)?.calendarEventId
        taskDao.softDelete(id)
        WidgetUpdater.update(context)

        // 캘린더에 동기화된 이벤트가 있으면 비동기로 삭제 (UI/DB 작업을 막지 않음)
        if (calendarEventId != null) {
            externalScope.launch {
                deleteFromCalendar(id, calendarEventId)
            }
        }
    }

    override suspend fun restore(id: Long) {
        taskDao.restore(id)
        WidgetUpdater.update(context)
    }

    override suspend fun incrementNagCount(id: Long) = taskDao.incrementNagCount(id)

    override suspend fun moveToBuffered(id: Long) {
        taskDao.moveToBuffered(id)
        WidgetUpdater.update(context)
    }

    override suspend fun snoozeTask(id: Long, snoozeMinutes: Int) {
        val snoozeUntil = System.currentTimeMillis() + snoozeMinutes * 60_000L
        taskDao.snoozeTask(id, snoozeUntil)
        NagScheduler.scheduleNag(context, id, snoozeUntil)
    }

    override fun getUpcomingTasks(withinDays: Int): Flow<List<Task>> {
        val now = System.currentTimeMillis()
        val endTime = now + withinDays * 24 * 60 * 60 * 1000L
        return taskDao.getUpcomingTasks(now, endTime)
            .map { list -> list.map { it.toDomain() } }
    }

    override fun getUpcomingCountBeyond(withinDays: Int): Flow<Int> {
        val afterTime = System.currentTimeMillis() + withinDays * 24 * 60 * 60 * 1000L
        return taskDao.getUpcomingCountAfter(afterTime)
    }

    override suspend fun updateTitle(id: Long, title: String) {
        taskDao.updateTitle(id, title)
    }

    override suspend fun updateLeadOffset(id: Long, leadOffsetMinutes: Int?) {
        taskDao.updateLeadOffset(id, leadOffsetMinutes)
        val task = taskDao.getById(id) ?: return
        val scheduledAt = task.scheduledAt ?: return
        if (task.status != TaskStatus.SCHEDULED) return
        // 스누즈 중이면 사용자가 정한 재알림 시각을 유지
        val snoozeUntil = task.snoozeUntil
        if (snoozeUntil != null && snoozeUntil > System.currentTimeMillis()) return
        val now = System.currentTimeMillis()
        val alarmAt = alarmTimeOf(scheduledAt, leadOffsetMinutes)
        // 알림 시각이 이미 지났으면 곧바로 알린다
        NagScheduler.scheduleNag(context, id, if (alarmAt <= now) now + 1_000L else alarmAt)
    }

    override suspend fun stopRecurrence(taskId: Long) {
        taskDao.removeRecurrence(taskId)
    }

    override suspend fun getTotalTaskCount(): Int = taskDao.getTotalCount()

    override suspend fun deleteRecurrenceGroup(taskId: Long) {
        val task = taskDao.getById(taskId) ?: return
        val groupId = task.recurrenceGroupId
        if (groupId != null) {
            taskDao.deleteOtherRecurrenceInstances(groupId, taskId)
        }
        NagScheduler.cancelNag(context, taskId)
        taskDao.softDelete(taskId)
        WidgetUpdater.update(context)
    }

    /**
     * 캘린더 동기화를 시도하고 결과를 DB에 반영한다.
     * 연결 안 됨 → DISABLED, 성공 → SYNCED, 실패 → FAILED (RetryWorker가 재시도)
     */
    suspend fun syncToCalendar(
        taskId: Long,
        title: String,
        scheduledAt: Long,
        durationMinutes: Int? = null,
    ) {
        if (!calendarApiClient.isConnected()) {
            taskDao.updateCalendarSync(taskId, null, CalendarSyncStatus.DISABLED.name)
            return
        }
        try {
            val eventId = calendarApiClient.createEvent(title, scheduledAt, durationMinutes)
            taskDao.updateCalendarSync(taskId, eventId, CalendarSyncStatus.SYNCED.name)
            runCatching {
                plusSubscriptionRepository.recordPlusUsageEvent(
                    type = PlusUsageEventType.CALENDAR_SYNCED,
                )
            }
        } catch (e: Exception) {
            taskDao.updateCalendarSync(taskId, null, CalendarSyncStatus.FAILED.name)
        }
    }

    /**
     * 태스크에 연결된 캘린더 이벤트를 삭제한다.
     * 캘린더 미연결이면 무시. 삭제 성공 시 DB의 동기화 정보를 비워
     * 복원(undo) 시 이미 사라진 이벤트를 참조하지 않게 한다.
     */
    suspend fun deleteFromCalendar(taskId: Long, eventId: String) {
        if (!calendarApiClient.isConnected()) return
        val deleted = calendarApiClient.deleteEvent(eventId)
        if (deleted) {
            taskDao.updateCalendarSync(taskId, null, CalendarSyncStatus.DISABLED.name)
        }
    }
}
