package com.dd.took.presentation.capture

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.NotificationsNone
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.dd.took.domain.model.Task
import com.dd.took.domain.model.alarmAt
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.util.TaskTimeLabels
import com.dd.took.util.toDisplayTime
import com.dd.took.util.tr
import java.util.Calendar
import java.util.Date

@Composable
fun UpcomingCard(
    tasks: List<Task>,
    beyondCount: Int,
    isExpanded: Boolean,
    onToggle: () -> Unit,
    onTaskTap: (Long) -> Unit,
    onViewAll: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (tasks.isEmpty() && beyondCount == 0) return
    val colors = LocalTookColors.current

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = colors.bgAccent,
        ),
        shape = MaterialTheme.shapes.large,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggle)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = tr("다가오는 일정", "Upcoming"),
                style = MaterialTheme.typography.titleSmall,
                color = colors.text,
                modifier = Modifier.weight(1f),
            )
            val totalCount = tasks.size + beyondCount
            if (totalCount > 0) {
                Surface(
                    color = MaterialTheme.colorScheme.primary,
                    shape = MaterialTheme.shapes.extraLarge,
                ) {
                    Text(
                        text = "$totalCount",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
            }
            Icon(
                imageVector = if (isExpanded) Icons.Default.KeyboardArrowUp else Icons.Default.KeyboardArrowDown,
                contentDescription = if (isExpanded) tr("접기", "Collapse") else tr("펼치기", "Expand"),
                tint = colors.textMuted,
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = expandVertically(),
            exit = shrinkVertically(),
        ) {
            Column {
                HorizontalDivider(color = colors.border)

                val grouped = groupTasksByDate(tasks)
                grouped.forEach { (dateLabel, dateTasks) ->
                    Text(
                        text = dateLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textMuted,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 4.dp),
                    )
                    dateTasks.forEach { task ->
                        UpcomingTaskRow(
                            task = task,
                            onTap = { onTaskTap(task.id) },
                        )
                    }
                }

                // 7일 이후 일정은 이 카드에 나오지 않으므로 전체 일정 화면으로 이어 준다
                HorizontalDivider(color = colors.border, modifier = Modifier.padding(top = 4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = onViewAll)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (beyondCount > 0) {
                            tr("전체 일정 보기 · 7일 이후 ${beyondCount}개", "See all tasks · $beyondCount more after 7 days")
                        } else {
                            tr("전체 일정 보기", "See all tasks")
                        },
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.accentDark,
                        modifier = Modifier.weight(1f),
                    )
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = colors.accentDark,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun UpcomingTaskRow(task: Task, onTap: () -> Unit) {
    val colors = LocalTookColors.current
    val timeStr = task.scheduledAt?.let { TaskTimeLabels.timeRange(it, task.durationMinutes) } ?: ""
    val alarmAt = task.alarmAt().takeIf { task.leadOffsetMinutes != null }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onTap)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (timeStr.isNotEmpty()) {
            Text(
                text = timeStr,
                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                color = colors.accentDark,
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.widthIn(min = 44.dp),
            )
            Spacer(Modifier.width(8.dp))
        }
        Text(
            text = if (task.recurrenceRule != null) "🔁 ${task.parsedTitle}" else task.parsedTitle,
            style = MaterialTheme.typography.bodyMedium,
            color = colors.text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (alarmAt != null) {
            AlarmTimeBadge(alarmAt)
        }
    }
}

/** 종 아이콘 + 알림 시각 (일정 시각과 알림 시각이 다를 때) */
@Composable
internal fun AlarmTimeBadge(alarmAt: Long, modifier: Modifier = Modifier) {
    val colors = LocalTookColors.current
    Row(
        modifier = modifier.padding(start = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Default.NotificationsNone,
            contentDescription = tr("알림", "Reminder"),
            tint = colors.textMuted,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(2.dp))
        Text(
            text = alarmAt.toDisplayTime(),
            style = MaterialTheme.typography.labelSmall,
            color = colors.textMuted,
            maxLines = 1,
            softWrap = false,
        )
    }
}

private fun groupTasksByDate(tasks: List<Task>): Map<String, List<Task>> {
    val today = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }
    val dayOfWeekNames = arrayOf(
        tr("일", "Sun"), tr("월", "Mon"), tr("화", "Tue"), tr("수", "Wed"), tr("목", "Thu"), tr("금", "Fri"), tr("토", "Sat"),
    )

    return tasks.groupBy { task ->
        val taskDay = Calendar.getInstance().apply {
            timeInMillis = task.scheduledAt ?: 0L
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val diffDays = ((taskDay.timeInMillis - today.timeInMillis) / (24 * 60 * 60 * 1000L)).toInt()
        val taskCal = Calendar.getInstance().apply { timeInMillis = task.scheduledAt ?: 0L }
        when (diffDays) {
            0 -> tr("오늘", "Today")
            1 -> tr("내일", "Tomorrow")
            2 -> tr("모레", "In 2 days")
            else -> {
                val month = taskCal.get(Calendar.MONTH) + 1
                val day = taskCal.get(Calendar.DAY_OF_MONTH)
                val dow = dayOfWeekNames[taskCal.get(Calendar.DAY_OF_WEEK) - 1]
                tr("${month}월 ${day}일 (${dow})", "$dow, $month/$day")
            }
        }
    }
}
