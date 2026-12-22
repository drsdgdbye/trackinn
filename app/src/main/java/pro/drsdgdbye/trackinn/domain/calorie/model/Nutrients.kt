package pro.drsdgdbye.trackinn.domain.calorie.model

data class Nutrients(val calories: Double, val protein: Double, val fat: Double, val carbs: Double)

data class Ingredient(val product: Product?, val grams: Int)

data class Recipe(val dish: CompositeDish, val ingredients: List<Ingredient>) {
    val food = Food(dish.name, ingredients, dish.cookedWeightGrams, dishId = dish.id)
}

data class Food(
    val name: String,
    val ingredients: List<Ingredient>,
    val cookedGrams: Int,
    val dishId: Long? = null,
    val productId: Long? = null,
    val previousPortion: MealItem? = null
) {
    constructor(product: Product) : this(product.name, listOf(Ingredient(product, 100)), 100, productId = product.id)

    constructor(item: MealItem) : this(item.name, emptyList(), item.weight, item.compositeDishId, item.productId, item)

    val milliliters = previousPortion?.milliliters ?: (productId != null && ingredients.singleOrNull()?.product?.unit == "ML")
    val ingredientGrams = if (ingredients.all { it.product?.unit == "GRAM" }) ingredients.sumOf { it.grams.toLong() } else null
    private val complete = ingredients.isNotEmpty() && ingredients.all { it.product != null && it.grams > 0 }

    // Округление выполняется только при отображении.
    private fun calculate(grams: Int, weight: Int): Nutrients? {
        if (!complete) return null
        fun amount(field: (Product) -> Double) =
            ingredients.sumOf { it.grams * field(requireNotNull(it.product)) } * grams / weight / 100
        return Nutrients(amount(Product::caloriesPer100), amount(Product::proteinPer100),
            amount(Product::fatPer100), amount(Product::carbsPer100))
    }

    val total = previousPortion?.let { portion(cookedGrams) } ?: calculate(1, 1)
    fun portion(grams: Int): Nutrients? {
        if (grams <= 0 || cookedGrams <= 0) return null
        val item = previousPortion ?: return calculate(grams, cookedGrams)
        val portion = if (grams == item.weight) item else item.resized(grams)
        return Nutrients(portion.calories, portion.protein, portion.fat, portion.carbs)
    }
}
