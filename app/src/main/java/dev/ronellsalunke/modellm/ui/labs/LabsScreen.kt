package dev.ronellsalunke.modellm.ui.labs

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ronellsalunke.modellm.data.model.Lab
import dev.ronellsalunke.modellm.data.repository.SyncState
import dev.ronellsalunke.modellm.ui.components.CanonicalModelRow
import dev.ronellsalunke.modellm.ui.components.CatalogDivider
import dev.ronellsalunke.modellm.ui.components.CatalogPullToRefreshGrid
import dev.ronellsalunke.modellm.ui.components.CatalogRowMinHeight
import dev.ronellsalunke.modellm.ui.components.CatalogScreenState
import dev.ronellsalunke.modellm.ui.components.DetailTopAppBar
import dev.ronellsalunke.modellm.ui.components.EmptyState
import dev.ronellsalunke.modellm.ui.components.ErrorState
import dev.ronellsalunke.modellm.ui.components.Fact
import dev.ronellsalunke.modellm.ui.components.FactGrid
import dev.ronellsalunke.modellm.ui.components.HomeTopAppBar
import dev.ronellsalunke.modellm.ui.components.LabLogo
import dev.ronellsalunke.modellm.ui.components.MinGridCellWidth
import dev.ronellsalunke.modellm.ui.components.NoDataState
import dev.ronellsalunke.modellm.ui.components.NoNetworkState
import dev.ronellsalunke.modellm.ui.components.SearchEmptyConfig
import dev.ronellsalunke.modellm.ui.components.SearchField
import dev.ronellsalunke.modellm.ui.components.SectionHeader
import dev.ronellsalunke.modellm.ui.components.ShareIconButton
import dev.ronellsalunke.modellm.ui.components.SyncBanner
import dev.ronellsalunke.modellm.ui.components.catalogShortcuts
import dev.ronellsalunke.modellm.ui.components.navigationAreaBottomPadding
import dev.ronellsalunke.modellm.ui.components.safeDrawingBottomPadding
import dev.ronellsalunke.modellm.ui.components.safeDrawingHorizontalPadding
import dev.ronellsalunke.modellm.ui.components.tabScreenPadding
import dev.ronellsalunke.modellm.ui.theme.AppPalette
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.theme.MonoLabelStyle
import dev.ronellsalunke.modellm.ui.theme.MonoStyle
import dev.ronellsalunke.modellm.ui.util.ModelsDevLinks
import dev.ronellsalunke.modellm.ui.util.groupedNumber
import dev.ronellsalunke.modellm.ui.util.pluralized
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun LabsScreen(
    onLabClick: (String) -> Unit,
    gridState: LazyGridState = rememberLazyGridState(),
    viewModel: LabsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    val searchFocusRequester = remember { FocusRequester() }
    Column(
        Modifier.tabScreenPadding()
            .background(LocalAppPalette.current.background)
            .catalogShortcuts(searchFocusRequester, viewModel::refresh),
    ) {
        HomeTopAppBar(title = "Labs")
        CatalogDivider()
        SearchField(
            query,
            { query = it },
            "Search labs",
            Modifier.fillMaxWidth().padding(Dimens.sm),
            focusRequester = searchFocusRequester,
        )
        SyncBanner(state.lastSyncedAt, state.syncState, viewModel::refresh)
        LabsListContent(
            screenState = state.screenState,
            isRefreshing = state.syncState is SyncState.Running && state.lastSyncedAt != null,
            query = query,
            onClearQuery = { query = "" },
            onRefresh = viewModel::refresh,
            onLabClick = onLabClick,
            gridState = gridState,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun LabsListContent(
    screenState: CatalogScreenState<List<Lab>>,
    isRefreshing: Boolean,
    query: String,
    onClearQuery: () -> Unit,
    onRefresh: () -> Unit,
    onLabClick: (String) -> Unit,
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppPalette.current
    val titleStyle = MaterialTheme.typography.titleSmall
    val onSurface = MaterialTheme.colorScheme.onSurface
    val logoColorFilter = remember(onSurface) { ColorFilter.tint(onSurface) }
    val loadedLabs = (screenState as? CatalogScreenState.Loaded)?.data
    val filteredLabs =
        remember(loadedLabs, query) {
            val all = loadedLabs.orEmpty()
            if (query.isBlank()) all
            else all.filter { it.name.contains(query, true) || it.id.contains(query, true) }
        }

    CatalogPullToRefreshGrid(
        screenState = screenState,
        displayedItems = filteredLabs,
        isRefreshing = isRefreshing,
        searchEmpty = SearchEmptyConfig("No labs match", "Clear search", onClearQuery),
        onRefresh = onRefresh,
        modifier = modifier,
        gridState = gridState,
        showShimmerTrailingValue = true,
    ) { labs ->
        items(labs, key = { it.id }, contentType = { "lab" }) { lab ->
            LabRow(
                lab = lab,
                onLabClick = onLabClick,
                palette = palette,
                titleStyle = titleStyle,
                logoTint = onSurface,
                logoColorFilter = logoColorFilter,
            )
        }
    }
}

@Composable
private fun LabRow(
    lab: Lab,
    onLabClick: (String) -> Unit,
    palette: AppPalette = LocalAppPalette.current,
    titleStyle: TextStyle = MaterialTheme.typography.titleSmall,
    logoTint: Color = MaterialTheme.colorScheme.onSurface,
    logoColorFilter: ColorFilter = remember(logoTint) { ColorFilter.tint(logoTint) },
) {
    val providerCountText = pluralized(lab.providerCount, "provider")
    val updatedText = lab.lastUpdated ?: "–"
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth()
                .heightIn(min = CatalogRowMinHeight)
                .clickable { onLabClick(lab.id) }
                .padding(horizontal = Dimens.lg, vertical = Dimens.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Dimens.md),
        ) {
            LabLogo(
                labId = lab.id,
                name = lab.name,
                tint = logoTint,
                colorFilter = logoColorFilter,
            )
            Column(
                Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(Dimens.xs),
            ) {
                Text(
                    lab.name,
                    style = titleStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    "$providerCountText · $updatedText",
                    style = MonoLabelStyle,
                    color = palette.textTertiary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(groupedNumber(lab.modelCount), style = MonoLabelStyle)
        }
        CatalogDivider(color = palette.border)
    }
}

@Composable
fun LabDetailScreen(labId: String, onBack: () -> Unit, onModelClick: (String) -> Unit) {
    val viewModel =
        koinViewModel<LabDetailViewModel>(key = labId, parameters = { parametersOf(labId) })
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val loaded = (state.screenState as? CatalogScreenState.Loaded)?.data
    val listPadding =
        PaddingValues(
            bottom = Dimens.xl + safeDrawingBottomPadding() + navigationAreaBottomPadding(),
        )
    Column(
        Modifier.fillMaxSize()
            .background(LocalAppPalette.current.background)
            .safeDrawingHorizontalPadding(),
    ) {
        DetailTopAppBar(
            title = loaded?.lab?.name ?: labId,
            onBack = onBack,
            actions = { ShareIconButton(ModelsDevLinks.lab(labId)) },
        )
        CatalogDivider()
        val stateModifier = Modifier.weight(1f).fillMaxWidth()
        when (val screenState = state.screenState) {
            CatalogScreenState.Loading -> Box(stateModifier)
            CatalogScreenState.Empty -> NoDataState(viewModel::refresh, modifier = stateModifier)
            CatalogScreenState.NotFound -> EmptyState("Lab not found", modifier = stateModifier)
            CatalogScreenState.Error -> ErrorState(viewModel::refresh, modifier = stateModifier)
            CatalogScreenState.NoNetwork ->
                NoNetworkState(viewModel::refresh, modifier = stateModifier)
            is CatalogScreenState.Loaded ->
                LabDetailContent(
                    detail = screenState.data,
                    listPadding = listPadding,
                    onModelClick = onModelClick,
                    modifier = Modifier.weight(1f),
                )
        }
    }
}

@Composable
private fun LabDetailContent(
    detail: LabDetail,
    listPadding: PaddingValues,
    onModelClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val lab = detail.lab
    val palette = LocalAppPalette.current
    val titleStyle = MaterialTheme.typography.titleSmall
    val onSurface = MaterialTheme.colorScheme.onSurface
    val logoColorFilter = remember(onSurface) { ColorFilter.tint(onSurface) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(MinGridCellWidth),
        modifier = modifier,
        contentPadding = listPadding,
    ) {
        item(key = "header", contentType = "header", span = { GridItemSpan(maxLineSpan) }) {
            Column {
                LabDetailHeader(lab)
                SectionHeader("Models (${lab.modelCount})")
                if (detail.models.isEmpty()) EmptyState("No models listed")
            }
        }
        items(detail.models, key = { it.id }, contentType = { "model" }) { model ->
            CanonicalModelRow(
                model = model,
                palette = palette,
                titleStyle = titleStyle,
                logoTint = onSurface,
                logoColorFilter = logoColorFilter,
                onClick = { onModelClick(model.id) },
            )
        }
    }
}

@Composable
private fun LabDetailHeader(lab: Lab) {
    Column(
        Modifier.padding(Dimens.lg),
        verticalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        Text(lab.id, style = MonoStyle, color = LocalAppPalette.current.textTertiary)
        lab.description?.let { Text(it, style = MaterialTheme.typography.bodyLarge) }
    }
    FactGrid(
        listOf(
            Fact("Models", lab.modelCount.toString(), true),
            Fact("Providers", lab.providerCount.toString(), true),
            Fact("Updated", lab.lastUpdated),
        ),
        compactColumns = 2,
    )
}
