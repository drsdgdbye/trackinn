package pro.drsdgdbye.trackinn.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pro.drsdgdbye.trackinn.data.db.dao.WeightEntryDao
import pro.drsdgdbye.trackinn.data.db.entity.WeightEntryEntity
import pro.drsdgdbye.trackinn.data.mapper.toDomain
import pro.drsdgdbye.trackinn.domain.weight.model.*
import pro.drsdgdbye.trackinn.domain.weight.repository.WeightEntryRepository

class WeightEntryRepositoryImpl(private val weightEntryDao: WeightEntryDao) : WeightEntryRepository {

    override fun getAll(): Flow<List<WeightEntry>> =
        weightEntryDao.getAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun add(type: MeasurementType, value: Double): Long {
        return weightEntryDao.insert(WeightEntryEntity(value = value, type = type.name))
    }

    override suspend fun update(id: Long, value: Double) { check(weightEntryDao.update(id, value) == 1) }
    override suspend fun delete(id: Long) { check(weightEntryDao.delete(id) == 1) }

    override suspend fun deleteAll() = weightEntryDao.deleteAll()
}
