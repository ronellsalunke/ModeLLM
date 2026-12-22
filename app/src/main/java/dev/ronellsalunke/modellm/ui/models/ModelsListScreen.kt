package dev.ronellsalunke.modellm.ui.models

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ronellsalunke.modellm.data.model.CanonicalModel
import dev.ronellsalunke.modellm.data.model.Modality
import dev.ronellsalunke.modellm.data.model.ModelFilters
import dev.ronellsalunke.modellm.data.model.ModelLimits
import dev.ronellsalunke.modellm.data.repository.SyncState
import dev.ronellsalunke.modellm.ui.components.CanonicalModelRow
import dev.ronellsalunke.modellm.ui.components.CatalogPullToRefreshGrid
import dev.ronellsalunke.modellm.ui.components.CatalogScreenState
import dev.ronellsalunke.modellm.ui.components.SearchEmptyConfig
import dev.ronellsalunke.modellm.ui.components.SyncBanner
import dev.ronellsalunke.modellm.ui.components.catalogShortcuts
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
    onOpenSearch: () -> Unit = {},
    gridState: LazyGridState = rememberLazyGridState(),
    viewModel: ModelsViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    ModelsListScreenContent(
        state = state,
        onRemoveFilter = viewModel::setFilters,
        onClearFilters = viewModel::clearFilters,
        onRefresh = viewModel::refresh,
        onModelClick = onModelClick,
        onOpenSearch = onOpenSearch,
        gridState = gridState,
    )
}

@Composable
internal fun ModelsListScreenContent(
    state: ModelsUiState,
    onRemoveFilter: (ModelFilters) -> Unit = {},
    onClearFilters: () -> Unit = {},
    onRefresh: () -> Unit = {},
    onModelClick: (CanonicalModel) -> Unit = {},
    onOpenSearch: () -> Unit = {},
    gridState: LazyGridState = rememberLazyGridState(),
) {
    val activeFilters =
        remember(state.filters, state.providers, state.labs) {
            state.filters.activeFilters(state.providers, state.labs)
        }
    Column(
        Modifier.fillMaxSize()
            .background(LocalAppPalette.current.background)
            .catalogShortcuts(onOpenSearch, onRefresh),
    ) {
        ActiveFiltersRow(activeFilters = activeFilters, onRemoveFilter = onRemoveFilter)
        SyncBanner(state.lastSyncedAt, state.syncState, onRefresh)
        ModelsListContent(
            screenState = state.screenState,
            isRefreshing = state.syncState is SyncState.Running && state.lastSyncedAt != null,
            onClearFilters = onClearFilters,
            onRefresh = onRefresh,
            onModelClick = onModelClick,
            gridState = gridState,
            modifier = Modifier.weight(1f),
        )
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
    onClearFilters: () -> Unit,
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
        searchEmpty = SearchEmptyConfig("No models match", "Clear filters", onClearFilters),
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
) {
    ModeLLMTheme(darkTheme = darkTheme, animateThemeChanges = false) {
        Surface(
            color = LocalAppPalette.current.background,
            contentColor = MaterialTheme.colorScheme.onBackground,
        ) {
            ModelsListScreenContent(state = state)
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
