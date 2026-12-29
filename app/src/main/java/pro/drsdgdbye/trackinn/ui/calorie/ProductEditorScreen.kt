package pro.drsdgdbye.trackinn.ui.calorie

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.domain.calorie.model.*
import pro.drsdgdbye.trackinn.ui.theme.*

@Composable
internal fun DiscardDialog(prefix: String, message: Int, keep: () -> Unit, discard: () -> Unit) {
    val title = stringResource(R.string.unsaved_recipe)
    val body = stringResource(message)
    val stay = stringResource(R.string.keep_editing)
    val leave = stringResource(R.string.exit_unsaved)
    AlertDialog(onDismissRequest = keep, title = { Text(title) }, text = { Text(body) }, confirmButton = {
        TextButton(keep, Modifier.testTag("$prefix.save.cancel")) { Text(stay) }
    }, dismissButton = {
        TextButton(discard, Modifier.testTag("$prefix.save.discard")) { Text(leave) }
    })
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ProductEditorScreen(productId: Long, seed: ProductDraft, lookupNotice: Int?, action: Int?, onBack: () -> Unit,
                        onSaved: (Long) -> Unit, viewModel: ProductEditorViewModel) {
    val draft by viewModel.draft.collectAsState()
    val busy by viewModel.busy.collectAsState()
    val failed by viewModel.failed.collectAsState()
    val attempted by viewModel.attempted.collectAsState()
    val duplicate by viewModel.duplicate.collectAsState()
    val usages by viewModel.usages.collectAsState()
    val result by viewModel.savedId.collectAsState()
    var discard by rememberSaveable { mutableStateOf(false) }
    var categoryOpen by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val saved = stringResource(R.string.product_saved)
    val focus = LocalFocusManager.current
    val fields = remember { ProductField.entries.associateWith { FocusRequester() } }
    val error = if (attempted) draft?.invalidField() else null
    val editing = draft != null && viewModel.editing
    LaunchedEffect(productId) { if (draft == null) viewModel.load(productId, seed) }
    LaunchedEffect(result) {
        val id = result ?: return@LaunchedEffect
        if (id == 0L) onBack() else {
            Toast.makeText(context, saved, Toast.LENGTH_SHORT).show()
            onSaved(id)
        }
    }
    fun exit() {
        if (busy) return
        if (viewModel.changed()) discard = true else onBack()
    }
    BackHandler { exit() }
    Scaffold(Modifier.imePadding(), topBar = {
        TopAppBar(title = { Text(stringResource(if (editing) R.string.edit_product else R.string.new_product)) },
            navigationIcon = {
                IconButton(::exit, Modifier.testTag("product.editor.back")) { Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.back)) }
            }, actions = {
                if (editing && action == null) Box {
                    IconButton({ menu = true }, enabled = !busy) { Icon(Icons.Outlined.MoreVert, stringResource(R.string.product_actions)) }
                    DropdownMenu(menu, { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.delete), color = MaterialTheme.colorScheme.error) },
                            onClick = { menu = false; viewModel.requestDelete() }, modifier = Modifier.testTag("product.editor.delete"))
                    }
                }
            })
    }, bottomBar = {
        EditorBottomBar(stringResource(action ?: if (editing) R.string.save_recipe_changes else R.string.save_product),
            "product.editor.save", enabled = !busy && draft != null, failed = failed) {
            val invalid = draft?.invalidField()
            if (invalid == null) focus.clearFocus() else fields.getValue(invalid).requestFocus()
            viewModel.save()
        }
    }) { padding ->
        val form = draft ?: return@Scaffold
        val ml = form.unit == "ML"
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(PageInset),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            OutlinedTextField(form.name, { viewModel.edit(form.copy(name = it)) },
                Modifier.fillMaxWidth().focusRequester(fields.getValue(ProductField.NAME)).testTag("product.editor.name"),
                label = { Text(stringResource(R.string.product_name)) }, singleLine = true, isError = error == ProductField.NAME,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                keyboardActions = KeyboardActions(onNext = { fields.getValue(ProductField.CALORIES).requestFocus() }))
            if (error == ProductField.NAME) Text(stringResource(R.string.enter_product_name), color = MaterialTheme.colorScheme.error)
            if (lookupNotice != null) Text(stringResource(lookupNotice), style = MaterialTheme.typography.bodyMedium)
            OutlinedTextField(form.barcode, { viewModel.edit(form.copy(barcode = it)) },
                Modifier.fillMaxWidth().focusRequester(fields.getValue(ProductField.BARCODE)).testTag("product.editor.barcode"),
                singleLine = true, label = { Text(stringResource(R.string.barcode_field)) },
                isError = error == ProductField.BARCODE, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                supportingText = if (error == ProductField.BARCODE) ({ Text(stringResource(R.string.barcode_invalid)) }) else null)
            Row(Modifier.fillMaxWidth().cardSurface().testTag("product.editor.category").clickable {
                focus.clearFocus(); categoryOpen = true
            }.padding(PageInset), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.category_optional), style = MaterialTheme.typography.bodySmall)
                    Text(form.category.ifBlank { stringResource(R.string.uncategorized) }, style = MaterialTheme.typography.titleMedium)
                }
                Icon(Icons.Outlined.ExpandMore, null)
            }
            Text(stringResource(R.string.unit_label), style = MaterialTheme.typography.titleMedium)
            SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                listOf("GRAM", "ML").forEachIndexed { index, unit ->
                    SegmentedButton(selected = form.unit == unit, onClick = { if (form.unit != unit) viewModel.edit(form.copy(unit = unit, pieceSize = "")) },
                        shape = SegmentedButtonDefaults.itemShape(index, 2),
                        modifier = Modifier.testTag(if (index == 0) "product.editor.unit.grams" else "product.editor.unit.ml")) {
                        Text(stringResource(if (index == 0) R.string.unit_grams else R.string.unit_ml))
                    }
                }
            }
            OutlinedTextField(form.pieceSize, { viewModel.edit(form.copy(pieceSize = it)) },
                Modifier.fillMaxWidth().focusRequester(fields.getValue(ProductField.PIECE_SIZE)).testTag("product.editor.piece"),
                label = { Text(stringResource(if (ml) R.string.piece_volume else R.string.piece_weight)) },
                suffix = { Text(stringResource(if (ml) R.string.ml_short else R.string.gram_short)) },
                supportingText = { Text(stringResource(if (error == ProductField.PIECE_SIZE) R.string.piece_error else R.string.piece_hint)) },
                singleLine = true, isError = error == ProductField.PIECE_SIZE, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal))
            Text(stringResource(R.string.nutrition) + " · " + stringResource(if (ml) R.string.per_hundred_ml else R.string.per_hundred),
                style = MaterialTheme.typography.titleMedium)
            @Composable
            fun NumberField(field: ProductField, label: Int, value: String, modifier: Modifier, update: (String) -> Unit) {
                val next = ProductField.entries.getOrNull(field.ordinal + 1)?.takeUnless { it == ProductField.BARCODE }
                OutlinedTextField(value, update, modifier.focusRequester(fields.getValue(field)).testTag("product.editor.${field.name.lowercase()}"),
                    label = { Text(stringResource(label), style = MaterialTheme.typography.bodySmall) }, singleLine = true, isError = error == field,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = if (next != null) ImeAction.Next else ImeAction.Done),
                    keyboardActions = KeyboardActions(onNext = { next?.let { fields.getValue(it).requestFocus() } }, onDone = { focus.clearFocus() }))
            }
            NumberField(ProductField.CALORIES, R.string.energy_kcal, form.calories, Modifier.fillMaxWidth()) { viewModel.edit(form.copy(calories = it)) }
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val narrow = maxWidth.value / LocalDensity.current.fontScale < 320
                val fieldWidth = if (narrow) maxWidth else (maxWidth - CardGap * 2 - 1.dp) / 3
                FlowRow(horizontalArrangement = Arrangement.spacedBy(CardGap), verticalArrangement = Arrangement.spacedBy(CardGap)) {
                    val size = Modifier.width(fieldWidth)
                    NumberField(ProductField.PROTEIN, R.string.protein_short_label, form.protein, size) { viewModel.edit(form.copy(protein = it)) }
                    NumberField(ProductField.FAT, R.string.fat_short_label, form.fat, size) { viewModel.edit(form.copy(fat = it)) }
                    NumberField(ProductField.CARBS, R.string.carbs_short_label, form.carbs, size) { viewModel.edit(form.copy(carbs = it)) }
                }
            }
            val check = form.nutrients()?.let { NutritionCheck(it, form.unit) }
            if (error != null && error != ProductField.NAME && error != ProductField.BARCODE && error != ProductField.PIECE_SIZE && check == null) {
                Text(stringResource(if (form.calories.isBlank()) R.string.enter_energy else R.string.invalid_nutrient), color = MaterialTheme.colorScheme.error)
            }
            check?.let {
                val values = it.nutrients
                NutritionWarning(it)
                NutritionPanel(values)
                form.pieceSize.positiveAmount()?.let { size ->
                    Text(pieceLabel(size, ml), style = MaterialTheme.typography.titleMedium)
                    NutritionPanel(values.perPiece(size))
                }
            }
        }
        if (categoryOpen) {
            val categories by viewModel.categories.collectAsState()
            CategoryPicker(categories, form.category, false, { categoryOpen = false }) {
                viewModel.edit(form.copy(category = it.orEmpty())); categoryOpen = false
            }
        }
    }
    if (discard) DiscardDialog("product.editor", R.string.lose_product, { discard = false }, onBack)
    duplicate?.let { id ->
        val message = stringResource(R.string.product_duplicate)
        val open = stringResource(R.string.open_existing)
        val cancel = stringResource(R.string.cancel)
        AlertDialog(onDismissRequest = { viewModel.duplicate.value = null }, text = { Text(message) }, confirmButton = {
            TextButton({ viewModel.load(id, ProductDraft(barcode = draft?.barcode.orEmpty())) }) { Text(open) }
        }, dismissButton = { TextButton({ viewModel.duplicate.value = null }) { Text(cancel) } })
    }
    usages?.let { count ->
        val title = stringResource(R.string.delete_product)
        val message = stringResource(R.string.delete_product_confirm, draft?.name.orEmpty()) +
            if (count > 0) "\n\n" + stringResource(R.string.product_in_recipes, count) else ""
        val delete = stringResource(R.string.delete)
        val cancel = stringResource(R.string.cancel)
        AlertDialog(onDismissRequest = { viewModel.usages.value = null }, title = { Text(title) }, text = { Text(message) },
            confirmButton = { TextButton(viewModel::delete, Modifier.testTag("product.editor.delete.confirm")) { Text(delete) } },
            dismissButton = { TextButton({ viewModel.usages.value = null }) { Text(cancel) } })
    }
}
