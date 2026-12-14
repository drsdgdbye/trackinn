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
    val CALORIES_DAILY_GOAL = intPreferencesKey("calories_daily_goal")
    val THEME = stringPreferencesKey("theme")
    val LANGUAGE = stringPreferencesKey("language")
    val MODULE_TODO = booleanPreferencesKey("module_todo")
    val MODULE_CALORIES = booleanPreferencesKey("module_calories")
    val MODULE_MEDITATION = booleanPreferencesKey("module_meditation")

    val WEIGHT_TARGET = floatPreferencesKey("weight_target")
    val WEIGHT_WEIGH_IN_DAY = intPreferencesKey("weight_weigh_in_day")
    val MODULE_WEIGHT = booleanPreferencesKey("module_weight")

    val COMPLETED_TASK_COLOR = stringPreferencesKey("completed_task_color")
    val DEADLINE_SAFE_COLOR = stringPreferencesKey("deadline_safe_color")
    val DEADLINE_WARNING_COLOR = stringPreferencesKey("deadline_warning_color")
    val DEADLINE_DANGER_COLOR = stringPreferencesKey("deadline_danger_color")

    val PROGRESS_BAR_COLOR = stringPreferencesKey("progress_bar_color")
    val APPROACHING_GOAL_COLOR = stringPreferencesKey("approaching_goal_color")
    val EXCEEDING_GOAL_COLOR = stringPreferencesKey("exceeding_goal_color")
}

class SettingsRepositoryImpl(private val context: Context) : SettingsRepository {

    private val defaults = AppSettings()

    override val settings = context.dataStore.data.map {
        AppSettings(
            caloriesDailyGoal = it[SettingsKeys.CALORIES_DAILY_GOAL] ?: defaults.caloriesDailyGoal,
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
            weightWeighInDay = it[SettingsKeys.WEIGHT_WEIGH_IN_DAY] ?: defaults.weightWeighInDay,
            moduleWeight = it[SettingsKeys.MODULE_WEIGHT] ?: defaults.moduleWeight,
            completedTaskColor = it[SettingsKeys.COMPLETED_TASK_COLOR] ?: defaults.completedTaskColor,
            deadlineSafeColor = it[SettingsKeys.DEADLINE_SAFE_COLOR],
            deadlineWarningColor = it[SettingsKeys.DEADLINE_WARNING_COLOR] ?: defaults.deadlineWarningColor,
            deadlineDangerColor = it[SettingsKeys.DEADLINE_DANGER_COLOR] ?: defaults.deadlineDangerColor,
            progressBarColor = it[SettingsKeys.PROGRESS_BAR_COLOR] ?: defaults.progressBarColor,
            approachingGoalColor = it[SettingsKeys.APPROACHING_GOAL_COLOR] ?: defaults.approachingGoalColor,
            exceedingGoalColor = it[SettingsKeys.EXCEEDING_GOAL_COLOR] ?: defaults.exceedingGoalColor
        )
    }

    override suspend fun setCaloriesDailyGoal(goal: Int) {
        context.dataStore.edit { it[SettingsKeys.CALORIES_DAILY_GOAL] = goal }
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

    override suspend fun setWeightTarget(target: Float) {
        context.dataStore.edit { it[SettingsKeys.WEIGHT_TARGET] = target }
    }

    override suspend fun setWeightWeighInDay(day: Int) {
        context.dataStore.edit { it[SettingsKeys.WEIGHT_WEIGH_IN_DAY] = day }
    }

    override suspend fun setColor(key: ColorSettingKey, color: String) {
        val preference = when (key) {
            ColorSettingKey.COMPLETED_TASK_COLOR -> SettingsKeys.COMPLETED_TASK_COLOR
            ColorSettingKey.DEADLINE_SAFE_COLOR -> SettingsKeys.DEADLINE_SAFE_COLOR
            ColorSettingKey.DEADLINE_WARNING_COLOR -> SettingsKeys.DEADLINE_WARNING_COLOR
            ColorSettingKey.DEADLINE_DANGER_COLOR -> SettingsKeys.DEADLINE_DANGER_COLOR
            ColorSettingKey.PROGRESS_BAR_COLOR -> SettingsKeys.PROGRESS_BAR_COLOR
            ColorSettingKey.APPROACHING_GOAL_COLOR -> SettingsKeys.APPROACHING_GOAL_COLOR
            ColorSettingKey.EXCEEDING_GOAL_COLOR -> SettingsKeys.EXCEEDING_GOAL_COLOR
        }
        context.dataStore.edit { it[preference] = color }
    }
}
