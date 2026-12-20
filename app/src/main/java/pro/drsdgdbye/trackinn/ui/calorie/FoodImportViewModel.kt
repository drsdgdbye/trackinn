package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.*
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.domain.calorie.usecase.*

class FoodImportViewModel(
    private val export: ExportFoodCardUseCase,
    private val preview: PreviewFoodCardUseCase,
    private val save: ImportFoodCardUseCase
) : ViewModel() {
    var plan by mutableStateOf<FoodImport?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var message by mutableStateOf<Int?>(null)
        private set

    fun consumed() { message = null }
    fun edit(value: FoodImport?) { if (!busy) plan = value }
    fun encode(card: FoodCard, russian: Boolean) = export(card, russian)

    fun open(text: String) {
        if (busy || plan != null) {
            message = R.string.card_busy
            return
        }
        if (!isFoodCard(text)) {
            message = if (text.isBlank()) R.string.card_empty else R.string.card_missing
            return
        }
        runImport {
            val result = withContext(Dispatchers.IO) { preview(text) }
            if (result.duplicate) message = R.string.card_duplicate else plan = result
        }
    }

    fun confirm() {
        val value = plan ?: return
        if (busy || !value.canSave) return
        runImport {
            if (withContext(Dispatchers.IO) { save(value) }) {
                plan = null
                message = if (value.card.dish == null) R.string.card_product_done else R.string.card_recipe_done
            } else message = R.string.card_changed
        }
    }

    private fun runImport(block: suspend () -> Unit) {
        busy = true
        viewModelScope.launch {
            try {
                block()
            } catch (e: CancellationException) {
                throw e
            } catch (_: UnsupportedCardVersion) {
                message = R.string.card_version
            } catch (_: Exception) {
                message = if (plan == null) R.string.card_invalid else R.string.card_failed
            } finally {
                busy = false
            }
        }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { with(appContainer()) { FoodImportViewModel(exportFoodCard, previewFoodCard, importFoodCard) } }
        }
    }
}
