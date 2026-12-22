package dev.ronellsalunke.modellm.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.History
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExpandedFullScreenSearchBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SearchBarState
import androidx.compose.material3.SearchBarValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation3.runtime.NavKey
import dev.ronellsalunke.modellm.data.model.CanonicalModel
import dev.ronellsalunke.modellm.data.model.Lab
import dev.ronellsalunke.modellm.data.model.Provider
import dev.ronellsalunke.modellm.ui.components.CanonicalModelRow
import dev.ronellsalunke.modellm.ui.components.CatalogDivider
import dev.ronellsalunke.modellm.ui.components.EmptyState
import dev.ronellsalunke.modellm.ui.components.safeDrawingBottomPadding
import dev.ronellsalunke.modellm.ui.labs.LabRow
import dev.ronellsalunke.modellm.ui.navigation.AppNavigator
import dev.ronellsalunke.modellm.ui.navigation.CanonicalModelDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.LabDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.ProviderDetailRoute
import dev.ronellsalunke.modellm.ui.providers.ProviderRow
import dev.ronellsalunke.modellm.ui.theme.AppPalette
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import kotlinx.coroutines.launch
import org.koin.androidx.compose.koinViewModel

private val RecentRowMinHeight = 48.dp
private val RecentIconSize = 20.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeSearchOverlay(
    activeTab: CatalogTab,
    searchBarState: SearchBarState,
    navigator: AppNavigator,
    viewModel: HomeSearchViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val textFieldState = rememberTextFieldState()
    val scope = rememberCoroutineScope()
    val palette = LocalAppPalette.current
    val queryText = textFieldState.text.toString()
    val trimmedQuery = queryText.trim()

    LaunchedEffect(queryText) { viewModel.setQuery(queryText) }
    LaunchedEffect(searchBarState.currentValue) {
        if (searchBarState.currentValue == SearchBarValue.Collapsed) {
            textFieldState.clearText()
        }
    }

    val collapseSearch: () -> Unit = { scope.launch { searchBarState.animateToCollapsed() } }
    val onSelectResult: (NavKey) -> Unit = { route ->
        if (trimmedQuery.isNotEmpty()) viewModel.saveSearch(trimmedQuery)
        collapseSearch()
        navigator.navigate(route)
    }

    ExpandedFullScreenSearchBar(
        state = searchBarState,
        colors =
            SearchBarDefaults.colors(
                containerColor = palette.background,
                dividerColor = palette.border,
            ),
        inputField = {
            HomeSearchInputField(
                textFieldState = textFieldState,
                searchBarState = searchBarState,
                placeholder = activeTab.searchPlaceholder,
                onSearch = { submitted ->
                    val trimmed = submitted.trim()
                    if (trimmed.isNotEmpty()) viewModel.saveSearch(trimmed)
                },
                onBack = collapseSearch,
            )
        },
    ) {
        val dialogKeyboardController = LocalSoftwareKeyboardController.current
        HomeSearchBody(
            activeTab = activeTab,
            trimmedQuery = trimmedQuery,
            state = state,
            onSelectRecent = { recent ->
                textFieldState.setTextAndPlaceCursorAtEnd(recent)
                viewModel.saveSearch(recent)
            },
            onClearRecent = viewModel::clearRecentSearches,
            onSelectResult = { route ->
                dialogKeyboardController?.hide()
                onSelectResult(route)
            },
        )
    }
}

@Composable
private fun HomeSearchBody(
    activeTab: CatalogTab,
    trimmedQuery: String,
    state: HomeSearchUiState,
    onSelectRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onSelectResult: (NavKey) -> Unit,
) {
    if (trimmedQuery.isEmpty()) {
        RecentSearchesSection(
            recentSearches = state.recentSearches,
            onSelectRecent = onSelectRecent,
            onClearRecent = onClearRecent,
        )
    } else {
        SearchResultsList(
            activeTab = activeTab,
            query = trimmedQuery,
            state = state,
            onSelectResult = onSelectResult,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeSearchInputField(
    textFieldState: TextFieldState,
    searchBarState: SearchBarState,
    placeholder: String,
    onSearch: (String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    val keyboardController = LocalSoftwareKeyboardController.current
    SearchBarDefaults.InputField(
        textFieldState = textFieldState,
        searchBarState = searchBarState,
        onSearch = { submitted ->
            onSearch(submitted)
            keyboardController?.hide()
        },
        placeholder = { Text(placeholder) },
        leadingIcon = {
            IconButton(
                onClick = {
                    keyboardController?.hide()
                    onBack()
                },
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
            }
        },
        trailingIcon = {
            if (textFieldState.text.isNotEmpty()) {
                IconButton(onClick = { textFieldState.clearText() }) {
                    Icon(Icons.Default.Close, contentDescription = "Clear search")
                }
            }
        },
        colors =
            SearchBarDefaults.inputFieldColors(
                focusedContainerColor = palette.background,
                unfocusedContainerColor = palette.background,
                focusedTextColor = onSurface,
                unfocusedTextColor = onSurface,
                cursorColor = palette.brand,
                focusedPlaceholderColor = palette.textTertiary,
                unfocusedPlaceholderColor = palette.textTertiary,
                focusedLeadingIconColor = onSurface,
                unfocusedLeadingIconColor = onSurface,
                focusedTrailingIconColor = onSurface,
                unfocusedTrailingIconColor = onSurface,
            ),
    )
}

@Composable
private fun RecentSearchesSection(
    recentSearches: List<String>,
    onSelectRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
) {
    if (recentSearches.isEmpty()) return
    val palette = LocalAppPalette.current
    Column(Modifier.fillMaxSize()) {
        Row(
            Modifier.fillMaxWidth().padding(start = Dimens.lg, top = Dimens.xs, end = Dimens.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                "Recent searches",
                style = MaterialTheme.typography.labelLarge,
                color = palette.textSecondary,
            )
            TextButton(
                onClick = onClearRecent,
                colors = ButtonDefaults.textButtonColors(contentColor = palette.brandText),
            ) {
                Text("Clear")
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = PaddingValues(bottom = safeDrawingBottomPadding()),
        ) {
            items(recentSearches, key = { it }) { recent ->
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = RecentRowMinHeight)
                        .clickable { onSelectRecent(recent) }
                        .padding(horizontal = Dimens.lg, vertical = Dimens.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Dimens.md),
                ) {
                    Icon(
                        Icons.Default.History,
                        contentDescription = null,
                        tint = palette.textTertiary,
                        modifier = Modifier.size(RecentIconSize),
                    )
                    Text(
                        recent,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                CatalogDivider(color = palette.border)
            }
        }
    }
}

@Composable
private fun SearchResultsList(
    activeTab: CatalogTab,
    query: String,
    state: HomeSearchUiState,
    onSelectResult: (NavKey) -> Unit,
) {
    val palette = LocalAppPalette.current
    val titleStyle = MaterialTheme.typography.titleSmall
    val onSurface = MaterialTheme.colorScheme.onSurface
    val logoColorFilter = remember(onSurface) { ColorFilter.tint(onSurface) }
    val filteredProviders =
        remember(state.providers, query) {
            state.providers.filter { it.name.contains(query, true) || it.id.contains(query, true) }
        }
    val filteredLabs =
        remember(state.labs, query) {
            state.labs.filter { it.name.contains(query, true) || it.id.contains(query, true) }
        }
    if (activeTab == CatalogTab.Models && state.modelsQuery != query) return
    val isEmpty =
        when (activeTab) {
            CatalogTab.Models -> state.models.isEmpty()
            CatalogTab.Providers -> filteredProviders.isEmpty()
            CatalogTab.Labs -> filteredLabs.isEmpty()
        }
    if (isEmpty) {
        EmptyState(title = activeTab.emptySearchMessage, modifier = Modifier.fillMaxSize())
        return
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = safeDrawingBottomPadding()),
    ) {
        when (activeTab) {
            CatalogTab.Models ->
                modelSearchItems(
                    models = state.models,
                    palette = palette,
                    titleStyle = titleStyle,
                    onSurface = onSurface,
                    logoColorFilter = logoColorFilter,
                    onSelectResult = onSelectResult,
                )
            CatalogTab.Providers ->
                providerSearchItems(
                    providers = filteredProviders,
                    palette = palette,
                    titleStyle = titleStyle,
                    onSurface = onSurface,
                    logoColorFilter = logoColorFilter,
                    onSelectResult = onSelectResult,
                )
            CatalogTab.Labs ->
                labSearchItems(
                    labs = filteredLabs,
                    palette = palette,
                    titleStyle = titleStyle,
                    onSurface = onSurface,
                    logoColorFilter = logoColorFilter,
                    onSelectResult = onSelectResult,
                )
        }
    }
}

private fun LazyListScope.modelSearchItems(
    models: List<CanonicalModel>,
    palette: AppPalette,
    titleStyle: TextStyle,
    onSurface: Color,
    logoColorFilter: ColorFilter,
    onSelectResult: (NavKey) -> Unit,
) {
    items(models, key = { it.id }, contentType = { "model" }) { model ->
        CanonicalModelRow(
            model = model,
            palette = palette,
            titleStyle = titleStyle,
            logoTint = onSurface,
            logoColorFilter = logoColorFilter,
        ) {
            onSelectResult(CanonicalModelDetailRoute(model.id))
        }
    }
}

private fun LazyListScope.providerSearchItems(
    providers: List<Provider>,
    palette: AppPalette,
    titleStyle: TextStyle,
    onSurface: Color,
    logoColorFilter: ColorFilter,
    onSelectResult: (NavKey) -> Unit,
) {
    items(providers, key = { it.id }, contentType = { "provider" }) { provider ->
        ProviderRow(
            provider = provider,
            onProviderClick = { onSelectResult(ProviderDetailRoute(it)) },
            palette = palette,
            titleStyle = titleStyle,
            logoTint = onSurface,
            logoColorFilter = logoColorFilter,
        )
    }
}

private fun LazyListScope.labSearchItems(
    labs: List<Lab>,
    palette: AppPalette,
    titleStyle: TextStyle,
    onSurface: Color,
    logoColorFilter: ColorFilter,
    onSelectResult: (NavKey) -> Unit,
) {
    items(labs, key = { it.id }, contentType = { "lab" }) { lab ->
        LabRow(
            lab = lab,
            onLabClick = { onSelectResult(LabDetailRoute(it)) },
            palette = palette,
            titleStyle = titleStyle,
            logoTint = onSurface,
            logoColorFilter = logoColorFilter,
        )
    }
}
