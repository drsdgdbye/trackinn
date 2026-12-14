package pro.drsdgdbye.trackinn.domain.weight.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.weight.model.*

interface WeightEntryRepository {
    fun getAll(): Flow<List<WeightEntry>>
    suspend fun add(weightKg: Double): Long
    suspend fun deleteAll()
}
