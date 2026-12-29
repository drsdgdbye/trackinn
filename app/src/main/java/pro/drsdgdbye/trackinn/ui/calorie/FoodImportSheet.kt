package pro.drsdgdbye.trackinn.ui.calorie

import android.content.ClipData
import android.content.ClipboardManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ContentPaste
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.ui.theme.*

@Composable
internal fun foodImportModel(): FoodImportViewModel = viewModel(
    viewModelStoreOwner = LocalActivityResultRegistryOwner.current as ViewModelStoreOwner,
    factory = FoodImportViewModel.Factory
)

@Composable
internal fun Modifier.foodActions(card: FoodCard, onClick: () -> Unit): Modifier {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val model = foodImportModel()
    val label = stringResource(R.string.card_copy)
    val russian = LocalConfiguration.current.locales[0].language == "ru"
    fun copy(): Boolean {
        return try {
            val text = model.encode(card, russian)
            requireNotNull(context.getSystemService(ClipboardManager::class.java)).setPrimaryClip(ClipData.newPlainText(label, text))
            haptics.performHapticFeedback(HapticFeedbackType.SegmentTick)
            if (Build.VERSION.SDK_INT < 33) Toast.makeText(context, R.string.card_copied, Toast.LENGTH_SHORT).show()
            true
        } catch (_: Exception) {
            Toast.makeText(context, if (card.ingredients.any { it.product == null }) R.string.missing_product
                else R.string.card_copy_error, Toast.LENGTH_LONG).show()
            false
        }
    }
    return combinedClickable(onClick = onClick, onDoubleClick = { copy() }).semantics {
        customActions = listOf(CustomAccessibilityAction(label, ::copy))
    }
}

@Composable
internal fun PasteFoodButton() {
    val model = foodImportModel()
    val context = LocalContext.current
    IconButton({
        val clip = context.getSystemService(ClipboardManager::class.java)?.primaryClip
        model.open(clip?.takeIf { it.itemCount == 1 }?.getItemAt(0)?.text?.toString().orEmpty().trim())
    }, enabled = !model.busy) {
        Icon(Icons.Outlined.ContentPaste, stringResource(R.string.card_paste), tint = MaterialTheme.colorScheme.primary)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FoodImportSheet(model: FoodImportViewModel) {
    val context = LocalContext.current
    model.message?.let { message ->
        LaunchedEffect(message) {
            Toast.makeText(context, message, Toast.LENGTH_LONG).show()
            model.consumed()
        }
    }
    val plan = model.plan ?: return
    val food = plan.resolved.food
    val dish = plan.card.dish
    ModalBottomSheet(onDismissRequest = { model.edit(null) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().padding(PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
            Text(stringResource(if (dish == null) R.string.card_product else R.string.card_recipe), style = MaterialTheme.typography.titleLarge)
            Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(CardGap)) {
                if (dish != null) {
                    Text(dish.name, style = MaterialTheme.typography.titleMedium)
                    Text(stringResource(R.string.card_yield, dishTypeLabel(dish.dishType), dish.cookedWeightGrams.formatted()))
                    if (plan.dishConflict) {
                        Text(stringResource(R.string.card_rename))
                        OutlinedTextField(plan.dishName, { model.edit(plan.copy(dishName = it)) }, Modifier.fillMaxWidth(),
                            label = { Text(stringResource(R.string.dish_name)) })
                    }
                }
                if (dish == null) Text(plan.card.products.single().name, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(if (food.milliliters) R.string.per_hundred_ml else R.string.per_hundred))
                NutritionPanel(requireNotNull(food.portion(100.0)))
                plan.matches.forEach { match ->
                    val p = match.incoming
                    val selected = plan.selected(match)
                    Column(Modifier.fillMaxWidth().cardSurface().padding(PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
                        val amounts = if (dish == null) "" else plan.card.ingredients.filter { it.product == p }.map {
                            it.portion.label(p.unit == "ML")
                        }.joinToString(" + ")
                        Text(listOf(if (selected.id == 0L) "+" else "✓", p.name, amounts).joinToString(" "))
                        if (dish != null && !match.conflict) ProductValues(R.string.card_received, p)
                        p.category?.let { Text(it) }
                        if (selected.id == 0L) NutritionWarning(p.nutritionCheck())
                        p.pieceSize?.let { Text(pieceLabel(it, p.unit == "ML")) }
                        p.barcode?.let { Text(it) }
                        if (match.conflict) {
                            val local = requireNotNull(match.local)
                            Text(stringResource(R.string.card_conflict, local.name), color = MaterialTheme.colorScheme.warning)
                            ProductValues(R.string.card_received, p)
                            ProductValues(R.string.card_local, local)
                            local.pieceSize?.let { Text(pieceLabel(it, local.unit == "ML")) }
                            if (match.canReuse && dish != null) Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(p in plan.reuse, { use ->
                                    model.edit(plan.copy(reuse = if (use) plan.reuse + p else plan.reuse - p))
                                })
                                Text(stringResource(R.string.card_reuse))
                            } else if (!match.canReuse) Text(stringResource(R.string.card_units))
                            else Text(stringResource(R.string.card_product_conflict))
                            if (match.occupiedCode && selected.id == 0L) Text(stringResource(R.string.card_no_code))
                        }
                        if (selected.id == 0L && (match.conflict || plan.matches.count { it.incoming.name.trim().equals(p.name.trim(), true) } > 1)) {
                            OutlinedTextField(plan.names[p] ?: match.suggestedName, { name ->
                                model.edit(plan.copy(names = plan.names + (p to name)))
                            }, Modifier.fillMaxWidth(), label = { Text(stringResource(R.string.product_name)) })
                        }
                    }
                }
                if (dish != null) Text(stringResource(R.string.card_count, plan.newProducts.size))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                OutlinedButton({ model.edit(null) }, Modifier.weight(1f), enabled = !model.busy) { Text(stringResource(R.string.cancel)) }
                Button(model::confirm, Modifier.weight(1f), enabled = !model.busy && plan.canSave) { Text(stringResource(R.string.add)) }
            }
        }
    }
}

@Composable
private fun ProductValues(label: Int, p: Product) {
    val basis = stringResource(if (p.unit == "ML") R.string.per_hundred_ml else R.string.per_hundred)
    Text("${stringResource(label)} · $basis: " + stringResource(R.string.calories_short, p.caloriesPer100.formatted()) +
        " · " + macroText(p.proteinPer100, p.fatPer100, p.carbsPer100))
}
