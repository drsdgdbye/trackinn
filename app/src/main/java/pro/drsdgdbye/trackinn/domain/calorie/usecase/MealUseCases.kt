package pro.drsdgdbye.trackinn.domain.calorie.usecase

import kotlinx.coroutines.flow.Flow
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
