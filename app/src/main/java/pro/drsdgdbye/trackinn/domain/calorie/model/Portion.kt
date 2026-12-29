package pro.drsdgdbye.trackinn.domain.calorie.model

import java.math.RoundingMode

internal fun Double.decimalText() = toBigDecimal().stripTrailingZeros().toPlainString()

internal fun String.positiveAmount(decimals: Int = 2): Double? {
    val text = trim().replace(',', '.')
    if (text.length > 32 || text.any { !it.isDigit() && it != '.' } || text.substringAfter('.', "").length > decimals) return null
    return text.toDoubleOrNull()?.takeIf { it > 0 && it <= Int.MAX_VALUE }
}

data class Portion(val amount: Double, val size: Double? = null, val count: Double? = null) {
    val valid get() = amount > 0 && amount <= Int.MAX_VALUE &&
        (size == null || size > 0 && size <= Int.MAX_VALUE && size.toBigDecimal().stripTrailingZeros().scale() <= 2) &&
        (count == null || size != null && count > 0 && count <= Int.MAX_VALUE &&
            count.toBigDecimal().stripTrailingZeros().scale() <= 2 && pieces(size, count).amount == amount)

    fun asPieces(): Double? = size?.takeIf { it > 0 && it.isFinite() }?.let {
        amount.toBigDecimal().divide(it.toBigDecimal(), 2, RoundingMode.HALF_UP).toDouble()
    }

    fun forProduct(product: Product, wasMl: Boolean): Portion {
        val next = product.pieceSize
        if (wasMl != (product.unit == "ML")) return initial(next)
        return if (count != null && next != null) pieces(next, count) else Portion(amount, next)
    }

    companion object {
        fun initial(size: Double?, fallback: Double = 100.0) = if (size == null) Portion(fallback) else pieces(size, 1.0)
        fun pieces(size: Double, count: Double) = Portion((size.toBigDecimal() * count.toBigDecimal()).toDouble(), size, count)
    }
}
