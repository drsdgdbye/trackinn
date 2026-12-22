package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.ui.theme.*

@Composable
internal fun NutritionPanel(value: Nutrients) {
    Column(Modifier.fillMaxWidth().cardSurface().padding(PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
        Text(stringResource(R.string.calories_short, value.calories.formatted()), style = MaterialTheme.typography.titleLarge)
        MacroBreakdown(value.protein, value.fat, value.carbs)
    }
}

@Composable
internal fun SimilarResults() = Text(stringResource(R.string.search_similar), style = MaterialTheme.typography.titleMedium)

@Composable
internal fun FoodRow(card: FoodCard, detail: String, tag: String, match: FoodMatch? = null, onClick: () -> Unit) {
    val food = card.food
    val nutrients = food.portion(100)
    Column(Modifier.fillMaxWidth().cardSurface().testTag(tag).foodActions(card, onClick).padding(PageInset),
        verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(CardGap)) {
            val highlight = SpanStyle(color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            Text(buildAnnotatedString {
                append(food.name)
                match?.ranges?.forEach { if (it.last < food.name.length) addStyle(highlight, it.first, it.last + 1) }
            }, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            if (nutrients != null) Text(stringResource(R.string.calories_short, nutrients.calories.formatted()),
                color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
        }
        if (detail.isNotBlank()) Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!match?.ingredients.isNullOrEmpty()) Text(stringResource(R.string.search_contains, match!!.ingredients.joinToString()),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
        if (nutrients == null) Text(stringResource(R.string.missing_product), color = MaterialTheme.colorScheme.error)
        else Text(macroText(nutrients.protein, nutrients.fat, nutrients.carbs) +
            "  ·  " + stringResource(if (food.milliliters) R.string.per_hundred_ml else R.string.per_hundred), style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
internal fun RecipeRow(recipe: Recipe, tag: String, onClick: () -> Unit) {
    FoodRow(FoodCard(recipe), dishTypeLabel(recipe.dish.dishType) + "  ·  " +
        stringResource(R.string.ingredient_count, recipe.ingredients.size), tag, onClick = onClick)
}

@Composable
internal fun FoodPicker(
    onProduct: (Product) -> Unit,
    onCreateProduct: (String) -> Unit,
    productId: Long?,
    productConsumed: () -> Unit,
    onScan: () -> Unit,
    recipes: List<Recipe> = emptyList(),
    onRecipe: ((Food) -> Unit)? = null,
    onCreateDish: (() -> Unit)? = null,
    recent: List<MealItem> = emptyList(),
    mealType: String? = null,
    onSearchResult: ((Food, Int?) -> Unit)? = null,
    search: ProductSearchViewModel = viewModel(factory = ProductSearchViewModel.Factory)
) {
    val ingredient = onRecipe == null
    val prefix = if (ingredient) "dish.editor" else "addmeal"
    val input by search.input.collectAsState()
    val page by search.page.collectAsState()
    val focus = remember { FocusRequester() }
    var filter by rememberSaveable { mutableIntStateOf(R.string.filter_all) }
    val list = rememberLazyListState()
    val history = foodQueries()
    val selectedFilter = when (filter) {
        R.string.product_list -> FoodFilter.PRODUCTS
        R.string.dishes -> FoodFilter.DISHES
        else -> FoodFilter.ALL
    }
    LaunchedEffect(selectedFilter, mealType) { search.scope(selectedFilter, !ingredient, mealType) }
    val current = page?.takeIf { it.request.copy(limit = input.limit) == input && input.filter == selectedFilter && input.dishes == !ingredient }
    val results = current?.results.orEmpty()
    val recentItems = if (onRecipe == null || input.query.isNotBlank()) emptyList() else recent.filter {
        when (filter) {
            R.string.product_list -> it.compositeDishId == null
            R.string.dishes -> it.compositeDishId != null
            else -> true
        }
    }.take(20)
    val recentDishIds = recentItems.mapNotNull { it.compositeDishId }.toSet()
    val visibleRecipes = if (input.query.isBlank() && !ingredient && filter != R.string.product_list)
        recipes.filterNot { it.dish.id in recentDishIds } else emptyList()
    LaunchedEffect(productId) {
        if (productId != null) {
            search.savedProduct(productId)?.let(onProduct)
            productConsumed()
        } else if (ingredient) focus.requestFocus()
    }
    Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
        OutlinedTextField(input.query, { search.search(it); list.requestScrollToItem(0) }, singleLine = true,
            modifier = Modifier.fillMaxWidth().focusRequester(focus).testTag("$prefix.search"),
            placeholder = { Text(stringResource(if (ingredient) R.string.search_product_hint else R.string.search_product)) },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            trailingIcon = {
                Row {
                    if (input.query.isNotEmpty()) IconButton({ search.search(""); list.requestScrollToItem(0) }) {
                        Icon(Icons.Outlined.Close, stringResource(R.string.clear))
                    }
                    BarcodeButton(onScan)
                }
            })
        if (input.query.isBlank()) FoodQueryHistory(history) { search.search(it); list.requestScrollToItem(0) }
        else if (ingredient && current != null) FoodResultCount(current.total)
        if (!ingredient) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(CardGap)) {
            listOf(R.string.filter_all, R.string.product_list, R.string.dishes).forEach { label ->
                val count = if (input.query.isBlank() || current == null) null else when (label) {
                    R.string.product_list -> current.productCount
                    R.string.dishes -> current.dishCount
                    else -> current.total
                }
                FilterChip(filter == label, { filter = label; list.requestScrollToItem(0) }, label = {
                    Text(stringResource(label) + (count?.let { " · $it" } ?: ""))
                })
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
            OutlinedButton({ onCreateProduct(input.query.trim()) }, Modifier.weight(1f).testTag("$prefix.create.product"),
                shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(CardGap)) {
                Icon(Icons.Outlined.Add, null)
                Text(stringResource(R.string.new_product))
            }
            if (onCreateDish != null) OutlinedButton(onCreateDish, Modifier.weight(1f).testTag("addmeal.create.dish"),
                shape = MaterialTheme.shapes.medium, contentPadding = PaddingValues(CardGap)) {
                Icon(Icons.Outlined.Add, null)
                Text(stringResource(R.string.new_dish))
            }
        }
        LazyColumn(Modifier.weight(1f), state = list, verticalArrangement = Arrangement.spacedBy(CardGap), contentPadding = PaddingValues(bottom = PageInset)) {
            if (recentItems.isNotEmpty() && onRecipe != null) {
                item { Text(stringResource(R.string.recent_meal_items), style = MaterialTheme.typography.titleMedium) }
                items(recentItems, key = { "recent:${it.id}" }) { entry ->
                    Column(Modifier.fillMaxWidth().cardSurface().clickable { onRecipe(Food(entry)) }.padding(PageInset),
                        verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                            Text(entry.name, Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                            Text(stringResource(R.string.calories_short, entry.calories.formatted()), color = MaterialTheme.colorScheme.primary)
                        }
                        val unit = stringResource(if (entry.milliliters) R.string.ml_short else R.string.gram_short)
                        Text(stringResource(R.string.recent_meal_portion, entry.weight, unit), style = MaterialTheme.typography.bodySmall)
                        Text(macroText(entry.protein, entry.fat, entry.carbs), style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (onRecipe != null && filter != R.string.product_list) {
                items(visibleRecipes, key = { "dish${it.dish.id}" }) { recipe ->
                    RecipeRow(recipe, "addmeal.result.dish.${recipe.dish.id}") { onRecipe(recipe.food) }
                }
            }
            if (results.firstOrNull()?.match?.approximate == true) item { SimilarResults() }
            items(results, key = { it.card.dish?.let { d -> "dish${d.id}" } ?: it.card.products.single().id }) { result ->
                val card = result.card
                val dish = card.dish
                val product = if (dish == null) card.products.single() else null
                val tag = when {
                    dish != null -> "addmeal.result.dish.${dish.id}"
                    ingredient -> "dish.editor.search.result.${product?.id}"
                    else -> "addmeal.result.product.${product?.id}"
                }
                val weight = result.match.lastWeight.takeUnless { ingredient }
                val detail = when {
                    weight != null -> stringResource(R.string.recent_meal_portion, weight,
                        stringResource(if (card.food.milliliters) R.string.ml_short else R.string.gram_short))
                    dish != null -> dishTypeLabel(dish.dishType) + " · " + stringResource(R.string.ingredient_count, card.ingredients.size)
                    result.match.rank == -1 -> product?.barcode.orEmpty()
                    else -> product?.category.orEmpty()
                }
                FoodRow(card, detail, tag, result.match) {
                    history.record(input.query)
                    if (onSearchResult != null) onSearchResult(card.food, weight) else product?.let(onProduct)
                }
            }
            if (current?.more == true) item {
                LaunchedEffect(current.request) { if (current.request == input) search.more() }
            }
            if (input.query.isNotBlank() && current == null) {
                item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
            } else if (recentItems.isEmpty() && visibleRecipes.isEmpty() && results.isEmpty()) {
                item { EmptyHint(stringResource(if (input.query.isBlank() && filter != R.string.dishes) R.string.search_hint else R.string.food_not_found)) }
            }
        }
    }
}

@Composable
internal fun FoodQuantity(
    food: Food, initial: Int, confirm: String, onConfirm: (Int) -> Unit,
    more: ((Int) -> Unit)? = null, back: (() -> Unit)? = null, busy: Boolean = false, failed: Boolean = false
) {
    var text by rememberSaveable(food, initial) { mutableStateOf(initial.toString()) }
    val grams = text.toIntOrNull() ?: 0
    val value = food.portion(grams)
    val dish = food.dishId != null && food.previousPortion == null
    Column(Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(PageInset),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (back != null) IconButton(back) { Icon(Icons.Outlined.ChevronLeft, stringResource(R.string.back)) }
            Text(food.name, style = MaterialTheme.typography.titleLarge)
        }
        if (food.total == null || food.cookedGrams <= 0) {
            EmptyHint(stringResource(R.string.missing_product))
            return@Column
        }
        if (food.previousPortion != null) {
            val unit = stringResource(if (food.milliliters) R.string.ml_short else R.string.gram_short)
            Text(stringResource(R.string.recent_meal_portion, food.previousPortion.weight, unit))
        } else if (dish) Text(stringResource(R.string.full_weight, food.cookedGrams))
        else Text(stringResource(if (food.milliliters) R.string.calories_per_100ml else R.string.calories_per_100g, food.total.calories.formatted()), color = MaterialTheme.colorScheme.onSurfaceVariant)
        OutlinedTextField(text, { text = it }, Modifier.fillMaxWidth().testTag(if (back == null) "addmeal.weight" else "dish.editor.quantity"),
            singleLine = true, label = { Text(stringResource(if (food.milliliters) R.string.volume_ml else R.string.weight_gram)) }, isError = value == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
        Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
            val choices = when {
                dish -> listOf(4, 3, 2, 1)
                food.milliliters -> listOf(100, 200, 250, 500)
                else -> listOf(50, 100, 200, 500)
            }
            choices.forEachIndexed { index, choice ->
                val amount = if (dish) ((food.cookedGrams.toLong() + choice / 2) / choice).coerceAtLeast(1).toInt() else choice
                val label = if (dish) listOf("¼", "⅓", "½", stringResource(R.string.whole_dish))[index]
                    else "$choice ${stringResource(if (food.milliliters) R.string.ml_short else R.string.gram_short)}"
                FilterChip(grams == amount, { text = amount.toString() }, label = { Text(label) })
            }
        }
        if (value != null) NutritionPanel(value) else Text(stringResource(if (food.milliliters) R.string.positive_ml else R.string.positive_grams), color = MaterialTheme.colorScheme.error)
        if (failed) Text(stringResource(R.string.food_error), color = MaterialTheme.colorScheme.error)
        Button({ onConfirm(grams) }, enabled = !busy && value != null, shape = MaterialTheme.shapes.medium,
            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp).testTag(if (back == null) "addmeal.confirm" else "dish.editor.quantity.confirm")) {
            Text(confirm)
        }
        if (more != null) TextButton({ more(grams) }, Modifier.fillMaxWidth(), enabled = value != null) {
            Text(stringResource(R.string.add_another))
        }
    }
}
