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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import java.util.Calendar
import java.util.TimeZone

/**
 * @param initialMillis 처음 선택해 둘 시각. 이미 잡힌 일정 시각을 넘기고, 없으면(null) 현재 시각으로 시작한다.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimePickerSheet(
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
    initialMillis: Long? = null,
) {
    var step by remember { mutableIntStateOf(1) }

    val initialTime = remember {
        Calendar.getInstance().apply { initialMillis?.let { timeInMillis = it } }
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialTime.toDatePickerMillis(),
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
                        text = "날짜 선택",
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
                        onClick = { step = 2 },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = datePickerState.selectedDateMillis != null,
                    ) {
                        Text("다음: 시간 선택")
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
                        TextButton(onClick = { step = 1 }) {
                            Text("← 날짜 변경")
                        }
                        Text(
                            text = dateText,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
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
                            if (selectedMillis != null) {
                                append(RelativeDateFormatter.format(combineDateAndTime(selectedMillis, selectedHour, selectedMinute)))
                                append("에 배치")
                            } else {
                                append("확인")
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
