package pro.drsdgdbye.trackinn.ui.calorie

import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.History
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import kotlinx.coroutines.launch
import pro.drsdgdbye.trackinn.R
import pro.drsdgdbye.trackinn.di.appContainer
import pro.drsdgdbye.trackinn.domain.settings.usecase.ObserveFoodQueriesUseCase
import pro.drsdgdbye.trackinn.domain.settings.usecase.UpdateFoodQueriesUseCase
import pro.drsdgdbye.trackinn.ui.theme.CardGap

internal class FoodQueriesViewModel(observe: ObserveFoodQueriesUseCase, private val update: UpdateFoodQueriesUseCase) : ViewModel() {
    val queries = observe()
    fun record(query: String, remove: Boolean = false) {
        if (query.isNotBlank()) viewModelScope.launch { update(query, remove) }
    }

    companion object {
        val Factory = viewModelFactory {
            initializer { with(appContainer()) { FoodQueriesViewModel(observeFoodQueries, updateFoodQueries) } }
        }
    }
}

@Composable
internal fun foodQueries(): FoodQueriesViewModel = viewModel(
    viewModelStoreOwner = LocalActivityResultRegistryOwner.current as ViewModelStoreOwner,
    factory = FoodQueriesViewModel.Factory
)

@Composable
internal fun FoodQueryHistory(model: FoodQueriesViewModel, select: (String) -> Unit) {
    val queries by model.queries.collectAsState(emptyList())
    if (queries.isEmpty()) return
    LazyRow(horizontalArrangement = Arrangement.spacedBy(CardGap), verticalAlignment = Alignment.CenterVertically) {
        item { Icon(Icons.Outlined.History, stringResource(R.string.food_query_history)) }
        items(queries, key = { it }) { query ->
            InputChip(selected = false, onClick = { select(query) }, label = {
                Text(query, Modifier.widthIn(max = 180.dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }, trailingIcon = {
                IconButton({ model.record(query, remove = true) }, Modifier.size(32.dp)) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.food_query_remove, query), Modifier.size(16.dp))
                }
            })
        }
    }
}

@Composable
internal fun FoodResultCount(count: Int) {
    Text(stringResource(R.string.food_result_count, count), style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}
