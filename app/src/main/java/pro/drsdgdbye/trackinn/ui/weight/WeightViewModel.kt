package pro.drsdgdbye.trackinn.ui.weight

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import java.time.LocalDate
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.settings.usecase.ObserveSettingsUseCase
import pro.drsdgdbye.trackinn.domain.weight.model.MeasurementType
import pro.drsdgdbye.trackinn.domain.weight.usecase.*

data class MeasurementDialogState(val type: MeasurementType, val id: Long? = null, val delete: Boolean = false,
                                  val saving: Boolean = false, val failed: Boolean = false)

class WeightViewModel(
    observe: ObserveWeightHistoryUseCase, settings: ObserveSettingsUseCase,
    private val record: RecordWeightUseCase, private val update: UpdateMeasurementUseCase,
    private val delete: DeleteMeasurementUseCase, calculate: CalculateMeasurementStatsUseCase
) : ViewModel() {
    val period = MutableStateFlow(MeasurementPeriod.MONTH)
    private val today = flow {
        while (true) {
            emit(LocalDate.now())
            delay(60_000)
        }
    }.distinctUntilChanged()
    val data = combine(observe(), settings(), period, today) { entries, preferences, range, date ->
        calculate(entries, preferences, range, date)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    private val pending = MutableStateFlow<MeasurementDialogState?>(null)
    val dialog = pending.asStateFlow()

    fun open(value: MeasurementDialogState?) {
        if (pending.value?.saving != true) pending.value = value
    }

    fun confirm(value: Double? = null) {
        val state = pending.value ?: return
        if (state.saving) return
        pending.value = state.copy(saving = true, failed = false)
        viewModelScope.launch {
            try {
                when {
                    state.delete -> delete(requireNotNull(state.id))
                    state.id != null -> update(state.id, requireNotNull(value))
                    else -> record(state.type, requireNotNull(value))
                }
                pending.value = null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                pending.value = state.copy(failed = true)
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { with(appContainer()) {
                WeightViewModel(observeWeightHistory, observeSettings, recordWeight, updateMeasurement, deleteMeasurement, measurementStats)
            } }
        }
    }
}
