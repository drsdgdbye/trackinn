package pro.drsdgdbye.trackinn.domain.calorie.usecase

import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.repository.ProductRepository

internal interface BarcodeCatalog {
    suspend fun find(code: String): ProductDraft?
}

internal sealed interface BarcodeLookup {
    data class Local(val product: Product) : BarcodeLookup
    data class Draft(val draft: ProductDraft, val source: Source) : BarcodeLookup
    data object Invalid : BarcodeLookup
    enum class Source { ONLINE, MISSING, UNAVAILABLE }
}

internal class LookupProductByBarcodeUseCase(private val products: ProductRepository, private val catalog: BarcodeCatalog) {
    suspend operator fun invoke(input: String): BarcodeLookup {
        val code = normalizeBarcode(input) ?: return BarcodeLookup.Invalid
        products.byBarcode(code)?.let { return BarcodeLookup.Local(it) }
        return try {
            val draft = catalog.find(code)
            BarcodeLookup.Draft(draft ?: ProductDraft(barcode = code),
                if (draft != null) BarcodeLookup.Source.ONLINE else BarcodeLookup.Source.MISSING)
        } catch (_: java.io.IOException) {
            BarcodeLookup.Draft(ProductDraft(barcode = code), BarcodeLookup.Source.UNAVAILABLE)
        }
    }
}
