package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.remember
import java.text.NumberFormat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.settings.model.MacroGoal
import pro.drsdgdbye.trackinn.ui.theme.*

@Composable
internal fun Double.formatted(): String {
    val locale = LocalConfiguration.current.locales[0]
    val format = remember(locale) {
        NumberFormat.getNumberInstance(locale).apply {
            maximumFractionDigits = 2
            isGroupingUsed = false
        }
    }
    return format.format(this)
}

@Composable
internal fun macroText(protein: Double, fat: Double, carbs: Double) =
    stringResource(R.string.macros_format, protein.formatted(), fat.formatted(), carbs.formatted())

internal val macroLabels = listOf(R.string.macro_protein, R.string.macro_fat, R.string.macro_carbs)

@Composable
private fun macroColors() = with(MaterialTheme.colorScheme) { listOf(proteinColor, fatColor, carbsColor) }

@Composable
internal fun MacroSegments(weights: List<Double>, progress: List<Float> = listOf(1f, 1f, 1f)) {
    val colors = macroColors()
    val track = MaterialTheme.colorScheme.outlineVariant
    Row(Modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        weights.forEachIndexed { index, weight ->
            if (weight.toFloat() > 0) {
                Box(Modifier.weight(weight.toFloat()).fillMaxHeight().clip(CircleShape).background(track)) {
                    Box(Modifier.fillMaxWidth(progress[index]).fillMaxHeight().background(colors[index], CircleShape))
                }
            }
        }
    }
}

@Composable
internal fun MacroGoalProgress(values: List<Double>, goal: MacroGoal, calories: Int) {
    val targets = goal.grams(calories)
    val colors = macroColors()
    val scheme = MaterialTheme.colorScheme
    MacroSegments(goal.percentages.map(Int::toDouble), values.zip(targets) { value, target ->
        if (target > 0) (value / target).coerceIn(0.0, 1.0).toFloat() else 0f
    })
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(CardGap)) {
        macroLabels.forEachIndexed { i, label ->
            val delta = values[i] - targets[i]
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(Modifier.size(8.dp).background(colors[i], CircleShape))
                    Text(stringResource(label), style = MaterialTheme.typography.bodySmall)
                }
                Text(stringResource(R.string.macro_grams_pair, values[i].formatted(), targets[i].formatted()),
                    style = MaterialTheme.typography.titleSmall)
                Text(stringResource(R.string.macro_grams, delta.signed()), style = MaterialTheme.typography.bodySmall,
                    color = when {
                        delta >= .005 -> scheme.warning
                        delta <= -.005 -> scheme.onSurfaceVariant
                        else -> scheme.success
                    })
            }
        }
    }
}

@Composable
internal fun Double.signed(): String = when {
    this >= .005 -> "+${formatted()}"
    this <= -.005 -> "−${(-this).formatted()}"
    else -> "0"
}

@Composable
internal fun MacroBreakdown(protein: Double, fat: Double, carbs: Double, showPercent: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    val macros = listOf(
        Triple(protein, colors.proteinColor, R.string.protein_short_label),
        Triple(fat, colors.fatColor, R.string.fat_short_label),
        Triple(carbs, colors.carbsColor, R.string.carbs_short_label)
    )
    val total = macros.sumOf { it.first }
    Row(Modifier.fillMaxWidth().height(8.dp), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
        if (total == 0.0) Box(Modifier.fillMaxSize().background(colors.outlineVariant, CircleShape))
        else macros.forEach { (grams, color, _) ->
            if (grams.toFloat() > 0) Box(Modifier.weight(grams.toFloat()).fillMaxHeight().background(color, CircleShape))
        }
    }
    Row(Modifier.fillMaxWidth()) {
        macros.forEach { (grams, color, label) ->
            Column(Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(8.dp).background(color, CircleShape))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(label), style = MaterialTheme.typography.bodySmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(grams.formatted(), style = MaterialTheme.typography.titleMedium)
                    if (showPercent && total > 0) {
                        Text(stringResource(R.string.stat_percent, (grams * 100L / total).toInt()),
                            Modifier.padding(start = CardGap), color = colors.onSurfaceVariant,
                            style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }
}
