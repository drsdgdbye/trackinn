package pro.drsdgdbye.trackinn.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pro.drsdgdbye.trackinn.data.db.dao.MealDao
import pro.drsdgdbye.trackinn.data.db.entity.MealEntity
import pro.drsdgdbye.trackinn.data.mapper.toDomain
import pro.drsdgdbye.trackinn.data.mapper.toEntity
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.MealRepository

class MealRepositoryImpl(private val mealDao: MealDao) : MealRepository {

    override fun getMealsByDate(date: Long): Flow<List<Meal>> =
        mealDao.getMealsByDate(startOfDay(date)).map { rows -> rows.map { it.toDomain() } }

    override fun getItemsByDate(date: Long): Flow<List<MealItem>> =
        mealDao.getItemsByDate(startOfDay(date)).map { rows -> rows.map { it.toDomain() } }

    override fun getAllItemsWithDate(): Flow<List<MealItemWithDate>> = mealDao.getAllItemsWithDate().map { rows ->
        rows.map { MealItemWithDate(it.item.toDomain(), it.date) }
    }

    override suspend fun getOrCreateMeal(date: Long, type: String): Long {
        val day = startOfDay(date)
        val existing = mealDao.getMealByDateAndType(day, type)
        return existing?.id ?: mealDao.insertOrReplace(MealEntity(type = type, date = day))
    }

    override suspend fun addItem(item: MealItem): Long = mealDao.insertItem(item.toEntity())

    override suspend fun updateItem(item: MealItem) = mealDao.updateItem(item.toEntity())

    override suspend fun deleteItem(itemId: Long) = mealDao.deleteItem(itemId)

    override suspend fun deleteAll() = mealDao.deleteAll()
}
