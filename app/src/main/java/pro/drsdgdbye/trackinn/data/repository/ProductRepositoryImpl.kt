package pro.drsdgdbye.trackinn.data.repository

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.Dispatchers
import pro.drsdgdbye.trackinn.data.db.dao.ProductDao
import pro.drsdgdbye.trackinn.data.db.dao.MealDao
import pro.drsdgdbye.trackinn.data.mapper.toDomain
import pro.drsdgdbye.trackinn.data.mapper.toEntity
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.ProductRepository

class ProductRepositoryImpl(private val productDao: ProductDao, private val meals: MealDao) : ProductRepository {
    override fun allProducts() = productDao.getAll().map { rows -> rows.map { it.toDomain() } }

    override suspend fun byBarcode(barcode: String) = productDao.byBarcode(barcode)?.toDomain()

    override fun catalog(limit: Int, category: String?, recent: Boolean) =
        productDao.catalog(category, recent, limit).map { rows -> rows.map { it.toDomain() } }

    override fun index(category: String?, recent: Boolean) = productDao.observeNames(category, recent).map { rows ->
        rows.map { SearchEntry(FoodKey(it.id, false), FoodName(it.name), it.barcode) }
    }.flowOn(Dispatchers.Default)

    override suspend fun byIds(ids: List<Long>) = ids.chunked(900).flatMap { productDao.byIds(it) }.map { it.toDomain() }

    override fun usage(since: Long, type: String?) = meals.usage(since, type).map { rows ->
        rows.associate {
            FoodKey(it.compositeDishId ?: requireNotNull(it.productId), it.compositeDishId != null) to
                FoodUsage(it.count, it.sameMeal, it.lastId, it.weight, it.milliliters, it.pieceCount)
        }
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
