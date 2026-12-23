package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddCircle
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.MealItem
import pro.drsdgdbye.trackinn.domain.calorie.model.CalorieStats
import pro.drsdgdbye.trackinn.domain.settings.model.MacroGoal
import pro.drsdgdbye.trackinn.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalorieScreen(
    onSettings: () -> Unit,
    onAddMealClick: (mealType: String, date: Long) -> Unit = { _, _ -> },
    onDishListClick: () -> Unit = {},
    onProductListClick: () -> Unit = {},
    onHistoryClick: () -> Unit = {},
    viewModel: CalorieViewModel = viewModel()
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_START) {
                viewModel.refreshToday()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val daily by viewModel.meals.collectAsState()
    val meals = daily.meals
    val today by viewModel.today.collectAsState()
    val dateFormat = remember { SimpleDateFormat("dd.MM.yyyy", Locale.getDefault()) }
    val (caloriesDailyGoal, macroGoal) = viewModel.goals.collectAsState(initial = 2000 to MacroGoal()).value
    val (totalCalories, totalProtein, totalFat, totalCarbs) = daily.totals
    val progress = if (caloriesDailyGoal > 0) totalCalories.toFloat() / caloriesDailyGoal else 0f

    var editingItem by remember { mutableStateOf<MealItem?>(null) }
    var pendingDeleteId by rememberSaveable { mutableStateOf<Long?>(null) }

    Scaffold(
        topBar = {
            SectionBar(stringResource(R.string.calories_label), onSettings) {
                IconButton(
                    onClick = onHistoryClick,
                    modifier = Modifier.testTag("calorie.history")
                ) {
                    Icon(Icons.Default.BarChart, contentDescription = stringResource(R.string.calorie_history))
                }
            }
        },
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            val mealTypes = listOf(
                stringResource(R.string.meal_breakfast) to "BREAKFAST",
                stringResource(R.string.meal_lunch) to "LUNCH",
                stringResource(R.string.meal_snack) to "SNACK",
                stringResource(R.string.meal_dinner) to "DINNER"
            )
            LazyColumn(
                contentPadding = PaddingValues(horizontal = PageInset, vertical = CardGap),
                verticalArrangement = Arrangement.spacedBy(CardGap)
            ) {
                item {
                    SummaryCard(
                        dateFormat.format(Date(today)),
                        stringResource(R.string.calories_format, totalCalories.formatted(), caloriesDailyGoal),
                        Icons.Outlined.LocalFireDepartment,
                        detail = if (CalorieStats.isOverGoal(totalCalories, caloriesDailyGoal))
                            stringResource(R.string.calorie_over, (totalCalories - caloriesDailyGoal).formatted()) else null,
                        progress = progress
                    )
                    Spacer(Modifier.height(PageInset))
                    Column(verticalArrangement = Arrangement.spacedBy(CardGap)) {
                        if (macroGoal.enabled) MacroGoalProgress(listOf(totalProtein, totalFat, totalCarbs), macroGoal, caloriesDailyGoal)
                        else MacroBreakdown(totalProtein, totalFat, totalCarbs, showPercent = true)
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                        OutlinedButton(onClick = onProductListClick, shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("calorie.products")) {
                            Icon(Icons.Outlined.ShoppingCart, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(CardGap))
                            Text(stringResource(R.string.product_list))
                        }
                        OutlinedButton(onClick = onDishListClick, shape = MaterialTheme.shapes.medium,
                            modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("calorie.dishes")) {
                            Icon(Icons.Outlined.Restaurant, null, Modifier.size(18.dp))
                            Spacer(Modifier.width(CardGap))
                            Text(stringResource(R.string.dishes))
                        }
                    }
                }
                items(mealTypes, key = { it.second }) { (label, type) ->
                    val meal = meals.find { it.meal.type == type }
                    MealSection(
                        label = label,
                        mealType = type,
                        meal = meal,
                        onAddClick = { onAddMealClick(type, today) },
                        onItemEdit = { editingItem = it },
                        onItemDelete = { pendingDeleteId = it }
                    )
                }
            }
        }
    }

    meals.asSequence().flatMap { it.items.asSequence() }.firstOrNull { it.id == pendingDeleteId }?.let { item ->
        AlertDialog(
            onDismissRequest = { pendingDeleteId = null },
            title = { Text(stringResource(R.string.meal_item_delete_title)) },
            text = { Text(stringResource(R.string.meal_item_delete_message, item.name)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingDeleteId = null
                    viewModel.deleteItem(item.id)
                }, modifier = Modifier.testTag("calorie.item.delete.confirm")) {
                    Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteId = null }, modifier = Modifier.testTag("calorie.item.delete.cancel")) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    editingItem?.let { item ->
        EditMealItemDialog(
            item = item,
            onDismiss = { editingItem = null },
            onSave = { name, newWeight ->
                viewModel.updateItem(item, name, newWeight)
                editingItem = null
            }
        )
    }
}

@Composable
private fun MealSection(
    label: String,
    mealType: String,
    meal: pro.drsdgdbye.trackinn.domain.calorie.model.MealWithItems?,
    onAddClick: () -> Unit,
    onItemEdit: (MealItem) -> Unit,
    onItemDelete: (Long) -> Unit
) {
    var expanded by rememberSaveable { mutableStateOf(true) }
    val hasItems = !meal?.items.isNullOrEmpty()
    val toggleLabel = stringResource(if (expanded) R.string.meal_collapse else R.string.meal_expand, label)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .cardSurface()
            .padding(start = PageInset, end = CardGap, top = 4.dp, bottom = 4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier.weight(1f).heightIn(min = 48.dp)
                    .testTag("calorie.meal.${mealType.lowercase()}.toggle")
                    .clickable(enabled = hasItems, role = Role.Button, onClickLabel = toggleLabel) { expanded = !expanded },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(CardGap)
            ) {
                if (hasItems) Icon(
                    if (expanded) Icons.Outlined.KeyboardArrowDown else Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null
                )
                Text(label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            }
            IconButton(
                onClick = onAddClick,
                modifier = Modifier.testTag("calorie.meal.${mealType.lowercase()}.add")
            ) {
                Icon(Icons.Default.AddCircle, contentDescription = stringResource(R.string.add), tint = MaterialTheme.colorScheme.primary)
            }
        }
        if (!expanded || meal == null || meal.items.isEmpty()) return@Column
        HorizontalDivider()

        meal.items.forEachIndexed { index, item ->
            key(item.id) {
                MealItemRow(item, onEdit = { onItemEdit(item) }, onDelete = { onItemDelete(item.id) })
            }
            if (index < meal.items.lastIndex) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            }
        }
    }
}

@Composable
private fun MealItemRow(item: MealItem, onEdit: () -> Unit, onDelete: () -> Unit) {
    val deleteLabel = stringResource(R.string.delete)
    val editLabel = stringResource(R.string.meal_item_edit)
    SwipeActionRow(Icons.Outlined.Edit, onEdit, onDelete) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("calorie.item.${item.id}.row")
                    .cardSurface()
                    .semantics {
                        customActions = listOf(
                            CustomAccessibilityAction(editLabel) { onEdit(); true },
                            CustomAccessibilityAction(deleteLabel) { onDelete(); true }
                        )
                    }
                    .padding(vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f).padding(end = CardGap)) {
                    Text(item.name, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        "${item.weight} ${stringResource(if (item.milliliters) R.string.ml_short else R.string.gram_short)}   ·   " +
                            macroText(item.protein, item.fat, item.carbs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Text(
                    stringResource(R.string.calories_short, item.calories.formatted()),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(end = CardGap)
                )
            }
    }
}

@Composable
private fun EditMealItemDialog(
    item: MealItem,
    onDismiss: () -> Unit,
    onSave: (String, Int) -> Unit
) {
    var name by rememberSaveable(item.id) { mutableStateOf(item.name) }
    var weightText by rememberSaveable(item.id) { mutableStateOf(item.weight.toString()) }
    val weight = weightText.toIntOrNull()

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(item.name) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(CardGap)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(stringResource(R.string.product_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("calorie.item.edit.name")
                )
                OutlinedTextField(
                    value = weightText,
                    onValueChange = { weightText = it },
                    label = { Text(stringResource(if (item.milliliters) R.string.volume_ml else R.string.weight_gram)) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("calorie.item.edit.weight")
                )
                if (weight != null && weight > 0) {
                    val preview = if (weight == item.weight) item else item.resized(weight)
                    Text(
                        stringResource(R.string.approx_calories, preview.calories.formatted()),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                    Text(
                        macroText(preview.protein, preview.fat, preview.carbs),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 2.dp)
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    if (name.isNotBlank() && weight != null && weight > 0) onSave(name, weight)
                },
                enabled = name.isNotBlank() && weight != null && weight > 0,
                modifier = Modifier.testTag("calorie.item.edit.save")
            ) {
                Text(stringResource(R.string.save))
            }
        },
        dismissButton = {
            TextButton(
                    onClick = onDismiss,
                    modifier = Modifier.testTag("calorie.item.edit.cancel")
                ) {
                    Text(stringResource(R.string.cancel))
            }
        }
    )
}
