package dev.ronellsalunke.modellm.ui.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ronellsalunke.modellm.data.model.CanonicalModel
import dev.ronellsalunke.modellm.data.model.Lab
import dev.ronellsalunke.modellm.data.model.ModelFilters
import dev.ronellsalunke.modellm.data.model.Provider
import dev.ronellsalunke.modellm.data.repository.CatalogRepository
import dev.ronellsalunke.modellm.data.repository.SyncState
import dev.ronellsalunke.modellm.data.sync.CatalogSyncScheduler
import dev.ronellsalunke.modellm.data.sync.NetworkMonitor
import dev.ronellsalunke.modellm.ui.components.CatalogScreenState
import dev.ronellsalunke.modellm.ui.components.resolveCatalogListState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update

private const val StateFlowStopTimeoutMillis = 5_000L

data class ModelsUiState(
    val filters: ModelFilters = ModelFilters(),
    val appliedFilters: ModelFilters? = null,
    val screenState: CatalogScreenState<List<CanonicalModel>> = CatalogScreenState.Loading,
    val providers: List<Provider> = emptyList(),
    val labs: List<Lab> = emptyList(),
    val syncState: SyncState = SyncState.Idle,
    val lastSyncedAt: Long? = null,
)

private data class ModelSelection(
    val filters: ModelFilters,
    val lastSyncedAt: Long?,
) {
    val hasActiveFilter: Boolean
        get() = filters != ModelFilters()
}

private data class ModelResults(
    val selection: ModelSelection,
    val models: List<CanonicalModel>,
)

private data class CatalogMeta(
    val providers: List<Provider>,
    val labs: List<Lab>,
    val syncState: SyncState,
    val isOnline: Boolean,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ModelsViewModel(
    repository: CatalogRepository,
    private val scheduler: CatalogSyncScheduler,
    networkMonitor: NetworkMonitor,
) : ViewModel() {
    private val filters = MutableStateFlow(ModelFilters())
    private val selection =
        combine(
            filters,
            repository.observeLastSyncedAt(),
            ::ModelSelection,
        )
    private val results =
        selection
            .flatMapLatest { selected ->
                repository.observeCanonicalModels("", selected.filters).map { models ->
                    ModelResults(selected, models)
                }
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(StateFlowStopTimeoutMillis),
                null,
            )
    private val catalogMeta =
        combine(
            repository.observeProviders(),
            repository.observeLabs(),
            repository.syncState,
            networkMonitor.isOnline,
            ::CatalogMeta,
        )

    val uiState =
        combine(
                filters,
                results,
                catalogMeta,
            ) { currentFilters, result, meta ->
                val lastSyncedAt = result?.selection?.lastSyncedAt
                val screenState =
                    resolveCatalogListState(
                        items = result?.models,
                        hasCachedCatalog = lastSyncedAt != null,
                        hasActiveFilter = result?.selection?.hasActiveFilter == true,
                        syncState = meta.syncState,
                        isOnline = meta.isOnline,
                    )
                ModelsUiState(
                    filters = currentFilters,
                    appliedFilters = result?.selection?.filters,
                    screenState = screenState,
                    providers = meta.providers,
                    labs = meta.labs,
                    syncState = meta.syncState,
                    lastSyncedAt = lastSyncedAt,
                )
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(StateFlowStopTimeoutMillis),
                ModelsUiState(),
            )

    fun setFilters(value: ModelFilters) {
        filters.value = value
    }

    fun updateFilters(transform: (ModelFilters) -> ModelFilters) {
        filters.update(transform)
    }

    fun clearFilters() {
        filters.value = ModelFilters()
    }

    fun refresh() = scheduler.syncNow()
}
