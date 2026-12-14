package pro.drsdgdbye.trackinn.domain.calorie.model

enum class ProductField { NAME, CALORIES, PROTEIN, FAT, CARBS }

data class ProductDraft(
    val name: String = "", val category: String = "", val unit: String = "GRAM",
    val calories: String = "", val protein: String = "", val fat: String = "", val carbs: String = ""
) {
    constructor(item: Product) : this(item.name, item.category.orEmpty(), item.unit, item.caloriesPer100.input(),
        item.proteinPer100.input(), item.fatPer100.input(), item.carbsPer100.input())

    private fun amount(text: String): Double? {
        val number = text.trim().replace(',', '.').ifEmpty { "0" }
        if (number.any { it !in '0'..'9' && it != '.' }) return null
        return number.toDoubleOrNull()?.takeIf { it.isFinite() && it <= Int.MAX_VALUE }
    }

    fun invalidField() = when {
        name.isBlank() -> ProductField.NAME
        calories.isBlank() || amount(calories) == null -> ProductField.CALORIES
        amount(protein) == null -> ProductField.PROTEIN
        amount(fat) == null -> ProductField.FAT
        amount(carbs) == null -> ProductField.CARBS
        else -> null
    }

    fun nutrients(): Nutrients? {
        if (calories.isBlank()) return null
        return Nutrients(amount(calories) ?: return null, amount(protein) ?: return null,
            amount(fat) ?: return null, amount(carbs) ?: return null)
    }
}

private fun Double.input() = toBigDecimal().stripTrailingZeros().toPlainString()
