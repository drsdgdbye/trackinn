package pro.drsdgdbye.trackinn.domain.calorie.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.calorie.model.*

interface CompositeDishRepository {
    fun getAll(): Flow<List<CompositeDish>>
    fun search(query: String): Flow<List<CompositeDish>>
    suspend fun getById(id: Long): CompositeDish?
    suspend fun getByName(name: String): CompositeDish?
    suspend fun create(dish: CompositeDish, ingredients: List<CompositeDishIngredient>): Long
    suspend fun update(dish: CompositeDish, ingredients: List<CompositeDishIngredient>)
    suspend fun delete(dish: CompositeDish)
    suspend fun getIngredientsList(dishId: Long): List<CompositeDishIngredient>
}
