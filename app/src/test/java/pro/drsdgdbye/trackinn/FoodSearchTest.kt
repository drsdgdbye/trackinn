package pro.drsdgdbye.trackinn

import org.junit.Assert.*
import org.junit.Test
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.settings.usecase.updatedQueries

class FoodSearchTest {
    @Test fun historyKeepsTenDistinctQueriesAndSupportsRemoval() {
        val full = (1..11).fold(emptyList<String>()) { old, i -> updatedQueries(old, "Сыр $i", false) }
        assertEquals(10, full.size)
        assertFalse("Сыр 1" in full)
        val repeated = updatedQueries(full, "сыр 5", false)
        assertEquals("сыр 5", repeated.first())
        assertEquals(full - "Сыр 5", updatedQueries(repeated, "Сыр 5", true))
    }

    private fun entry(name: String) = SearchEntry(FoodKey(1, false), FoodName(name))

    @Test fun fragmentsNumbersAndHighlights() {
        val name = "Молоко — сгущённое 3,2%"
        val result = FoodQuery("3.2   СГУЩЕН мол").match(entry(name))!!
        assertEquals(listOf("Мол", "сгущён", "3,2"), result.ranges.map { name.substring(it) })
        for (value in listOf("15", "0,5", "5.5")) assertNull(FoodQuery("творог 5").match(entry("Творог $value%"), true))
        assertNull(FoodQuery("---").match(entry(name)))
    }

    @Test fun transpositionAndTyposDoNotChangeNumbers() {
        for (query in listOf("молко", "молокоо", "молокл", "молокоа")) {
            assertTrue(FoodQuery(query).match(entry("Молоко"), true)!!.approximate)
        }
        assertNotNull(FoodQuery("грчека").match(entry("Гречка"), true))
        assertNotNull(FoodQuery("простаквашина").match(entry("Простоквашино"), true))
        assertNull(FoodQuery("сир").match(entry("Сыр"), true))
    }

    @Test fun multipleIngredientsMustAllMatch() {
        val dish = SearchEntry(FoodKey(1, true), FoodName("Смузи"), ingredients = listOf(FoodName("Банан"), FoodName("Молоко")))
        assertEquals(listOf("Молоко", "Банан"), FoodQuery("мол банан").match(dish)!!.ingredients)
        assertNull(FoodQuery("мол клубника").match(dish))
    }
}
