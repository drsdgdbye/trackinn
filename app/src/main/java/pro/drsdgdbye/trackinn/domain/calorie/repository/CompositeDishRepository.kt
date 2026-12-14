package pro.drsdgdbye.trackinn.domain.calorie.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.calorie.model.*

interface CompositeDishRepository {
    fun recipes(id: Long? = null): Flow<List<Recipe>>
    suspend fun getByName(name: String): CompositeDish?
    suspend fun create(dish: CompositeDish, ingredients: List<CompositeDishIngredient>): Long
    suspend fun update(dish: CompositeDish, ingredients: List<CompositeDishIngredient>)
    suspend fun delete(dish: CompositeDish)
}
