package pro.drsdgdbye.trackinn.domain.calorie.usecase

import kotlinx.coroutines.flow.Flow
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.ProductRepository

class SearchProductsUseCase(private val repository: ProductRepository) {
    operator fun invoke(query: String): Flow<List<Product>> =
        repository.search(query)
}

class ObserveProductsUseCase(private val repository: ProductRepository) {
    operator fun invoke(): Flow<List<Product>> =
        repository.getAll()
}

class ObserveRecentProductsUseCase(private val repository: ProductRepository) {
    operator fun invoke(): Flow<List<Product>> =
        repository.getAllSortedByModified()
}

class GetProductUseCase(private val repository: ProductRepository) {
    suspend operator fun invoke(id: Long): Product? =
        repository.getById(id)
}

class CreateProductUseCase(private val repository: ProductRepository) {
    suspend operator fun invoke(product: Product): Long =
        repository.create(product)
}

class UpdateProductUseCase(private val repository: ProductRepository) {
    suspend operator fun invoke(product: Product) =
        repository.update(product)
}

class DeleteProductUseCase(private val repository: ProductRepository) {
    suspend operator fun invoke(product: Product) =
        repository.delete(product)
}
