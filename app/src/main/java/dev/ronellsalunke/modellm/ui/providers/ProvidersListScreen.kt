package dev.ronellsalunke.modellm.ui.providers

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ronellsalunke.modellm.data.model.Provider
import dev.ronellsalunke.modellm.data.repository.SyncState
import dev.ronellsalunke.modellm.ui.components.CatalogDivider
import dev.ronellsalunke.modellm.ui.components.CatalogPullToRefreshGrid
import dev.ronellsalunke.modellm.ui.components.CatalogRowMinHeight
import dev.ronellsalunke.modellm.ui.components.CatalogScreenState
import dev.ronellsalunke.modellm.ui.components.ProviderLogo
import dev.ronellsalunke.modellm.ui.components.SearchEmptyConfig
import dev.ronellsalunke.modellm.ui.components.SyncBanner
import dev.ronellsalunke.modellm.ui.components.catalogShortcuts
import dev.ronellsalunke.modellm.ui.theme.AppPalette
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.theme.MonoLabelStyle
import dev.ronellsalunke.modellm.ui.util.groupedNumber
import org.koin.androidx.compose.koinViewModel

@Composable
fun ProvidersListScreen(
    onProviderClick: (String) -> Unit,
    onOpenSearch: () -> Unit = {},
    gridState: LazyGridState = rememberLazyGridState(),
    viewModel: ProvidersViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    Column(
        Modifier.fillMaxSize()
            .background(LocalAppPalette.current.background)
            .catalogShortcuts(onOpenSearch, viewModel::refresh),
    ) {
        SyncBanner(state.lastSyncedAt, state.syncState, viewModel::refresh)
        ProvidersListContent(
            screenState = state.screenState,
            isRefreshing = state.syncState is SyncState.Running && state.lastSyncedAt != null,
            onRefresh = viewModel::refresh,
            onProviderClick = onProviderClick,
            gridState = gridState,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ProvidersListContent(
    screenState: CatalogScreenState<List<Provider>>,
    isRefreshing: Boolean,
    onRefresh: () -> Unit,
    onProviderClick: (String) -> Unit,
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppPalette.current
    val titleStyle = MaterialTheme.typography.titleSmall
    val onSurface = MaterialTheme.colorScheme.onSurface
    val logoColorFilter = remember(onSurface) { ColorFilter.tint(onSurface) }
    val providers = (screenState as? CatalogScreenState.Loaded)?.data.orEmpty()

    CatalogPullToRefreshGrid(
        screenState = screenState,
        displayedItems = providers,
        isRefreshing = isRefreshing,
        searchEmpty = SearchEmptyConfig("No providers match", "Refresh", onRefresh),
        onRefresh = onRefresh,
        modifier = modifier,
        gridState = gridState,
        showShimmerTrailingValue = true,
    ) { items ->
        items(items, key = { it.id }, contentType = { "provider" }) { provider ->
            ProviderRow(
                provider = provider,
                palette = palette,
                titleStyle = titleStyle,
                logoTint = onSurface,
                logoColorFilter = logoColorFilter,
                onProviderClick = onProviderClick,
            )
        }
    }
}

@Composable
internal fun ProviderRow(
    provider: Provider,
    onProviderClick: (String) -> Unit,
    palette: AppPalette = LocalAppPalette.current,
    titleStyle: TextStyle = MaterialTheme.typography.titleSmall,
    logoTint: Color = MaterialTheme.colorScheme.onSurface,
    logoColorFilter: ColorFilter = remember(logoTint) { ColorFilter.tint(logoTint) },
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = CatalogRowMinHeight)
                .clickable { onProviderClick(provider.id) }
                .padding(horizontal = Dimens.lg, vertical = Dimens.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md),
        ) {
            ProviderLogo(
                providerId = provider.id,
                name = provider.name,
                tint = logoTint,
                colorFilter = logoColorFilter,
            )
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.xs),
            ) {
                Text(
                    provider.name,
                    style = titleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                provider.npm?.let {
                    Text(
                        it,
                        style = MonoLabelStyle,
                        color = palette.textTertiary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Text(groupedNumber(provider.modelCount), style = MonoLabelStyle)
        }
        CatalogDivider(color = palette.border)
    }
}
