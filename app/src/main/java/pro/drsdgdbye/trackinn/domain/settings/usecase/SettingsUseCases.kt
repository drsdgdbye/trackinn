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

class SetWeightTargetUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(target: Float) =
        repository.setWeightTarget(target)
}

class SetWeightWeighInDayUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(day: Int) =
        repository.setWeightWeighInDay(day)
}

class SetColorUseCase(private val repository: SettingsRepository) {
    suspend operator fun invoke(key: ColorSettingKey, color: String) =
        repository.setColor(key, color)
}
