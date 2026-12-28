package pro.drsdgdbye.trackinn.domain.calorie.model

data class FoodCard(val dish: CompositeDish?, val ingredients: List<Ingredient>) {
    constructor(product: Product) : this(null, listOf(Ingredient(product, 100.0)))
    constructor(recipe: Recipe) : this(recipe.dish, recipe.ingredients)

    val products get() = ingredients.map { requireNotNull(it.product) }.distinct()
    val food get() = dish?.let { Recipe(it, ingredients).food } ?: Food(products.single())

    fun validate() {
        require(ingredients.size in 1..200 && ingredients.all { it.portion.valid })
        if (dish == null) require(ingredients.single().grams == 100.0) else {
            require(validName(dish.name) && Portion(dish.cookedWeightGrams).valid)
            require(dish.dishType in setOf("SOUP", "MAIN", "SIDE", "SALAD", "DESSERT", "SNACK", "DRINK", "OTHER"))
        }
        val codes = products.mapNotNull { it.barcode }
        require(codes.distinct().size == codes.size)
        for (p in products) {
            require(validName(p.name) && p.category.orEmpty().length <= 512)
            require(p.unit == "GRAM" || p.unit == "ML")
            require(Portion(1.0, p.pieceSize).valid)
            require(listOf(p.caloriesPer100, p.proteinPer100, p.fatPer100, p.carbsPer100)
                .all { it.isFinite() && it >= 0 && it <= Int.MAX_VALUE })
            require(p.barcode == null || normalizeBarcode(p.barcode) == p.barcode)
        }
    }
}

internal fun validName(name: String) = name.isNotBlank() && name.length <= 512 && '\u0000' !in name

private const val PRODUCT = "🥑 TrackInn · Product · "
private const val RECIPE = "🍲 TrackInn · Recipe · "
private const val END = "— TrackInn —"
private const val LIMIT = 65536

fun isFoodCard(text: String) = text.startsWith(PRODUCT) || text.startsWith(RECIPE)
class UnsupportedCardVersion : IllegalArgumentException()

private fun String.escaped() = replace("\\", "\\\\").replace("\r", "\\r").replace("\n", "\\n")
private fun String.unescaped() = buildString {
    val chars = this@unescaped.iterator()
    while (chars.hasNext()) {
        val ch = chars.next()
        if (ch != '\\') append(ch) else append(when (chars.next()) {
            'r' -> '\r'; 'n' -> '\n'; '\\' -> '\\'; else -> error("Escape")
        })
    }
}

private fun Nutrients.line() = listOf(calories, protein, fat, carbs).joinToString(" / ") {
    it.toBigDecimal().stripTrailingZeros().toPlainString()
}

internal fun FoodCard.encode(russian: Boolean): String {
    validate()
    fun label(ru: String, en: String) = if (russian) ru else en
    val per = label("КБЖУ на 100", "kcal / protein / fat / carbs per 100")
    val gram = label("г", "g")
    return buildString {
        val extended = dish?.cookedWeightGrams?.rem(1.0)?.let { it != 0.0 } == true ||
            ingredients.any { it.product?.pieceSize != null || it.pieceSize != null || it.grams % 1 != 0.0 }
        appendLine((if (dish == null) PRODUCT else RECIPE) + if (extended) "v2" else "v1")
        if (dish != null) {
            appendLine(dish.name.escaped())
            appendLine(label("Тип", "Type") + ": ${dish.dishType}")
            appendLine(label("Выход", "Yield") + ": ${dish.cookedWeightGrams.decimalText()} $gram")
            appendLine("$per $gram: ${requireNotNull(food.portion(100.0)).line()}")
            appendLine(label("Ингредиенты", "Ingredients") + ": ${ingredients.size}")
        }
        ingredients.forEach { row ->
            val p = requireNotNull(row.product)
            val unit = if (p.unit == "ML") label("мл", "ml") else gram
            appendLine()
            appendLine(label("Продукт", "Product") + ": ${p.name.escaped()}")
            if (dish != null) appendLine(label("Количество", "Amount") + ": ${row.grams.decimalText()} $unit")
            p.pieceSize?.let { appendLine(label("1 шт.", "1 pc") + ": ${it.decimalText()} $unit") }
            if (dish != null && row.pieceSize != p.pieceSize) {
                appendLine(label("Размер в рецепте", "Recipe piece size") + ": " + (row.pieceSize?.let { "${it.decimalText()} $unit" } ?: "—"))
            }
            row.pieceCount?.let { appendLine(label("Штук", "Pieces") + ": ${it.decimalText()}") }
            appendLine("$per $unit: " + Nutrients(p.caloriesPer100, p.proteinPer100, p.fatPer100, p.carbsPer100).line())
            if (!p.category.isNullOrBlank()) appendLine(label("Категория", "Category") + ": ${p.category.escaped()}")
            if (p.barcode != null) appendLine(label("Штрихкод", "Barcode") + ": ${p.barcode}")
            require(length <= LIMIT)
        }
        append(END)
    }.also { require(it.length <= LIMIT) }
}

internal fun decodeFoodCard(text: String): FoodCard {
    require(text.length <= LIMIT && isFoodCard(text))
    val lines = ArrayDeque(text.lines().filterNot { it.isBlank() })
    val recipe = text.startsWith(RECIPE)
    val version = lines.removeFirst().removePrefix(if (recipe) RECIPE else PRODUCT)
    if (version !in listOf("v1", "v2")) throw UnsupportedCardVersion()
    fun field(ru: String, en: String): String {
        val line = lines.removeFirst()
        require(line.startsWith("$ru: ") || line.startsWith("$en: "))
        return line.substringAfter(": ")
    }
    fun optional(ru: String, en: String) = if (lines.first().substringBefore(':') in listOf(ru, en)) field(ru, en) else null
    fun unit(value: String) = when (value.substringAfterLast(' ')) {
        "г", "g" -> "GRAM"
        "мл", "ml" -> "ML"
        else -> error("Unit")
    }
    fun nutrition(unit: String): Nutrients {
        val ml = unit == "ML"
        val values = field("КБЖУ на 100 " + if (ml) "мл" else "г",
            "kcal / protein / fat / carbs per 100 " + if (ml) "ml" else "g").split('/').map {
            val n = it.trim().replace(',', '.')
            require(n.length <= 350 && n.all { c -> c in '0'..'9' || c == '.' })
            n.toDouble()
        }
        require(values.size == 4)
        return Nutrients(values[0], values[1], values[2], values[3])
    }
    val dish = if (recipe) {
        val name = lines.removeFirst().unescaped()
        val type = field("Тип", "Type")
        val weight = field("Выход", "Yield")
        require(unit(weight) == "GRAM")
        CompositeDish(name = name, dishType = type, cookedWeightGrams = requireNotNull(weight.substringBefore(' ').positiveAmount(4)))
    } else null
    val summary = if (recipe) nutrition("GRAM") else null
    val count = if (recipe) field("Ингредиенты", "Ingredients").toInt() else 1
    require(count in 1..200)
    val rows = List(count) {
        val name = field("Продукт", "Product").unescaped()
        val amount = if (recipe) field("Количество", "Amount") else null
        val firstLine = lines.first()
        val unit = unit(amount ?: if (firstLine.startsWith("1 шт.: ") || firstLine.startsWith("1 pc: ")) firstLine else firstLine.substringBefore(':'))
        fun size(line: String): Double {
            require(unit(line) == unit)
            return requireNotNull(line.substringBefore(' ').positiveAmount())
        }
        val piece = if (version == "v2") optional("1 шт.", "1 pc")?.let(::size) else null
        val snapshot = if (recipe && version == "v2") optional("Размер в рецепте", "Recipe piece size") else null
        val count = if (recipe && version == "v2") optional("Штук", "Pieces")?.let { requireNotNull(it.positiveAmount()) } else null
        val n = nutrition(unit)
        val category = optional("Категория", "Category")?.unescaped()
        val barcode = optional("Штрихкод", "Barcode")?.let { requireNotNull(normalizeBarcode(it)) }
        val p = Product(name = name, category = category, unit = unit, barcode = barcode, lastModified = 0, pieceSize = piece,
            caloriesPer100 = n.calories, proteinPer100 = n.protein, fatPer100 = n.fat, carbsPer100 = n.carbs)
        val grams = amount?.let { requireNotNull(it.substringBefore(' ').positiveAmount(4)) } ?: 100.0
        Ingredient(p, grams, when (snapshot) { null -> piece; "—" -> null; else -> size(snapshot) }, count)
    }
    require(lines.single() == END)
    return FoodCard(dish, rows).also {
        it.validate()
        require(summary == null || it.food.portion(100.0) == summary)
    }
}
