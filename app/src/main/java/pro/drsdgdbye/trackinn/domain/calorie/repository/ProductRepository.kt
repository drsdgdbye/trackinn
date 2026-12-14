package pro.drsdgdbye.trackinn.domain.calorie.repository

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.calorie.model.*

interface ProductRepository {
    fun search(query: String): Flow<List<Product>>
    fun getAll(): Flow<List<Product>>
    fun getAllSortedByModified(): Flow<List<Product>>
    suspend fun getById(id: Long): Product?
    suspend fun create(product: Product): Long
    suspend fun update(product: Product)
    suspend fun delete(product: Product)
}
