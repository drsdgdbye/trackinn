package pro.drsdgdbye.trackinn.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pro.drsdgdbye.trackinn.data.db.dao.ProductDao
import pro.drsdgdbye.trackinn.data.mapper.toDomain
import pro.drsdgdbye.trackinn.data.mapper.toEntity
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.ProductRepository

class ProductRepositoryImpl(private val productDao: ProductDao) : ProductRepository {

    override fun search(query: String): Flow<List<Product>> =
        productDao.search(query).map { rows -> rows.map { it.toDomain() } }

    override fun getAll(): Flow<List<Product>> =
        productDao.getAll().map { rows -> rows.map { it.toDomain() } }

    override fun getAllSortedByModified(): Flow<List<Product>> =
        productDao.getAllSortedByModified().map { rows -> rows.map { it.toDomain() } }

    override suspend fun getById(id: Long): Product? = productDao.getById(id)?.toDomain()

    override suspend fun create(product: Product): Long = productDao.insert(product.toEntity())

    override suspend fun update(product: Product) = productDao.update(product.toEntity())

    override suspend fun delete(product: Product) = productDao.delete(product.toEntity())
}
