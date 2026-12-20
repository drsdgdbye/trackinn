package pro.drsdgdbye.trackinn.domain.calorie.repository

import pro.drsdgdbye.trackinn.domain.calorie.model.FoodCard
import pro.drsdgdbye.trackinn.domain.calorie.model.FoodImport

interface FoodCardRepository {
    suspend fun preview(card: FoodCard): FoodImport
    suspend fun save(plan: FoodImport): Boolean
}
