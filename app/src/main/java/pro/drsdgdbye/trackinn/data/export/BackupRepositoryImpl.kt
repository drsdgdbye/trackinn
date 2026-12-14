package pro.drsdgdbye.trackinn.data.export

import androidx.room.withTransaction
import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import pro.drsdgdbye.trackinn.data.db.TrackinnDatabase
import pro.drsdgdbye.trackinn.data.db.entity.CompositeDishIngredientEntity
import pro.drsdgdbye.trackinn.data.db.entity.MealItemEntity
import pro.drsdgdbye.trackinn.data.db.entity.ProductEntity
import pro.drsdgdbye.trackinn.domain.backup.repository.BackupRepository
import pro.drsdgdbye.trackinn.domain.settings.model.ColorSettingKey
import pro.drsdgdbye.trackinn.domain.settings.model.ThemeMode
import pro.drsdgdbye.trackinn.domain.settings.repository.SettingsRepository

class BackupRepositoryImpl(
    private val db: TrackinnDatabase,
    private val settingsRepository: SettingsRepository
) : BackupRepository {
    private val gson = GsonBuilder().setPrettyPrinting().create()

    override suspend fun exportToJson(): String = withContext(Dispatchers.IO) {
        val products = db.productDao().getAll().first()
        val dishes = db.compositeDishDao().getAll().first()
        val allIngredients = mutableListOf<CompositeDishIngredientEntity>()
        for (dish in dishes) {
            allIngredients.addAll(db.compositeDishDao().getIngredientsList(dish.id))
        }
        val meals = db.mealDao().getAll().first()
        val allMealItems = mutableListOf<MealItemEntity>()
        for (meal in meals) {
            allMealItems.addAll(db.mealDao().getItemsByMealIdList(meal.id))
        }
        val tasks = db.taskDao().getAll().first()
        val savedTimers = db.savedTimerDao().getAll().first()
        val meditationSessions = db.meditationSessionDao().getAll().first()
        val weightEntries = db.weightEntryDao().getAll().first()

        val preferences = settingsRepository.settings.first()
        val settings = mapOf(
            "calories_daily_goal" to preferences.caloriesDailyGoal,
            "theme" to preferences.theme.name,
            "language" to preferences.language,
            "module_todo" to preferences.moduleTodo,
            "module_calories" to preferences.moduleCalories,
            "module_meditation" to preferences.moduleMeditation,
            "module_weight" to preferences.moduleWeight,
            "weight_target" to preferences.weightTarget,
            "weight_weigh_in_day" to preferences.weightWeighInDay,
            "completed_task_color" to preferences.completedTaskColor,
            "deadline_safe_color" to preferences.deadlineSafeColor,
            "deadline_warning_color" to preferences.deadlineWarningColor,
            "deadline_danger_color" to preferences.deadlineDangerColor,
            "progress_bar_color" to preferences.progressBarColor,
            "approaching_goal_color" to preferences.approachingGoalColor,
            "exceeding_goal_color" to preferences.exceedingGoalColor
        )

        val exportData = ExportData(
            products = products,
            compositeDishes = dishes,
            compositeDishIngredients = allIngredients,
            meals = meals,
            mealItems = allMealItems,
            tasks = tasks,
            savedTimers = savedTimers,
            meditationSessions = meditationSessions,
            weightEntries = weightEntries,
            settings = settings
        )

        gson.toJson(exportData)
    }

    override suspend fun importFromJson(json: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val data = parseBackup(json, gson)

            db.withTransaction {
                db.compositeDishDao().deleteAllIngredientsGlobal()
                db.mealDao().deleteAllItemsGlobal()
                db.productDao().deleteAll()
                db.compositeDishDao().deleteAll()
                db.mealDao().deleteAll()
                db.taskDao().deleteAll()
                db.savedTimerDao().deleteAll()
                db.meditationSessionDao().deleteAll()
                db.weightEntryDao().deleteAll()

                // При полной замене сохраняем ключи из копии вместе со всеми внешними ссылками.
                db.productDao().insertAll(data.products)
                data.compositeDishes.forEach { db.compositeDishDao().insert(it) }
                db.compositeDishDao().insertIngredients(data.compositeDishIngredients)
                data.meals.forEach { db.mealDao().insertOrReplace(it) }
                data.mealItems.forEach { db.mealDao().insertItem(it) }
                data.tasks.forEach { db.taskDao().insert(it) }
                data.savedTimers.forEach { db.savedTimerDao().insert(it) }
                data.meditationSessions.forEach { db.meditationSessionDao().insert(it) }
                data.weightEntries.forEach { db.weightEntryDao().insert(it) }
            }

            // shortcut: DataStore вне транзакции Room; для общего отката потребуется журнал восстановления.
            data.settings["calories_daily_goal"]?.let {
                settingsRepository.setCaloriesDailyGoal((it as Double).toInt())
            }
            data.settings["theme"]?.let {
                settingsRepository.setTheme(ThemeMode.valueOf(it as String))
            }
            data.settings["language"]?.let {
                settingsRepository.setLanguage(it as? String)
            }
            data.settings["module_todo"]?.let {
                settingsRepository.setModuleEnabled("todo", it as Boolean)
            }
            data.settings["module_calories"]?.let {
                settingsRepository.setModuleEnabled("calories", it as Boolean)
            }
            data.settings["module_meditation"]?.let {
                settingsRepository.setModuleEnabled("meditation", it as Boolean)
            }
            data.settings["module_weight"]?.let {
                settingsRepository.setModuleEnabled("weight", it as Boolean)
            }
            data.settings["weight_target"]?.let {
                settingsRepository.setWeightTarget((it as Number).toFloat())
            }
            data.settings["weight_weigh_in_day"]?.let {
                settingsRepository.setWeightWeighInDay((it as Number).toInt())
            }
            data.settings["completed_task_color"]?.let {
                settingsRepository.setColor(ColorSettingKey.COMPLETED_TASK_COLOR, it as String)
            }
            data.settings["deadline_safe_color"]?.let {
                settingsRepository.setColor(ColorSettingKey.DEADLINE_SAFE_COLOR, it as String)
            }
            data.settings["deadline_warning_color"]?.let {
                settingsRepository.setColor(ColorSettingKey.DEADLINE_WARNING_COLOR, it as String)
            }
            data.settings["deadline_danger_color"]?.let {
                settingsRepository.setColor(ColorSettingKey.DEADLINE_DANGER_COLOR, it as String)
            }
            data.settings["progress_bar_color"]?.let {
                settingsRepository.setColor(ColorSettingKey.PROGRESS_BAR_COLOR, it as String)
            }
            data.settings["approaching_goal_color"]?.let {
                settingsRepository.setColor(ColorSettingKey.APPROACHING_GOAL_COLOR, it as String)
            }
            data.settings["exceeding_goal_color"]?.let {
                settingsRepository.setColor(ColorSettingKey.EXCEEDING_GOAL_COLOR, it as String)
            }

            Result.success(Unit)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    override suspend fun importProductsFromJson(json: String): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val type = object : TypeToken<List<ProductEntity>>() {}.type
            val products: List<ProductEntity> = gson.fromJson(json, type)
            val count = db.withTransaction {
                val names = db.productDao().getNames().toMutableSet()
                val additions = products.filter { names.add(it.name) }.map { it.copy(id = 0) }
                db.productDao().insertAll(additions).size
            }
            Result.success(count)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

internal fun parseBackup(json: String, gson: com.google.gson.Gson): ExportData {
    val root = gson.fromJson(json, JsonObject::class.java)
    require(root.has("version"))
    for (field in listOf("products", "compositeDishes", "compositeDishIngredients", "meals", "mealItems", "tasks", "savedTimers", "meditationSessions")) {
        require(root[field]?.isJsonArray == true) { "Некорректный раздел копии: $field" }
    }
    val data = gson.fromJson(root, ExportData::class.java)
    require(data.version == 1)
    for ((key, value) in data.settings) {
        if (value == null) continue
        when (key) {
            "theme" -> ThemeMode.valueOf(value as String)
            "language" -> require(value is String)
            "calories_daily_goal", "weight_target", "weight_weigh_in_day" -> require(value is Number)
            "module_todo", "module_calories", "module_meditation", "module_weight" -> require(value is Boolean)
            else -> if (key.endsWith("_color")) require(value is String)
        }
    }
    return data
}
