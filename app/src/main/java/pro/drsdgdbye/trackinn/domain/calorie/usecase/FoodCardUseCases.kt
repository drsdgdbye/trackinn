package pro.drsdgdbye.trackinn.domain.calorie.usecase

import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.FoodCardRepository

class ExportFoodCardUseCase {
    operator fun invoke(card: FoodCard, russian: Boolean) = card.encode(russian)
}

class PreviewFoodCardUseCase(private val repository: FoodCardRepository) {
    suspend operator fun invoke(text: String) = repository.preview(decodeFoodCard(text.trim()))
}

class ImportFoodCardUseCase(private val repository: FoodCardRepository) {
    suspend operator fun invoke(plan: FoodImport): Boolean {
        require(plan.canSave)
        plan.resolved.validate()
        return repository.save(plan)
    }
}
