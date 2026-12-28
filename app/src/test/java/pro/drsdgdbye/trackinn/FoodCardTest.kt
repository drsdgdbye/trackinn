package pro.drsdgdbye.trackinn

import org.junit.Assert.*
import org.junit.Test
import pro.drsdgdbye.trackinn.domain.calorie.model.*

class FoodCardTest {
    private val milk = Product(name = "Молоко 3,2%\nA\\B", category = "Milk", unit = "ML", lastModified = 0,
        caloriesPer100 = 60.123456, proteinPer100 = 3.2, fatPer100 = 3.2, carbsPer100 = 4.7, barcode = "4606068695224")
    private val dish = FoodCard(CompositeDish(0, "Каша", "MAIN", 355.0), listOf(Ingredient(milk, 100.0), Ingredient(milk, 50.0)))

    @Test fun fractionalPiecesRoundTripWithIndependentSnapshots() {
        val bottle = milk.copy(pieceSize = 250.0)
        val recipe = dish.copy(ingredients = listOf(Ingredient(bottle, 52.5, 105.0, .5)))
        for (ru in listOf(true, false)) for (card in listOf(recipe, FoodCard(bottle))) {
            val text = card.encode(ru)
            assertTrue(text.lineSequence().first().endsWith("v2"))
            assertEquals(card, decodeFoodCard(text))
        }
        assertEquals(52.5, Portion.pieces(105.0, .5).amount, 0.0)
        assertEquals(13.75, Portion.pieces(55.0, .25).amount, 0.0)
        assertEquals(7.5, "7,5".positiveAmount()!!, 0.0)
        assertNull("0.005".positiveAmount())
        assertFalse(Portion(150.0, 55.0, 3.0).valid)
    }

    @Test fun bilingualRoundTripKeepsUnitsPrecisionAndRepeatedIngredients() {
        for (card in listOf(FoodCard(milk), dish)) for (ru in listOf(true, false)) {
            val text = card.encode(ru).replace('.', ',').replace("\n", "\r\n")
            assertEquals(card, decodeFoodCard(text))
        }
    }

    @Test fun rejectsIncompleteAndInconsistentCards() {
        val text = dish.encode(true)
        for (invalid in listOf(text.dropLast(2), text.replace("355 г", "0 г"), text.replace("v1", "v3"),
            text.replace("60.123456", "NaN"), text.replace("100 мл", "100 г"), text.replace("4606068695224", "123"),
            text.replace("60.123456", "50"), text.replace("Ингредиенты: 2", "Ингредиенты: 999999"))) {
            assertTrue(runCatching { decodeFoodCard(invalid) }.isFailure)
        }
    }

    @Test fun conflictRecalculatesOnlyWhenLocalProductChosen() {
        val local = milk.copy(id = 9, caloriesPer100 = 40.0)
        val plan = dish.match(listOf(local), null)
        assertNull(plan.newProducts.single().barcode)
        assertEquals(dish.food.total, plan.resolved.food.total)
        val reused = plan.copy(reuse = setOf(milk))
        assertEquals(60.0, reused.resolved.food.total!!.calories, 0.0)
        assertTrue(reused.newProducts.isEmpty())
        assertTrue(FoodCard(milk).match(listOf(milk.copy(id = 1)), null).duplicate)
    }
}
