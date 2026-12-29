package pro.drsdgdbye.trackinn

import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.platform.LocalContext
import android.widget.Toast

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import pro.drsdgdbye.trackinn.domain.settings.model.AppSettings
import pro.drsdgdbye.trackinn.domain.calorie.model.isFoodCard
import pro.drsdgdbye.trackinn.ui.calorie.FoodImportSheet
import pro.drsdgdbye.trackinn.ui.calorie.foodImportModel
import pro.drsdgdbye.trackinn.ui.calorie.AddMealScreen
import pro.drsdgdbye.trackinn.ui.calorie.AddMealViewModel
import pro.drsdgdbye.trackinn.ui.calorie.CalorieHistoryScreen
import pro.drsdgdbye.trackinn.ui.calorie.CalorieHistoryViewModel
import pro.drsdgdbye.trackinn.ui.calorie.CalorieScreen
import pro.drsdgdbye.trackinn.ui.calorie.CalorieViewModel
import pro.drsdgdbye.trackinn.ui.calorie.DishEditorScreen
import pro.drsdgdbye.trackinn.ui.calorie.DishEditorViewModel
import pro.drsdgdbye.trackinn.ui.calorie.DishListScreen
import pro.drsdgdbye.trackinn.ui.calorie.DishListViewModel
import pro.drsdgdbye.trackinn.ui.calorie.ProductEditorScreen
import pro.drsdgdbye.trackinn.ui.calorie.BarcodeScannerScreen
import pro.drsdgdbye.trackinn.ui.calorie.BarcodeScannerViewModel
import pro.drsdgdbye.trackinn.domain.calorie.model.ProductDraft
import pro.drsdgdbye.trackinn.domain.calorie.usecase.BarcodeLookup
import pro.drsdgdbye.trackinn.ui.calorie.ProductEditorViewModel
import pro.drsdgdbye.trackinn.ui.calorie.ProductListScreen
import pro.drsdgdbye.trackinn.ui.calorie.ProductListViewModel
import pro.drsdgdbye.trackinn.ui.meditation.MeditationHistoryScreen
import pro.drsdgdbye.trackinn.ui.meditation.MeditationScreen
import pro.drsdgdbye.trackinn.ui.meditation.MeditationViewModel
import pro.drsdgdbye.trackinn.ui.meditation.TimerEditorScreen
import pro.drsdgdbye.trackinn.ui.meditation.TimerRunningScreen
import pro.drsdgdbye.trackinn.ui.navigation.Screen
import pro.drsdgdbye.trackinn.ui.navigation.bottomNavItems
import pro.drsdgdbye.trackinn.ui.settings.SettingsScreen
import pro.drsdgdbye.trackinn.ui.todo.TaskDetailScreen
import pro.drsdgdbye.trackinn.ui.todo.TodoScreen
import pro.drsdgdbye.trackinn.ui.todo.TodoViewModel
import pro.drsdgdbye.trackinn.ui.weight.WeightHistoryScreen
import pro.drsdgdbye.trackinn.ui.weight.WeightScreen
import pro.drsdgdbye.trackinn.ui.weight.WeightViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackinnRoot(settings: AppSettings, sharedTaskText: String?, onShareConsumed: () -> Unit) {
    val moduleTodo = settings.moduleTodo
    val moduleCalories = settings.moduleCalories
    val moduleMeditation = settings.moduleMeditation
    val moduleWeight = settings.moduleWeight

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val enabledItems = bottomNavItems(settings.waistEnabled).filter { item ->
        when (item.screen) {
            Screen.Todo -> moduleTodo
            Screen.Calorie -> moduleCalories
            Screen.Meditation -> moduleMeditation
            Screen.Weight -> moduleWeight
            else -> true
        }
    }

    val startDestination = when {
        moduleTodo -> Screen.Todo.route
        moduleCalories -> Screen.Calorie.route
        moduleMeditation -> Screen.Meditation.route
        moduleWeight -> Screen.Weight.route
        else -> Screen.Settings.route
    }

    val mainRoutes = listOf(Screen.Todo.route, Screen.Calorie.route, Screen.Meditation.route, Screen.Weight.route)
    val context = LocalContext.current
    val tasksDisabled = stringResource(R.string.share_tasks_disabled)
    val foodImport = foodImportModel()
    val card = sharedTaskText?.let(::isFoodCard) == true
    FoodImportSheet(foodImport)
    LaunchedEffect(sharedTaskText, currentRoute, moduleTodo, moduleCalories) {
        if (sharedTaskText == null || currentRoute == null) return@LaunchedEffect
        if (card) {
            if (moduleCalories) foodImport.open(sharedTaskText)
            else Toast.makeText(context, R.string.card_disabled, Toast.LENGTH_LONG).show()
            onShareConsumed()
        } else if (!moduleTodo) {
            Toast.makeText(context, tasksDisabled, Toast.LENGTH_LONG).show()
            onShareConsumed()
        } else if (currentRoute != Screen.Todo.route) {
            navController.navigate(Screen.Todo.route) {
                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                launchSingleTop = true
                restoreState = true
            }
        }
    }
    Scaffold(
        bottomBar = {
            if (enabledItems.isNotEmpty() && currentRoute !in listOf(Screen.DishEditor.route, Screen.ProductEditor.route, Screen.BarcodeScanner.route)) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    enabledItems.forEach { item ->
                        val tabTag = when (item.screen) {
                            Screen.Todo -> "nav.tab.todo"
                            Screen.Calorie -> "nav.tab.calorie"
                            Screen.Meditation -> "nav.tab.meditation"
                            Screen.Weight -> "nav.tab.weight"
                            else -> null
                        }
                        NavigationBarItem(
                            modifier = tabTag?.let { Modifier.testTag(it) } ?: Modifier,
                            icon = { Icon(item.icon, contentDescription = null) },
                            label = { Text(stringResource(item.label)) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                selectedTextColor = MaterialTheme.colorScheme.primary
                            ),
                            selected = currentRoute == item.screen.route,
                            onClick = {
                                if (currentRoute !in mainRoutes) {
                                    navController.popBackStack()
                                }
                                navController.navigate(item.screen.route) {
                                    popUpTo(navController.graph.findStartDestination().id) {
                                        saveState = true
                                    }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            }
                        )
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        ) {
            composable(Screen.Todo.route) {
                val todoViewModel: TodoViewModel = viewModel(factory = TodoViewModel.Factory)
                TodoScreen(
                    sharedText = sharedTaskText.takeIf { !card && moduleTodo && currentRoute == Screen.Todo.route },
                    onShareConsumed = onShareConsumed,
                    onSettings = { navController.navigate(Screen.Settings.route) },
                    onTaskClick = { taskId -> navController.navigate(Screen.TaskDetail.createRoute(taskId)) },
                    viewModel = todoViewModel
                )
            }
            composable(
                route = Screen.TaskDetail.route,
                arguments = listOf(navArgument("taskId") { type = NavType.LongType })
            ) { backStackEntry ->
                val taskId = requireNotNull(backStackEntry.arguments).getLong("taskId")
                val todoViewModel: TodoViewModel = viewModel(factory = TodoViewModel.Factory)
                TaskDetailScreen(
                    taskId = taskId,
                    onBack = { navController.popBackStack() },
                    viewModel = todoViewModel
                )
            }
            composable(Screen.Calorie.route) {
                val calorieViewModel: CalorieViewModel = viewModel(factory = CalorieViewModel.Factory)
                CalorieScreen(
                    onSettings = { navController.navigate(Screen.Settings.route) },
                    onAddMealClick = { mealType, date ->
                        navController.navigate(Screen.AddMeal.createRoute(mealType, date))
                    },
                    onDishListClick = {
                        navController.navigate(Screen.DishList.route)
                    },
                    onProductListClick = {
                        navController.navigate(Screen.ProductList.route)
                    },
                    onHistoryClick = {
                        navController.navigate(Screen.CalorieHistory.route)
                    },
                    viewModel = calorieViewModel
                )
            }
            composable(Screen.CalorieHistory.route) {
                val calorieHistoryViewModel: CalorieHistoryViewModel = viewModel(factory = CalorieHistoryViewModel.Factory)
                CalorieHistoryScreen(
                    onBack = { navController.popBackStack() },
                    viewModel = calorieHistoryViewModel
                )
            }
            composable(
                route = Screen.AddMeal.route,
                arguments = listOf(
                    navArgument("mealType") { type = NavType.StringType },
                    navArgument("date") { type = NavType.LongType }
                )
            ) { backStackEntry ->
                val mealType = backStackEntry.arguments?.getString("mealType") ?: "BREAKFAST"
                val date = backStackEntry.arguments?.getLong("date") ?: System.currentTimeMillis()
                val addMealViewModel: AddMealViewModel = viewModel(factory = AddMealViewModel.Factory)
                val savedDishId by backStackEntry.savedStateHandle.getStateFlow<Long?>("savedDishId", null).collectAsState()
                AddMealScreen(
                    onEditProduct = { navController.navigate(Screen.ProductEditor.createRoute(it)) },
                    onScan = { navController.navigate(Screen.BarcodeScanner.route) },
                    onCreateProduct = { name ->
                        backStackEntry.savedStateHandle["productName"] = name
                        navController.navigate(Screen.ProductEditor.createRoute())
                    },
                    productId = backStackEntry.savedStateHandle.getStateFlow<Long?>("newProduct", null).collectAsState().value,
                    productConsumed = { backStackEntry.savedStateHandle.set<Long?>("newProduct", null) },
                    onCreateDish = { navController.navigate(Screen.DishEditor.createRoute()) },
                    savedDishId = savedDishId,
                    onConsumed = { backStackEntry.savedStateHandle.set<Long?>("savedDishId", null) },
                    mealType = mealType,
                    date = date,
                    onBack = { navController.popBackStack() },
                    onItemAdded = { navController.popBackStack() },
                    viewModel = addMealViewModel
                )
            }
            composable(Screen.DishList.route) {
                val dishListViewModel: DishListViewModel = viewModel(factory = DishListViewModel.Factory)
                DishListScreen(
                    onBack = { navController.popBackStack() },
                    onAddClick = { navController.navigate(Screen.DishEditor.createRoute()) },
                    onDishClick = { dishId -> navController.navigate(Screen.DishEditor.createRoute(dishId)) },
                    viewModel = dishListViewModel
                )
            }
            composable(
                route = Screen.DishEditor.route,
                arguments = listOf(navArgument("dishId") { type = NavType.LongType; defaultValue = -1L })
            ) { backStackEntry ->
                val dishId = backStackEntry.arguments?.getLong("dishId") ?: -1L
                val dishEditorViewModel: DishEditorViewModel = viewModel(factory = DishEditorViewModel.Factory)
                val caller = remember(backStackEntry) { navController.previousBackStackEntry }
                val fromMeal = caller?.destination?.route == Screen.AddMeal.route
                DishEditorScreen(
                    onEditProduct = { navController.navigate(Screen.ProductEditor.createRoute(it)) },
                    onScan = { navController.navigate(Screen.BarcodeScanner.route) },
                    onCreateProduct = { name ->
                        backStackEntry.savedStateHandle["productName"] = name
                        navController.navigate(Screen.ProductEditor.createRoute())
                    },
                    productId = backStackEntry.savedStateHandle.getStateFlow<Long?>("newProduct", null).collectAsState().value,
                    productConsumed = { backStackEntry.savedStateHandle.set<Long?>("newProduct", null) },
                    fromMeal = fromMeal,
                    dishId = dishId,
                    onBack = { navController.popBackStack() },
                    onSaved = { id ->
                        if (fromMeal) caller?.savedStateHandle?.set("savedDishId", id)
                        navController.popBackStack()
                    },
                    viewModel = dishEditorViewModel
                )
            }
            composable(Screen.ProductList.route) { entry ->
                val productListViewModel: ProductListViewModel = viewModel(factory = ProductListViewModel.Factory)
                ProductListScreen(
                    onScan = { navController.navigate(Screen.BarcodeScanner.route) },
                    onBack = { navController.popBackStack() },
                    onProductClick = { productId -> navController.navigate(Screen.ProductEditor.createRoute(productId)) },
                    onAddClick = { name ->
                        entry.savedStateHandle["productName"] = name
                        navController.navigate(Screen.ProductEditor.createRoute())
                    },
                    createdId = entry.savedStateHandle.getStateFlow<Long?>("newProduct", null).collectAsState().value,
                    onConsumed = { entry.savedStateHandle.set<Long?>("newProduct", null) },
                    viewModel = productListViewModel
                )
            }
            composable(
                route = Screen.ProductEditor.route,
                arguments = listOf(navArgument("productId") { type = NavType.LongType; defaultValue = -1L })
            ) { backStackEntry ->
                val productId = backStackEntry.arguments?.getLong("productId") ?: -1L
                val productEditorViewModel: ProductEditorViewModel = viewModel(factory = ProductEditorViewModel.Factory)
                val caller = remember(backStackEntry) { navController.previousBackStackEntry }
                val fields = backStackEntry.savedStateHandle.get<ArrayList<String>>("barcodeDraft")
                ProductEditorScreen(
                    seed = if (fields == null) ProductDraft(name = caller?.savedStateHandle?.get<String>("productName").orEmpty())
                    else ProductDraft(name = fields[0], unit = fields[1], calories = fields[2], protein = fields[3], fat = fields[4], carbs = fields[5], barcode = fields[6]),
                    lookupNotice = backStackEntry.savedStateHandle.get<Int>("barcodeNotice"),
                    action = when (caller?.destination?.route) {
                        Screen.AddMeal.route -> R.string.save_portion
                        Screen.DishEditor.route -> R.string.save_quantity
                        else -> null
                    },
                    productId = productId,
                    onBack = { navController.popBackStack() },
                    onSaved = { id ->
                        if (productId <= 0 || caller?.destination?.route in listOf(Screen.AddMeal.route, Screen.DishEditor.route)) {
                            caller?.savedStateHandle?.set("newProduct", id)
                        }
                        navController.popBackStack()
                    },
                    viewModel = productEditorViewModel
                )
            }
            composable(Screen.BarcodeScanner.route) {
                val scanner: BarcodeScannerViewModel = viewModel(factory = BarcodeScannerViewModel.Factory)
                BarcodeScannerScreen(scanner, onClose = { navController.popBackStack() }) { result ->
                    val caller = navController.previousBackStackEntry ?: return@BarcodeScannerScreen
                    when (result) {
                        is BarcodeLookup.Local -> {
                            navController.popBackStack()
                            if (caller.destination.route == Screen.ProductList.route) {
                                navController.navigate(Screen.ProductEditor.createRoute(result.product.id))
                            } else caller.savedStateHandle["newProduct"] = result.product.id
                        }
                        is BarcodeLookup.Draft -> {
                            navController.popBackStack()
                            navController.navigate(Screen.ProductEditor.createRoute())
                            val handle = navController.currentBackStackEntry?.savedStateHandle
                            val draft = result.draft
                            handle?.set("barcodeDraft", arrayListOf(draft.name, draft.unit, draft.calories, draft.protein, draft.fat, draft.carbs, draft.barcode))
                            handle?.set("barcodeNotice", when (result.source) {
                                BarcodeLookup.Source.ONLINE -> R.string.barcode_online
                                BarcodeLookup.Source.MISSING -> R.string.barcode_missing
                                BarcodeLookup.Source.UNAVAILABLE -> R.string.barcode_offline
                            })
                        }
                        BarcodeLookup.Invalid -> Unit
                    }
                }
            }
            composable(Screen.Meditation.route) { backStackEntry ->
                val meditationBackStackEntry = remember(backStackEntry) { navController.getBackStackEntry(Screen.Meditation.route) }
                val meditationViewModel: MeditationViewModel = viewModel(meditationBackStackEntry, factory = MeditationViewModel.Factory)
                MeditationScreen(
                    onSettings = { navController.navigate(Screen.Settings.route) },
                    onAddClick = { navController.navigate(Screen.TimerEditor.createRoute()) },
                    onTimerClick = { timerId -> navController.navigate(Screen.TimerEditor.createRoute(timerId)) },
                    onStartTimer = { timerId -> navController.navigate(Screen.TimerRunning.createRoute(timerId)) },
                    onHistoryClick = { navController.navigate(Screen.MeditationHistory.route) },
                    viewModel = meditationViewModel
                )
            }
            composable(
                route = Screen.TimerEditor.route,
                arguments = listOf(navArgument("timerId") { type = NavType.LongType; defaultValue = -1L })
            ) { backStackEntry ->
                val timerId = backStackEntry.arguments?.getLong("timerId") ?: -1L
                val meditationBackStackEntry = remember(backStackEntry) { navController.getBackStackEntry(Screen.Meditation.route) }
                val meditationViewModel: MeditationViewModel = viewModel(meditationBackStackEntry, factory = MeditationViewModel.Factory)
                TimerEditorScreen(
                    timerId = timerId,
                    onBack = { navController.popBackStack() },
                    viewModel = meditationViewModel
                )
            }
            composable(
                route = Screen.TimerRunning.route,
                arguments = listOf(navArgument("timerId") { type = NavType.LongType })
            ) { backStackEntry ->
                val timerId = backStackEntry.arguments?.getLong("timerId") ?: -1L
                val meditationBackStackEntry = remember(backStackEntry) { navController.getBackStackEntry(Screen.Meditation.route) }
                val meditationViewModel: MeditationViewModel = viewModel(meditationBackStackEntry, factory = MeditationViewModel.Factory)
                TimerRunningScreen(
                    timerId = timerId,
                    onBack = { navController.popBackStack() },
                    viewModel = meditationViewModel
                )
            }
            composable(Screen.MeditationHistory.route) { backStackEntry ->
                val meditationBackStackEntry = remember(backStackEntry) { navController.getBackStackEntry(Screen.Meditation.route) }
                val meditationViewModel: MeditationViewModel = viewModel(meditationBackStackEntry, factory = MeditationViewModel.Factory)
                MeditationHistoryScreen(
                    onBack = { navController.popBackStack() },
                    viewModel = meditationViewModel
                )
            }
            composable(Screen.Weight.route) {
                val weightViewModel: WeightViewModel = viewModel(factory = WeightViewModel.Factory)
                WeightScreen(
                    onSettings = { navController.navigate(Screen.Settings.route) },
                    onHistoryClick = { navController.navigate(Screen.WeightHistory.route) },
                    viewModel = weightViewModel
                )
            }
            composable(Screen.WeightHistory.route) {
                val weightViewModel: WeightViewModel = viewModel(factory = WeightViewModel.Factory)
                WeightHistoryScreen(
                    onBack = { navController.popBackStack() },
                    viewModel = weightViewModel
                )
            }
            composable(Screen.Settings.route) {
                SettingsScreen(onBack = { navController.popBackStack() })
            }
        }
    }
}
