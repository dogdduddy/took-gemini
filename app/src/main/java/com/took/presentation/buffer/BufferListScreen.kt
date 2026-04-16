package com.took.presentation.buffer

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.took.notification.NagScheduler
import com.took.presentation.buffer.components.BufferTaskCard
import com.took.presentation.buffer.components.DateTimePickerSheet
import com.took.presentation.common.theme.TookTheme

@Composable
fun BufferListScreen(
    viewModel: BufferViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    // 삭제 → Snackbar + Undo
    LaunchedEffect(Unit) {
        viewModel.deletedTask.collect { deletedTask ->
            val result = snackbarHostState.showSnackbar(
                message = "삭제됨",
                actionLabel = "실행 취소",
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreTask(deletedTask.id)
            }
        }
    }

    // 스케줄 이벤트 → NagScheduler
    LaunchedEffect(Unit) {
        viewModel.scheduleEvent.collect { (taskId, scheduledAt) ->
            NagScheduler.scheduleNag(context, taskId, scheduledAt)
        }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            if (uiState.tasks.isEmpty()) {
                EmptyBufferView(modifier = Modifier.fillMaxSize())
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(uiState.tasks, key = { it.id }) { task ->
                        BufferTaskCard(
                            task = task,
                            onSchedule = { viewModel.openDateTimePicker(task) },
                            onTomorrow = { viewModel.scheduleTomorrow10(task) },
                            onWeekend = { viewModel.scheduleWeekend(task) },
                            onDelete = { viewModel.deleteTask(task) },
                        )
                    }
                }
            }
        }
    }

    // DateTimePicker BottomSheet
    uiState.selectedTaskForPicker?.let { task ->
        DateTimePickerSheet(
            onDismiss = viewModel::closeDateTimePicker,
            onConfirm = { ms -> viewModel.scheduleWithTime(task.id, ms) },
        )
    }
}

@Composable
private fun EmptyBufferView(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "🎉",
            style = MaterialTheme.typography.titleLarge.copy(fontSize = androidx.compose.ui.unit.TextUnit(48f, androidx.compose.ui.unit.TextUnitType.Sp)),
        )
        Spacer(Modifier.height(16.dp))
        Text(
            text = "버퍼가 비었어요!",
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = "새로운 것을 캡처해보세요",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
    }
}

@PreviewLightDark
@Composable
private fun EmptyBufferPreview() {
    TookTheme {
        Surface {
            EmptyBufferView(modifier = Modifier.fillMaxSize())
        }
    }
}
