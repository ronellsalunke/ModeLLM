package dev.ronellsalunke.modellm.ui.models

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn

data class ProviderModelDetailUiState(
    val screenState: CatalogScreenState<Model> = CatalogScreenState.Loading,
)

@OptIn(ExperimentalCoroutinesApi::class)
class ProviderModelDetailViewModel(
    providerId: String,
    modelId: String,
    repository: CatalogRepository,
    private val scheduler: CatalogSyncScheduler,
    networkMonitor: NetworkMonitor,
) : ViewModel() {
    private val syncedModel =
        repository.observeLastSyncedAt().flatMapLatest { lastSyncedAt ->
            repository.observeModel(providerId, modelId).map { model -> lastSyncedAt to model }
        }

    val uiState =
        combine(
                syncedModel,
                repository.syncState,
                networkMonitor.isOnline,
            ) { (lastSyncedAt, model), sync, isOnline ->
                ProviderModelDetailUiState(
                    screenState =
                        resolveCatalogDetailState(
                            item = model,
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
                ProviderModelDetailUiState(),
            )

    fun refresh() = scheduler.syncNow()
}
