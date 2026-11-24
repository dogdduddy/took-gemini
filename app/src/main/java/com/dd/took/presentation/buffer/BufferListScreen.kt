package com.dd.took.presentation.buffer

import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.dd.took.presentation.buffer.components.BufferTaskCard
import com.dd.took.presentation.buffer.components.DateTimePickerSheet
import com.dd.took.presentation.common.theme.LocalTookColors
import com.dd.took.presentation.common.theme.TookTheme
import com.dd.took.util.tr

@Composable
fun BufferListScreen(
    viewModel: BufferViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val colors = LocalTookColors.current

    // 삭제 → Snackbar + Undo
    LaunchedEffect(Unit) {
        viewModel.deletedTask.collect { deletedTask ->
            val result = snackbarHostState.showSnackbar(
                message = tr("삭제됨", "Deleted"),
                actionLabel = tr("실행 취소", "Undo"),
                duration = SnackbarDuration.Short,
            )
            if (result == SnackbarResult.ActionPerformed) {
                viewModel.restoreTask(deletedTask.id)
            }
        }
    }

    Scaffold(
        containerColor = colors.bg,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Box(modifier = Modifier.padding(innerPadding)) {
            if (uiState.tasks.isEmpty()) {
                EmptyBufferView(modifier = Modifier.fillMaxSize())
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    if (uiState.isPreparingSuggestions) {
                        item(key = "preparing_suggestions") { PreparingSuggestionsRow() }
                    }
                    items(uiState.tasks, key = { it.id }) { task ->
                        BufferTaskCard(
                            task = task,
                            onSchedule = { viewModel.openDateTimePicker(task) },
                            onTomorrow = { viewModel.scheduleTomorrow10(task) },
                            onWeekend = { viewModel.scheduleWeekend(task) },
                            onDelete = { viewModel.deleteTask(task) },
                            suggestion = uiState.suggestions[task.id],
                            onApplySuggestion = { viewModel.applySuggestion(task.id) },
                            onDeclineSuggestion = { viewModel.declineSuggestion(task.id) },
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
            text = tr("나중에 처리할 게 없어요", "Nothing saved for later"),
            style = MaterialTheme.typography.titleMedium,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = tr("잘 정리했어요", "All tidied up"),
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

/** 제안을 준비하는 동안 목록 위에 보이는 한 줄 */
@Composable
private fun PreparingSuggestionsRow() {
    val colors = LocalTookColors.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
    ) {
        CircularProgressIndicator(
            color = colors.accent,
            strokeWidth = 1.5.dp,
            modifier = Modifier.size(12.dp),
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = tr("언제 하면 좋을지 Gemini가 살펴보는 중", "Gemini is working out good times"),
            style = MaterialTheme.typography.labelMedium,
            color = colors.accentDark,
        )
    }
}
