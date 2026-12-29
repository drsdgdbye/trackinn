package pro.drsdgdbye.trackinn.domain.calorie.model

enum class ProductField { NAME, CALORIES, PROTEIN, FAT, CARBS, BARCODE, PIECE_SIZE }

data class ProductDraft(
    val name: String = "", val category: String = "", val unit: String = "GRAM",
    val calories: String = "", val protein: String = "", val fat: String = "", val carbs: String = "",
    val barcode: String = "", val pieceSize: String = ""
) {
    constructor(item: Product) : this(item.name, item.category.orEmpty(), item.unit, item.caloriesPer100.input(),
        item.proteinPer100.input(), item.fatPer100.input(), item.carbsPer100.input(), item.barcode.orEmpty(), item.pieceSize?.decimalText().orEmpty())

    private fun amount(text: String): Double? {
        val number = text.trim().replace(',', '.').ifEmpty { "0" }
        if (number.any { it !in '0'..'9' && it != '.' }) return null
        return number.toDoubleOrNull()?.takeIf { it.isFinite() && it <= Int.MAX_VALUE }
    }

    fun invalidField() = when {
        name.isBlank() -> ProductField.NAME
        pieceSize.isNotBlank() && pieceSize.positiveAmount() == null -> ProductField.PIECE_SIZE
        calories.isBlank() || amount(calories) == null -> ProductField.CALORIES
        amount(protein) == null -> ProductField.PROTEIN
        amount(fat) == null -> ProductField.FAT
        amount(carbs) == null -> ProductField.CARBS
        nutrients()?.let { NutritionCheck(it, unit).issue } == NutritionIssue.EXCESS_MASS -> ProductField.PROTEIN
        barcode.isNotBlank() && normalizeBarcode(barcode) == null -> ProductField.BARCODE
        else -> null
    }

    fun nutrients(): Nutrients? {
        if (calories.isBlank()) return null
        return Nutrients(amount(calories) ?: return null, amount(protein) ?: return null,
            amount(fat) ?: return null, amount(carbs) ?: return null)
    }
}

private fun Double.input() = toBigDecimal().stripTrailingZeros().toPlainString()
