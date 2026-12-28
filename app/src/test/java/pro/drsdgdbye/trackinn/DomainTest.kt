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
import pro.drsdgdbye.trackinn.domain.calorie.usecase.UpdateMealItemUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ObserveDailyMealsUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.ObserveRecentMealItemsUseCase
import pro.drsdgdbye.trackinn.domain.calorie.usecase.AddMealItemUseCase
import pro.drsdgdbye.trackinn.domain.todo.model.deadlineUrgency

class DomainTest {
    @Test
    fun foodFactsLanguageLabelDoesNotBecomeProductName() {
        assertEquals("", pro.drsdgdbye.trackinn.data.repository.foodFactsName("", " Russian "))
        assertEquals("Овсянка", pro.drsdgdbye.trackinn.data.repository.foodFactsName("Russian", "Овсянка"))
    }

    @Test
    fun barcodeChecksDigitAndNormalizesUpcWithoutLosingZeros() {
        assertEquals("0036000291452", normalizeBarcode(" 036000291452 "))
        assertEquals("0036000291452", normalizeBarcode("0036000291452"))
        assertEquals("96385074", normalizeBarcode("96385074"))
        assertEquals(null, normalizeBarcode("96385075"))
        assertEquals(null, normalizeBarcode("96385a74"))
    }

    @Test
    fun productDraftDistinguishesBlankFromInvalidAmounts() {
        val water = ProductDraft(name = "Вода", calories = "0", unit = "ML")
        assertEquals(Nutrients(0.0, 0.0, 0.0, 0.0), water.nutrients())
        assertEquals(ProductField.CALORIES, water.copy(calories = "").invalidField())
        assertEquals(ProductField.FAT, water.copy(fat = "-1").invalidField())
        assertEquals(ProductField.PROTEIN, water.copy(protein = "2,5.1").invalidField())
    }

    @Test
    fun fractionalNutritionSurvivesInputResizeAndBackup() {
        val draft = ProductDraft(name = "Молоко", calories = "52,4", protein = "3.15", fat = "2,5", carbs = "4.7")
        assertEquals(null, draft.invalidField())
        assertEquals(Nutrients(52.4, 3.15, 2.5, 4.7), draft.nutrients())
        assertEquals(null, draft.copy(fat = "NaN").nutrients())
        val portion = item.copy(calories = 52.4, proteinPer100 = 3.15, fatPer100 = 2.5, carbsPer100 = 4.7).resized(125.0)
        assertEquals(65.5, portion.calories, 1e-9)
        assertEquals(3.9375, portion.protein, 1e-9)
        val gson = Gson()
        val backup = ExportData(mealItems = listOf(portion.toEntity()))
        assertEquals(portion, parseBackup(gson.toJson(backup), gson).mealItems.single().toDomain())
        val old = gson.toJsonTree(backup).asJsonObject.apply {
            getAsJsonArray("mealItems")[0].asJsonObject.addProperty("calories", 125)
        }
        assertEquals(125.0, parseBackup(old.toString(), gson).mealItems.single().calories, 0.0)
    }

    @Test
    fun liquidPortionsDoNotSupplyCookedWeight() {
        val milk = Product(name = "Молоко", unit = "ML", caloriesPer100 = 60.0, proteinPer100 = 3.0, fatPer100 = 3.0, carbsPer100 = 5.0)
        assertTrue(Food(milk).milliliters)
        assertEquals(150.0, Food(milk).portion(250.0)?.calories!!, 1e-9)
        val dish = Food("Каша", listOf(Ingredient(milk, 250.0)), 180.0)
        assertEquals(null, dish.ingredientGrams)
        assertEquals(75.0, dish.portion(90.0)?.calories!!, 1e-9)
    }

    @Test
    fun cookedWeightScalesPortionsWithoutRoundingIndividualIngredients() {
        val rice = Product(name = "Рис", caloriesPer100 = 350.0, proteinPer100 = 7.0, fatPer100 = 1.0, carbsPer100 = 78.0)
        val food = Food("Рис варёный", listOf(Ingredient(rice, 50.0), Ingredient(rice, 50.0)), 250.0)
        assertEquals(Nutrients(350.0, 7.0, 1.0, 78.0), food.total)
        assertEquals(Nutrients(140.0, 2.8, 0.4, 31.2), food.portion(100.0))
        assertEquals(food.total, food.portion(250.0))
        assertEquals(null, food.copy(cookedGrams = 0.0).portion(100.0))
        assertEquals(null, food.copy(ingredients = listOf(Ingredient(null, 50.0))).total)
    }

    private val item = MealItem(41, 12, productId = 23, name = "Рис", weight = 100.0, calories = 131.0, proteinPer100 = 7.0)

    @Test
    fun recentPortionsKeepLatestEntriesAndCanBeRepeated() = runBlocking {
        val latest = item.copy(id = 1, weight = 200.0, calories = 262.0, protein = 14.0)
        var saved: MealItem? = null
        val history = (1L..21L).map { id ->
            MealItemWithDate(item.copy(id = id + 100, productId = null, compositeDishId = id), id)
        } + listOf(MealItemWithDate(item, 22), MealItemWithDate(latest, 23))
        val repository = object : MealRepository {
            override fun getAllItemsWithDate() = flowOf(history)
            override suspend fun getOrCreateMeal(date: Long, type: String) = 99L
            override suspend fun addItem(item: MealItem): Long {
                saved = item
                return 1L
            }
            override fun getMealsByDate(date: Long) = error("Не используется")
            override fun getItemsByDate(date: Long) = error("Не используется")
            override suspend fun updateItem(item: MealItem) = error("Не используется")
            override suspend fun deleteItem(itemId: Long) = error("Не используется")
            override suspend fun deleteAll() = error("Не используется")
        }
        val recent = ObserveRecentMealItemsUseCase(repository)().first()
        assertEquals(latest, recent.first())
        assertEquals((21L downTo 2L).toList(), recent.drop(1).map { it.compositeDishId })
        val food = Food(latest)
        assertEquals(131.0, food.portion(100.0)!!.calories, 0.0)
        AddMealItemUseCase(repository)("DINNER", 24, food, latest.portion)
        assertEquals(latest.copy(id = 0, mealId = 99), saved)
    }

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
        val update = UpdateMealItemUseCase(repository)
        update(item, " Овсянка ", item.portion)
        assertEquals(item.copy(name = "Овсянка"), saved)
        update(item, " ", Portion(150.0))
        assertEquals(item.copy(name = "Овсянка"), saved)
        update(saved, "Овсянка с молоком", Portion(150.0))
        update(saved, "Другое название", Portion(0.0))
        assertEquals("Овсянка с молоком", saved.name)
        assertEquals(Nutrients(196.5, 10.5, 0.0, 0.0), ObserveDailyMealsUseCase(repository)(0).first().totals)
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
        val themed = backup.copy(settings = mapOf("theme" to "SYSTEM", "color_theme" to "BASIL"))
        assertEquals(themed.settings, parseBackup(gson.toJson(themed), gson).settings)
        val badPalette = backup.copy(settings = mapOf("color_theme" to "unknown"))
        assertTrue(runCatching { parseBackup(gson.toJson(badPalette), gson) }.isFailure)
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
