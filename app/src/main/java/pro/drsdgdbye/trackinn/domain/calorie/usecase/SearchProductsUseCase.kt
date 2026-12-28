package pro.drsdgdbye.trackinn.domain.calorie.usecase

import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.CompositeDishRepository
import pro.drsdgdbye.trackinn.domain.calorie.repository.ProductRepository

data class SearchPage(val request: FoodSearchRequest, val results: List<FoodResult>, val more: Boolean,
                      val productCount: Int = 0, val dishCount: Int = 0) {
    val total get() = productCount + dishCount
}

@OptIn(ExperimentalCoroutinesApi::class)
class SearchProductsUseCase(private val products: ProductRepository, private val recipes: CompositeDishRepository) {
    operator fun invoke(requests: StateFlow<FoodSearchRequest>): Flow<SearchPage> = requests
        .map { it.copy(query = if (it.query.isBlank()) "" else "*", limit = 0, filter = FoodFilter.ALL) }
        .distinctUntilChanged().flatMapLatest { scope ->
            if (scope.query.isEmpty() && !scope.catalog) return@flatMapLatest flowOf(SearchPage(requests.value, emptyList(), false))
            if (scope.query.isEmpty() && scope.products) return@flatMapLatest requests.flatMapLatest { request ->
                products.catalog(request.limit + 1, scope.category, scope.recent).map { rows ->
                    SearchPage(request, rows.take(request.limit).map { FoodResult(FoodCard(it), FoodMatch(0)) }, rows.size > request.limit)
                }
            }
            val names = if (scope.products) products.index(scope.category, scope.recent) else flowOf(emptyList())
            val dishes = if (scope.dishes) recipes.recipes().distinctUntilChanged().map { rows ->
                rows.filter { scope.category == null || it.dish.dishType == scope.category }.associate { recipe ->
                    SearchEntry(FoodKey(recipe.dish.id, true), FoodName(recipe.dish.name), ingredients =
                        recipe.ingredients.mapNotNull { it.product?.name?.let(::FoodName) }) to recipe
                }
            } else flowOf(emptyMap())
            val since = LocalDate.now().minusDays(89).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            combine(names, dishes, products.usage(since, scope.mealType), requests.map { it.query }.distinctUntilChanged()) {
                entries, indexed, usage, query ->
                SearchInput(entries, indexed, usage, query)
            }.flatMapLatest { input ->
                if (input.query.isNotBlank()) delay(180)
                val matcher = FoodQuery(input.query)
                val ranked = input.rank(matcher)
                val dishCount = ranked.count { it.first.key.dish }
                val productCount = ranked.size - dishCount
                requests.filter { it.query == input.query }.mapLatest { request ->
                    val count = when (request.filter) {
                        FoodFilter.ALL -> ranked.size
                        FoodFilter.PRODUCTS -> productCount
                        FoodFilter.DISHES -> dishCount
                    }
                    val page = ranked.asSequence().filter { (entry, _) ->
                        request.filter == FoodFilter.ALL || entry.key.dish == (request.filter == FoodFilter.DISHES)
                    }.take(request.limit).toList()
                    val ids = page.mapNotNull { (entry, _) -> entry.key.id.takeUnless { entry.key.dish } }
                    val full = products.byIds(ids).associateBy { it.id }
                    val results = page.mapNotNull { (entry, match) ->
                        val card = if (entry.key.dish) FoodCard(input.dishes.getValue(entry))
                            else FoodCard(full[entry.key.id] ?: return@mapNotNull null)
                        val last = input.usage[entry.key]?.takeIf { it.ml == card.food.milliliters }?.lastPortion(card.food.pieceSize)
                        val highlighted = if (input.query.isBlank()) match else matcher.match(entry, match.approximate) ?: match
                        FoodResult(card, highlighted.copy(lastPortion = last))
                    }
                    SearchPage(request, results, count > request.limit, productCount, dishCount)
                }
            }
        }.distinctUntilChanged().flowOn(Dispatchers.Default)
}

private class SearchInput(val products: List<SearchEntry>, val dishes: Map<SearchEntry, Recipe>,
                          val usage: Map<FoodKey, FoodUsage>, val query: String) {
    suspend fun rank(matcher: FoodQuery): List<Pair<SearchEntry, FoodMatch>> {
        if (query.isBlank()) return dishes.keys.map { it to FoodMatch(0) }
        val context = currentCoroutineContext()
        fun matches(fuzzy: Boolean) = (products.asSequence() + dishes.keys).mapNotNull { entry ->
            context.ensureActive()
            matcher.match(entry, fuzzy, highlight = false)?.let { entry to it }
        }.toList()
        return matches(false).ifEmpty { matches(true) }.sortedWith(
            compareBy<Pair<SearchEntry, FoodMatch>> { it.second.rank }
                .thenByDescending { usage[it.first.key]?.sameMeal ?: 0 }
                .thenByDescending { usage[it.first.key]?.count ?: 0 }
                .thenByDescending { usage[it.first.key]?.lastId ?: 0L }
        )
    }
}
