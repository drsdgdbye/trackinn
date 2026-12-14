package pro.drsdgdbye.trackinn.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pro.drsdgdbye.trackinn.data.db.TrackinnDatabase
import pro.drsdgdbye.trackinn.data.mapper.toDomain
import pro.drsdgdbye.trackinn.data.mapper.toEntity
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.CompositeDishRepository

class CompositeDishRepositoryImpl(private val db: TrackinnDatabase) : CompositeDishRepository {
    private val compositeDishDao = db.compositeDishDao()

    override fun getAll(): Flow<List<CompositeDish>> =
        compositeDishDao.getAll().map { rows -> rows.map { it.toDomain() } }

    override fun search(query: String): Flow<List<CompositeDish>> =
        compositeDishDao.search(query).map { rows -> rows.map { it.toDomain() } }

    override suspend fun getById(id: Long): CompositeDish? = compositeDishDao.getById(id)?.toDomain()

    override suspend fun getByName(name: String): CompositeDish? = compositeDishDao.getByName(name)?.toDomain()

    override suspend fun create(dish: CompositeDish, ingredients: List<CompositeDishIngredient>) = db.withTransaction {
        val dishId = compositeDishDao.insert(dish.toEntity())
        val ingredientsWithDishId = ingredients.map { it.toEntity().copy(dishId = dishId) }
        compositeDishDao.insertIngredients(ingredientsWithDishId)
        dishId
    }

    override suspend fun update(dish: CompositeDish, ingredients: List<CompositeDishIngredient>) = db.withTransaction {
        compositeDishDao.update(dish.toEntity())
        compositeDishDao.deleteAllIngredients(dish.id)
        val ingredientsWithDishId = ingredients.map { it.toEntity().copy(dishId = dish.id) }
        compositeDishDao.insertIngredients(ingredientsWithDishId)
    }

    override suspend fun delete(dish: CompositeDish) = compositeDishDao.delete(dish.toEntity())

    override suspend fun getIngredientsList(dishId: Long): List<CompositeDishIngredient> =
        compositeDishDao.getIngredientsList(dishId).map { it.toDomain() }
}
