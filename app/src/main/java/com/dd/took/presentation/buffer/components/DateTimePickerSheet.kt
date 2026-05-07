package com.dd.took.presentation.buffer.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.dd.took.presentation.common.theme.BottomSheetShape
import com.dd.took.presentation.common.theme.LocalTookColors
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
    var selectedDateMillis by remember { mutableLongStateOf(startOfDayMillis(0)) }
    var selectedHour by remember { mutableIntStateOf(currentTime.get(Calendar.HOUR_OF_DAY)) }
    var selectedMinute by remember { mutableIntStateOf((currentTime.get(Calendar.MINUTE) / 5) * 5) }

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val colors = LocalTookColors.current

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = BottomSheetShape,
        containerColor = colors.bgCard,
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

                    val choices = remember {
                        listOf(
                            "오늘" to 0,
                            "내일" to 1,
                            "모레" to 2,
                            dayLabel(Calendar.SATURDAY) to daysUntil(Calendar.SATURDAY),
                            dayLabel(Calendar.SUNDAY) to daysUntil(Calendar.SUNDAY),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        choices.chunked(2).forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                row.forEach { (label, offsetDays) ->
                                    AssistChip(
                                        onClick = {
                                            selectedDateMillis = startOfDayMillis(offsetDays)
                                            step = 2
                                        },
                                        label = { Text(label) },
                                        modifier = Modifier.weight(1f),
                                        colors = AssistChipDefaults.assistChipColors(
                                            containerColor = colors.bgMuted,
                                            labelColor = colors.text,
                                        ),
                                        border = null,
                                    )
                                }
                                if (row.size == 1) Spacer(Modifier.weight(1f))
                            }
                        }
                    }
                }

                2 -> {
                    val dateText = RelativeDateFormatter.format(selectedDateMillis)
                        .split(" ")
                        .firstOrNull()
                        .orEmpty()

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "시간 선택",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        TextButton(onClick = { step = 1 }) {
                            Text("← 날짜 변경")
                        }
                    }
                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSec,
                        modifier = Modifier.padding(bottom = 8.dp),
                    )

                    Card(
                        colors = CardDefaults.cardColors(containerColor = colors.bgMuted),
                        shape = RoundedCornerShape(8.dp),
                    ) {
                        TimeScrollPicker(
                            initialHour = selectedHour,
                            initialMinute = selectedMinute,
                            onTimeSelected = { hour, minute ->
                                selectedHour = hour
                                selectedMinute = minute
                            },
                            minuteInterval = 5,
                        )
                    }

                    Spacer(Modifier.height(16.dp))

                    Button(
                        onClick = {
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = selectedDateMillis
                                set(Calendar.HOUR_OF_DAY, selectedHour)
                                set(Calendar.MINUTE, selectedMinute)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            onConfirm(cal.timeInMillis)
                        },
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                    ) {
                        val confirmText = buildString {
                            val cal = Calendar.getInstance().apply {
                                timeInMillis = selectedDateMillis
                                set(Calendar.HOUR_OF_DAY, selectedHour)
                                set(Calendar.MINUTE, selectedMinute)
                            }
                            append(RelativeDateFormatter.format(cal.timeInMillis))
                            append("에 배치")
                        }
                        Text(confirmText)
                    }
                }
            }
        }
    }
}

private fun startOfDayMillis(offsetDays: Int): Long {
    return Calendar.getInstance().apply {
        add(Calendar.DAY_OF_MONTH, offsetDays)
        set(Calendar.HOUR_OF_DAY, 0)
        set(Calendar.MINUTE, 0)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
    }.timeInMillis
}

private fun daysUntil(dayOfWeek: Int): Int {
    val today = Calendar.getInstance().get(Calendar.DAY_OF_WEEK)
    val diff = (dayOfWeek - today + 7) % 7
    return if (diff == 0) 7 else diff
}

private fun dayLabel(dayOfWeek: Int): String {
    return when (dayOfWeek) {
        Calendar.SATURDAY -> "토요일"
        Calendar.SUNDAY -> "일요일"
        else -> ""
    }
}
