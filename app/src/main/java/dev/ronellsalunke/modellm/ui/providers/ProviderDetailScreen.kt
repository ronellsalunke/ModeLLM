package dev.ronellsalunke.modellm.ui.providers

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ColorFilter
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ronellsalunke.modellm.data.model.Model
import dev.ronellsalunke.modellm.data.model.Provider
import dev.ronellsalunke.modellm.ui.components.CatalogDivider
import dev.ronellsalunke.modellm.ui.components.CatalogScreenState
import dev.ronellsalunke.modellm.ui.components.DetailTopAppBar
import dev.ronellsalunke.modellm.ui.components.EmptyState
import dev.ronellsalunke.modellm.ui.components.ErrorState
import dev.ronellsalunke.modellm.ui.components.MinGridCellWidth
import dev.ronellsalunke.modellm.ui.components.NoDataState
import dev.ronellsalunke.modellm.ui.components.NoNetworkState
import dev.ronellsalunke.modellm.ui.components.ProviderFacts
import dev.ronellsalunke.modellm.ui.components.ProviderModelCard
import dev.ronellsalunke.modellm.ui.components.SectionHeader
import dev.ronellsalunke.modellm.ui.components.ShareIconButton
import dev.ronellsalunke.modellm.ui.components.navigationAreaBottomPadding
import dev.ronellsalunke.modellm.ui.components.safeDrawingBottomPadding
import dev.ronellsalunke.modellm.ui.components.safeDrawingHorizontalPadding
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.util.ModelsDevLinks
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun ProviderDetailScreen(providerId: String, onBack: () -> Unit, onModelClick: (Model) -> Unit) {
    val viewModel =
        koinViewModel<ProviderDetailViewModel>(
            key = providerId,
            parameters = { parametersOf(providerId) },
        )
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val loaded = (state.screenState as? CatalogScreenState.Loaded)?.data
    Column(
        Modifier.fillMaxSize()
            .background(LocalAppPalette.current.background)
            .safeDrawingHorizontalPadding(),
    ) {
        DetailTopAppBar(
            title = loaded?.provider?.name ?: providerId,
            onBack = onBack,
            actions = { ShareIconButton(ModelsDevLinks.provider(providerId)) },
        )
        CatalogDivider()
        val stateModifier = Modifier.weight(1f).fillMaxWidth()
        when (val screenState = state.screenState) {
            CatalogScreenState.Loading -> Box(stateModifier)
            CatalogScreenState.Empty -> NoDataState(viewModel::refresh, modifier = stateModifier)
            CatalogScreenState.NotFound ->
                EmptyState("Provider not found", modifier = stateModifier)
            CatalogScreenState.Error -> ErrorState(viewModel::refresh, modifier = stateModifier)
            CatalogScreenState.NoNetwork ->
                NoNetworkState(viewModel::refresh, modifier = stateModifier)
            is CatalogScreenState.Loaded ->
                ProviderDetailContent(
                    provider = screenState.data.provider,
                    models = screenState.data.models,
                    onModelClick = onModelClick,
                    modifier = Modifier.weight(1f),
                )
        }
    }
}

@Composable
private fun ProviderDetailContent(
    provider: Provider,
    models: List<Model>,
    onModelClick: (Model) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = LocalAppPalette.current
    val titleStyle = MaterialTheme.typography.titleSmall
    val colorScheme = MaterialTheme.colorScheme
    val onSurface = colorScheme.onSurface
    val errorColor = colorScheme.onErrorContainer
    val errorContainerColor = colorScheme.errorContainer
    val logoColorFilter = remember(onSurface) { ColorFilter.tint(onSurface) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(MinGridCellWidth),
        modifier = modifier,
        contentPadding =
            PaddingValues(
                bottom = Dimens.xl + safeDrawingBottomPadding() + navigationAreaBottomPadding(),
            ),
    ) {
        item(key = "header", contentType = "header", span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Spacer(Modifier.height(Dimens.lg))
                ProviderFacts(provider, showIdentity = false)
                SectionHeader("Models (${provider.modelCount})")
                if (models.isEmpty()) EmptyState("No models listed")
            }
        }
        items(models, key = { "${it.providerId}/${it.id}" }, contentType = { "model" }) { model ->
            ProviderModelCard(
                model = model,
                palette = palette,
                titleStyle = titleStyle,
                onSurfaceColor = onSurface,
                errorColor = errorColor,
                errorContainerColor = errorContainerColor,
                logoColorFilter = logoColorFilter,
                onClick = { onModelClick(model) },
            )
        }
    }
}
