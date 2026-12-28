package pro.drsdgdbye.trackinn

import android.content.Intent
import androidx.test.core.app.ActivityScenario
import androidx.lifecycle.ViewModelProvider
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeout
import pro.drsdgdbye.trackinn.ui.calorie.FoodImportViewModel
import androidx.room.Room
import androidx.test.platform.app.InstrumentationRegistry
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import pro.drsdgdbye.trackinn.data.db.TrackinnDatabase
import pro.drsdgdbye.trackinn.data.repository.CompositeDishRepositoryImpl
import pro.drsdgdbye.trackinn.data.repository.FoodCardRepositoryImpl
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.usecase.*

class FoodCardImportTest {
    @Test fun shareOpensRecipePreview() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val product = Product(name = "Milk", unit = "ML", caloriesPer100 = 60.0, proteinPer100 = 3.0, fatPer100 = 3.0, carbsPer100 = 4.0)
        val recipe = Recipe(CompositeDish(0, "Test recipe 8732", "MAIN", 100.0), listOf(Ingredient(product, 100.0)))
        val intent = Intent(Intent.ACTION_SEND).setType("text/plain").setPackage(context.packageName)
            .putExtra(Intent.EXTRA_TEXT, ExportFoodCardUseCase()(FoodCard(recipe), true))
        ActivityScenario.launch<MainActivity>(intent).use { scenario ->
            lateinit var model: FoodImportViewModel
            scenario.onActivity { model = ViewModelProvider(it, FoodImportViewModel.Factory)[FoodImportViewModel::class.java] }
            runBlocking { withTimeout(5000) { while (model.plan == null) delay(50) } }
            assertEquals(recipe.dish, model.plan?.card?.dish)
        }
    }

    @Test fun importsWithLocalIdsRejectsStalePreviewAndRollsBackOnFailure() = runBlocking {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val db = Room.inMemoryDatabaseBuilder(context, TrackinnDatabase::class.java).build()
        try {
            val repository = FoodCardRepositoryImpl(db)
            val preview = PreviewFoodCardUseCase(repository)
            val save = ImportFoodCardUseCase(repository)
            val milk = Product(123, "Молоко", null, "ML", 60.0, 3.0, 3.2, 4.7)
            val oats = Product(456, "Овсянка", null, "GRAM", 370.0, 13.0, 7.0, 60.0)
            val recipe = Recipe(CompositeDish(789, "Каша", "MAIN", 280.5), listOf(Ingredient(milk, 250.0), Ingredient(oats.copy(pieceSize = 105.0), 52.5, 105.0, .5)))
            val text = ExportFoodCardUseCase()(FoodCard(recipe), true)
            val stale = preview(text)
            assertTrue(save(preview(ExportFoodCardUseCase()(FoodCard(milk), false))))
            assertFalse(save(stale))
            val plan = preview(text)
            assertEquals(1, plan.newProducts.size)
            db.openHelper.writableDatabase.execSQL("CREATE TRIGGER fail_insert BEFORE INSERT ON composite_dishes BEGIN SELECT RAISE(ABORT, 'test'); END")
            assertTrue(runCatching { save(plan) }.isFailure)
            assertEquals(listOf("Молоко"), db.productDao().getNames())
            db.openHelper.writableDatabase.execSQL("DROP TRIGGER fail_insert")
            assertTrue(save(plan))
            val saved = CompositeDishRepositoryImpl(db).recipes().first().single()
            assertEquals(recipe.food.portion(100.0), saved.food.portion(100.0))
            assertEquals(recipe.ingredients.last().portion, saved.ingredients.last().portion)
            assertNotEquals(milk.id, saved.ingredients.first().product!!.id)
            assertTrue(preview(text).duplicate)
        } finally {
            db.close()
        }
    }
}
