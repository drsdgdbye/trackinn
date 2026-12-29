package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.NutritionCheck
import pro.drsdgdbye.trackinn.domain.calorie.model.NutritionIssue
import pro.drsdgdbye.trackinn.ui.theme.warning

@Composable
internal fun NutritionWarning(check: NutritionCheck, portion: Boolean = false) {
    val colors = MaterialTheme.colorScheme
    if (check.issue == NutritionIssue.EXCESS_MASS) {
        Text(stringResource(if (portion) R.string.portion_mass else R.string.nutrition_mass, check.mass.formatted()),
            color = colors.error, style = MaterialTheme.typography.titleSmall)
    }
    val issue = check.calorieIssue ?: return
    val color = if (issue == NutritionIssue.LARGE_MISMATCH) colors.warning else colors.onSurfaceVariant
    val difference = check.percent?.takeIf { it.isFinite() }?.let { stringResource(R.string.macro_percent, it.formatted()) }
        ?: stringResource(R.string.calories_short, check.difference.formatted())
    Text(stringResource(R.string.nutrition_difference, check.nutrients.calories.formatted(), check.energy.formatted(), difference),
        color = color, style = if (issue == NutritionIssue.MISMATCH) MaterialTheme.typography.bodySmall else MaterialTheme.typography.titleSmall)
}
