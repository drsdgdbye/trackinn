package pro.drsdgdbye.trackinn.ui.meditation

import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DragHandle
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    val listState = rememberLazyListState()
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
        floatingActionButton = {
            AddAction(stringResource(R.string.add_timer), "meditation.add", onAddClick)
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
                contentPadding = PaddingValues(bottom = 96.dp),
                verticalArrangement = Arrangement.spacedBy(CardGap)
            ) {
                items(timers, key = { it.id }) { timer ->
                    ReorderableItem(reorderableState, key = timer.id) { isDragging ->
                        TimerItem(
                            timer = timer,
                            onClick = { onTimerClick(timer.id) },
                            onStart = { onStartTimer(timer.id) },
                            onDelete = { viewModel.deleteTimer(timer) },
                            isDragging = isDragging,
                            dragHandleModifier = Modifier.draggableHandle()
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TimerItem(
    timer: SavedTimer,
    onClick: () -> Unit,
    onStart: () -> Unit,
    onDelete: () -> Unit,
    isDragging: Boolean = false,
    dragHandleModifier: Modifier = Modifier
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("meditation.timer.${timer.id}.item")
            .cardSurface()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(timer.name, style = MaterialTheme.typography.titleMedium)
            Text(
                stringResource(R.string.timer_minutes_format, timer.totalMinutes) +
                        if (timer.checkpointMinutes.isNotBlank()) stringResource(R.string.checkpoints_format, timer.checkpointMinutes) else "",
                style = MaterialTheme.typography.bodySmall
            )
        }
        Icon(
            Icons.Default.DragHandle,
            contentDescription = stringResource(R.string.move_item),
            modifier = dragHandleModifier
                .testTag("meditation.timer.${timer.id}.drag")
        )
        IconButton(
            onClick = onStart,
            modifier = Modifier.testTag("meditation.timer.${timer.id}.start")
        ) {
            Icon(Icons.Default.PlayArrow, tint = MaterialTheme.colorScheme.primary, contentDescription = stringResource(R.string.timer_start))
        }
        IconButton(
            onClick = onDelete,
            modifier = Modifier.testTag("meditation.timer.${timer.id}.delete")
        ) {
            Icon(Icons.Outlined.Delete, contentDescription = stringResource(R.string.timer_delete))
        }
    }
}
