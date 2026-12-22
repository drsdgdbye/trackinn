package pro.drsdgdbye.trackinn.ui.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.backup.usecase.ExportBackupUseCase
import pro.drsdgdbye.trackinn.domain.backup.usecase.ExportProductsUseCase
import pro.drsdgdbye.trackinn.domain.backup.usecase.ImportProductsUseCase
import pro.drsdgdbye.trackinn.domain.backup.usecase.RestoreBackupUseCase
import pro.drsdgdbye.trackinn.domain.settings.model.ColorTheme
import pro.drsdgdbye.trackinn.domain.settings.model.MacroGoal
import pro.drsdgdbye.trackinn.domain.settings.model.ThemeMode
import pro.drsdgdbye.trackinn.domain.settings.usecase.DisableModuleUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.ObserveSettingsUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.SetCaloriesDailyGoalUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.SetMacroGoalUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.SetLanguageUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.SetModuleEnabledUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.SetColorThemeUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.SetThemeUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.SetWeightTargetUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.SetWaistUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.SetWeightWeighInDayUseCase

class SettingsViewModel(
    private val setThemeUseCase: SetThemeUseCase,
    private val setColorThemeUseCase: SetColorThemeUseCase,
    private val setLanguageUseCase: SetLanguageUseCase,
    private val setWeightTargetUseCase: SetWeightTargetUseCase,
    private val setWaistUseCase: SetWaistUseCase,
    private val setWeightWeighInDayUseCase: SetWeightWeighInDayUseCase,
    private val setCaloriesDailyGoalUseCase: SetCaloriesDailyGoalUseCase,
    private val setMacroGoalUseCase: SetMacroGoalUseCase,
    observeSettings: ObserveSettingsUseCase,
    private val exportBackup: ExportBackupUseCase,
    private val exportProducts: ExportProductsUseCase,
    private val restoreBackup: RestoreBackupUseCase,
    private val importProducts: ImportProductsUseCase,
    private val setModuleEnabled: SetModuleEnabledUseCase,
    private val disableModule: DisableModuleUseCase
) : ViewModel() {

    suspend fun setTheme(mode: ThemeMode) = setThemeUseCase(mode)
    fun setColorTheme(theme: ColorTheme) {
        viewModelScope.launch { setColorThemeUseCase(theme) }
    }
    suspend fun setLanguage(lang: String?) = setLanguageUseCase(lang)
    suspend fun setWeightTarget(target: Float) = setWeightTargetUseCase(target)
    fun setWaist(enabled: Boolean, target: Float) {
        viewModelScope.launch { setWaistUseCase(enabled, target) }
    }
    suspend fun setWeightWeighInDay(day: Int) = setWeightWeighInDayUseCase(day)
    suspend fun setCaloriesDailyGoal(goal: Int) = setCaloriesDailyGoalUseCase(goal)
    fun setMacroGoal(goal: MacroGoal) { viewModelScope.launch { setMacroGoalUseCase(goal) } }
    val settings = observeSettings()
    suspend fun exportToJson() = exportBackup()
    suspend fun exportProductsToJson() = exportProducts()
    suspend fun importFromJson(json: String) = restoreBackup(json)
    suspend fun importProductsFromJson(json: String) = importProducts(json)

    private val _pendingDisableModule = MutableStateFlow<String?>(null)
    val pendingDisableModule: StateFlow<String?> = _pendingDisableModule.asStateFlow()

    private val _showDisableConfirmDialog = MutableStateFlow(false)
    val showDisableConfirmDialog: StateFlow<Boolean> = _showDisableConfirmDialog.asStateFlow()

    private val _wipeFailed = MutableStateFlow(false)
    val wipeFailed: StateFlow<Boolean> = _wipeFailed.asStateFlow()

    fun requestDisable(module: String) {
        _pendingDisableModule.value = module
        _showDisableConfirmDialog.value = true
    }

    fun cancelDisable() {
        _pendingDisableModule.value = null
        _showDisableConfirmDialog.value = false
    }

    fun confirmDisable() {
        val module = _pendingDisableModule.value ?: return
        viewModelScope.launch {
            try {
                disableModule(module)
                _pendingDisableModule.value = null
                _showDisableConfirmDialog.value = false
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                _wipeFailed.value = true
            }
        }
    }

    fun enable(module: String) {
        viewModelScope.launch { setModuleEnabled(module, true) }
    }

    fun consumeWipeFailed() {
        _wipeFailed.value = false
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                SettingsViewModel(
                    container.setTheme,
                    container.setColorTheme,
                    container.setLanguage,
                    container.setWeightTarget,
                    container.setWaist,
                    container.setWeightWeighInDay,
                    container.setCaloriesDailyGoal,
                    container.setMacroGoal,
                    container.observeSettings,
                    container.exportBackup,
                    container.exportProducts,
                    container.restoreBackup,
                    container.importProducts,
                    container.setModuleEnabled,
                    container.disableModule
                )
            }
        }
    }
}
