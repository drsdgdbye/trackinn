package pro.drsdgdbye.trackinn.domain.settings.usecase

import pro.drsdgdbye.trackinn.domain.calorie.repository.MealRepository
import pro.drsdgdbye.trackinn.domain.meditation.repository.SavedTimerRepository
import pro.drsdgdbye.trackinn.domain.settings.repository.SettingsRepository
import pro.drsdgdbye.trackinn.domain.todo.repository.TaskRepository
import pro.drsdgdbye.trackinn.domain.weight.repository.WeightEntryRepository

class DisableModuleUseCase(
    private val settingsRepository: SettingsRepository,
    private val taskRepository: TaskRepository,
    private val mealRepository: MealRepository,
    private val savedTimerRepository: SavedTimerRepository,
    private val weightEntryRepository: WeightEntryRepository
) {
    suspend operator fun invoke(module: String) {
        when (module) {
            "todo" -> taskRepository.deleteCompleted()
            "calories" -> mealRepository.deleteAll()
            "meditation" -> savedTimerRepository.deleteAllSessions()
            "weight" -> weightEntryRepository.deleteAll()
            else -> error("Неизвестный модуль: $module")
        }
        settingsRepository.setModuleEnabled(module, false)
    }
}
