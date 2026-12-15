package pro.drsdgdbye.trackinn.domain.calorie.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.calorie.model.*

interface ProductRepository {
    suspend fun byBarcode(barcode: String): Product?
    fun search(query: String, limit: Int, category: String?, recent: Boolean): Flow<List<Product>>
    fun categories(): Flow<List<String>>
    suspend fun dishCount(id: Long): Int
    suspend fun matchingId(name: String, excluding: Long): Long?
    suspend fun getById(id: Long): Product?
    suspend fun create(product: Product): Long
    suspend fun update(product: Product)
    suspend fun delete(product: Product)
}
