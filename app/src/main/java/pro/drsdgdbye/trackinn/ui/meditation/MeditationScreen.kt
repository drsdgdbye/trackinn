package pro.drsdgdbye.trackinn.ui.meditation

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.meditation.model.SavedTimer
import pro.drsdgdbye.trackinn.ui.theme.*
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MeditationScreen(
    onSettings: () -> Unit,
    onAddClick: () -> Unit = {},
    onTimerClick: (Long) -> Unit = {},
    onStartTimer: (Long) -> Unit = {},
    onHistoryClick: () -> Unit = {},
    viewModel: MeditationViewModel
) {
    val timers by viewModel.timers.collectAsState()
    var pendingDelete by remember { mutableStateOf<SavedTimer?>(null) }
    pendingDelete?.let { timer ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text(stringResource(R.string.timer_delete_confirm, timer.name)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDelete = null
                    viewModel.deleteTimer(timer)
                }) { Text(stringResource(R.string.timer_delete), color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) { Text(stringResource(R.string.cancel)) }
            }
        )
    }
    val listState = rememberLazyListState()
    val haptics = LocalHapticFeedback.current
    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val mutableTimers = timers.toMutableList()
        val item = mutableTimers.removeAt(from.index)
        mutableTimers.add(to.index, item)
        viewModel.updatePositions(mutableTimers)
    }

    Scaffold(
        topBar = {
            SectionBar(stringResource(R.string.meditation), onSettings) {
                IconButton(
                    onClick = onHistoryClick,
                    modifier = Modifier.testTag("meditation.history")
                ) {
                    Icon(Icons.Default.BarChart, contentDescription = stringResource(R.string.meditation_history))
                }
            }
        },
        bottomBar = {
            EditorBottomBar(stringResource(R.string.add_timer), "meditation.add", add = true, onClick = onAddClick)
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = PageInset)) {
            Box(Modifier.padding(top = CardGap, bottom = PageInset)) {
                val stats by viewModel.dashboardStats.collectAsState()
                SummaryCard(
                    stringResource(R.string.practice_time), stringResource(R.string.timer_minutes_format, stats.totalMinutes),
                    Icons.Outlined.SelfImprovement, stringResource(R.string.practice_count, stats.totalSessions, stats.currentStreak)
                )
            }
            if (timers.isEmpty()) EmptyHint(stringResource(R.string.timer_hint))
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(CardGap)
            ) {
                items(timers, key = { it.id }) { timer ->
                    ReorderableItem(reorderableState, key = timer.id) { isDragging ->
                        val edit = { onTimerClick(timer.id) }
                        val delete = { pendingDelete = timer }
                        SwipeActionRow(Icons.Outlined.Edit, edit, delete, enabled = !isDragging) {
                            TimerItem(timer, edit, { onStartTimer(timer.id) }, delete,
                                Modifier.longPressDraggableHandle(onDragStarted = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                }))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerItem(
    timer: SavedTimer,
    onEdit: () -> Unit,
    onStart: () -> Unit,
    onDelete: () -> Unit,
    modifier: Modifier
) {
    val editLabel = stringResource(R.string.timer_edit)
    val deleteLabel = stringResource(R.string.timer_delete)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("meditation.timer.${timer.id}.item")
            .cardSurface()
            .semantics {
                customActions = listOf(
                    CustomAccessibilityAction(editLabel) { onEdit(); true },
                    CustomAccessibilityAction(deleteLabel) { onDelete(); true }
                )
            }
            .padding(horizontal = PageInset, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(timer.name, style = MaterialTheme.typography.bodyLarge)
            Text(
                stringResource(R.string.timer_minutes_format, timer.totalMinutes) +
                        if (timer.checkpointMinutes.isNotBlank()) stringResource(R.string.checkpoints_format, timer.checkpointMinutes) else "",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(
            onClick = onStart,
            modifier = Modifier.testTag("meditation.timer.${timer.id}.start")
        ) {
            Icon(Icons.Default.PlayArrow, tint = MaterialTheme.colorScheme.primary, contentDescription = stringResource(R.string.timer_start))
        }
    }
}
