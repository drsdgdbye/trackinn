package pro.drsdgdbye.trackinn.data.db.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import pro.drsdgdbye.trackinn.data.db.entity.ProductEntity
import kotlinx.coroutines.flow.Flow

data class ProductName(val id: Long, val name: String, val barcode: String?)

@Dao
interface ProductDao {
    @Query("SELECT id, name, barcode FROM products ORDER BY id")
    suspend fun importNames(): List<ProductName>

    @Query("SELECT * FROM products WHERE barcode = :barcode LIMIT 1")
    suspend fun byBarcode(barcode: String): ProductEntity?

    @Query("""SELECT id, name, barcode FROM products WHERE :category IS NULL OR trim(coalesce(category, '')) = :category
        ORDER BY CASE WHEN :recent THEN lastModified END DESC, name COLLATE NOCASE, id""")
    fun observeNames(category: String?, recent: Boolean): Flow<List<ProductName>>

    @Query("SELECT * FROM products WHERE id IN (:ids)")
    suspend fun byIds(ids: List<Long>): List<ProductEntity>

    @Query("SELECT * FROM products ORDER BY name ASC")
    fun getAll(): Flow<List<ProductEntity>>

    @Query("SELECT name FROM products")
    suspend fun getNames(): List<String>

    @Query("""SELECT * FROM products WHERE :category IS NULL OR trim(coalesce(category, '')) = :category
        ORDER BY CASE WHEN :recent THEN lastModified END DESC, name COLLATE NOCASE, id LIMIT :limit""")
    fun catalog(category: String?, recent: Boolean, limit: Int): Flow<List<ProductEntity>>

    @Query("SELECT DISTINCT trim(category) FROM products WHERE trim(category) != '' ORDER BY trim(category) COLLATE NOCASE")
    fun categories(): Flow<List<String>>

    @Query("SELECT COUNT(DISTINCT dishId) FROM composite_dish_ingredients WHERE productId = :id")
    suspend fun dishCount(id: Long): Int

    @Query("SELECT * FROM products WHERE id = :id")
    suspend fun getById(id: Long): ProductEntity?

    @Insert
    suspend fun insert(product: ProductEntity): Long

    @Insert
    suspend fun insertAll(products: List<ProductEntity>): List<Long>

    @Update
    suspend fun update(product: ProductEntity)

    @Delete
    suspend fun delete(product: ProductEntity)

    @Query("DELETE FROM products")
    suspend fun deleteAll()
}
