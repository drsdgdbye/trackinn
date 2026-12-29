package pro.drsdgdbye.trackinn.ui.calorie

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.usecase.DishSaveResult.Error
import pro.drsdgdbye.trackinn.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DishEditorScreen(dishId: Long, fromMeal: Boolean, onBack: () -> Unit, onSaved: (Long) -> Unit, viewModel: DishEditorViewModel,
                     onCreateProduct: (String) -> Unit, productId: Long?, productConsumed: () -> Unit, onScan: () -> Unit,
                     onEditProduct: (Long) -> Unit) {
    val draft by viewModel.draft.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val error by viewModel.error.collectAsState()
    var discard by rememberSaveable { mutableStateOf(false) }
    var delete by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var picking by rememberSaveable { mutableStateOf(false) }
    var editing by rememberSaveable { mutableStateOf<Int?>(null) }
    val context = LocalContext.current
    val saved = stringResource(R.string.dish_saved)
    val focus = LocalFocusManager.current
    val list = rememberLazyListState()
    val search: ProductSearchViewModel = viewModel(factory = ProductSearchViewModel.Factory)
    LaunchedEffect(dishId) { viewModel.load(dishId) }
    fun exit() {
        if (busy) return
        if (viewModel.changed()) discard = true else onBack()
    }
    BackHandler { exit() }
    val action = when {
        fromMeal -> R.string.save_portion
        dishId > 0 -> R.string.save_recipe_changes
        else -> R.string.save_recipe
    }
    Scaffold(modifier = Modifier.imePadding(), topBar = {
        TopAppBar(title = { Text(stringResource(if (dishId > 0) R.string.edit_dish else R.string.new_dish)) },
            navigationIcon = {
                IconButton(::exit, Modifier.testTag("dish.editor.back")) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
                }
            }, actions = {
                if (dishId > 0) Box {
                    IconButton({ menu = true }, enabled = !busy) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.recipe_actions)) }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                            onClick = { menu = false; delete = true }, modifier = Modifier.testTag("dish.editor.delete"))
                    }
                }
            })
    }, bottomBar = {
        EditorBottomBar(stringResource(action), "dish.editor.save", enabled = !busy && draft != null, failed = error == Error.STORAGE) {
            focus.clearFocus()
            viewModel.save { id ->
                Toast.makeText(context, saved, Toast.LENGTH_SHORT).show()
                onSaved(id)
            }
        }
    }) { padding ->
        val form = draft ?: return@Scaffold
        val food = form.recipe.food
        val rows = form.ingredients
        LaunchedEffect(error) {
            when (error) {
                Error.NAME, Error.DUPLICATE -> list.animateScrollToItem(0)
                Error.INGREDIENTS, Error.PRODUCT, Error.QUANTITY -> list.animateScrollToItem(1)
                Error.WEIGHT -> list.animateScrollToItem(rows.size + 3)
                else -> Unit
            }
        }
        LazyColumn(Modifier.fillMaxSize().padding(padding), state = list, contentPadding = PaddingValues(PageInset),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            item {
                OutlinedTextField(form.name, { viewModel.edit(form.copy(name = it)) },
                    Modifier.fillMaxWidth().testTag("dish.editor.name"), singleLine = true,
                    label = { Text(stringResource(R.string.dish_name)) }, isError = error == Error.NAME || error == Error.DUPLICATE)
                if (error == Error.NAME) FieldError(R.string.enter_dish_name)
                if (error == Error.DUPLICATE) FieldError(R.string.error_dish_name_exists)
                var open by remember { mutableStateOf(false) }
                Spacer(Modifier.height(CardGap))
                ExposedDropdownMenuBox(open, { open = it }) {
                    OutlinedTextField(dishTypeLabel(form.type), {}, readOnly = true, label = { Text(stringResource(R.string.dish_type)) },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(open) },
                        modifier = Modifier.fillMaxWidth().menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable).testTag("dish.editor.type"))
                    ExposedDropdownMenu(open, { open = false }) {
                        dishTypes.keys.forEach { type ->
                            DropdownMenuItem(text = { Text(dishTypeLabel(type)) }, onClick = { viewModel.edit(form.copy(type = type)); open = false })
                        }
                    }
                }
            }
            item {
                Text("${stringResource(R.string.ingredients)} · ${rows.size}", style = MaterialTheme.typography.titleLarge)
                when (error) {
                    Error.INGREDIENTS -> FieldError(R.string.need_ingredient)
                    Error.PRODUCT -> FieldError(R.string.missing_product)
                    Error.QUANTITY -> FieldError(R.string.positive_grams)
                    else -> Unit
                }
            }
            itemsIndexed(rows) { index, row ->
                Row(Modifier.fillMaxWidth().cardSurface().clickable(enabled = row.product != null) {
                    focus.clearFocus(); editing = index; picking = true
                }.padding(start = PageInset, top = CardGap, bottom = CardGap), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(row.product?.name ?: stringResource(R.string.missing_product), style = MaterialTheme.typography.titleMedium)
                        row.product?.let { Food(it).portion(row.grams) }?.let {
                            Text(stringResource(R.string.calories_short, it.calories.formatted()), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Text(row.portion.label(row.product?.unit == "ML"), Modifier.testTag("dish.editor.ingredient.$index.quantity"),
                        color = MaterialTheme.colorScheme.primary)
                    IconButton({ viewModel.edit(form.copy(ingredients = rows.filterIndexed { i, _ -> i != index })) },
                        Modifier.testTag("dish.editor.ingredient.$index.remove")) { Icon(Icons.Outlined.Close, stringResource(R.string.delete)) }
                }
            }
            item {
                OutlinedButton({ focus.clearFocus(); editing = null; search.search(""); picking = true },
                    Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag("dish.editor.add"), shape = MaterialTheme.shapes.medium) {
                    Icon(Icons.Outlined.Add, null)
                    Text(stringResource(R.string.add_ingredient))
                }
            }
            item {
                OutlinedTextField(form.weight, { viewModel.edit(form.copy(weight = it)) },
                    Modifier.fillMaxWidth().testTag("dish.editor.weight"), singleLine = true, isError = error == Error.WEIGHT,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal), label = { Text(stringResource(R.string.dish_weight)) })
                if (error == Error.WEIGHT) FieldError(R.string.positive_grams)
                Text(stringResource(R.string.weight_explanation), Modifier.padding(top = CardGap),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (rows.isNotEmpty() && food.ingredientGrams != null) TextButton({ viewModel.edit(form.copy(weight = food.ingredientGrams.decimalText())) },
                    Modifier.testTag("dish.editor.use.sum")) { Text(stringResource(R.string.use_sum, food.ingredientGrams.formatted())) }
            }
            item {
                val per100 = food.portion(100.0)
                val total = food.total ?: return@item
                var whole by rememberSaveable { mutableStateOf(false) }
                Text(stringResource(R.string.nutrition), style = MaterialTheme.typography.titleLarge)
                Row(horizontalArrangement = Arrangement.spacedBy(CardGap)) {
                    FilterChip(!whole && per100 != null, { whole = false }, { Text(stringResource(R.string.per_hundred)) }, enabled = per100 != null)
                    FilterChip(whole || per100 == null, { whole = true }, { Text(stringResource(R.string.whole_dish)) })
                }
                NutritionPanel(if (whole || per100 == null) total else per100)
            }
        }
        if (picking) {
            val index = editing
            val previous = index?.let { rows.getOrNull(it) }
            var selected by remember { mutableStateOf(viewModel.pendingCorrection?.first ?: previous?.product) }
            LaunchedEffect(productId) {
                val pending = viewModel.pendingCorrection ?: return@LaunchedEffect
                if (productId != null && pending.first.id == productId) {
                    search.savedProduct(productId)?.let { updated ->
                        viewModel.refreshProduct(updated)
                        viewModel.pendingCorrection = updated to pending.second.forProduct(updated, pending.first.unit == "ML")
                        selected = updated
                    }
                    productConsumed()
                }
            }
            fun apply(product: Product, portion: Portion, another: Boolean) {
                viewModel.pendingCorrection = null
                val row = Ingredient(product, portion.amount, portion.size, portion.count)
                val next = if (index == null) rows + row else rows.toMutableList().apply { set(index, row) }
                viewModel.edit(form.copy(ingredients = next))
                search.search("")
                selected = null
                picking = another
            }
            ModalBottomSheet(onDismissRequest = { viewModel.pendingCorrection = null; picking = false }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
                val product = selected
                if (product == null) {
                    Text(stringResource(R.string.add_ingredient), Modifier.padding(PageInset), style = MaterialTheme.typography.titleLarge)
                    Box(Modifier.fillMaxHeight(.85f)) {
                        FoodPicker(onProduct = { selected = it }, search = search, onCreateProduct = onCreateProduct,
                            productId = productId, productConsumed = productConsumed, onScan = onScan)
                    }
                } else {
                    val initial = viewModel.pendingCorrection?.second ?: previous?.portion?.copy(size = previous.pieceSize ?: product.pieceSize) ?: Portion.initial(product.pieceSize)
                    FoodQuantity(Food(product), initial, stringResource(if (index == null) R.string.add_to_recipe else R.string.save),
                        onFix = { id, quantity -> viewModel.pendingCorrection = product to quantity; onEditProduct(id) },
                        onConfirm = { apply(product, it, false) },
                        more = if (index == null) ({ grams -> apply(product, grams, true) }) else null,
                        back = { viewModel.pendingCorrection = null; if (index == null) selected = null else picking = false })
                }
            }
        }
    }
    if (discard) DiscardDialog("dish.editor", R.string.lose_recipe, { discard = false }, onBack)
    if (delete) {
        val title = stringResource(R.string.delete_dish)
        val message = stringResource(R.string.delete_dish_confirm)
        val keep = stringResource(R.string.cancel)
        val leave = stringResource(R.string.delete)
        fun dismiss() { delete = false }
        AlertDialog(onDismissRequest = ::dismiss, title = { Text(title) }, text = { Text(message) },
            confirmButton = {
                TextButton(::dismiss, Modifier.testTag("dish.editor.delete.cancel")) { Text(keep) }
            }, dismissButton = {
                TextButton({ delete = false; viewModel.delete(onBack) },
                    Modifier.testTag("dish.editor.delete.confirm")) { Text(leave) }
            })
    }
}

@Composable
private fun FieldError(message: Int) {
    Text(stringResource(message), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
}
