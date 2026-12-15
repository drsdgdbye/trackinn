package pro.drsdgdbye.trackinn.ui.todo

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.provider.CalendarContract.Events
import android.widget.Toast
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import java.time.*
import java.time.format.DateTimeFormatter
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.ui.theme.CardGap
import pro.drsdgdbye.trackinn.ui.theme.PageInset

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TaskDetailScreen(taskId: Long, onBack: () -> Unit, viewModel: TodoViewModel) {
    val tasks by viewModel.tasks.collectAsState()
    val task = tasks.find { it.id == taskId }
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.task_edit)) }, navigationIcon = {
            IconButton(onBack, Modifier.testTag("task.detail.back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
            }
        })
    }) { padding ->
        if (task != null) key(taskId) {
            val form = rememberTaskForm(task.title, task.dueDate, task.dueTime)
            val openCalendar = calendarAction()
            Column(Modifier.fillMaxSize().padding(padding).imePadding().verticalScroll(rememberScrollState()).padding(PageInset),
                verticalArrangement = Arrangement.spacedBy(CardGap)) {
                TaskFields(form, "task.detail")
                Button(onClick = {
                    viewModel.updateTask(task.copy(title = form.title.trim(), dueDate = form.date, dueTime = form.time))
                    openCalendar(form)
                    onBack()
                }, enabled = form.title.isNotBlank(), modifier = Modifier.fillMaxWidth().testTag("task.detail.save")) {
                    Text(stringResource(R.string.save))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun NewTaskSheet(onClose: () -> Unit, viewModel: TodoViewModel, sharedText: String?, onShareConsumed: () -> Unit) {
    val form = rememberTaskForm()
    var pendingShare by rememberSaveable { mutableStateOf<String?>(null) }
    var discard by rememberSaveable { mutableStateOf(false) }
    var saving by remember { mutableStateOf(false) }
    var failed by rememberSaveable { mutableStateOf(false) }
    val hasDraft = form.title.isNotBlank() || form.date != null || form.time != null
    LaunchedEffect(sharedText) {
        if (sharedText != null) {
            if (hasDraft) pendingShare = sharedText else form.title = sharedText
            onShareConsumed()
        }
    }
    val canClose by rememberUpdatedState(!saving && !hasDraft)
    val openCalendar = calendarAction()
    val focus = remember { FocusRequester() }
    fun close() { if (!saving) { if (hasDraft) discard = true else onClose() } }
    val sheet = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { target ->
        if (target == SheetValue.Hidden && !canClose) {
            if (!saving) discard = true
            false
        } else true
    })
    ModalBottomSheet(onDismissRequest = ::close, sheetState = sheet, modifier = Modifier.testTag("task.create.sheet")) {
        Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(PageInset),
            verticalArrangement = Arrangement.spacedBy(CardGap)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.task_new), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                IconButton(::close, enabled = !saving) { Icon(Icons.Default.Close, stringResource(R.string.cancel)) }
            }
            TaskFields(form, "task.create", Modifier.focusRequester(focus), enabled = !saving)
            if (failed) Text(stringResource(R.string.task_create_error), color = MaterialTheme.colorScheme.error)
            Button(onClick = {
                saving = true
                failed = false
                viewModel.createTask(form.title.trim(), form.date, form.time) { success ->
                    saving = false
                    if (success) {
                        onClose()
                        openCalendar(form)
                    } else failed = true
                }
            }, enabled = !saving && form.title.isNotBlank(), shape = MaterialTheme.shapes.medium,
                modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag("task.create.save")) {
                Text(stringResource(R.string.todo_add))
            }
        }
        LaunchedEffect(sheet.currentValue) {
            if (sheet.currentValue == SheetValue.Expanded) focus.requestFocus()
        }
    }
    if (!saving && pendingShare != null) AlertDialog(onDismissRequest = { pendingShare = null },
        title = { Text(stringResource(R.string.share_task_replace_title)) },
        text = { Text(stringResource(R.string.share_task_replace_message)) },
        confirmButton = {
            TextButton({ form.title = pendingShare.orEmpty(); pendingShare = null }) {
                Text(stringResource(R.string.share_task_replace))
            }
        },
        dismissButton = { TextButton({ pendingShare = null }, Modifier.testTag("task.share.keep")) { Text(stringResource(R.string.keep_editing)) } })
    else if (discard) AlertDialog(onDismissRequest = { discard = false },
        title = { Text(stringResource(R.string.unsaved_recipe)) },
        text = { Text(stringResource(R.string.task_discard_message)) },
        confirmButton = { TextButton({ discard = false }) { Text(stringResource(R.string.keep_editing)) } },
        dismissButton = { TextButton(onClose) { Text(stringResource(R.string.exit_unsaved)) } })
}

private class TaskForm(
    titleState: MutableState<String>, dateState: MutableState<Long?>, timeState: MutableState<Long?>,
    calendarState: MutableState<Boolean>
) {
    var title by titleState
    var date by dateState
    var time by timeState
    var calendar by calendarState
}

@Composable
private fun rememberTaskForm(title: String = "", date: Long? = null, time: Long? = null): TaskForm {
    val name = rememberSaveable { mutableStateOf(title) }
    val day = rememberSaveable { mutableStateOf(date) }
    val hour = rememberSaveable { mutableStateOf(time) }
    val calendar = rememberSaveable { mutableStateOf(false) }
    return remember { TaskForm(name, day, hour, calendar) }
}

@Composable
private fun TaskFields(form: TaskForm, tag: String, titleModifier: Modifier = Modifier, enabled: Boolean = true) {
    val context = pickerContext()
    val date = form.date?.localTime()?.toLocalDate()
    val time = form.time?.localTime()?.toLocalTime()
    OutlinedTextField(form.title, { form.title = it }, titleModifier.fillMaxWidth().testTag("$tag.title"),
        enabled = enabled, maxLines = 4, label = { Text(stringResource(R.string.task_title)) })
    Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
        DueField(date?.format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), R.string.task_select_date, "$tag.due.date",
            enabled, Modifier.weight(1f), clear = { form.date = null; form.time = null; form.calendar = false }) {
            val initial = date ?: LocalDate.now()
            DatePickerDialog(context, { _, y, m, d -> form.date = LocalDate.of(y, m + 1, d).atStartOfDay().millis() },
                initial.year, initial.monthValue - 1, initial.dayOfMonth).show()
        }
        DueField(time?.format(DateTimeFormatter.ofPattern("HH:mm")), R.string.task_select_time, "$tag.due.time",
            enabled, Modifier.weight(1f), clear = { form.time = null }) {
            val initial = time ?: LocalTime.now()
            TimePickerDialog(context, { _, h, m ->
                val day = date ?: LocalDate.now().also { form.date = it.atStartOfDay().millis() }
                form.time = day.atTime(h, m).millis()
            }, initial.hour, initial.minute, true).show()
        }
    }
    if (date != null) Row(verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.task_add_to_calendar), Modifier.weight(1f))
        Switch(form.calendar, { form.calendar = it }, enabled = enabled, modifier = Modifier.testTag("$tag.calendar"))
    }
}

@Composable
private fun DueField(value: String?, label: Int, tag: String, enabled: Boolean, modifier: Modifier,
                     clear: () -> Unit, pick: () -> Unit) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        OutlinedButton(pick, Modifier.weight(1f).testTag(if (value == null) "$tag.pick" else tag), enabled = enabled,
            contentPadding = PaddingValues(CardGap)) { Text(value ?: stringResource(label)) }
        if (value != null) IconButton(clear, Modifier.testTag("$tag.clear"), enabled = enabled) {
            Icon(Icons.Default.Close, stringResource(R.string.clear))
        }
    }
}

@Composable
private fun pickerContext(): Context = (LocalActivityResultRegistryOwner.current as? Context) ?: LocalContext.current

private fun Long.localTime() = Instant.ofEpochMilli(this).atZone(ZoneId.systemDefault()).toLocalDateTime()
private fun LocalDateTime.millis() = atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()

@Composable
private fun calendarAction(): (TaskForm) -> Unit {
    val context = pickerContext()
    val unavailable = stringResource(R.string.task_calendar_unavailable)
    return action@{ form ->
        if (!form.calendar) return@action
        val date = form.date?.localTime()?.toLocalDate() ?: return@action
        val time = form.time?.localTime()?.toLocalTime()
        val start = if (time == null) date.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli() else date.atTime(time).millis()
        try {
            context.startActivity(Intent(Intent.ACTION_INSERT, Events.CONTENT_URI)
                .putExtra("title", form.title.trim()).putExtra("allDay", time == null)
                .putExtra("beginTime", start).putExtra("endTime", start + if (time == null) 86_400_000L else 1_800_000L))
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, unavailable, Toast.LENGTH_SHORT).show()
        }
    }
}
