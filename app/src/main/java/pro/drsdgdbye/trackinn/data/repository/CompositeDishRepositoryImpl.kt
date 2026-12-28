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

    override fun recipes(id: Long?): Flow<List<Recipe>> = compositeDishDao.recipes(id).map { rows ->
        rows.groupBy { it.dish }.map { (dish, entries) ->
            Recipe(dish.toDomain(), entries.mapNotNull { row ->
                row.quantity?.let { Ingredient(row.product?.toDomain(), it, row.pieceSize, row.pieceCount) }
            })
        }
    }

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

}
