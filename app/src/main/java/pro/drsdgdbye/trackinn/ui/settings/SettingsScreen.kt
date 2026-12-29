package pro.drsdgdbye.trackinn.ui.settings

import android.net.Uri
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.settings.model.AppSettings
import pro.drsdgdbye.trackinn.domain.settings.model.ColorTheme
import pro.drsdgdbye.trackinn.domain.settings.model.ThemeMode
import pro.drsdgdbye.trackinn.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(onBack: () -> Unit = {}) {
    val context = LocalContext.current
    val settingsViewModel: SettingsViewModel = viewModel(factory = SettingsViewModel.Factory)
    val scope = rememberCoroutineScope()

    val settings by settingsViewModel.settings.collectAsState(initial = AppSettings())
    val pendingDisableModule by settingsViewModel.pendingDisableModule.collectAsState()
    val showDisableConfirmDialog by settingsViewModel.showDisableConfirmDialog.collectAsState()
    val wipeFailed by settingsViewModel.wipeFailed.collectAsState()
    val cancelLabel = stringResource(R.string.cancel)

    val strWipeFailed = stringResource(R.string.module_disable_error)
    LaunchedEffect(wipeFailed) {
        if (wipeFailed) {
            Toast.makeText(context, strWipeFailed, Toast.LENGTH_LONG).show()
            settingsViewModel.consumeWipeFailed()
        }
    }

    var pendingRestore by rememberSaveable { mutableStateOf<Uri?>(null) }
    val savedMessage = stringResource(R.string.export_saved)
    val restoredMessage = stringResource(R.string.import_done)
    val productsMessage = stringResource(R.string.import_products_done)
    var productsOnly by rememberSaveable { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    fun transfer(uri: Uri, export: Boolean, catalog: Boolean) {
        if (busy) return
        busy = true
        scope.launch {
            try {
                val message = if (export) {
                    val json = if (catalog) settingsViewModel.exportProductsToJson() else settingsViewModel.exportToJson()
                    withContext(Dispatchers.IO) {
                        requireNotNull(context.contentResolver.openOutputStream(uri, "wt")).bufferedWriter().use { it.write(json) }
                    }
                    savedMessage
                } else {
                    val json = withContext(Dispatchers.IO) {
                        requireNotNull(context.contentResolver.openInputStream(uri)).bufferedReader().use { it.readText() }
                    }
                    if (catalog) {
                        val report = settingsViewModel.importProductsFromJson(json).getOrThrow()
                        productsMessage.format(report.added, report.rejected, report.warnings)
                    }
                    else {
                        settingsViewModel.importFromJson(json).getOrThrow()
                        restoredMessage
                    }
                }
                Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                val error = when {
                    export -> R.string.export_error
                    catalog -> R.string.import_products_error
                    else -> R.string.import_error
                }
                Toast.makeText(context, error, Toast.LENGTH_LONG).show()
            } finally { busy = false }
        }
    }
    val saveFile = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) transfer(uri, export = true, catalog = productsOnly)
    }
    val openFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && productsOnly) transfer(uri, export = false, catalog = true) else pendingRestore = uri
    }
    fun chooseFile(export: Boolean, catalog: Boolean) {
        productsOnly = catalog
        if (export) {
            val name = if (catalog) "products" else "backup"
            saveFile.launch("trackinn-$name-${java.time.LocalDate.now()}.json")
        } else openFile.launch(arrayOf("application/json", "text/plain", "application/octet-stream"))
    }
    pendingRestore?.let { uri ->
        AlertDialog(onDismissRequest = { pendingRestore = null }, title = { Text(stringResource(R.string.restore_title)) },
            text = { Text(stringResource(R.string.restore_warning)) },
            confirmButton = { TextButton({ pendingRestore = null; transfer(uri, export = false, catalog = false) }) {
                Text(stringResource(R.string.restore_confirm), color = MaterialTheme.colorScheme.error)
            } }, dismissButton = { TextButton({ pendingRestore = null }) { Text(cancelLabel) } })
    }

    val days = listOf(
        java.util.Calendar.MONDAY to R.string.day_monday,
        java.util.Calendar.TUESDAY to R.string.day_tuesday,
        java.util.Calendar.WEDNESDAY to R.string.day_wednesday,
        java.util.Calendar.THURSDAY to R.string.day_thursday,
        java.util.Calendar.FRIDAY to R.string.day_friday,
        java.util.Calendar.SATURDAY to R.string.day_saturday,
        java.util.Calendar.SUNDAY to R.string.day_sunday
    )

    val version = remember(context) {
        context.packageManager.getPackageInfo(context.packageName, 0).versionName.orEmpty()
    }
    Scaffold(topBar = {
        TopAppBar(
            title = { Text(stringResource(R.string.settings_title), style = MaterialTheme.typography.headlineSmall) },
            navigationIcon = {
                IconButton(onClick = onBack, modifier = Modifier.testTag("settings.back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                }
            }
        )
    }) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = PageInset, vertical = CardGap),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            SettingsGroup(R.string.settings_general) {
                ChoiceRow(Icons.Outlined.Contrast, R.string.theme_label, "settings.theme", settings.theme,
                    listOf(ThemeMode.SYSTEM to R.string.theme_system, ThemeMode.LIGHT to R.string.theme_light,
                        ThemeMode.DARK to R.string.theme_dark)) { scope.launch { settingsViewModel.setTheme(it) } }
                ChoiceRow(Icons.Outlined.Language, R.string.language_label, "settings.language", settings.language,
                    listOf(null to R.string.language_system, "ru" to R.string.language_ru, "en" to R.string.language_en)) {
                    scope.launch { settingsViewModel.setLanguage(it) }
                }
            }
            ColorThemePicker(settings.colorTheme, settingsViewModel::setColorTheme)
            SettingsGroup(R.string.settings_modules) {
                fun toggle(id: String, enabled: Boolean) {
                    if (enabled) settingsViewModel.enable(id) else settingsViewModel.requestDisable(id)
                }
                ModuleRow(Icons.Outlined.CheckCircle, R.string.module_todo, "todo", settings.moduleTodo, ::toggle)
                ModuleRow(Icons.Outlined.LocalFireDepartment, R.string.module_calories, "calories", settings.moduleCalories, ::toggle)
                ModuleRow(Icons.Outlined.SelfImprovement, R.string.module_meditation, "meditation", settings.moduleMeditation, ::toggle)
                ModuleRow(Icons.Outlined.MonitorWeight, if (settings.waistEnabled) R.string.measurements else R.string.module_weight,
                    "weight", settings.moduleWeight, ::toggle)
            }
            SettingsGroup(R.string.settings_goals) {
                GoalRow(Icons.Outlined.Restaurant, R.string.energy_goal, "settings.daily.goal",
                    settings.caloriesDailyGoal.toString(), stringResource(R.string.calories_short, settings.caloriesDailyGoal.toString()),
                    KeyboardType.Number, { it.toIntOrNull()?.let { n -> n > 0 } == true }) {
                    scope.launch { settingsViewModel.setCaloriesDailyGoal(it.toInt()) }
                }
                MacroGoalSettings(settings.macroGoal, settings.caloriesDailyGoal, settingsViewModel::setMacroGoal)
                val target = settings.weightTarget.toString().removeSuffix(".0")
                GoalRow(Icons.Outlined.Flag, R.string.mass_goal, "settings.weight.target", target,
                    if (settings.weightTarget == 0f) stringResource(R.string.goal_unset)
                    else stringResource(R.string.weight_value_kg, target),
                    KeyboardType.Decimal, { it.toFloatOrNull()?.let { n -> n.isFinite() && n >= 0 } == true }) {
                    scope.launch { settingsViewModel.setWeightTarget(it.toFloat()) }
                }
                SettingRow(Icons.Outlined.Straighten, R.string.waist_tracking, Modifier.testTag("settings.waist")
                    .toggleable(settings.waistEnabled, role = Role.Switch) { settingsViewModel.setWaist(it, settings.waistTarget) }) {
                    Switch(settings.waistEnabled, null)
                }
                if (settings.waistEnabled) {
                    val cm = settings.waistTarget.toString().removeSuffix(".0")
                    GoalRow(Icons.Outlined.Flag, R.string.waist_target, "settings.waist.target", cm,
                        if (settings.waistTarget == 0f) stringResource(R.string.goal_unset) else stringResource(R.string.waist_value, cm),
                        KeyboardType.Decimal, { it.toFloatOrNull()?.let { n -> n.isFinite() && n >= 0 } == true }) {
                        settingsViewModel.setWaist(true, it.toFloat())
                    }
                }
                ChoiceRow(Icons.Outlined.CalendarToday, if (settings.waistEnabled) R.string.measurement_day else R.string.weight_weigh_in_day, "settings.weighday",
                    settings.weightWeighInDay, days) { scope.launch { settingsViewModel.setWeightWeighInDay(it) } }
            }
            SettingsGroup(R.string.settings_data) {
                if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                ActionRow(Icons.Outlined.Save, R.string.export_json, "settings.export.json") { if (!busy) chooseFile(true, false) }
                ActionRow(Icons.Outlined.Restore, R.string.import_json, "settings.import.json") { if (!busy) chooseFile(false, false) }
            }
            SettingsGroup(R.string.settings_catalog) {
                ActionRow(Icons.Outlined.FileDownload, R.string.export_products, "settings.export.products") { if (!busy) chooseFile(true, true) }
                ActionRow(Icons.Outlined.FileOpen, R.string.import_products, "settings.import.products") { if (!busy) chooseFile(false, true) }
                Text(stringResource(R.string.import_products_hint), Modifier.padding(horizontal = PageInset, vertical = CardGap),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(stringResource(R.string.settings_version, version), Modifier.align(Alignment.CenterHorizontally).padding(bottom = PageInset),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }

    if (showDisableConfirmDialog && pendingDisableModule != null) {
        val messageRes = when (pendingDisableModule) {
            "todo" -> R.string.module_disable_todo_message
            "calories" -> R.string.module_disable_calories_message
            "meditation" -> R.string.module_disable_meditation_message
            "weight" -> R.string.module_disable_weight_message
            else -> null
        }
        if (messageRes != null) {
            val title = stringResource(R.string.module_disable_title)
            val message = stringResource(messageRes)
            val confirm = stringResource(R.string.module_disable_confirm)
            AlertDialog(
                onDismissRequest = settingsViewModel::cancelDisable,
                title = { Text(title) },
                text = { Text(message) },
                confirmButton = {
                    TextButton(
                        onClick = settingsViewModel::confirmDisable,
                        modifier = Modifier.testTag("settings.module.disable.confirm")
                    ) {
                        Text(confirm)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = settingsViewModel::cancelDisable,
                        modifier = Modifier.testTag("settings.module.disable.cancel")
                    ) {
                        Text(cancelLabel)
                    }
                }
            )
        }
    }
}

@Composable
private fun ColorThemePicker(current: ColorTheme, onSelect: (ColorTheme) -> Unit) {
    val haptics = LocalHapticFeedback.current
    val shape = MaterialTheme.shapes.medium
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(CardGap)) {
        Text(stringResource(R.string.color_theme), style = MaterialTheme.typography.titleMedium)
        ColorTheme.entries.chunked(2).forEach { themes ->
            Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                themes.forEach { theme ->
                    val selected = theme == current
                    val outline = if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape) else Modifier
                    Row(Modifier.weight(1f).then(outline).padding(4.dp).clip(shape).paletteBackground(theme.palette)
                        .selectable(selected, role = Role.RadioButton) {
                            if (!selected) {
                                haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
                                onSelect(theme)
                            }
                        }.heightIn(min = 72.dp).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(theme.palette.label), Modifier.weight(1f), color = Color.White,
                            style = MaterialTheme.typography.titleSmall)
                        if (selected) Icon(Icons.Outlined.CheckCircle, null, tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsGroup(title: Int, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(CardGap)) {
        Text(stringResource(title), style = MaterialTheme.typography.titleMedium)
        Column(Modifier.fillMaxWidth().cardSurface(), content = content)
    }
}

@Composable
private fun SettingRow(icon: ImageVector, label: Int, modifier: Modifier, trailing: @Composable () -> Unit) {
    Row(modifier.fillMaxWidth().heightIn(min = 54.dp).padding(horizontal = PageInset, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        trailing()
    }
}

@Composable
private fun ModuleRow(icon: ImageVector, label: Int, id: String, enabled: Boolean, toggle: (String, Boolean) -> Unit) {
    SettingRow(icon, label, Modifier.testTag("settings.module.$id").toggleable(enabled, role = Role.Switch,
        onValueChange = { toggle(id, it) })) {
        Switch(checked = enabled, onCheckedChange = null)
    }
}

@Composable
private fun ActionRow(icon: ImageVector, label: Int, tag: String, onClick: () -> Unit) {
    SettingRow(icon, label, Modifier.testTag(tag).clickable(onClick = onClick)) {
        Icon(Icons.Outlined.ChevronRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun <T> ChoiceRow(icon: ImageVector, label: Int, tag: String, current: T,
                          choices: List<Pair<T, Int>>, onSelect: (T) -> Unit) {
    var expanded by remember { mutableStateOf(false) }
    // У всплывающего окна свой контекст, поэтому переводим подписи на экране.
    val labels = choices.map { (value, id) -> value to stringResource(id) }
    SettingRow(icon, label, Modifier.testTag(tag).clickable { expanded = true }) {
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text((labels.find { it.first == current } ?: labels.first()).second,
                    color = MaterialTheme.colorScheme.onSurfaceVariant, style = MaterialTheme.typography.bodyMedium)
                Icon(Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            DropdownMenu(expanded, onDismissRequest = { expanded = false }) {
                labels.forEach { (value, text) ->
                    DropdownMenuItem(text = { Text(text) }, onClick = {
                        expanded = false
                        onSelect(value)
                    }, trailingIcon = {
                        if (current == value) Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary)
                    })
                }
            }
        }
    }
}

@Composable
private fun GoalRow(icon: ImageVector, label: Int, tag: String, value: String, display: String,
                    keyboard: KeyboardType, isValid: (String) -> Boolean, save: (String) -> Unit) {
    var draft by rememberSaveable { mutableStateOf<String?>(null) }
    SettingRow(icon, label, Modifier.testTag(tag).clickable { draft = value }) {
        Text(display, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Icon(Icons.Outlined.Edit, null, Modifier.size(18.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
    val input = draft ?: return
    val normalized = input.trim().replace(',', '.')
    val valid = isValid(normalized)
    val title = stringResource(when (label) {
        R.string.energy_goal -> R.string.daily_goal
        R.string.waist_target -> R.string.waist_target_cm
        else -> R.string.weight_target
    })
    val saveLabel = stringResource(R.string.save)
    val cancelLabel = stringResource(R.string.cancel)
    AlertDialog(onDismissRequest = { draft = null }, title = {
        Text(title)
    }, text = {
        OutlinedTextField(input, { draft = it }, singleLine = true, isError = !valid,
            keyboardOptions = KeyboardOptions(keyboardType = keyboard), modifier = Modifier.testTag("$tag.input"))
    }, confirmButton = {
        TextButton(enabled = valid, onClick = { save(normalized); draft = null }) { Text(saveLabel) }
    }, dismissButton = {
        TextButton(onClick = { draft = null }) { Text(cancelLabel) }
    })
}
