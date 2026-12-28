package pro.drsdgdbye.trackinn.domain.calorie.model

import kotlin.math.abs

private val token = Regex("""\p{L}+|[0-9]+(?:[.,][0-9]+)?""")
private fun words(text: String) = token.findAll(text).map {
    it.value.lowercase().replace('ё', 'е').replace(',', '.')
}.toList()

class FoodName(val original: String) {
    val parts = words(original)
    val normalized = parts.joinToString(" ")
}

data class FoodKey(val id: Long, val dish: Boolean)
data class FoodUsage(val count: Int, val sameMeal: Int, val lastId: Long, val weight: Double, val ml: Boolean, val pieceCount: Double?) {
    fun lastPortion(size: Double?): Portion = if (size != null && pieceCount != null) Portion.pieces(size, pieceCount)
        else Portion(weight, size)
}
data class SearchEntry(val key: FoodKey, val name: FoodName, val barcode: String? = null,
                       val ingredients: List<FoodName> = emptyList())
data class FoodMatch(val rank: Int, val ranges: List<IntRange> = emptyList(),
                     val ingredients: List<String> = emptyList(), val lastPortion: Portion? = null,
                     val approximate: Boolean = false)
data class FoodResult(val card: FoodCard, val match: FoodMatch)
enum class FoodFilter { ALL, PRODUCTS, DISHES }

data class FoodSearchRequest(val query: String = "", val limit: Int = 30, val products: Boolean = true,
                             val filter: FoodFilter = FoodFilter.ALL,
                             val dishes: Boolean = false, val mealType: String? = null,
                             val category: String? = null, val recent: Boolean = false, val catalog: Boolean = false)

class FoodQuery(text: String) {
    private val barcode = normalizeBarcode(text)
    private val query = FoodName(text)
    private val terms = query.parts.distinct()

    private fun score(term: String, word: String, fuzzy: Boolean): Int = when {
        word == term -> 0
        term.first().isDigit() -> 9
        word.startsWith(term) -> 1
        word.contains(term) -> 2
        fuzzy && term.length in 4..64 && similar(term, word) -> 3
        else -> 9
    }

    fun match(entry: SearchEntry, fuzzy: Boolean = false, highlight: Boolean = true): FoodMatch? {
        if (barcode != null && barcode == entry.barcode) return FoodMatch(-1)
        if (terms.isEmpty()) return null
        val name = entry.name
        val ingredients = mutableSetOf<String>()
        var worst = 0
        for (term in terms) {
            var best = name.parts.minOfOrNull { score(term, it, fuzzy) } ?: 9
            if (best == 9) {
                val ingredient = entry.ingredients.firstOrNull { it.parts.any { part -> score(term, part, fuzzy) < 9 } } ?: return null
                ingredients.add(ingredient.original)
                best = ingredient.parts.minOf { score(term, it, fuzzy) }
            }
            worst = maxOf(worst, best)
        }
        val rank = when {
            ingredients.isNotEmpty() -> 5
            name.normalized == query.normalized -> 0
            name.normalized.startsWith(query.normalized) -> 1
            else -> 2 + worst
        }
        val ranges = if (!highlight) emptyList() else token.findAll(name.original).mapIndexedNotNull { i, part ->
            val word = name.parts[i]
            val term = terms.filter { score(it, word, fuzzy) < 9 }.maxByOrNull { it.length } ?: return@mapIndexedNotNull null
            val offset = word.indexOf(term)
            if (offset < 0 || word.length != part.value.length) part.range
            else (part.range.first + offset) until (part.range.first + offset + term.length)
        }.toList()
        return FoodMatch(rank, ranges, ingredients.toList(), approximate = worst == 3)
    }
}

// Ограниченное расстояние с перестановкой соседних букв. Считаем только полосу вокруг диагонали.
private fun similar(a: String, b: String): Boolean {
    val limit = if (a.length < 8) 1 else 2
    if (abs(a.length - b.length) > limit || b.first().isDigit()) return false
    var before = IntArray(b.length + 1)
    var prev = IntArray(b.length + 1) { it }
    var row = IntArray(b.length + 1)
    for (i in 1..a.length) {
        row[0] = i
        val start = maxOf(1, i - limit)
        val end = minOf(b.length, i + limit)
        if (start > 1) row[start - 1] = limit + 1
        if (end < b.length) row[end + 1] = limit + 1
        var min = i
        for (j in start..end) {
            row[j] = minOf(row[j - 1] + 1, prev[j] + 1, prev[j - 1] + if (a[i - 1] == b[j - 1]) 0 else 1)
            if (i > 1 && j > 1 && a[i - 1] == b[j - 2] && a[i - 2] == b[j - 1])
                row[j] = minOf(row[j], before[j - 2] + 1)
            min = minOf(min, row[j])
        }
        if (min > limit) return false
        val temp = before
        before = prev
        prev = row
        row = temp
    }
    return prev.last() <= limit
}
