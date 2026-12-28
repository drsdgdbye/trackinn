package pro.drsdgdbye.trackinn.domain.calorie.model

data class Nutrients(val calories: Double, val protein: Double, val fat: Double, val carbs: Double) {
    fun perPiece(size: Double) = Nutrients(calories * size / 100, protein * size / 100, fat * size / 100, carbs * size / 100)
}

data class Ingredient(val product: Product?, val grams: Double, val pieceSize: Double? = product?.pieceSize,
                      val pieceCount: Double? = null) {
    val portion get() = Portion(grams, pieceSize, pieceCount)
}

data class Recipe(val dish: CompositeDish, val ingredients: List<Ingredient>) {
    val food = Food(dish.name, ingredients, dish.cookedWeightGrams, dishId = dish.id)
}

data class Food(
    val name: String,
    val ingredients: List<Ingredient>,
    val cookedGrams: Double,
    val dishId: Long? = null,
    val productId: Long? = null,
    val previousPortion: MealItem? = null
) {
    constructor(product: Product) : this(product.name, listOf(Ingredient(product, 100.0)), 100.0, productId = product.id)

    constructor(item: MealItem) : this(item.name, emptyList(), item.weight, item.compositeDishId, item.productId, item)

    val milliliters = previousPortion?.milliliters ?: (productId != null && ingredients.singleOrNull()?.product?.unit == "ML")
    val pieceSize = if (previousPortion != null) previousPortion.pieceSize else if (dishId == null) ingredients.singleOrNull()?.pieceSize else null
    val ingredientGrams = if (ingredients.all { it.product?.unit == "GRAM" }) ingredients.sumOf { it.grams.toBigDecimal() }.toDouble() else null
    private val complete = ingredients.isNotEmpty() && ingredients.all { it.product != null && it.grams > 0 }

    // Округление выполняется только при отображении.
    private fun calculate(grams: Double, weight: Double): Nutrients? {
        if (!complete) return null
        fun amount(field: (Product) -> Double) =
            ingredients.sumOf { it.grams * field(requireNotNull(it.product)) } * grams / weight / 100
        return Nutrients(amount(Product::caloriesPer100), amount(Product::proteinPer100),
            amount(Product::fatPer100), amount(Product::carbsPer100))
    }

    val total = previousPortion?.let { portion(cookedGrams) } ?: calculate(1.0, 1.0)
    fun portion(grams: Double): Nutrients? {
        if (!grams.isFinite() || grams <= 0 || cookedGrams <= 0) return null
        val item = previousPortion ?: return calculate(grams, cookedGrams)
        val portion = if (grams == item.weight) item else item.resized(grams)
        return Nutrients(portion.calories, portion.protein, portion.fat, portion.carbs)
    }
}
