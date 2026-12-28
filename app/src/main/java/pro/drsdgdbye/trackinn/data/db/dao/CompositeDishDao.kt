package pro.drsdgdbye.trackinn.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Embedded
import pro.drsdgdbye.trackinn.data.db.entity.ProductEntity
import androidx.room.Update
import pro.drsdgdbye.trackinn.data.db.entity.CompositeDishEntity
import pro.drsdgdbye.trackinn.data.db.entity.CompositeDishIngredientEntity
import kotlinx.coroutines.flow.Flow

data class RecipeRow(
    @Embedded val dish: CompositeDishEntity,
    @Embedded(prefix = "p_") val product: ProductEntity?,
    val quantity: Double?, val pieceSize: Double?, val pieceCount: Double?
)

@Dao
interface CompositeDishDao {
    @Query("SELECT * FROM composite_dishes ORDER BY dishType, name ASC")
    fun getAll(): Flow<List<CompositeDishEntity>>

    @Query("""SELECT d.*, i.quantity, i.pieceSize, i.pieceCount, p.pieceSize AS p_pieceSize, p.id AS p_id, p.name AS p_name, p.category AS p_category,
        p.unit AS p_unit, p.caloriesPer100 AS p_caloriesPer100, p.proteinPer100 AS p_proteinPer100,
        p.fatPer100 AS p_fatPer100, p.carbsPer100 AS p_carbsPer100, p.lastModified AS p_lastModified, p.barcode AS p_barcode
        FROM composite_dishes d LEFT JOIN composite_dish_ingredients i ON i.dishId = d.id
        LEFT JOIN products p ON p.id = i.productId WHERE :id IS NULL OR d.id = :id
        ORDER BY d.dishType, d.name, d.id, i.position""")
    fun recipes(id: Long?): Flow<List<RecipeRow>>

    @Query("SELECT * FROM composite_dishes WHERE id = :id")
    suspend fun getById(id: Long): CompositeDishEntity?

    @Query("SELECT * FROM composite_dishes WHERE name = :name LIMIT 1")
    suspend fun getByName(name: String): CompositeDishEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(dish: CompositeDishEntity): Long

    @Update
    suspend fun update(dish: CompositeDishEntity)

    @Delete
    suspend fun delete(dish: CompositeDishEntity)

    @Query("DELETE FROM composite_dishes")
    suspend fun deleteAll()

    @Query("DELETE FROM composite_dish_ingredients")
    suspend fun deleteAllIngredientsGlobal()

    @Query("SELECT * FROM composite_dish_ingredients WHERE dishId = :dishId ORDER BY position ASC")
    fun getIngredients(dishId: Long): Flow<List<CompositeDishIngredientEntity>>

    @Query("SELECT * FROM composite_dish_ingredients WHERE dishId = :dishId ORDER BY position ASC")
    suspend fun getIngredientsList(dishId: Long): List<CompositeDishIngredientEntity>

    @Insert
    suspend fun insertIngredient(ingredient: CompositeDishIngredientEntity): Long

    @Insert
    suspend fun insertIngredients(ingredients: List<CompositeDishIngredientEntity>)

    @Delete
    suspend fun deleteIngredient(ingredient: CompositeDishIngredientEntity)

    @Query("DELETE FROM composite_dish_ingredients WHERE dishId = :dishId")
    suspend fun deleteAllIngredients(dishId: Long)
}
