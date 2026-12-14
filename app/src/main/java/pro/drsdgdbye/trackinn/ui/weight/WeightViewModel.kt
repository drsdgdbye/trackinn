package pro.drsdgdbye.trackinn.ui.weight

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.settings.usecase.ObserveSettingsUseCase
import pro.drsdgdbye.trackinn.domain.weight.model.WeightEntry
import pro.drsdgdbye.trackinn.domain.weight.usecase.ObserveWeightHistoryUseCase
import pro.drsdgdbye.trackinn.domain.weight.usecase.RecordWeightUseCase

class WeightViewModel(
    observeWeightHistory: ObserveWeightHistoryUseCase,
    private val recordWeight: RecordWeightUseCase,
    observeSettings: ObserveSettingsUseCase
) : ViewModel() {
    private val settings = observeSettings()

    val entries: StateFlow<List<WeightEntry>> = observeWeightHistory()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val weightTarget: StateFlow<Float> = settings.map { it.weightTarget }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    val weightWeighInDay: StateFlow<Int> = settings.map { it.weightWeighInDay }.distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), java.util.Calendar.SUNDAY)

    fun addEntry(weightKg: Double) {
        viewModelScope.launch { recordWeight(weightKg) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer {
                val container = appContainer()
                WeightViewModel(
                    container.observeWeightHistory,
                    container.recordWeight,
                    container.observeSettings
                )
            }
        }
    }
}
