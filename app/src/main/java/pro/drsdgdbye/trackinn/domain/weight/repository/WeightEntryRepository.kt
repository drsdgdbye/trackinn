package pro.drsdgdbye.trackinn.domain.weight.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.weight.model.*

interface WeightEntryRepository {
    fun getAll(): Flow<List<WeightEntry>>
    suspend fun add(type: MeasurementType, value: Double): Long
    suspend fun update(id: Long, value: Double)
    suspend fun delete(id: Long)
    suspend fun deleteAll()
}
