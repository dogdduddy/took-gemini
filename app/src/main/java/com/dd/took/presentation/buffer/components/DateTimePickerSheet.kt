package com.dd.took.presentation.buffer.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Button
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dd.took.presentation.common.TimeScrollPicker
import com.dd.took.util.RelativeDateFormatter
import com.dd.took.util.TaskTimeLabels
import com.dd.took.util.tr
import java.util.Calendar
import java.util.TimeZone

/** 시트에서 고를 항목 */
enum class DateTimePickerMode {
    /** 날짜 → 시간 두 단계 */
    DATE_TIME,
    /** 날짜만. 시각은 initialMillis의 시각 유지 */
    DATE_ONLY,
    /** 시간만. 날짜는 initialMillis의 날짜 유지 */
    TIME_ONLY,
}

/**
 * @param initialMillis 처음 선택해 둘 시각. 이미 잡힌 일정 시각을 넘기고, 없으면(null) 현재 시각으로 시작한다.
 * @param mode 날짜·시간 중 무엇을 고를지
 * @param minDateMillis 이 시각이 속한 날짜보다 이른 날은 고를 수 없다. null이면 제한 없음
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimePickerSheet(
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
    initialMillis: Long? = null,
    mode: DateTimePickerMode = DateTimePickerMode.DATE_TIME,
    minDateMillis: Long? = null,
) {
    var step by remember { mutableIntStateOf(if (mode == DateTimePickerMode.TIME_ONLY) 2 else 1) }

    val initialTime = remember {
        Calendar.getInstance().apply { initialMillis?.let { timeInMillis = it } }
    }
    val selectableDates = remember(minDateMillis) {
        if (minDateMillis == null) {
            DatePickerDefaults.AllDates
        } else {
            val minCal = Calendar.getInstance().apply { timeInMillis = minDateMillis }
            val minUtc = minCal.toDatePickerMillis()
            val minYear = minCal.get(Calendar.YEAR)
            object : SelectableDates {
                override fun isSelectableDate(utcTimeMillis: Long): Boolean = utcTimeMillis >= minUtc
                override fun isSelectableYear(year: Int): Boolean = year >= minYear
            }
        }
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialTime.toDatePickerMillis(),
        selectableDates = selectableDates,
    )
    var selectedHour by remember { mutableIntStateOf(initialTime.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf(initialTime.get(Calendar.MINUTE)) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 32.dp),
        ) {
            when (step) {
                1 -> {
                    Text(
                        text = tr("날짜 선택", "Pick date"),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    DatePicker(
                        state = datePickerState,
                        modifier = Modifier.fillMaxWidth(),
                        showModeToggle = false,
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            if (mode == DateTimePickerMode.DATE_ONLY) {
                                val selectedMillis = datePickerState.selectedDateMillis ?: return@Button
                                onConfirm(combineDateAndTime(selectedMillis, selectedHour, selectedMinute))
                            } else {
                                step = 2
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = datePickerState.selectedDateMillis != null,
                    ) {
                        Text(if (mode == DateTimePickerMode.DATE_ONLY) tr("이 날짜로 변경", "Change to this date") else tr("다음: 시간 선택", "Next: pick time"))
                    }
                }

                2 -> {
                    val selectedDate = datePickerState.selectedDateMillis
                    val dateText = if (selectedDate != null) {
                        RelativeDateFormatter.format(combineDateAndTime(selectedDate, selectedHour, selectedMinute))
                            .split(" ").firstOrNull() ?: ""
                    } else ""

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (mode == DateTimePickerMode.TIME_ONLY) {
                            Text(
                                text = tr("시간 선택", "Pick time"),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        } else {
                            TextButton(onClick = { step = 1 }) {
                                Text(tr("← 날짜 변경", "← Change date"))
                            }
                        }
                        // 시간만 고를 때는 여러 날짜에 함께 적용될 수 있어 날짜를 보여주지 않는다
                        if (mode != DateTimePickerMode.TIME_ONLY) {
                            Text(
                                text = dateText,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }

                    TimeScrollPicker(
                        initialHour = selectedHour,
                        initialMinute = selectedMinute,
                        onTimeSelected = { hour, minute ->
                            selectedHour = hour
                            selectedMinute = minute
                        },
                        minuteInterval = 1,
                    )

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val selectedMillis = datePickerState.selectedDateMillis ?: return@Button
                            onConfirm(combineDateAndTime(selectedMillis, selectedHour, selectedMinute))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val confirmText = buildString {
                            val selectedMillis = datePickerState.selectedDateMillis
                            if (selectedMillis != null && mode == DateTimePickerMode.TIME_ONLY) {
                                val label = TaskTimeLabels.clockLabel(combineDateAndTime(selectedMillis, selectedHour, selectedMinute))
                                // "오후 9시로" / "오후 9시 30분으로"
                                append(tr(label + (if (label.endsWith("분")) "으로 변경" else "로 변경"), "Change to $label"))
                            } else if (selectedMillis != null) {
                                val whenText = RelativeDateFormatter.format(combineDateAndTime(selectedMillis, selectedHour, selectedMinute))
                                append(tr(whenText + "에 배치", "Schedule for $whenText"))
                            } else {
                                append(tr("확인", "OK"))
                            }
                        }
                        Text(confirmText)
                    }
                }
            }
        }
    }
}

// DatePicker는 날짜를 'UTC 자정' millis로 주고받는다. 로컬 시각을 그대로 넘기면
// 한국 시간 새벽(UTC로는 전날)에 날짜가 하루 밀리므로 연·월·일만 옮겨 담아 변환한다.
private val UTC: TimeZone = TimeZone.getTimeZone("UTC")

internal fun Calendar.toDatePickerMillis(): Long {
    val local = this
    return Calendar.getInstance(UTC).apply {
        clear()
        set(local.get(Calendar.YEAR), local.get(Calendar.MONTH), local.get(Calendar.DAY_OF_MONTH))
    }.timeInMillis
}

/** DatePicker가 고른 날짜(UTC 자정 millis)에 로컬 시·분을 붙여 실제 시각 millis로 만든다. */
internal fun combineDateAndTime(datePickerMillis: Long, hour: Int, minute: Int): Long {
    val date = Calendar.getInstance(UTC).apply { timeInMillis = datePickerMillis }
    return Calendar.getInstance().apply {
        clear()
        set(date.get(Calendar.YEAR), date.get(Calendar.MONTH), date.get(Calendar.DAY_OF_MONTH), hour, minute)
    }.timeInMillis
}
