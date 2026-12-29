package pro.drsdgdbye.trackinn

import org.junit.Assert.*
import org.junit.Test
import pro.drsdgdbye.trackinn.domain.calorie.model.*

class NutritionCheckTest {
    @Test fun recentPortionChecksPerHundredAndKeepsAmountAfterCorrection() {
        val row = MealItem(mealId = 1, productId = 5, name = "Финики", weight = 33.0, calories = 171.27,
            protein = 4.29, fat = 21.45, carbs = 22.77)
        val check = Food(row).portionCheck()!!
        assertEquals(147.0, check.mass, 1e-8)
        assertEquals(913.0, check.energy, 1e-8)
        assertEquals(NutritionIssue.EXCESS_MASS, check.issue)
        assertEquals(NutritionIssue.LARGE_MISMATCH, Food(row.copy(milliliters = true)).portionCheck()!!.issue)
        val product = Product(5, row.name, caloriesPer100 = 519.0, proteinPer100 = 13.0, fatPer100 = 23.0, carbsPer100 = 65.0)
        assertNull(Food(product).portionCheck()!!.issue)
        assertEquals(row.portion, row.portion.forProduct(product, false))
        assertEquals(Portion(40.0, 20.0, 2.0), Portion.pieces(15.0, 2.0).forProduct(product.copy(pieceSize = 20.0), false))
    }

    @Test fun comparesWithDeclaredCaloriesWithoutDividingByZero() {
        fun check(kcal: Double, energy: Double) = NutritionCheck(Nutrients(kcal, energy / 4, 0.0, 0.0), "GRAM")
        assertNull(check(100.0, 95.0).issue)
        assertNull(check(100.0, 105.0).issue)
        assertEquals(NutritionIssue.MISMATCH, check(100.0, 105.01).issue)
        assertEquals(NutritionIssue.MISMATCH, check(100.0, 90.0).issue)
        assertEquals(NutritionIssue.LARGE_MISMATCH, check(100.0, 110.01).issue)
        assertNull(check(0.0, 0.0).issue)
        assertNull(check(0.0, 4.0).percent)
        assertEquals(NutritionIssue.LARGE_MISMATCH, check(0.0, 4.0).issue)
    }

    @Test fun matchingCaloriesDoNotTriggerCalorieWarningForExcessMass() {
        val check = NutritionCheck(Nutrients(913.0, 5.0, 97.0, 5.0), "GRAM")
        assertEquals(NutritionIssue.EXCESS_MASS, check.issue)
        assertNull(check.calorieIssue)
    }

    @Test fun preventsImpossibleSolidsButAllowsLiquidsAndLabelRounding() {
        val draft = ProductDraft(name = "Финики", calories = "519", protein = "13", fat = "65", carbs = "69")
        val check = NutritionCheck(draft.nutrients()!!, draft.unit)
        assertEquals(147.0, check.mass, 0.0)
        assertEquals(913.0, check.energy, 0.0)
        assertEquals(NutritionIssue.EXCESS_MASS, check.issue)
        assertEquals(NutritionIssue.LARGE_MISMATCH, check.calorieIssue)
        assertNotNull(draft.invalidField())
        assertNull(draft.copy(unit = "ML").invalidField())
        assertNull(draft.copy(carbs = "24").invalidField())
        assertNotNull(draft.copy(carbs = "24,01").invalidField())
    }
}
