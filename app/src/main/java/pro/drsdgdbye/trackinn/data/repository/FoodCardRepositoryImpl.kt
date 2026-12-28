package pro.drsdgdbye.trackinn.data.repository

import androidx.room.withTransaction
import kotlinx.coroutines.flow.first
import pro.drsdgdbye.trackinn.data.db.TrackinnDatabase
import pro.drsdgdbye.trackinn.data.mapper.toDomain
import pro.drsdgdbye.trackinn.data.mapper.toEntity
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.FoodCardRepository

class FoodCardRepositoryImpl(private val db: TrackinnDatabase) : FoodCardRepository {
    private val products = db.productDao()
    private val dishes = CompositeDishRepositoryImpl(db)

    override suspend fun preview(card: FoodCard): FoodImport {
        val names = card.products.map { it.name.catalogKey() }.toSet()
        val ids = products.importNames().filter { it.name.catalogKey() in names }.map { it.id }.toMutableSet()
        card.products.forEach { p -> p.barcode?.let { products.byBarcode(it)?.let { row -> ids.add(row.id) } } }
        val candidates = ids.chunked(900).flatMap { products.byIds(it) }.map { it.toDomain() }
        val existing = card.dish?.let { dish ->
            val id = db.compositeDishDao().getAll().first().find { it.name.catalogKey() == dish.name.catalogKey() }?.id
            id?.let { dishes.recipes(it).first().singleOrNull() }
        }
        return card.match(candidates, existing)
    }

    override suspend fun save(plan: FoodImport): Boolean = db.withTransaction {
        val current = preview(plan.card)
        if (current.duplicate || current.matches != plan.matches || current.dishConflict != plan.dishConflict) {
            return@withTransaction false
        }
        val resolved = plan.resolved
        val checked = if (resolved == plan.card) current else preview(resolved)
        if (checked.dishConflict || checked.matches.any { it.conflict || it.local != it.incoming.takeIf { p -> p.id != 0L } }) {
            return@withTransaction false
        }
        val ids = resolved.products.associateWith { p ->
            if (p.id != 0L) p.id else products.insert(p.copy(lastModified = System.currentTimeMillis()).toEntity())
        }
        resolved.dish?.let { dish ->
            dishes.create(dish, resolved.ingredients.mapIndexed { index, row ->
                CompositeDishIngredient(dishId = 0, productId = ids.getValue(requireNotNull(row.product)),
                    quantity = row.grams, position = index, pieceSize = row.pieceSize, pieceCount = row.pieceCount)
            })
        }
        true
    }
}
