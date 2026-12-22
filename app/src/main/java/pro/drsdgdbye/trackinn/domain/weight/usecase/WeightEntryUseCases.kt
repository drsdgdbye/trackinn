package pro.drsdgdbye.trackinn.domain.weight.usecase

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.weight.model.*
import pro.drsdgdbye.trackinn.domain.weight.repository.WeightEntryRepository

class ObserveWeightHistoryUseCase(private val repository: WeightEntryRepository) {
    operator fun invoke(): Flow<List<WeightEntry>> =
        repository.getAll()
}

class RecordWeightUseCase(private val repository: WeightEntryRepository) {
    suspend operator fun invoke(type: MeasurementType, value: Double): Long {
        require(value.isFinite() && value > 0)
        return repository.add(type, value)
    }
}

class UpdateMeasurementUseCase(private val repository: WeightEntryRepository) {
    suspend operator fun invoke(id: Long, value: Double) {
        require(value.isFinite() && value > 0)
        repository.update(id, value)
    }
}

class DeleteMeasurementUseCase(private val repository: WeightEntryRepository) {
    suspend operator fun invoke(id: Long) = repository.delete(id)
}
