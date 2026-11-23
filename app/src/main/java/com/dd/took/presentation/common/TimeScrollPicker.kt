package com.dd.took.presentation.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.dd.took.util.tr

@Composable
fun TimeScrollPicker(
    initialHour: Int,
    initialMinute: Int,
    onTimeSelected: (hour: Int, minute: Int) -> Unit,
    modifier: Modifier = Modifier,
    minuteInterval: Int = 5,
) {
    val amPmItems = listOf(tr("오전", "AM"), tr("오후", "PM"))
    var amPmIndex by remember {
        mutableIntStateOf(if (initialHour < 12) 0 else 1)
    }

    val hourItems = (1..12).map { it.toString() }
    var hourIndex by remember {
        val h12 = when {
            initialHour == 0 -> 12
            initialHour > 12 -> initialHour - 12
            else -> initialHour
        }
        mutableIntStateOf(h12 - 1)
    }

    val minuteItems = (0..59 step minuteInterval).map { "%02d".format(it) }
    var minuteIndex by remember {
        val rounded = (initialMinute / minuteInterval) * minuteInterval
        mutableIntStateOf(rounded / minuteInterval)
    }

    fun emitTime() {
        val hour12 = hourIndex + 1
        val hour24 = when {
            amPmIndex == 0 && hour12 == 12 -> 0
            amPmIndex == 0 -> hour12
            amPmIndex == 1 && hour12 == 12 -> 12
            else -> hour12 + 12
        }
        onTimeSelected(hour24, minuteIndex * minuteInterval)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        ScrollWheelPicker(
            items = amPmItems,
            selectedIndex = amPmIndex,
            onSelectedChange = { amPmIndex = it; emitTime() },
            modifier = Modifier.weight(1f),
        )

        ScrollWheelPicker(
            items = hourItems,
            selectedIndex = hourIndex,
            onSelectedChange = { hourIndex = it; emitTime() },
            modifier = Modifier.weight(1f),
            cyclic = true,
        )

        Text(
            text = ":",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )

        ScrollWheelPicker(
            items = minuteItems,
            selectedIndex = minuteIndex,
            onSelectedChange = { minuteIndex = it; emitTime() },
            modifier = Modifier.weight(1f),
            cyclic = true,
        )
    }
}
