package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.runtime.remember
import java.text.NumberFormat
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pro.drsdgdbye.trackinn.R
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
