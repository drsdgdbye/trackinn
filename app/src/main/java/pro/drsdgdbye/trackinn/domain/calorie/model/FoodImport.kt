package pro.drsdgdbye.trackinn.domain.calorie.model

internal fun String.catalogKey() = trim().lowercase()

private fun Product.sameValues(other: Product) = pieceSize == other.pieceSize && unit == other.unit && caloriesPer100 == other.caloriesPer100 &&
    proteinPer100 == other.proteinPer100 && fatPer100 == other.fatPer100 && carbsPer100 == other.carbsPer100

data class ProductMatch(val incoming: Product, val local: Product?, val conflict: Boolean) {
    val canReuse = local?.unit == incoming.unit
    val occupiedCode = incoming.barcode != null && incoming.barcode == local?.barcode
    val suggestedName = if (conflict) "${incoming.name.take(508)} (2)" else incoming.name
}

data class FoodImport(
    val card: FoodCard, val matches: List<ProductMatch>, val dishConflict: Boolean,
    val duplicate: Boolean, val names: Map<Product, String> = emptyMap(),
    val reuse: Set<Product> = emptySet(), val dishName: String = card.dish?.name.orEmpty()
) {
    fun selected(match: ProductMatch): Product {
        val p = match.incoming
        if (match.local != null && (!match.conflict || p in reuse && match.canReuse)) return match.local
        return p.copy(name = (names[p] ?: match.suggestedName).trim(), barcode = p.barcode.takeUnless { match.occupiedCode })
    }

    val resolved: FoodCard get() {
        val products = matches.associate { it.incoming to selected(it) }
        return FoodCard(card.dish?.copy(name = dishName.trim()), card.ingredients.map {
            it.copy(product = products.getValue(requireNotNull(it.product)))
        })
    }

    val newProducts get() = matches.map(::selected).filter { it.id == 0L }
    val canSave get() = !duplicate && (card.dish == null || validName(dishName)) &&
        newProducts.none { it.nutritionCheck().issue == NutritionIssue.EXCESS_MASS } &&
        newProducts.all { validName(it.name) } && newProducts.distinctBy { it.name.catalogKey() }.size == newProducts.size &&
        (card.dish != null || newProducts.isNotEmpty())
}

internal fun FoodCard.match(candidates: List<Product>, existing: Recipe?): FoodImport {
    val matches = products.map { p ->
        val code = p.barcode?.let { code -> candidates.find { it.barcode == code } }
        val named = candidates.filter { it.name.catalogKey() == p.name.catalogKey() }
        val exact = if (code != null) code.takeIf { it.sameValues(p) } else named.find {
            it.sameValues(p) && (p.barcode == null || it.barcode == null)
        }
        val local = exact ?: code ?: named.firstOrNull { it.unit == p.unit } ?: named.firstOrNull()
        ProductMatch(p, local, local != null && exact == null)
    }
    val plan = FoodImport(this, matches, existing != null, false)
    val duplicate = if (dish == null) plan.newProducts.isEmpty() else existing != null &&
        existing.dish.cookedWeightGrams == dish.cookedWeightGrams && existing.dish.dishType == dish.dishType &&
        existing.ingredients == plan.resolved.ingredients
    return plan.copy(duplicate = duplicate, dishName = if (existing != null && !duplicate) "${dish?.name} (2)" else plan.dishName)
}
