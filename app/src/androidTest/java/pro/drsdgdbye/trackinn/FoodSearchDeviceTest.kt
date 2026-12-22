package pro.drsdgdbye.trackinn

import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import org.junit.Assert.*
import org.junit.Test
import pro.drsdgdbye.trackinn.data.db.TrackinnDatabase
import pro.drsdgdbye.trackinn.data.db.entity.ProductEntity
import pro.drsdgdbye.trackinn.data.repository.*
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.usecase.*

class FoodSearchDeviceTest {
    @Test fun mixedSearchAndLastPortion() = runBlocking {
        val db = Room.inMemoryDatabaseBuilder(InstrumentationRegistry.getInstrumentation().targetContext, TrackinnDatabase::class.java).build()
        try {
            val products = ProductRepositoryImpl(db.productDao(), db.mealDao())
            val dishes = CompositeDishRepositoryImpl(db)
            val milk = ProductEntity(name = "Молоко", caloriesPer100 = 60.0, proteinPer100 = 3.0, fatPer100 = 3.2, carbsPer100 = 4.0, unit = "ML")
            db.productDao().insertAll(List(6900) { milk.copy(name = "Продукт тестовый $it") })
            val id = db.productDao().insert(milk.copy(barcode = "4606068695224"))
            db.productDao().insert(milk.copy(name = "Молоко А"))
            val usedId = db.productDao().insert(milk.copy(name = "Молоко Б"))
            val product = products.getById(id)!!
            AddMealItemUseCase(MealRepositoryImpl(db.mealDao()))("DINNER", System.currentTimeMillis(), Food(products.getById(usedId)!!), 235)
            SaveDishUseCase(dishes)(Recipe(CompositeDish(0, "Коктейль", "DRINK", 200), listOf(Ingredient(product, 200))))
            val request = MutableStateFlow(FoodSearchRequest("молоко", dishes = true, mealType = "DINNER"))
            val pages = SearchProductsUseCase(products, dishes)(request).produceIn(this)
            try {
                suspend fun find(query: String, limit: Int = 30): SearchPage {
                    val start = System.currentTimeMillis()
                    request.value = request.value.copy(query = query, limit = limit)
                    val page = withTimeout(10000) { pages.receive() }
                    android.util.Log.i("FoodSearchTest", "$query: ${System.currentTimeMillis() - start} ms")
                    assertEquals(request.value, page.request)
                    return page
                }
                val results = find("молоко").results
                request.value = request.value.copy(filter = FoodFilter.DISHES)
                val filtered = withTimeout(10000) { pages.receive() }
                assertEquals(4, filtered.total)
                assertEquals(3, filtered.productCount)
                assertEquals(1, filtered.dishCount)
                assertEquals("Коктейль", filtered.results.single().card.food.name)
                request.value = request.value.copy(filter = FoodFilter.ALL)
                withTimeout(10000) { pages.receive() }
                assertEquals(listOf("Молоко", "Молоко Б", "Молоко А", "Коктейль"), results.map { it.card.food.name })
                assertEquals(235, results[1].match.lastWeight)
                assertEquals(id, find("4606068695224").results.single().card.food.productId)
                assertTrue(find("молко").results.first().match.approximate)
                val firstPage = find("тест прод")
                assertTrue(firstPage.more)
                assertEquals(6900, firstPage.total)
                assertEquals(60, find("тест прод", 60).results.size)
                db.productDao().insert(milk.copy(name = "Тест прод"))
                assertEquals("Тест прод", withTimeout(10000) { pages.receive() }.results.first().card.food.name)
            } finally { pages.cancel() }
        } finally { db.close() }
    }
}
