package pro.drsdgdbye.trackinn.data.db.dao

import androidx.room.Dao
import androidx.room.Embedded
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.data.db.entity.MealEntity
import pro.drsdgdbye.trackinn.data.db.entity.MealItemEntity

data class MealItemWithDate(
    @Embedded val item: MealItemEntity,
    val date: Long
)

data class UsageRow(val productId: Long?, val compositeDishId: Long?, val count: Int, val sameMeal: Int,
                    val lastId: Long, val weight: Double, val milliliters: Boolean, val pieceCount: Double?)

@Dao
interface MealDao {
    @Query("""SELECT stats.*, item.weight, item.milliliters, item.pieceCount FROM (
        SELECT i.productId, i.compositeDishId, MAX(i.id) AS lastId,
            SUM(CASE WHEN m.date >= :since THEN 1 ELSE 0 END) AS count,
            SUM(CASE WHEN m.date >= :since AND m.type = :type THEN 1 ELSE 0 END) AS sameMeal
        FROM meal_items i JOIN meals m ON m.id = i.mealId
        WHERE i.weight > 0 AND (i.productId IS NOT NULL OR i.compositeDishId IS NOT NULL)
        GROUP BY i.productId, i.compositeDishId
    ) stats JOIN meal_items item ON item.id = stats.lastId""")
    fun usage(since: Long, type: String?): Flow<List<UsageRow>>

    @Query("SELECT * FROM meals ORDER BY date ASC, type ASC")
    fun getAll(): Flow<List<MealEntity>>

    @Query("SELECT meal_items.*, meals.date AS date FROM meal_items INNER JOIN meals ON meal_items.mealId = meals.id ORDER BY meals.date ASC, meal_items.id ASC")
    fun getAllItemsWithDate(): Flow<List<MealItemWithDate>>

    @Query("SELECT * FROM meals WHERE date = :date ORDER BY type ASC")
    fun getMealsByDate(date: Long): Flow<List<MealEntity>>

    @Query("SELECT * FROM meals WHERE date = :date AND type = :type LIMIT 1")
    suspend fun getMealByDateAndType(date: Long, type: String): MealEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertOrReplace(meal: MealEntity): Long

    @Query("SELECT * FROM meal_items WHERE mealId = :mealId ORDER BY id ASC")
    fun getItemsByMealId(mealId: Long): Flow<List<MealItemEntity>>

    @Query("SELECT * FROM meal_items WHERE mealId = :mealId ORDER BY id ASC")
    suspend fun getItemsByMealIdList(mealId: Long): List<MealItemEntity>

    @Query("SELECT meal_items.* FROM meal_items INNER JOIN meals ON meal_items.mealId = meals.id WHERE meals.date = :date ORDER BY meal_items.id ASC")
    fun getItemsByDate(date: Long): Flow<List<MealItemEntity>>

    @Insert
    suspend fun insertItem(item: MealItemEntity): Long

    @Update
    suspend fun updateItem(item: MealItemEntity)

    @Query("DELETE FROM meal_items WHERE id = :itemId")
    suspend fun deleteItem(itemId: Long)

    @Query("DELETE FROM meal_items WHERE mealId = :mealId")
    suspend fun deleteAllItems(mealId: Long)

    @Query("DELETE FROM meals")
    suspend fun deleteAll()

    @Query("DELETE FROM meal_items")
    suspend fun deleteAllItemsGlobal()
}
