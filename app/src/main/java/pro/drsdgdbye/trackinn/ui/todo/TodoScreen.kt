package pro.drsdgdbye.trackinn.ui.todo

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
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.todo.model.Task
import pro.drsdgdbye.trackinn.domain.todo.model.deadlineUrgency
import pro.drsdgdbye.trackinn.ui.theme.*
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState

private fun deadlineColor(
    dueDate: Long?,
    dueTime: Long?,
    safeColor: Color,
    warningColor: Color,
    dangerColor: Color
): Color {
    val urgency = deadlineUrgency(dueDate, dueTime, System.currentTimeMillis())
    return if (urgency <= 0.5f) lerp(safeColor, warningColor, urgency * 2)
    else lerp(warningColor, dangerColor, urgency * 2 - 1)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodoScreen(
    onSettings: () -> Unit,
    onTaskClick: (Long) -> Unit = {},
    viewModel: TodoViewModel = viewModel()
) {
    var creating by rememberSaveable { mutableStateOf(false) }
    if (creating) NewTaskSheet(onClose = { creating = false }, viewModel = viewModel)
    val tasks by viewModel.tasks.collectAsState()
    val colors = MaterialTheme.colorScheme
    val completedColor = colors.onSurfaceVariant
    val safeColor = colors.onSurface
    val warningColor = colors.warning
    val dangerColor = colors.primary

    val listState = rememberLazyListState()
    val reorderableState = rememberReorderableLazyListState(listState) { from, to ->
        val mutableTasks = tasks.toMutableList()
        val item = mutableTasks.removeAt(from.index)
        mutableTasks.add(to.index, item)
        viewModel.updatePositions(mutableTasks)
    }

    Scaffold(
        topBar = {
            SectionBar(stringResource(R.string.module_todo), onSettings) {
                IconButton(
                    onClick = { viewModel.deleteCompleted() },
                    modifier = Modifier.testTag("todo.completed.clear")
                ) {
                    Icon(Icons.Default.DeleteSweep, contentDescription = stringResource(R.string.todo_clear_completed))
                }
            }
        },
        bottomBar = {
            EditorBottomBar(stringResource(R.string.todo_add), "todo.add", add = true) { creating = true }
        }
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = PageInset)) {
            Box(Modifier.padding(top = CardGap, bottom = PageInset)) {
                SummaryCard(
                    stringResource(R.string.tasks_done), "${tasks.count { it.isDone }} / ${tasks.size}",
                    Icons.Outlined.TaskAlt
                )
            }
            if (tasks.isEmpty()) EmptyHint(stringResource(R.string.tasks_hint))
            LazyColumn(
                state = listState,
                verticalArrangement = Arrangement.spacedBy(CardGap)
            ) {
                items(tasks, key = { it.id }) { task ->
                    ReorderableItem(reorderableState, key = task.id) { isDragging ->
                        TaskItem(
                            task = task,
                            onToggle = { viewModel.toggleDone(task) },
                            onClick = { onTaskClick(task.id) },
                            completedColor = completedColor,
                            safeColor = safeColor,
                            warningColor = warningColor,
                            dangerColor = dangerColor,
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
private fun TaskItem(
    task: Task,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    completedColor: Color,
    safeColor: Color,
    warningColor: Color,
    dangerColor: Color,
    isDragging: Boolean = false,
    dragHandleModifier: Modifier = Modifier
) {
    val dateFormat = remember { SimpleDateFormat("dd.MM", Locale.getDefault()) }
    val timeFormat = remember { SimpleDateFormat("HH:mm", Locale.getDefault()) }
    val color = if (task.isDone) completedColor else deadlineColor(task.dueDate, task.dueTime, safeColor, warningColor, dangerColor)

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("todo.task.${task.id}.item")
            .cardSurface()
            .clickable(onClick = onClick)
            .padding(start = 4.dp, end = PageInset, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = task.isDone,
            onCheckedChange = { onToggle() },
            modifier = Modifier.testTag("todo.task.${task.id}.toggle")
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = task.title,
                color = color,
                textDecoration = if (task.isDone) TextDecoration.LineThrough else null
            )
        }
        if (task.dueDate != null) {
            Text(
                text = dateFormat.format(Date(task.dueDate)),
                color = color,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 8.dp)
            )
        }
        if (task.dueTime != null) {
            Text(
                text = timeFormat.format(Date(task.dueTime)),
                color = color,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
        Icon(
            Icons.Default.DragHandle,
            contentDescription = stringResource(R.string.move_item),
            modifier = dragHandleModifier
                .testTag("todo.task.${task.id}.drag")
                .padding(start = 8.dp)
        )
    }
}
