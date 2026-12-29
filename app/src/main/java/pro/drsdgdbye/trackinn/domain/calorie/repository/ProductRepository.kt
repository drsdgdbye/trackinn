package pro.drsdgdbye.trackinn.domain.calorie.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.calorie.model.*

interface ProductRepository {
    fun allProducts(): Flow<List<Product>>
    suspend fun byBarcode(barcode: String): Product?
    fun catalog(limit: Int, category: String?, recent: Boolean): Flow<List<Product>>
    fun index(category: String?, recent: Boolean): Flow<List<SearchEntry>>
    suspend fun byIds(ids: List<Long>): List<Product>
    fun usage(since: Long, type: String?): Flow<Map<FoodKey, FoodUsage>>
    fun categories(): Flow<List<String>>
    suspend fun dishCount(id: Long): Int
    suspend fun matchingId(name: String, excluding: Long): Long?
    suspend fun getById(id: Long): Product?
    suspend fun create(product: Product): Long
    suspend fun update(product: Product)
    suspend fun delete(product: Product)
}
