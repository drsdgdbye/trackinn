package pro.drsdgdbye.trackinn.data.repository

import java.io.IOException
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import pro.drsdgdbye.trackinn.domain.calorie.model.ProductDraft
import pro.drsdgdbye.trackinn.domain.calorie.usecase.BarcodeCatalog

internal class OpenFoodFactsCatalog : BarcodeCatalog {
    override suspend fun find(code: String): ProductDraft? = withContext(Dispatchers.IO) {
        val fields = "product_name_ru,product_name,nutriments,nutrition_data_per,nutrition_data_per_unit"
        val connection = URL("https://world.openfoodfacts.org/api/v3/product/$code?fields=$fields").openConnection() as HttpsURLConnection
        try {
            connection.connectTimeout = 3500
            connection.readTimeout = 3500
            connection.instanceFollowRedirects = false
            connection.setRequestProperty("User-Agent", "TrackInn/1.3.11 (https://github.com/drsdgdbye/trackinn)")
            when (connection.responseCode) {
                404 -> null
                200 -> parseFoodFacts(connection.inputStream.bufferedReader().use { it.readText() }, code)
                else -> throw IOException("Open Food Facts: HTTP ${connection.responseCode}")
            }
        } catch (e: org.json.JSONException) {
            throw IOException("Некорректный ответ Open Food Facts", e)
        } finally {
            connection.disconnect()
        }
    }
}

private fun parseFoodFacts(json: String, code: String): ProductDraft? {
    val product = JSONObject(json).getJSONObject("product")
    val name = foodFactsName(product.optString("product_name_ru", ""), product.optString("product_name", ""))
    val nutrition = product.optJSONObject("nutriments")
    fun amount(key: String) = nutrition?.optDouble(key)?.takeIf { it.isFinite() && it in 0.0..Int.MAX_VALUE.toDouble() }
        ?.toBigDecimal()?.stripTrailingZeros()?.toPlainString().orEmpty()
    val unit = if (product.optString("nutrition_data_per_unit") == "ml") "ML" else "GRAM"
    return ProductDraft(name = name, unit = unit, barcode = code, calories = amount("energy-kcal_100g"),
        protein = amount("proteins_100g"), fat = amount("fat_100g"), carbs = amount("carbohydrates_100g"))
}

internal fun foodFactsName(vararg candidates: String): String = candidates.asSequence()
    .map(String::trim)
    .firstOrNull { it.isNotEmpty() && !it.equals("Russian", ignoreCase = true) }
    .orEmpty()
