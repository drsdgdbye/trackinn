package pro.drsdgdbye.trackinn.domain.calorie.model

sealed class SearchResult {
    data class Product(val product: pro.drsdgdbye.trackinn.domain.calorie.model.Product) : SearchResult()
    data class Dish(val dish: CompositeDish) : SearchResult()
}
