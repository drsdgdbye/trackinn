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

    private val productRepository by lazy { ProductRepositoryImpl(db.productDao()) }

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
    val recordSession by lazy { RecordSessionUseCase(savedTimerRepository) }
    val reorderTimers by lazy { ReorderTimersUseCase(savedTimerRepository) }
    val searchProducts by lazy { SearchProductsUseCase(productRepository) }
    val observeProducts by lazy { ObserveProductsUseCase(productRepository) }
    val observeRecentProducts by lazy { ObserveRecentProductsUseCase(productRepository) }
    val getProduct by lazy { GetProductUseCase(productRepository) }
    val createProduct by lazy { CreateProductUseCase(productRepository) }
    val updateProduct by lazy { UpdateProductUseCase(productRepository) }
    val deleteProduct by lazy { DeleteProductUseCase(productRepository) }
    val observeDishes by lazy { ObserveDishesUseCase(compositeDishRepository) }
    val searchDishes by lazy { SearchDishesUseCase(compositeDishRepository) }
    val getDish by lazy { GetDishUseCase(compositeDishRepository) }
    val saveDish by lazy { SaveDishUseCase(compositeDishRepository) }
    val deleteDish by lazy { DeleteDishUseCase(compositeDishRepository) }
    val getDishIngredients by lazy { GetDishIngredientsUseCase(compositeDishRepository) }
    val calculateCalorieHistory = CalculateCalorieHistoryUseCase()
    val observeMealHistory by lazy { ObserveMealHistoryUseCase(mealRepository) }
    val deleteMealItem by lazy { DeleteMealItemUseCase(mealRepository) }
    val observeSettings by lazy { ObserveSettingsUseCase(settingsRepository) }
    val setCaloriesDailyGoal by lazy { SetCaloriesDailyGoalUseCase(settingsRepository) }
    val setTheme by lazy { SetThemeUseCase(settingsRepository) }
    val setLanguage by lazy { SetLanguageUseCase(settingsRepository) }
    val setModuleEnabled by lazy { SetModuleEnabledUseCase(settingsRepository) }
    val setWeightTarget by lazy { SetWeightTargetUseCase(settingsRepository) }
    val setWeightWeighInDay by lazy { SetWeightWeighInDayUseCase(settingsRepository) }
    val setColor by lazy { SetColorUseCase(settingsRepository) }
    val exportBackup by lazy { ExportBackupUseCase(backupRepository) }
    val restoreBackup by lazy { RestoreBackupUseCase(backupRepository) }
    val importProducts by lazy { ImportProductsUseCase(backupRepository) }
    val addMealItem by lazy { AddMealItemUseCase(productRepository, compositeDishRepository, mealRepository) }
    val changeMealWeight by lazy { ChangeMealWeightUseCase(mealRepository) }
    val observeDailyMeals by lazy { ObserveDailyMealsUseCase(mealRepository) }
    val disableModule by lazy { DisableModuleUseCase(settingsRepository, taskRepository, mealRepository, savedTimerRepository, weightEntryRepository) }
}
