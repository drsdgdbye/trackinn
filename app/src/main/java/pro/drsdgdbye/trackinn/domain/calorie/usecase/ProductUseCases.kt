package pro.drsdgdbye.trackinn.domain.calorie.usecase

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.ProductRepository

class SearchProductsUseCase(private val repository: ProductRepository) {
    operator fun invoke(query: String, limit: Int, category: String? = null, recent: Boolean = false): Flow<List<Product>> =
        repository.search(query.trim(), limit, category, recent)
}

class ObserveCategoriesUseCase(private val repository: ProductRepository) {
    operator fun invoke() = repository.categories()
}

class CountProductDishesUseCase(private val repository: ProductRepository) {
    suspend operator fun invoke(id: Long) = repository.dishCount(id)
}

class GetProductUseCase(private val repository: ProductRepository) {
    suspend operator fun invoke(id: Long): Product? =
        repository.getById(id)
}

sealed interface ProductSaveResult {
    data class Saved(val id: Long) : ProductSaveResult
    data class Duplicate(val id: Long) : ProductSaveResult
    data class Invalid(val field: ProductField) : ProductSaveResult
}

class SaveProductUseCase(private val repository: ProductRepository) {
    suspend operator fun invoke(id: Long, draft: ProductDraft): ProductSaveResult {
        draft.invalidField()?.let { return ProductSaveResult.Invalid(it) }
        val name = draft.name.trim()
        val barcode = normalizeBarcode(draft.barcode)
        barcode?.let { repository.byBarcode(it) }?.takeIf { it.id != id }?.let { return ProductSaveResult.Duplicate(it.id) }
        repository.matchingId(name, id)?.let { return ProductSaveResult.Duplicate(it) }
        val values = requireNotNull(draft.nutrients())
        val product = Product(id, name, draft.category.trim().ifBlank { null }, draft.unit,
            values.calories, values.protein, values.fat, values.carbs, barcode = barcode)
        if (id == 0L) return ProductSaveResult.Saved(repository.create(product))
        repository.update(product)
        return ProductSaveResult.Saved(id)
    }
}

class DeleteProductUseCase(private val repository: ProductRepository) {
    suspend operator fun invoke(product: Product) =
        repository.delete(product)
}
