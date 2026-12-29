package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.Food
import pro.drsdgdbye.trackinn.domain.calorie.model.Portion
import pro.drsdgdbye.trackinn.ui.theme.CardGap

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddMealScreen(
    onEditProduct: (Long) -> Unit,
    mealType: String, date: Long, onBack: () -> Unit, onItemAdded: () -> Unit,
    onCreateDish: () -> Unit, savedDishId: Long?, onConsumed: () -> Unit, viewModel: AddMealViewModel,
    onCreateProduct: (String) -> Unit, productId: Long?, productConsumed: () -> Unit, onScan: () -> Unit
) {
    val recipes by viewModel.recipes.collectAsState()
    val recent by viewModel.recent.collectAsState()
    val selected by viewModel.selected.collectAsState()
    val saving by viewModel.saving.collectAsState()
    val failed by viewModel.failed.collectAsState()
    val name = stringResource(when (mealType) {
        "BREAKFAST" -> R.string.meal_breakfast
        "LUNCH" -> R.string.meal_lunch
        "SNACK" -> R.string.meal_snack
        else -> R.string.meal_dinner
    })
    val title = stringResource(R.string.add_to_meal, name.lowercase())
    LaunchedEffect(savedDishId, recipes) {
        recipes.find { it.dish.id == savedDishId }?.let {
            viewModel.select(it.food)
            onConsumed()
        }
    }
    Scaffold(topBar = {
        TopAppBar(title = { Text(title) }, navigationIcon = {
            IconButton(onBack, Modifier.testTag("addmeal.back")) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back))
            }
        })
    }) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).padding(top = CardGap)) {
            FoodPicker(onProduct = { product ->
                val old = selected?.takeIf { it.productId == product.id }
                val portion = old?.let { viewModel.lastPortion?.forProduct(product, it.milliliters) }
                viewModel.select(Food(product), portion)
            }, recipes = recipes,
                onCreateProduct = onCreateProduct, productId = productId, productConsumed = productConsumed, onScan = onScan,
                onRecipe = { viewModel.select(it) }, onCreateDish = onCreateDish, recent = recent,
                mealType = mealType, onSearchResult = viewModel::select)
        }
    }
    selected?.let { food ->
        ModalBottomSheet(onDismissRequest = { viewModel.select(null) }, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
            FoodQuantity(food, viewModel.lastPortion ?: food.previousPortion?.portion ?: Portion.initial(food.pieceSize, minOf(100.0, food.cookedGrams)), title,
                onFix = { id, portion -> viewModel.select(food, portion); onEditProduct(id) },
                onConfirm = { viewModel.addItem(mealType, date, it, onItemAdded) }, busy = saving, failed = failed)
        }
    }
}
