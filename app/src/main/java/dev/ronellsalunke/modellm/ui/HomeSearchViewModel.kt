package dev.ronellsalunke.modellm.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ronellsalunke.modellm.data.model.CanonicalModel
import dev.ronellsalunke.modellm.data.model.Lab
import dev.ronellsalunke.modellm.data.model.ModelFilters
import dev.ronellsalunke.modellm.data.model.Provider
import dev.ronellsalunke.modellm.data.repository.CatalogRepository
import dev.ronellsalunke.modellm.data.settings.RecentSearchesRepository
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.time.Duration.Companion.milliseconds

private const val SearchDebounceMillis = 150L
private const val StateFlowStopTimeoutMillis = 5_000L

data class HomeSearchUiState(
    val recentSearches: List<String> = emptyList(),
    val modelsQuery: String = "",
    val models: List<CanonicalModel> = emptyList(),
    val providers: List<Provider> = emptyList(),
    val labs: List<Lab> = emptyList(),
)

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
class HomeSearchViewModel(
    catalogRepository: CatalogRepository,
    private val recentSearchesRepository: RecentSearchesRepository,
) : ViewModel() {
    private val query = MutableStateFlow("")

    private val modelResults =
        query
            .map(String::trim)
            .distinctUntilChanged()
            .debounce(SearchDebounceMillis.milliseconds)
            .flatMapLatest { trimmed ->
                if (trimmed.isEmpty()) {
                    flowOf("" to emptyList())
                } else {
                    catalogRepository
                        .observeCanonicalModels(trimmed, ModelFilters())
                        .map { models -> trimmed to models }
                }
            }

    val uiState: StateFlow<HomeSearchUiState> =
        combine(
                recentSearchesRepository.recentSearches,
                modelResults,
                catalogRepository.observeProviders(),
                catalogRepository.observeLabs(),
            ) { recent, (modelsQuery, models), providers, labs ->
                HomeSearchUiState(
                    recentSearches = recent,
                    modelsQuery = modelsQuery,
                    models = models,
                    providers = providers,
                    labs = labs,
                )
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(StateFlowStopTimeoutMillis),
                HomeSearchUiState(),
            )

    fun setQuery(value: String) {
        query.value = value
    }

    fun saveSearch(value: String) {
        viewModelScope.launch(start = CoroutineStart.UNDISPATCHED) {
            withContext(NonCancellable) { recentSearchesRepository.add(value) }
        }
    }

    fun removeRecentSearch(value: String) {
        viewModelScope.launch { recentSearchesRepository.remove(value) }
    }
}
