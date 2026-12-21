package pro.drsdgdbye.trackinn.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.settings.model.MacroGoal
import pro.drsdgdbye.trackinn.ui.calorie.MacroSegments
import pro.drsdgdbye.trackinn.ui.calorie.formatted
import pro.drsdgdbye.trackinn.ui.calorie.macroLabels
import pro.drsdgdbye.trackinn.ui.theme.*

@Composable
internal fun MacroGoalSettings(saved: MacroGoal, calories: Int, onSave: (MacroGoal) -> Unit) {
    var pending by remember { mutableStateOf<MacroGoal?>(null) }
    var draft by rememberSaveable { mutableStateOf<ArrayList<String>?>(null) }
    LaunchedEffect(saved, pending) { if (pending == saved) pending = null }
    val goal = pending ?: saved
    val fields = draft ?: goal.percentages.map(Int::toString)
    val parsed = fields.map { it.toIntOrNull() }
    val total = parsed.sumOf { it ?: 0 }
    val valid = parsed.none { it == null } && total == 100

    Row(Modifier.fillMaxWidth().testTag("settings.macro.enabled")
        .toggleable(goal.enabled, role = Role.Switch) { enabled ->
            draft = null
            goal.copy(enabled = enabled).also { pending = it; onSave(it) }
        }.padding(horizontal = PageInset, vertical = CardGap), verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(R.string.macro_goal), Modifier.weight(1f))
        Switch(goal.enabled, onCheckedChange = null)
    }
    AnimatedVisibility(goal.enabled) {
        Column(Modifier.padding(PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
            Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                val grams = goal.grams(calories)
                macroLabels.forEachIndexed { index, label ->
                    Column(Modifier.weight(1f)) {
                        val name = stringResource(label)
                        Text(name, style = MaterialTheme.typography.bodySmall)
                        OutlinedTextField(fields[index], { text ->
                            if (text.isEmpty() || (text.length <= 3 && text.all { it in '0'..'9' } && text.toInt() <= 100)) {
                                val updated = ArrayList(fields).apply { set(index, text) }
                                val numbers = updated.map { it.toIntOrNull() }
                                if (numbers.all { it != null } && numbers.sumOf { it ?: 0 } == 100) {
                                    val next = MacroGoal(true, numbers[0]!!, numbers[1]!!, numbers[2]!!)
                                    draft = null
                                    pending = next
                                    onSave(next)
                                } else draft = updated
                            }
                        }, Modifier.fillMaxWidth().testTag("settings.macro.$index").semantics { contentDescription = name }, singleLine = true,
                            suffix = { Text("%") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            isError = !valid)
                        if (valid) Text(stringResource(R.string.macro_grams, grams[index].formatted()),
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (valid) MacroSegments(goal.percentages.map(Int::toDouble))
            Text(stringResource(R.string.macro_total, total), style = MaterialTheme.typography.bodySmall)
            if (!valid) Text(when {
                parsed.any { it == null } -> stringResource(R.string.macro_fill)
                total < 100 -> stringResource(R.string.macro_add_percent, 100 - total)
                else -> stringResource(R.string.macro_remove_percent, total - 100)
            }, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
        }
    }
}
