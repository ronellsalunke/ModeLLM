package dev.ronellsalunke.modellm.ui.labs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dev.ronellsalunke.modellm.data.model.CanonicalModel
import dev.ronellsalunke.modellm.data.model.Lab
import dev.ronellsalunke.modellm.data.repository.CatalogRepository
import dev.ronellsalunke.modellm.data.repository.SyncState
import dev.ronellsalunke.modellm.data.sync.CatalogSyncScheduler
import dev.ronellsalunke.modellm.data.sync.NetworkMonitor
import dev.ronellsalunke.modellm.ui.components.CatalogScreenState
import dev.ronellsalunke.modellm.ui.components.resolveCatalogDetailState
import dev.ronellsalunke.modellm.ui.components.resolveCatalogListState
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class LabsUiState(
    val screenState: CatalogScreenState<List<Lab>> = CatalogScreenState.Loading,
    val syncState: SyncState = SyncState.Idle,
    val lastSyncedAt: Long? = null,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LabsViewModel(
    repository: CatalogRepository,
    private val scheduler: CatalogSyncScheduler,
    networkMonitor: NetworkMonitor,
) : ViewModel() {
    private val syncedLabs =
        repository.observeLastSyncedAt().flatMapLatest { lastSyncedAt ->
            repository.observeLabs().map { labs -> lastSyncedAt to labs }
        }

    val uiState =
        combine(
                syncedLabs,
                repository.syncState,
                networkMonitor.isOnline,
            ) { (last, labs), sync, isOnline ->
                val screenState =
                    resolveCatalogListState(
                        items = labs,
                        hasCachedCatalog = last != null,
                        hasActiveFilter = false,
                        syncState = sync,
                        isOnline = isOnline,
                    )
                LabsUiState(
                    screenState = screenState,
                    syncState = sync,
                    lastSyncedAt = last,
                )
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LabsUiState())

    fun refresh() = scheduler.syncNow()
}

data class LabDetail(
    val lab: Lab,
    val models: List<CanonicalModel>,
)

data class LabDetailUiState(
    val screenState: CatalogScreenState<LabDetail> = CatalogScreenState.Loading,
)

@OptIn(ExperimentalCoroutinesApi::class)
class LabDetailViewModel(
    labId: String,
    repository: CatalogRepository,
    private val scheduler: CatalogSyncScheduler,
    networkMonitor: NetworkMonitor,
) : ViewModel() {
    private val syncedDetail =
        repository.observeLastSyncedAt().flatMapLatest { lastSyncedAt ->
            combine(
                repository.observeLab(labId),
                repository.observeLabModels(labId),
            ) { lab, models ->
                lastSyncedAt to lab?.let { LabDetail(it, models) }
            }
        }

    val uiState =
        combine(
                syncedDetail,
                repository.syncState,
                networkMonitor.isOnline,
            ) { (lastSyncedAt, detail), sync, isOnline ->
                LabDetailUiState(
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
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), LabDetailUiState())

    fun refresh() = scheduler.syncNow()
}
