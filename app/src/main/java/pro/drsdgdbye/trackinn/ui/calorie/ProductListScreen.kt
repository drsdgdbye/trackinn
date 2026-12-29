package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.foundation.clickable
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.FoodName
import pro.drsdgdbye.trackinn.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductListScreen(onBack: () -> Unit, onProductClick: (Long) -> Unit, onAddClick: (String) -> Unit,
                      createdId: Long?, onConsumed: () -> Unit, viewModel: ProductListViewModel, onScan: () -> Unit) {
    val input by viewModel.input.collectAsState()
    var checking by rememberSaveable { mutableStateOf(false) }
    if (checking) {
        androidx.activity.compose.BackHandler { checking = false }
        val issues by viewModel.issues.collectAsState()
        Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.check_nutrition)) }, navigationIcon = {
            IconButton({ checking = false }) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        }) }) { padding ->
            LazyColumn(Modifier.fillMaxSize().padding(padding), contentPadding = PaddingValues(PageInset),
                verticalArrangement = Arrangement.spacedBy(CardGap)) {
                item {
                    when {
                        issues == null -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        issues.isNullOrEmpty() -> Text(stringResource(R.string.nutrition_ok))
                        else -> FoodResultCount(issues.orEmpty().size)
                    }
                }
                items(issues.orEmpty(), key = { it.first.id }) { (product, check) ->
                    Column(Modifier.fillMaxWidth().cardSurface().clickable { onProductClick(product.id) }.padding(PageInset)) {
                        Text(product.name, style = MaterialTheme.typography.titleMedium)
                        NutritionWarning(check)
                    }
                }
            }
        }
        return
    }
    val history = foodQueries()
    val filter = input.first
    val page by viewModel.page.collectAsState()
    val categories by viewModel.categories.collectAsState()
    var categoryOpen by remember { mutableStateOf(false) }
    var sortOpen by remember { mutableStateOf(false) }
    val list = rememberLazyListState()
    val current = page?.takeIf { with(it.request) { CatalogFilter(query, category, recent) == filter } }
    val empty = current?.results?.isEmpty() == true
    val name = filter.query.trim()
    LaunchedEffect(createdId, current) {
        if (createdId != null) {
            if (filter != CatalogFilter()) {
                viewModel.filter(CatalogFilter())
                return@LaunchedEffect
            }
            if (current == null || current.results.none { it.card.products.single().id == createdId }) return@LaunchedEffect
            list.requestScrollToItem(0)
            onConsumed()
        }
    }
    fun update(next: CatalogFilter) {
        list.requestScrollToItem(0)
        viewModel.filter(next)
    }
    Scaffold(Modifier.imePadding(), topBar = {
        TopAppBar(title = { Text(stringResource(R.string.product_list)) }, navigationIcon = {
            IconButton(onBack, Modifier.testTag("product.list.back")) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
        }, actions = {
            IconButton({ checking = true }) { Icon(Icons.Outlined.FactCheck, stringResource(R.string.check_nutrition)) }
            PasteFoodButton()
        })
    }, bottomBar = {
        EditorBottomBar(if (empty && name.isNotEmpty()) stringResource(R.string.create_product_format, name)
            else stringResource(R.string.create_product), "product.list.add", add = true) { onAddClick(name) }
    }) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).padding(horizontal = PageInset), verticalArrangement = Arrangement.spacedBy(CardGap)) {
            OutlinedTextField(filter.query, { update(filter.copy(query = it)) }, Modifier.fillMaxWidth().testTag("product.list.search"),
                singleLine = true, placeholder = { Text(stringResource(R.string.search_product_hint)) },
                leadingIcon = { Icon(Icons.Outlined.Search, null) }, trailingIcon = {
                    Row {
                        if (filter.query.isNotEmpty()) IconButton({ update(filter.copy(query = "")) }) {
                            Icon(Icons.Outlined.Close, stringResource(R.string.clear))
                        }
                        BarcodeButton(onScan)
                    }
                })
            Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                FilterChip(filter.category != null, { categoryOpen = true }, modifier = Modifier.weight(1f).testTag("product.list.category"),
                    label = { Text(filter.category?.ifEmpty { stringResource(R.string.uncategorized) } ?: stringResource(R.string.all_categories),
                        maxLines = 1, overflow = TextOverflow.Ellipsis) }, trailingIcon = { Icon(Icons.Outlined.ExpandMore, null) })
                Box {
                    FilterChip(false, { sortOpen = true }, modifier = Modifier.testTag("product.list.sort"),
                        label = { Text(stringResource(if (filter.recent) R.string.recent_products else R.string.alphabetical)) },
                        trailingIcon = { Icon(Icons.Outlined.ExpandMore, null) })
                    DropdownMenu(sortOpen, { sortOpen = false }) {
                        listOf(true, false).forEach { recent ->
                            DropdownMenuItem(text = { Text(stringResource(if (recent) R.string.recent_products else R.string.alphabetical)) },
                                onClick = { sortOpen = false; update(filter.copy(recent = recent)) })
                        }
                    }
                }
            }
            if (name.isEmpty()) FoodQueryHistory(history) { update(filter.copy(query = it)) }
            else if (current != null) FoodResultCount(current.total)
            if (empty) EmptyHint(stringResource(R.string.product_empty))
            if (current == null) LinearProgressIndicator(Modifier.fillMaxWidth())
            LazyColumn(state = list, verticalArrangement = Arrangement.spacedBy(CardGap)) {
                if (current?.results?.firstOrNull()?.match?.approximate == true) item { SimilarResults() }
                items(current?.results.orEmpty(), key = { it.card.products.single().id }) { result ->
                    val product = result.card.products.single()
                    FoodRow(result.card, product.category.orEmpty(), "product.list.item.${product.id}.row", result.match) {
                        history.record(name)
                        onProductClick(product.id)
                    }
                }
                if (current?.more == true) item {
                    LaunchedEffect(current.results.size) { viewModel.more() }
                    LinearProgressIndicator(Modifier.fillMaxWidth())
                }
            }
        }
    }
    if (categoryOpen) CategoryPicker(categories, filter.category, true, { categoryOpen = false }) {
        categoryOpen = false
        update(filter.copy(category = it))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CategoryPicker(categories: List<String>, current: String?, catalog: Boolean, dismiss: () -> Unit, select: (String?) -> Unit) {
    var query by rememberSaveable { mutableStateOf("") }
    val name = query.trim()
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxHeight(.8f).imePadding().padding(horizontal = PageInset)) {
            Text(stringResource(R.string.category_title), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth().padding(vertical = CardGap).testTag("category.search"),
                placeholder = { Text(stringResource(R.string.search_category)) }, singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null) })
            LazyColumn {
                if (!catalog && name.isNotEmpty() && categories.none { it.equals(name, true) }) item {
                    TextButton({ select(name) }) { Text(stringResource(R.string.create_category, name)) }
                }
                val options = buildList<String?> {
                    if (name.isEmpty()) {
                        if (catalog) add(null)
                        add("")
                    }
                    val terms = FoodName(name).parts
                    addAll(categories.filter { category ->
                        val normalized = FoodName(category).normalized
                        terms.all { it in normalized }
                    })
                }
                items(options) { category ->
                    ListItem(modifier = Modifier.clickable { select(category) }, headlineContent = {
                        Text(category?.ifEmpty { stringResource(R.string.uncategorized) } ?: stringResource(R.string.all_categories))
                    }, trailingContent = { if (category == current) Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary) })
                }
            }
        }
    }
}
