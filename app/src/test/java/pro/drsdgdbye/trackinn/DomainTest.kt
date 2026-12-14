package pro.drsdgdbye.trackinn

import com.google.gson.Gson
import java.util.Calendar
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import pro.drsdgdbye.trackinn.data.export.ExportData
import pro.drsdgdbye.trackinn.data.export.parseBackup
import pro.drsdgdbye.trackinn.data.mapper.toDomain
import pro.drsdgdbye.trackinn.data.mapper.toEntity
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.MealRepository
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ChangeMealWeightUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ObserveDailyMealsUseCase
import pro.drsdgdbye.trackinn.domain.todo.model.deadlineUrgency

class DomainTest {
    private val item = MealItem(41, 12, productId = 23, name = "Рис", weight = 100, calories = 131, proteinPer100 = 7)

    @Test
    fun dailyTotalsUseOnlyMatchingMealsAndRecalculatePortions() = runBlocking {
        var saved = item
        val repository = object : MealRepository {
            override fun getMealsByDate(date: Long) = flowOf(listOf(Meal(12, "LUNCH", date)))
            override fun getItemsByDate(date: Long) = flowOf(listOf(saved, item.copy(mealId = 99)))
            override suspend fun updateItem(item: MealItem) { saved = item }
            override fun getAllItemsWithDate() = error("Не нужна полная история")
            override suspend fun getOrCreateMeal(date: Long, type: String) = error("Лишняя запись")
            override suspend fun addItem(item: MealItem) = error("Лишняя запись")
            override suspend fun deleteItem(itemId: Long) = error("Лишнее удаление")
            override suspend fun deleteAll() = error("Лишнее удаление")
        }
        val change = ChangeMealWeightUseCase(repository)
        change(item, 150)
        change(item, 0)
        assertEquals(Nutrients(196, 10, 0, 0), ObserveDailyMealsUseCase(repository)(0).first().totals)
    }

    @Test
    fun backupPreservesReferencesAndRejectsInvalidSettings() {
        val backup = ExportData(mealItems = listOf(item.toEntity()))
        val gson = Gson()
        assertEquals(item, parseBackup(gson.toJson(backup), gson).mealItems.single().toDomain())
        val legacy = gson.toJsonTree(backup).asJsonObject.apply { remove("weightEntries") }
        assertTrue(parseBackup(legacy.toString(), gson).weightEntries.isEmpty())
        val invalid = backup.copy(settings = mapOf("theme" to "unknown"))
        assertTrue(runCatching { parseBackup(gson.toJson(invalid), gson) }.isFailure)
        assertTrue(runCatching { parseBackup("{}", gson) }.isFailure)
    }

    @Test
    fun deadlineUsesLocalTimeAndClampsOverdueTasks() {
        val noon = Calendar.getInstance().apply { clear(); set(2026, 5, 5, 12, 0) }.timeInMillis
        assertEquals(0f, deadlineUrgency(null, null, noon))
        assertEquals(0.5f, deadlineUrgency(noon, noon, noon - 43_200_000))
        assertEquals(1f, deadlineUrgency(noon, noon, noon + 1))
    }
}
