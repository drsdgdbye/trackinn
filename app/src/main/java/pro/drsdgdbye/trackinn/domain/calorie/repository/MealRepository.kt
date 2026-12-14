package pro.drsdgdbye.trackinn.domain.calorie.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.calorie.model.*

interface MealRepository {
    fun getMealsByDate(date: Long): Flow<List<Meal>>
    fun getItemsByDate(date: Long): Flow<List<MealItem>>
    fun getAllItemsWithDate(): Flow<List<MealItemWithDate>>
    suspend fun getOrCreateMeal(date: Long, type: String): Long
    suspend fun addItem(item: MealItem): Long
    suspend fun updateItem(item: MealItem)
    suspend fun deleteItem(itemId: Long)
    suspend fun deleteAll()
}
