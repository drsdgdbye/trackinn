package pro.drsdgdbye.trackinn.di

import android.content.Context
import pro.drsdgdbye.trackinn.data.db.TrackinnDatabase
import pro.drsdgdbye.trackinn.data.export.BackupRepositoryImpl
import pro.drsdgdbye.trackinn.data.repository.*
import pro.drsdgdbye.trackinn.data.settings.SettingsRepositoryImpl
import pro.drsdgdbye.trackinn.domain.backup.usecase.*
import pro.drsdgdbye.trackinn.domain.calorie.usecase.*
import pro.drsdgdbye.trackinn.domain.meditation.usecase.*
import pro.drsdgdbye.trackinn.domain.settings.usecase.*
import pro.drsdgdbye.trackinn.domain.todo.usecase.*
import pro.drsdgdbye.trackinn.domain.weight.usecase.*

class AppContainer(context: Context) {
    private val appContext = context.applicationContext

    private val db: TrackinnDatabase by lazy { TrackinnDatabase.getInstance(appContext) }

    private val settingsRepository by lazy { SettingsRepositoryImpl(appContext) }

    private val taskRepository by lazy { TaskRepositoryImpl(db.taskDao()) }

    private val mealRepository by lazy { MealRepositoryImpl(db.mealDao()) }

    private val productRepository by lazy { ProductRepositoryImpl(db.productDao(), db.mealDao()) }
    private val foodCards by lazy { FoodCardRepositoryImpl(db) }
    val exportFoodCard by lazy { ExportFoodCardUseCase() }
    val previewFoodCard by lazy { PreviewFoodCardUseCase(foodCards) }
    val importFoodCard by lazy { ImportFoodCardUseCase(foodCards) }

    private val compositeDishRepository by lazy {
        CompositeDishRepositoryImpl(db)
    }

    private val savedTimerRepository by lazy {
        SavedTimerRepositoryImpl(db.savedTimerDao(), db.meditationSessionDao())
    }

    private val weightEntryRepository by lazy {
        WeightEntryRepositoryImpl(db.weightEntryDao())
    }
    private val backupRepository by lazy { BackupRepositoryImpl(db, settingsRepository) }

    val observeWeightHistory by lazy { ObserveWeightHistoryUseCase(weightEntryRepository) }
    val recordWeight by lazy { RecordWeightUseCase(weightEntryRepository) }
    val updateMeasurement by lazy { UpdateMeasurementUseCase(weightEntryRepository) }
    val deleteMeasurement by lazy { DeleteMeasurementUseCase(weightEntryRepository) }
    val measurementStats = CalculateMeasurementStatsUseCase()
    val setWaist by lazy { SetWaistUseCase(settingsRepository) }
    val observeTasks by lazy { ObserveTasksUseCase(taskRepository) }
    val createTask by lazy { CreateTaskUseCase(taskRepository) }
    val updateTask by lazy { UpdateTaskUseCase(taskRepository) }
    val deleteTask by lazy { DeleteTaskUseCase(taskRepository) }
    val clearCompletedTasks by lazy { ClearCompletedTasksUseCase(taskRepository) }
    val reorderTasks by lazy { ReorderTasksUseCase(taskRepository) }
    val toggleTask by lazy { ToggleTaskUseCase(taskRepository) }
    val observeTimers by lazy { ObserveTimersUseCase(savedTimerRepository) }
    val getTimer by lazy { GetTimerUseCase(savedTimerRepository) }
    val createTimer by lazy { CreateTimerUseCase(savedTimerRepository) }
    val updateTimer by lazy { UpdateTimerUseCase(savedTimerRepository) }
    val deleteTimer by lazy { DeleteTimerUseCase(savedTimerRepository) }
    val observeSessions by lazy { ObserveSessionsUseCase(savedTimerRepository) }
    val calculateMeditationHistory = CalculateMeditationHistoryUseCase()
    val recordSession by lazy { RecordSessionUseCase(savedTimerRepository) }
    val reorderTimers by lazy { ReorderTimersUseCase(savedTimerRepository) }
    val searchProducts by lazy { SearchProductsUseCase(productRepository, compositeDishRepository) }
    val observeCategories by lazy { ObserveCategoriesUseCase(productRepository) }
    val checkProductCatalog by lazy { CheckProductCatalogUseCase(productRepository) }
    val countProductDishes by lazy { CountProductDishesUseCase(productRepository) }
    val getProduct by lazy { GetProductUseCase(productRepository) }
    val saveProduct by lazy { SaveProductUseCase(productRepository) }
    internal val lookupBarcode by lazy { LookupProductByBarcodeUseCase(productRepository, OpenFoodFactsCatalog()) }
    val deleteProduct by lazy { DeleteProductUseCase(productRepository) }
    val observeDishes by lazy { ObserveDishesUseCase(compositeDishRepository) }
    val getDish by lazy { GetDishUseCase(compositeDishRepository) }
    val saveDish by lazy { SaveDishUseCase(compositeDishRepository) }
    val deleteDish by lazy { DeleteDishUseCase(compositeDishRepository) }
    val calculateCalorieHistory = CalculateCalorieHistoryUseCase()
    val observeMealHistory by lazy { ObserveMealHistoryUseCase(mealRepository) }
    val observeRecentMealItems by lazy { ObserveRecentMealItemsUseCase(mealRepository) }
    val deleteMealItem by lazy { DeleteMealItemUseCase(mealRepository) }
    val observeSettings by lazy { ObserveSettingsUseCase(settingsRepository) }
    val observeFoodQueries by lazy { ObserveFoodQueriesUseCase(settingsRepository) }
    val updateFoodQueries by lazy { UpdateFoodQueriesUseCase(settingsRepository) }
    val setCaloriesDailyGoal by lazy { SetCaloriesDailyGoalUseCase(settingsRepository) }
    val setMacroGoal by lazy { SetMacroGoalUseCase(settingsRepository) }
    val setTheme by lazy { SetThemeUseCase(settingsRepository) }
    val setColorTheme by lazy { SetColorThemeUseCase(settingsRepository) }
    val setLanguage by lazy { SetLanguageUseCase(settingsRepository) }
    val setModuleEnabled by lazy { SetModuleEnabledUseCase(settingsRepository) }
    val setWeightTarget by lazy { SetWeightTargetUseCase(settingsRepository) }
    val setWeightWeighInDay by lazy { SetWeightWeighInDayUseCase(settingsRepository) }
    val exportBackup by lazy { ExportBackupUseCase(backupRepository) }
    val exportProducts by lazy { ExportProductsUseCase(backupRepository) }
    val restoreBackup by lazy { RestoreBackupUseCase(backupRepository) }
    val importProducts by lazy { ImportProductsUseCase(backupRepository) }
    val addMealItem by lazy { AddMealItemUseCase(mealRepository) }
    val updateMealItem by lazy { UpdateMealItemUseCase(mealRepository) }
    val observeDailyMeals by lazy { ObserveDailyMealsUseCase(mealRepository) }
    val disableModule by lazy { DisableModuleUseCase(settingsRepository, taskRepository, mealRepository, savedTimerRepository, weightEntryRepository) }
}
