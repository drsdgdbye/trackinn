package pro.drsdgdbye.trackinn.domain.settings.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.settings.model.*

interface SettingsRepository {
    val settings: Flow<AppSettings>
    suspend fun setCaloriesDailyGoal(goal: Int)
    suspend fun setMacroGoal(goal: MacroGoal)
    suspend fun setTheme(mode: ThemeMode)
    suspend fun setColorTheme(theme: ColorTheme)
    suspend fun setLanguage(lang: String?)
    suspend fun setModuleEnabled(module: String, enabled: Boolean)
    suspend fun setWeightTarget(target: Float)
    suspend fun setWeightWeighInDay(day: Int)
}
