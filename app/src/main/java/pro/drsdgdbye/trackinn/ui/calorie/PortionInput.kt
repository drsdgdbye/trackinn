package pro.drsdgdbye.trackinn.ui.calorie

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.ui.theme.CardGap

@Composable
internal fun Portion.label(ml: Boolean): String {
    val base = "${amount.decimalText().localized()} ${stringResource(if (ml) R.string.ml_short else R.string.gram_short)}"
    return count?.let { stringResource(R.string.piece_portion, it.formatted(), base) } ?: base
}

@Composable
private fun String.localized() = replace('.', java.text.DecimalFormatSymbols.getInstance(
    androidx.compose.ui.platform.LocalConfiguration.current.locales[0]).decimalSeparator)

@Composable
internal fun pieceLabel(size: Double, ml: Boolean) = stringResource(R.string.piece_size, size.formatted(),
    stringResource(if (ml) R.string.ml_short else R.string.gram_short))

internal class PortionInput(val initial: Portion) {
    var pieces by mutableStateOf(initial.count != null)
    var text by mutableStateOf((initial.count ?: initial.amount).decimalText())
    // При смене режима меняется только представление, до нового ввода сохраняем исходную точность.
    var quantity by mutableStateOf(initial.takeIf { it.valid })

    fun switch(toPieces: Boolean) {
        if (pieces == toPieces) return
        pieces = toPieces
        text = quantity?.let { if (pieces) it.count ?: it.asPieces() else it.amount }?.decimalText().orEmpty()
    }

    fun edit(input: String) {
        text = input
        quantity = input.positiveAmount(if (pieces) 2 else 4)?.let {
            if (pieces) Portion.pieces(requireNotNull(initial.size), it) else Portion(it, initial.size)
        }?.takeIf { it.valid }
    }
}

@Composable
internal fun rememberPortion(initial: Portion): PortionInput = rememberSaveable(initial,
    saver = androidx.compose.runtime.saveable.listSaver<PortionInput, Any>(
        save = { listOf(it.pieces, it.text, it.quantity?.amount ?: 0.0, it.quantity?.count ?: 0.0) },
        restore = { saved -> PortionInput(initial).apply {
            pieces = saved[0] as Boolean
            text = saved[1] as String
            quantity = (saved[2] as Double).takeIf { it > 0 }?.let { Portion(it, initial.size, (saved[3] as Double).takeIf { n -> n > 0 }) }
        } }
    )) { PortionInput(initial) }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun PortionFields(state: PortionInput, ml: Boolean, tag: String, dishWeight: Double? = null, shortcuts: Boolean = true) {
    val unit = stringResource(if (ml) R.string.ml_short else R.string.gram_short)
    val size = state.initial.size
    val portion = state.quantity
    if (size != null) {
        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
            listOf(if (ml) R.string.unit_ml else R.string.unit_grams, R.string.unit_pieces).forEachIndexed { index, label ->
                SegmentedButton(state.pieces == (index == 1), { state.switch(index == 1) },
                    SegmentedButtonDefaults.itemShape(index, 2), Modifier.testTag("$tag.mode.$index")) { Text(stringResource(label)) }
            }
        }
    }
    OutlinedTextField(state.text, state::edit, Modifier.fillMaxWidth().testTag(tag), singleLine = true,
        label = { Text(stringResource(if (state.pieces) R.string.piece_count else if (ml) R.string.volume_ml else R.string.weight_gram)) },
        isError = portion == null, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
    if (size != null && portion != null) {
        val count = portion.count ?: portion.asPieces()
        val approx = count != null && Portion.pieces(size, count).amount != portion.amount
        Text(pieceLabel(size, ml) + " · " + (if (approx) "≈ " else "") + portion.copy(count = count).label(ml),
            style = MaterialTheme.typography.bodySmall)
    }
    if (shortcuts) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(CardGap)) {
        val choices = when {
            state.pieces -> listOf(.5, 1.0, 2.0, 3.0, 5.0)
            dishWeight != null -> listOf(4, 3, 2, 1).map { dishWeight.toBigDecimal().divide(it.toBigDecimal(), 4, java.math.RoundingMode.HALF_UP).toDouble() }
            ml -> listOf(100.0, 200.0, 250.0, 500.0)
            else -> listOf(50.0, 100.0, 200.0, 500.0)
        }
        choices.forEachIndexed { index, amount ->
            val label = when {
                state.pieces -> if (index == 0) "½" else amount.decimalText()
                dishWeight != null -> listOf("¼", "⅓", "½", stringResource(R.string.whole_dish))[index]
                else -> "${amount.decimalText()} $unit"
            }
            FilterChip(state.text.positiveAmount(4) == amount, { state.edit(amount.decimalText()) }, label = { Text(label) })
        }
    }
}
