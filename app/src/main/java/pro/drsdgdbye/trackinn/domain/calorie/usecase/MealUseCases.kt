package pro.drsdgdbye.trackinn.domain.calorie.usecase

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.MealRepository

class ObserveMealHistoryUseCase(private val repository: MealRepository) {
    operator fun invoke(): Flow<List<MealItemWithDate>> =
        repository.getAllItemsWithDate()
}

class DeleteMealItemUseCase(private val repository: MealRepository) {
    suspend operator fun invoke(itemId: Long) =
        repository.deleteItem(itemId)
}

class ObserveRecentMealItemsUseCase(private val repository: MealRepository) {
    // shortcut: читаем общую историю; при росте задержки ограничить выборку в DAO.
    operator fun invoke(): Flow<List<MealItem>> = repository.getAllItemsWithDate().map { history ->
        history.asReversed().asSequence().map { it.item }.filter { it.weight > 0 }
            .distinctBy { it.compositeDishId?.let { id -> "dish:$id" } ?: it.productId?.let { id -> "product:$id" }
                ?: "entry:${it.name.trim().lowercase()}:${it.milliliters}" }
            .let { entries ->
                var dishes = 0
                var products = 0
                entries.filter { if (it.compositeDishId != null) dishes++ < 20 else products++ < 20 }
                    .take(40).toList()
            }
    }
}
