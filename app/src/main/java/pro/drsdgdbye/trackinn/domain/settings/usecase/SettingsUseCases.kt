package pro.drsdgdbye.trackinn.domain.settings.usecase

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.settings.model.*
import pro.drsdgdbye.trackinn.domain.settings.repository.SettingsRepository

class ObserveSettingsUseCase(private val repository: SettingsRepository) {
    operator fun invoke(): Flow<AppSettings> = repository.settings
}

class SetCaloriesDailyGoalUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(goal: Int) =
        repository.setCaloriesDailyGoal(goal)
}

class ObserveFoodQueriesUseCase(private val repository: SettingsRepository) {
    operator fun invoke() = repository.foodQueries
}

class UpdateFoodQueriesUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(text: String, remove: Boolean) {
        val query = text.trim().replace(Regex("\\s+"), " ")
        if (query.isEmpty() || query.length > 256) return
        repository.updateFoodQueries { old -> updatedQueries(old, query, remove) }
    }
}

internal fun updatedQueries(old: List<String>, query: String, remove: Boolean): List<String> {
    val others = old.filterNot { it.equals(query, ignoreCase = true) }
    return if (remove) others else (listOf(query) + others).take(10)
}

class SetMacroGoalUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(goal: MacroGoal) = repository.setMacroGoal(goal)
}

class SetColorThemeUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(theme: ColorTheme) = repository.setColorTheme(theme)
}

class SetThemeUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(mode: ThemeMode) =
        repository.setTheme(mode)
}

class SetLanguageUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(lang: String?) =
        repository.setLanguage(lang)
}

class SetModuleEnabledUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(module: String, enabled: Boolean) =
        repository.setModuleEnabled(module, enabled)
}

class SetWaistUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(enabled: Boolean, target: Float) {
        require(target.isFinite() && target >= 0)
        repository.setWaist(enabled, target)
    }
}

class SetWeightTargetUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(target: Float) =
        repository.setWeightTarget(target)
}

class SetWeightWeighInDayUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(day: Int) =
        repository.setWeightWeighInDay(day)
}
