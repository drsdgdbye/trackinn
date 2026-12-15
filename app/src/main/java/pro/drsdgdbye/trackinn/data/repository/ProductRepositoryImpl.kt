package pro.drsdgdbye.trackinn.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import pro.drsdgdbye.trackinn.data.db.dao.ProductDao
import pro.drsdgdbye.trackinn.data.mapper.toDomain
import pro.drsdgdbye.trackinn.data.mapper.toEntity
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.ProductRepository

class ProductRepositoryImpl(private val productDao: ProductDao) : ProductRepository {
    override suspend fun byBarcode(barcode: String) = productDao.byBarcode(barcode)?.toDomain()

    // SQLite NOCASE не учитывает регистр кириллицы. Полные записи нужны только для выдачи.
    override fun search(query: String, limit: Int, category: String?, recent: Boolean): Flow<List<Product>> {
        if (query.isBlank()) return productDao.catalog(category, recent, limit).map { rows -> rows.map { it.toDomain() } }
        return productDao.observeNames(category, recent).map { names ->
            val ids = names.filter { it.name.contains(query, ignoreCase = true) }.sortedBy {
                when {
                    it.name.equals(query, ignoreCase = true) -> 0
                    it.name.startsWith(query, ignoreCase = true) -> 1
                    else -> 2
                }
            }.take(limit).map { it.id }
            ids.chunked(900).flatMap { batch ->
                val products = productDao.byIds(batch).associateBy { it.id }
                batch.mapNotNull { products[it]?.toDomain() }
            }
        }.flowOn(Dispatchers.Default)
    }

    override fun categories() = productDao.categories()
    override suspend fun dishCount(id: Long) = productDao.dishCount(id)
    override suspend fun matchingId(name: String, excluding: Long) = withContext(Dispatchers.Default) {
        productDao.observeNames(null, false).first().find { it.id != excluding && it.name.trim().equals(name, true) }?.id
    }

    override suspend fun getById(id: Long): Product? = productDao.getById(id)?.toDomain()

    override suspend fun create(product: Product): Long = productDao.insert(product.toEntity())

    override suspend fun update(product: Product) = productDao.update(product.toEntity())

    override suspend fun delete(product: Product) = productDao.delete(product.toEntity())
}
