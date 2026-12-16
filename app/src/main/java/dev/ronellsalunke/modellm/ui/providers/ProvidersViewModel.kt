package dev.ronellsalunke.modellm.ui.providers

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ronellsalunke.modellm.data.model.Provider
import dev.ronellsalunke.modellm.data.repository.CatalogRepository
import dev.ronellsalunke.modellm.data.repository.SyncState
import dev.ronellsalunke.modellm.data.sync.CatalogSyncScheduler
import dev.ronellsalunke.modellm.data.sync.NetworkMonitor
import dev.ronellsalunke.modellm.ui.components.CatalogScreenState
import dev.ronellsalunke.modellm.ui.components.resolveCatalogListState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ProvidersUiState(
    val screenState: CatalogScreenState<List<Provider>> = CatalogScreenState.Loading,
    val syncState: SyncState = SyncState.Idle,
    val lastSyncedAt: Long? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProvidersViewModel(
    repository: CatalogRepository,
    private val scheduler: CatalogSyncScheduler,
    networkMonitor: NetworkMonitor,
) : ViewModel() {
    private val syncedProviders =
        repository.observeLastSyncedAt().flatMapLatest { lastSyncedAt ->
            repository.observeProviders().map { providers -> lastSyncedAt to providers }
        }

    val uiState =
        combine(
                syncedProviders,
                repository.syncState,
                networkMonitor.isOnline,
            ) { (last, providers), sync, isOnline ->
                val screenState =
                    resolveCatalogListState(
                        items = providers,
                        hasCachedCatalog = last != null,
                        hasActiveFilter = false,
                        syncState = sync,
                        isOnline = isOnline,
                    )
                ProvidersUiState(
                    screenState = screenState,
                    syncState = sync,
                    lastSyncedAt = last,
                )
            }
            .flowOn(Dispatchers.Default)
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), ProvidersUiState())

    fun refresh() = scheduler.syncNow()
}
