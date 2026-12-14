package pro.drsdgdbye.trackinn.domain.weight.usecase

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.weight.model.*
import pro.drsdgdbye.trackinn.domain.weight.repository.WeightEntryRepository

class ObserveWeightHistoryUseCase(private val repository: WeightEntryRepository) {
    operator fun invoke(): Flow<List<WeightEntry>> =
        repository.getAll()
}

class RecordWeightUseCase(private val repository: WeightEntryRepository) {
    suspend operator fun invoke(weightKg: Double): Long =
        repository.add(weightKg)
}
