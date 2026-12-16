package dev.ronellsalunke.modellm.ui.models

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ronellsalunke.modellm.R
import dev.ronellsalunke.modellm.data.model.CanonicalModel
import dev.ronellsalunke.modellm.data.model.Modality
import dev.ronellsalunke.modellm.data.model.ModelFilters
import dev.ronellsalunke.modellm.data.model.ModelLimits
import dev.ronellsalunke.modellm.data.repository.SyncState
import dev.ronellsalunke.modellm.ui.components.CanonicalModelRow
import dev.ronellsalunke.modellm.ui.components.CatalogDivider
import dev.ronellsalunke.modellm.ui.components.CatalogPullToRefreshGrid
import dev.ronellsalunke.modellm.ui.components.CatalogScreenState
import dev.ronellsalunke.modellm.ui.components.HomeTopAppBar
import dev.ronellsalunke.modellm.ui.components.SearchEmptyConfig
import dev.ronellsalunke.modellm.ui.components.SearchField
import dev.ronellsalunke.modellm.ui.components.SyncBanner
import dev.ronellsalunke.modellm.ui.components.TooltipIconButton
import dev.ronellsalunke.modellm.ui.components.catalogShortcuts
import dev.ronellsalunke.modellm.ui.components.dismissCatalogFocus
import dev.ronellsalunke.modellm.ui.components.tabScreenPadding
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.theme.ModeLLMTheme
import org.koin.androidx.compose.koinViewModel

private val ChipCloseIconSize = 16.dp
private const val PreviewSyncedOffsetMillis = 8 * 60 * 1000L
private const val PreviewContextTokens = 200_000
private const val PreviewOutputTokens = 64_000
private const val PreviewProviderCount = 12

@Composable
fun ModelsListScreen(
    onModelClick: (CanonicalModel) -> Unit,
    onSettings: () -> Unit,
    gridState: LazyGridState = rememberLazyGridState(),
    viewModel: ModelsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    SideEffect(viewModel) { viewModel.setQuery(query) }
    var filterSheet by rememberSaveable { mutableStateOf(false) }

    ModelsListScreenContent(
        state = state,
        query = query,
        onQueryChange = {
            query = it
            viewModel.setQuery(it)
        },
        onOpenFilters = { filterSheet = true },
        onRemoveFilter = viewModel::setFilters,
        onClearSearchAndFilters = {
            query = ""
            viewModel.setQuery("")
            viewModel.clearFilters()
        },
        onRefresh = viewModel::refresh,
        onModelClick = onModelClick,
        onSettings = onSettings,
        gridState = gridState,
    )

    if (filterSheet) {
        ModelFiltersSheet(
            filters = state.filters,
            providers = state.providers,
            labs = state.labs,
            onDismiss = { filterSheet = false },
            onUpdateFilters = viewModel::updateFilters,
        )
    }
}

@Composable
internal fun ModelsListScreenContent(
    state: ModelsUiState,
    query: String,
    onQueryChange: (String) -> Unit = {},
    onOpenFilters: () -> Unit = {},
    onRemoveFilter: (ModelFilters) -> Unit = {},
    onClearSearchAndFilters: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onModelClick: (CanonicalModel) -> Unit = {},
    onSettings: () -> Unit = {},
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val dismissKeyboard = dismissCatalogFocus()
    val activeFilters =
        remember(state.filters, state.providers, state.labs) {
            state.filters.activeFilters(state.providers, state.labs)
        }
    val searchFocusRequester = remember { FocusRequester() }
    Column(
        Modifier.tabScreenPadding()
            .background(LocalAppPalette.current.background)
            .catalogShortcuts(searchFocusRequester, onRefresh),
    ) {
        ModelsTopBar(
            activeFiltersCount = activeFilters.size,
            onOpenFilters = onOpenFilters,
            onSettings = onSettings,
            onDismissKeyboard = dismissKeyboard,
        )
        CatalogDivider()
        ModelsSearchField(
            focusRequester = searchFocusRequester,
            query = query,
            onQueryChange = onQueryChange,
            filtersVisible = activeFilters.isNotEmpty(),
        )
        ActiveFiltersRow(activeFilters = activeFilters, onRemoveFilter = onRemoveFilter)
        SyncBanner(state.lastSyncedAt, state.syncState, onRefresh)
        ModelsListContent(
            screenState = state.screenState,
            isRefreshing = state.syncState is SyncState.Running && state.lastSyncedAt != null,
            onClear = onClearSearchAndFilters,
            onRefresh = onRefresh,
            onModelClick = onModelClick,
            gridState = gridState,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun ModelsSearchField(
    focusRequester: FocusRequester,
    query: String,
    onQueryChange: (String) -> Unit,
    filtersVisible: Boolean,
) {
    SearchField(
        focusRequester = focusRequester,
        query = query,
        onQueryChange = onQueryChange,
        label = "Search models, labs, providers",
        modifier =
            Modifier.fillMaxWidth()
                .padding(
                    start = Dimens.sm,
                    top = Dimens.sm,
                    end = Dimens.sm,
                    // The chip row adds an 8dp touch-target inset above its visible chip.
                    bottom = if (filtersVisible) 0.dp else Dimens.sm,
                ),
    )
}

@Composable
private fun ModelsTopBar(
    activeFiltersCount: Int,
    onOpenFilters: () -> Unit,
    onSettings: () -> Unit,
    onDismissKeyboard: () -> Unit,
) {
    HomeTopAppBar(
        title = "ModeLLM",
        leading = {
            Box(Modifier.width(Dimens.xxl + Dimens.sm), contentAlignment = Alignment.Center) {
                Icon(
                    painterResource(R.drawable.ic_modellm_logo),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(Dimens.xl),
                )
            }
        },
        actions = {
            FilterBadgeAction(activeFiltersCount) {
                onDismissKeyboard()
                onOpenFilters()
            }
            TooltipIconButton(text = "Settings", onClick = onSettings) {
                Icon(Icons.Default.Settings, "Settings")
            }
        },
    )
}

@Composable
private fun FilterBadgeAction(
    activeFilterCount: Int,
    onClick: () -> Unit,
) {
    TooltipIconButton(
        text = if (activeFilterCount == 0) "Filters" else "Filters, $activeFilterCount active",
        onClick = onClick,
    ) {
        BadgedBox(
            badge = {
                if (activeFilterCount > 0) {
                    Badge { Text(activeFilterCount.toString()) }
                }
            },
        ) {
            Icon(
                Icons.Default.FilterList,
                contentDescription =
                    if (activeFilterCount == 0) "Filters"
                    else "Filters, $activeFilterCount active",
            )
        }
    }
}

@Composable
private fun ActiveFiltersRow(
    activeFilters: List<ActiveFilter>,
    onRemoveFilter: (ModelFilters) -> Unit,
) {
    if (activeFilters.isEmpty()) return
    val chipShape = MaterialTheme.shapes.small
    LazyRow(
        contentPadding = PaddingValues(horizontal = Dimens.sm),
        horizontalArrangement = Arrangement.spacedBy(Dimens.sm),
    ) {
        items(activeFilters, key = { it.key }, contentType = { "active_filter" }) { filter ->
            InputChip(
                selected = true,
                onClick = { onRemoveFilter(filter.remove) },
                shape = chipShape,
                label = { Text(filter.label) },
                trailingIcon = {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Remove ${filter.label}",
                        modifier = Modifier.size(ChipCloseIconSize),
                    )
                },
            )
        }
    }
}

@Composable
private fun ModelsListContent(
    screenState: CatalogScreenState<List<CanonicalModel>>,
    isRefreshing: Boolean,
    onClear: () -> Unit,
    onRefresh: () -> Unit,
    onModelClick: (CanonicalModel) -> Unit,
    gridState: LazyGridState,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppPalette.current
    val titleStyle = MaterialTheme.typography.titleSmall
    val onSurface = MaterialTheme.colorScheme.onSurface
    val logoColorFilter = remember(onSurface) { ColorFilter.tint(onSurface) }
    val models = (screenState as? CatalogScreenState.Loaded)?.data.orEmpty()

    CatalogPullToRefreshGrid(
        screenState = screenState,
        displayedItems = models,
        isRefreshing = isRefreshing,
        searchEmpty = SearchEmptyConfig("No models match", "Clear search and filters", onClear),
        onRefresh = onRefresh,
        modifier = modifier,
        gridState = gridState,
    ) { items ->
        items(items, key = { it.id }, contentType = { "model" }) { model ->
            CanonicalModelRow(
                model = model,
                palette = palette,
                titleStyle = titleStyle,
                logoTint = onSurface,
                logoColorFilter = logoColorFilter,
            ) {
                onModelClick(model)
            }
        }
    }
}

private fun previewModels(): List<CanonicalModel> =
    listOf(
        previewModel("openai/gpt-5", "GPT-5", "openai", "OpenAI"),
        previewModel("anthropic/claude-sonnet-4", "Claude Sonnet 4", "anthropic", "Anthropic"),
        previewModel("google/gemini-2.5-pro", "Gemini 2.5 Pro", "google", "Google"),
        previewModel("deepseek/deepseek-r1", "DeepSeek R1", "deepseek", "DeepSeek"),
    )

private fun previewModel(
    id: String,
    name: String,
    labId: String,
    labName: String,
): CanonicalModel =
    CanonicalModel(
        id = id,
        name = name,
        description = null,
        family = null,
        labId = labId,
        labName = labName,
        providerCount = PreviewProviderCount,
        attachment = true,
        reasoning = true,
        toolCall = true,
        structuredOutput = true,
        temperature = true,
        openWeights = false,
        releaseDate = "2026-01-15",
        lastUpdated = "2026-02-01",
        knowledge = "2026-01",
        limits = ModelLimits(PreviewContextTokens, null, PreviewOutputTokens),
        minInputCost = null,
        minOutputCost = null,
        inputModalities = listOf(Modality.Text),
        outputModalities = listOf(Modality.Text),
        modelType = null,
    )

@Composable
private fun ModelsScreenPreviewHost(
    state: ModelsUiState,
    darkTheme: Boolean = false,
    query: String = "",
) {
    ModeLLMTheme(darkTheme = darkTheme, animateThemeChanges = false) {
        Surface(
            color = LocalAppPalette.current.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            ModelsListScreenContent(
                state = state,
                query = query,
            )
        }
    }
}

@Preview(
    name = "Models - Loading Shimmer (Light)",
    showBackground = true,
    widthDp = 390,
    heightDp = 760,
)
@Composable
internal fun ModelsLoadingLightPreview() {
    ModelsScreenPreviewHost(
        state = ModelsUiState(screenState = CatalogScreenState.Loading),
        darkTheme = false,
    )
}

@Preview(
    name = "Models - Loading Shimmer (Dark)",
    showBackground = true,
    widthDp = 390,
    heightDp = 760,
)
@Composable
internal fun ModelsLoadingDarkPreview() {
    ModelsScreenPreviewHost(
        state = ModelsUiState(screenState = CatalogScreenState.Loading),
        darkTheme = true,
    )
}

@Preview(name = "Models - Loaded (Light)", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
internal fun ModelsLoadedLightPreview() {
    ModelsScreenPreviewHost(
        state =
            ModelsUiState(
                screenState = CatalogScreenState.Loaded(previewModels()),
                lastSyncedAt = System.currentTimeMillis() - PreviewSyncedOffsetMillis,
            ),
        darkTheme = false,
    )
}

@Preview(
    name = "Models - Empty API Data (Light)",
    showBackground = true,
    widthDp = 390,
    heightDp = 760,
)
@Composable
internal fun ModelsEmptyLightPreview() {
    ModelsScreenPreviewHost(
        state = ModelsUiState(screenState = CatalogScreenState.Empty),
        darkTheme = false,
    )
}

@Preview(name = "Models - API Error (Light)", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
internal fun ModelsErrorLightPreview() {
    ModelsScreenPreviewHost(
        state = ModelsUiState(screenState = CatalogScreenState.Error),
        darkTheme = false,
    )
}

@Preview(name = "Models - API Error (Dark)", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
internal fun ModelsErrorDarkPreview() {
    ModelsScreenPreviewHost(
        state = ModelsUiState(screenState = CatalogScreenState.Error),
        darkTheme = true,
    )
}

@Preview(name = "Models - No Network (Light)", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
internal fun ModelsNoNetworkLightPreview() {
    ModelsScreenPreviewHost(
        state = ModelsUiState(screenState = CatalogScreenState.NoNetwork),
        darkTheme = false,
    )
}

@Preview(name = "Models - No Network (Dark)", showBackground = true, widthDp = 390, heightDp = 760)
@Composable
internal fun ModelsNoNetworkDarkPreview() {
    ModelsScreenPreviewHost(
        state = ModelsUiState(screenState = CatalogScreenState.NoNetwork),
        darkTheme = true,
    )
}
