package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.ui.theme.*

internal val dishTypes = mapOf(
    "SOUP" to R.string.dish_type_soup, "MAIN" to R.string.dish_type_main,
    "SIDE" to R.string.dish_type_side, "SALAD" to R.string.dish_type_salad,
    "DESSERT" to R.string.dish_type_dessert, "SNACK" to R.string.dish_type_snack,
    "DRINK" to R.string.dish_type_drink, "OTHER" to R.string.dish_type_other
)

@Composable
internal fun dishTypeLabel(type: String) = dishTypes[type]?.let { stringResource(it) } ?: type

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DishListScreen(onBack: () -> Unit, onAddClick: () -> Unit, onDishClick: (Long) -> Unit, viewModel: DishListViewModel) {
    var query by rememberSaveable { mutableStateOf("") }
    var category by rememberSaveable { mutableStateOf<String?>(null) }
    val page by viewModel.page.collectAsState()
    val history = foodQueries()
    val list = rememberLazyListState()
    LaunchedEffect(query, category) {
        viewModel.request.value = viewModel.request.value.copy(query = query, category = category)
    }
    val filtered = page?.takeIf { it.request.query == query && it.request.category == category }?.results
    Scaffold(topBar = {
        TopAppBar(title = { Text(stringResource(R.string.my_dishes)) }, navigationIcon = {
            IconButton(onBack, Modifier.testTag("dish.list.back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
            }
        }, actions = { PasteFoodButton() })
    }, bottomBar = { EditorBottomBar(stringResource(R.string.create_dish), "dish.list.add", add = true, onClick = onAddClick) }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = PageInset)) {
            OutlinedTextField(query, { query = it; list.requestScrollToItem(0) }, Modifier.fillMaxWidth().testTag("dish.list.search"), singleLine = true,
                placeholder = { Text(stringResource(R.string.search_dish)) }, leadingIcon = { Icon(Icons.Outlined.Search, null) },
                trailingIcon = { if (query.isNotBlank()) IconButton({ query = ""; list.requestScrollToItem(0) }, Modifier.testTag("dish.list.search.clear")) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.clear))
                } })
            LazyRow(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                item { FilterChip(category == null, { category = null; list.requestScrollToItem(0) }, { Text(stringResource(R.string.filter_all)) }, Modifier.testTag("dish.list.filter.all")) }
                items(dishTypes.keys.toList()) { type ->
                    FilterChip(category == type, { category = if (category == type) null else type; list.requestScrollToItem(0) },
                        { Text(dishTypeLabel(type)) }, Modifier.testTag("dish.list.filter.${type.lowercase()}"))
                }
            }
            if (query.isBlank()) FoodQueryHistory(history) { query = it; list.requestScrollToItem(0) }
            else if (filtered != null) FoodResultCount(filtered.size)
            if (filtered == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            else if (filtered.isEmpty()) EmptyHint(stringResource(if (query.isBlank() && category == null) R.string.recipe_hint else R.string.food_not_found))
            LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(CardGap)) {
                if (filtered?.firstOrNull()?.match?.approximate == true) item { SimilarResults() }
                items(filtered.orEmpty(), key = { it.card.dish!!.id }) { result ->
                    val dish = requireNotNull(result.card.dish)
                    FoodRow(result.card, dishTypeLabel(dish.dishType) + " · " + stringResource(R.string.ingredient_count, result.card.ingredients.size),
                        "dish.list.item.${dish.id}.row", result.match) {
                        history.record(query)
                        onDishClick(dish.id)
                    }
                }
            }
        }
    }
}
