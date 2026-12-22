package pro.drsdgdbye.trackinn.data.export

import pro.drsdgdbye.trackinn.domain.calorie.model.normalizeBarcode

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
import pro.drsdgdbye.trackinn.domain.settings.model.ColorTheme
import pro.drsdgdbye.trackinn.domain.settings.model.MacroGoal
import pro.drsdgdbye.trackinn.data.db.entity.WeightEntryEntity
import pro.drsdgdbye.trackinn.domain.weight.model.MeasurementType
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
        val measurements = db.weightEntryDao().getAll().first()

        val preferences = settingsRepository.settings.first()
        val settings = mapOf(
            "calories_daily_goal" to preferences.caloriesDailyGoal,
            "macro_goal_enabled" to preferences.macroGoal.enabled,
            "macro_protein_percent" to preferences.macroGoal.protein,
            "macro_fat_percent" to preferences.macroGoal.fat,
            "macro_carbs_percent" to preferences.macroGoal.carbs,
            "theme" to preferences.theme.name,
            "color_theme" to preferences.colorTheme.name,
            "language" to preferences.language,
            "module_todo" to preferences.moduleTodo,
            "module_calories" to preferences.moduleCalories,
            "module_meditation" to preferences.moduleMeditation,
            "module_weight" to preferences.moduleWeight,
            "weight_target" to preferences.weightTarget,
            "waist_tracking_enabled" to preferences.waistEnabled,
            "waist_target" to preferences.waistTarget,
            "weight_weigh_in_day" to preferences.weightWeighInDay,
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
            weightEntries = measurements.filter { it.type == MeasurementType.WEIGHT.name }.map { WeightBackup(it.id, it.value, it.recordedAt) },
            waistEntries = measurements.filter { it.type == MeasurementType.WAIST.name }.map { WaistBackup(it.id, it.value, it.recordedAt) },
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
                data.weightEntries.forEach { db.weightEntryDao().insert(WeightEntryEntity(it.id, it.weightKg, MeasurementType.WEIGHT.name, it.recordedAt)) }
                data.waistEntries.forEach { db.weightEntryDao().insert(WeightEntryEntity(it.id, it.waistCm, MeasurementType.WAIST.name, it.recordedAt)) }
            }

            // shortcut: DataStore вне транзакции Room; для общего отката потребуется журнал восстановления.
            settingsRepository.setMacroGoal(data.settings.macroGoal())
            settingsRepository.setWaist(data.settings["waist_tracking_enabled"] as? Boolean ?: false,
                (data.settings["waist_target"] as? Number)?.toFloat() ?: 0f)
            data.settings["calories_daily_goal"]?.let {
                settingsRepository.setCaloriesDailyGoal((it as Double).toInt())
            }
            data.settings["color_theme"]?.let {
                settingsRepository.setColorTheme(ColorTheme.valueOf(it as String))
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
            val products = gson.fromJson<List<ProductEntity>>(json, type).map { it.normalizedBarcode() }
            products.forEach { it.validateNutrition() }
            val count = db.withTransaction {
                val names = db.productDao().getNames().toMutableSet()
                val additions = products.filter { product ->
                    val code = product.barcode
                    (code == null || db.productDao().byBarcode(code) == null) && names.add(product.name)
                }.distinctBy { it.barcode ?: it.name }.map { it.copy(id = 0) }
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

private fun ProductEntity.validateNutrition() {
    require(listOf(caloriesPer100, proteinPer100, fatPer100, carbsPer100).all { it in 0.0..Int.MAX_VALUE.toDouble() }) {
        "Некорректные КБЖУ продукта"
    }
}

private fun ProductEntity.normalizedBarcode() = copy(barcode = barcode?.takeIf { it.isNotBlank() }?.let {
    requireNotNull(normalizeBarcode(it)) { "Некорректный штрихкод" }
})

internal fun parseBackup(json: String, gson: com.google.gson.Gson): ExportData {
    val root = gson.fromJson(json, JsonObject::class.java)
    require(root.has("version"))
    for (field in listOf("products", "compositeDishes", "compositeDishIngredients", "meals", "mealItems", "tasks", "savedTimers", "meditationSessions")) {
        require(root[field]?.isJsonArray == true) { "Некорректный раздел копии: $field" }
    }
    val data = gson.fromJson(root, ExportData::class.java)
    require(data.version == 1)
    val ids = mutableSetOf<Long>()
    fun validateMeasurement(id: Long, value: Double, time: Long) {
        require(id > 0 && ids.add(id) && value.isFinite() && value > 0 && time >= 0) { "Некорректный замер" }
    }
    data.weightEntries.forEach { validateMeasurement(it.id, it.weightKg, it.recordedAt) }
    data.waistEntries.forEach { validateMeasurement(it.id, it.waistCm, it.recordedAt) }
    data.settings.macroGoal()
    data.products.forEach { it.validateNutrition() }
    for (item in data.mealItems) {
        require(listOf(item.calories, item.proteinPer100, item.fatPer100, item.carbsPer100,
            item.protein, item.fat, item.carbs).all { it.isFinite() && it >= 0 }) { "Некорректные КБЖУ порции" }
    }
    for ((key, value) in data.settings) {
        if (value == null) continue
        when (key) {
            "theme" -> ThemeMode.valueOf(value as String)
            "color_theme" -> ColorTheme.valueOf(value as String)
            "language" -> require(value is String)
            "waist_tracking_enabled" -> require(value is Boolean)
            "waist_target" -> require(value is Number && value.toFloat().isFinite() && value.toDouble() >= 0)
            "calories_daily_goal", "weight_target", "weight_weigh_in_day" -> require(value is Number)
            "module_todo", "module_calories", "module_meditation", "module_weight" -> require(value is Boolean)
        }
    }
    val products = data.products.map { it.normalizedBarcode() }
    val codes = products.mapNotNull { it.barcode }
    require(codes.size == codes.toSet().size) { "В резервной копии повторяется штрихкод" }
    return data.copy(products = products)
}

internal fun Map<String, Any?>.macroGoal(): MacroGoal {
    fun percent(key: String, default: Int): Int {
        if (key !in this) return default
        val number = (get(key) as? Number)?.toDouble() ?: error("Некорректная норма БЖУ")
        require(number in 0.0..100.0 && number == number.toInt().toDouble())
        return number.toInt()
    }
    val enabled = if ("macro_goal_enabled" in this) get("macro_goal_enabled") as Boolean else false
    return MacroGoal(enabled, percent("macro_protein_percent", 30), percent("macro_fat_percent", 30),
        percent("macro_carbs_percent", 40))
}
