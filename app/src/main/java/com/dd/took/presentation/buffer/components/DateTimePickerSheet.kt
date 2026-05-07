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
import androidx.compose.material3.TimePicker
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DateTimePickerSheet(
    onDismiss: () -> Unit,
    onConfirm: (Long) -> Unit,
) {
    var step by remember { mutableIntStateOf(1) }

    val currentTime = Calendar.getInstance()

    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = System.currentTimeMillis(),
    )
    var selectedHour by remember { mutableIntStateOf(currentTime.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf(currentTime.get(Calendar.MINUTE)) }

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
                        RelativeDateFormatter.format(selectedDate).split(" ").firstOrNull() ?: ""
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
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = selectedMillis
                                set(Calendar.HOUR_OF_DAY, selectedHour)
                                set(Calendar.MINUTE, selectedMinute)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onConfirm(cal.timeInMillis)
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        val confirmText = buildString {
                            val selectedMillis = datePickerState.selectedDateMillis
                            if (selectedMillis != null) {
                                val cal = Calendar.getInstance().apply {
                                    timeInMillis = selectedMillis
                                    set(Calendar.HOUR_OF_DAY, selectedHour)
                                    set(Calendar.MINUTE, selectedMinute)
                                }
                                append(RelativeDateFormatter.format(cal.timeInMillis))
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
