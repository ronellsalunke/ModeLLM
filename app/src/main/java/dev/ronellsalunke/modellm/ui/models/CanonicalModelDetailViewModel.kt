package dev.ronellsalunke.modellm.ui.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ronellsalunke.modellm.data.model.CanonicalModel
import dev.ronellsalunke.modellm.data.model.Model
import dev.ronellsalunke.modellm.data.repository.CatalogRepository
import dev.ronellsalunke.modellm.data.sync.CatalogSyncScheduler
import dev.ronellsalunke.modellm.data.sync.NetworkMonitor
import dev.ronellsalunke.modellm.ui.components.CatalogScreenState
import dev.ronellsalunke.modellm.ui.components.resolveCatalogDetailState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn

data class CanonicalModelDetail(
    val model: CanonicalModel,
    val providers: List<Model>,
)

data class CanonicalModelDetailUiState(
    val screenState: CatalogScreenState<CanonicalModelDetail> = CatalogScreenState.Loading,
)

@OptIn(ExperimentalCoroutinesApi::class)
class CanonicalModelDetailViewModel(
    canonicalId: String,
    repository: CatalogRepository,
    private val scheduler: CatalogSyncScheduler,
    networkMonitor: NetworkMonitor,
) : ViewModel() {
    private val syncedDetail =
        repository.observeLastSyncedAt().flatMapLatest { lastSyncedAt ->
            combine(
                repository.observeCanonicalModel(canonicalId),
                repository.observeCanonicalProviders(canonicalId),
            ) { model, providers ->
                lastSyncedAt to model?.let { CanonicalModelDetail(it, providers) }
            }
        }

    val uiState =
        combine(
                syncedDetail,
                repository.syncState,
                networkMonitor.isOnline,
            ) { (lastSyncedAt, detail), sync, isOnline ->
                CanonicalModelDetailUiState(
                    screenState =
                        resolveCatalogDetailState(
                            item = detail,
                            isLoadedFromDb = true,
                            hasCachedCatalog = lastSyncedAt != null,
                            syncState = sync,
                            isOnline = isOnline,
                        ),
                )
            }
            .stateIn(
                viewModelScope,
                SharingStarted.WhileSubscribed(5_000),
                CanonicalModelDetailUiState(),
            )

    fun refresh() = scheduler.syncNow()
}
