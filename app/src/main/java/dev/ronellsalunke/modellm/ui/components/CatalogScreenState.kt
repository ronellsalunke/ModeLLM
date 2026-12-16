package dev.ronellsalunke.modellm.ui.components

import dev.ronellsalunke.modellm.data.repository.SyncError
import dev.ronellsalunke.modellm.data.repository.SyncState

/**
 * Mutually exclusive presentation states for catalog screens.
 *
 * Offline-first rule: whenever cached local data exists, screens remain in [Loaded] even when the
 * device is offline or a background refresh fails.
 */
sealed interface CatalogScreenState<out T> {
    data object Loading : CatalogScreenState<Nothing>

    data class Loaded<T>(val data: T) : CatalogScreenState<T>

    data object Empty : CatalogScreenState<Nothing>

    data object NotFound : CatalogScreenState<Nothing>

    data object Error : CatalogScreenState<Nothing>

    data object NoNetwork : CatalogScreenState<Nothing>
}

fun <T> resolveCatalogListState(
    items: List<T>?,
    hasCachedCatalog: Boolean,
    hasActiveFilter: Boolean,
    syncState: SyncState,
    isOnline: Boolean,
): CatalogScreenState<List<T>> =
    when {
        items == null -> CatalogScreenState.Loading
        items.isNotEmpty() -> CatalogScreenState.Loaded(items)
        hasCachedCatalog && hasActiveFilter -> CatalogScreenState.Loaded(emptyList())
        hasCachedCatalog -> CatalogScreenState.Loading
        else -> resolveUncachedState(syncState = syncState, isOnline = isOnline)
    }

fun <T> resolveCatalogDetailState(
    item: T?,
    isLoadedFromDb: Boolean,
    hasCachedCatalog: Boolean,
    syncState: SyncState,
    isOnline: Boolean,
): CatalogScreenState<T> =
    when {
        !isLoadedFromDb -> CatalogScreenState.Loading
        item != null -> CatalogScreenState.Loaded(item)
        hasCachedCatalog -> CatalogScreenState.NotFound
        else -> resolveUncachedState(syncState = syncState, isOnline = isOnline)
    }

private fun resolveUncachedState(
    syncState: SyncState,
    isOnline: Boolean,
): CatalogScreenState<Nothing> =
    when (syncState) {
        SyncState.Running,
        is SyncState.Success,
        -> CatalogScreenState.Loading
        is SyncState.Failed ->
            when (syncState.error) {
                SyncError.EmptyResponse -> CatalogScreenState.Empty
                SyncError.NoNetwork -> CatalogScreenState.NoNetwork
                is SyncError.Api ->
                    if (isOnline) CatalogScreenState.Error else CatalogScreenState.NoNetwork
            }
        SyncState.Idle ->
            if (isOnline) CatalogScreenState.Loading else CatalogScreenState.NoNetwork
    }
