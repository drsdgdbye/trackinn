package pro.drsdgdbye.trackinn.data.settings

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.map
import pro.drsdgdbye.trackinn.domain.settings.model.*
import pro.drsdgdbye.trackinn.domain.settings.repository.SettingsRepository

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "settings")

object SettingsKeys {
    val FOOD_QUERIES = stringPreferencesKey("food_queries")
    val CALORIES_DAILY_GOAL = intPreferencesKey("calories_daily_goal")
    val MACRO_ENABLED = booleanPreferencesKey("macro_goal_enabled")
    val MACRO_PROTEIN = intPreferencesKey("macro_protein_percent")
    val MACRO_FAT = intPreferencesKey("macro_fat_percent")
    val MACRO_CARBS = intPreferencesKey("macro_carbs_percent")
    val THEME = stringPreferencesKey("theme")
    val COLOR_THEME = stringPreferencesKey("color_theme")
    val LANGUAGE = stringPreferencesKey("language")
    val MODULE_TODO = booleanPreferencesKey("module_todo")
    val MODULE_CALORIES = booleanPreferencesKey("module_calories")
    val MODULE_MEDITATION = booleanPreferencesKey("module_meditation")

    val WEIGHT_TARGET = floatPreferencesKey("weight_target")
    val WAIST_ENABLED = booleanPreferencesKey("waist_tracking_enabled")
    val WAIST_TARGET = floatPreferencesKey("waist_target")
    val WEIGHT_WEIGH_IN_DAY = intPreferencesKey("weight_weigh_in_day")
    val MODULE_WEIGHT = booleanPreferencesKey("module_weight")

}

class SettingsRepositoryImpl(private val context: Context) : SettingsRepository {
    override val foodQueries = context.dataStore.data.map { preferences ->
        preferences[SettingsKeys.FOOD_QUERIES].orEmpty().lines().filterNot(String::isBlank)
    }

    override suspend fun updateFoodQueries(transform: (List<String>) -> List<String>) {
        context.dataStore.edit { preferences ->
            val key = SettingsKeys.FOOD_QUERIES
            preferences[key] = transform(preferences[key].orEmpty().lines().filterNot(String::isBlank)).joinToString("\n")
        }
    }

    private val defaults = AppSettings()

    override val settings = context.dataStore.data.map {
        AppSettings(
            caloriesDailyGoal = it[SettingsKeys.CALORIES_DAILY_GOAL] ?: defaults.caloriesDailyGoal,
            macroGoal = with(SettingsKeys) {
                MacroGoal(it[MACRO_ENABLED] ?: false, it[MACRO_PROTEIN] ?: 30, it[MACRO_FAT] ?: 30, it[MACRO_CARBS] ?: 40)
            },
            colorTheme = ColorTheme.entries.find { theme -> theme.name == it[SettingsKeys.COLOR_THEME] }
                ?: defaults.colorTheme,
            theme = when (it[SettingsKeys.THEME]) {
                "LIGHT" -> ThemeMode.LIGHT
                "DARK" -> ThemeMode.DARK
                else -> defaults.theme
            },
            language = it[SettingsKeys.LANGUAGE],
            moduleTodo = it[SettingsKeys.MODULE_TODO] ?: defaults.moduleTodo,
            moduleCalories = it[SettingsKeys.MODULE_CALORIES] ?: defaults.moduleCalories,
            moduleMeditation = it[SettingsKeys.MODULE_MEDITATION] ?: defaults.moduleMeditation,
            weightTarget = it[SettingsKeys.WEIGHT_TARGET] ?: defaults.weightTarget,
            waistEnabled = it[SettingsKeys.WAIST_ENABLED] ?: false,
            waistTarget = it[SettingsKeys.WAIST_TARGET] ?: 0f,
            weightWeighInDay = it[SettingsKeys.WEIGHT_WEIGH_IN_DAY] ?: defaults.weightWeighInDay,
            moduleWeight = it[SettingsKeys.MODULE_WEIGHT] ?: defaults.moduleWeight,
        )
    }

    override suspend fun setCaloriesDailyGoal(goal: Int) {
        context.dataStore.edit { it[SettingsKeys.CALORIES_DAILY_GOAL] = goal }
    }

    override suspend fun setMacroGoal(goal: MacroGoal) {
        context.dataStore.edit {
            it[SettingsKeys.MACRO_ENABLED] = goal.enabled
            it[SettingsKeys.MACRO_PROTEIN] = goal.protein
            it[SettingsKeys.MACRO_FAT] = goal.fat
            it[SettingsKeys.MACRO_CARBS] = goal.carbs
        }
    }

    override suspend fun setColorTheme(theme: ColorTheme) {
        context.dataStore.edit { it[SettingsKeys.COLOR_THEME] = theme.name }
    }

    override suspend fun setTheme(mode: ThemeMode) {
        context.dataStore.edit { it[SettingsKeys.THEME] = mode.name }
    }

    override suspend fun setLanguage(lang: String?) {
        context.dataStore.edit {
            if (lang == null) it.remove(SettingsKeys.LANGUAGE)
            else it[SettingsKeys.LANGUAGE] = lang
        }
    }

    override suspend fun setModuleEnabled(module: String, enabled: Boolean) {
        context.dataStore.edit {
            when (module) {
                "todo" -> it[SettingsKeys.MODULE_TODO] = enabled
                "calories" -> it[SettingsKeys.MODULE_CALORIES] = enabled
                "meditation" -> it[SettingsKeys.MODULE_MEDITATION] = enabled
                "weight" -> it[SettingsKeys.MODULE_WEIGHT] = enabled
            }
        }
    }

    override suspend fun setWaist(enabled: Boolean, target: Float) {
        context.dataStore.edit {
            it[SettingsKeys.WAIST_ENABLED] = enabled
            it[SettingsKeys.WAIST_TARGET] = target
        }
    }

    override suspend fun setWeightTarget(target: Float) {
        context.dataStore.edit { it[SettingsKeys.WEIGHT_TARGET] = target }
    }

    override suspend fun setWeightWeighInDay(day: Int) {
        context.dataStore.edit { it[SettingsKeys.WEIGHT_WEIGH_IN_DAY] = day }
    }
}
