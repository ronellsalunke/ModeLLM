package dev.ronellsalunke.modellm.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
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
import dev.ronellsalunke.modellm.ui.components.dismissSearchOnEscape
import dev.ronellsalunke.modellm.ui.components.navigationBarBottomPadding
import dev.ronellsalunke.modellm.ui.components.tabScreenPadding
import dev.ronellsalunke.modellm.ui.labs.LabRow
import dev.ronellsalunke.modellm.ui.navigation.CanonicalModelDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.LabDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.ProviderDetailRoute
import dev.ronellsalunke.modellm.ui.providers.ProviderRow
import dev.ronellsalunke.modellm.ui.theme.AppPalette
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import org.koin.androidx.compose.koinViewModel

private val RecentRowMinHeight = 48.dp
private val RecentIconSize = 20.dp
private val RecentRemoveIconSize = 18.dp

@Composable
internal fun HomeSearchScreen(
    activeTab: CatalogTab,
    onBack: () -> Unit,
    onSelectResult: (NavKey) -> Unit,
    viewModel: HomeSearchViewModel = koinViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val textFieldState = rememberTextFieldState()
    val inputFocusRequester = remember { FocusRequester() }
    val surfaceFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val palette = LocalAppPalette.current
    val queryText = textFieldState.text.toString()
    val trimmedQuery = queryText.trim()

    LaunchedEffect(queryText) { viewModel.setQuery(queryText) }
    LaunchedEffect(Unit) {
        if (textFieldState.text.isEmpty()) {
            inputFocusRequester.requestFocus()
        } else {
            surfaceFocusRequester.requestFocus()
        }
    }

    val closeSearch: () -> Unit = {
        keyboardController?.hide()
        onBack()
    }
    val handleSelectResult: (NavKey) -> Unit = { route ->
        if (trimmedQuery.isNotEmpty()) viewModel.saveSearch(trimmedQuery)
        keyboardController?.hide()
        onSelectResult(route)
    }

    val topInsets =
        WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top)
    Surface(
        modifier =
            Modifier.fillMaxSize()
                .focusRequester(surfaceFocusRequester)
                .dismissSearchOnEscape(closeSearch)
                .focusable(),
        color = palette.background,
    ) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(topInsets).tabScreenPadding()) {
            HomeSearchInputField(
                textFieldState = textFieldState,
                placeholder = activeTab.searchPlaceholder,
                focusRequester = inputFocusRequester,
                onSearch = { it.trim().takeIf(String::isNotEmpty)?.let(viewModel::saveSearch) },
                onBack = closeSearch,
            )
            CatalogDivider(color = palette.border)
            HomeSearchBody(
                activeTab = activeTab,
                trimmedQuery = trimmedQuery,
                state = state,
                onSelectRecent = {
                    textFieldState.setTextAndPlaceCursorAtEnd(it)
                    viewModel.saveSearch(it)
                },
                onRemoveRecent = viewModel::removeRecentSearch,
                onSelectResult = handleSelectResult,
                modifier = Modifier.weight(1f).fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun HomeSearchBody(
    activeTab: CatalogTab,
    trimmedQuery: String,
    state: HomeSearchUiState,
    onSelectRecent: (String) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onSelectResult: (NavKey) -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier) {
        if (trimmedQuery.isEmpty()) {
            RecentSearchesSection(
                recentSearches = state.recentSearches,
                onSelectRecent = onSelectRecent,
                onRemoveRecent = onRemoveRecent,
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
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeSearchInputField(
    textFieldState: TextFieldState,
    placeholder: String,
    focusRequester: FocusRequester,
    onSearch: (String) -> Unit,
    onBack: () -> Unit,
) {
    val palette = LocalAppPalette.current
    val onSurface = MaterialTheme.colorScheme.onSurface
    val keyboardController = LocalSoftwareKeyboardController.current
    SearchBarDefaults.InputField(
        state = textFieldState,
        onSearch = { submitted ->
            onSearch(submitted)
            keyboardController?.hide()
        },
        expanded = true,
        onExpandedChange = {},
        modifier = Modifier.fillMaxWidth().focusRequester(focusRequester),
        placeholder = { Text(placeholder) },
        leadingIcon = {
            IconButton(onClick = onBack) {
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
    onRemoveRecent: (String) -> Unit,
) {
    if (recentSearches.isEmpty()) return
    val palette = LocalAppPalette.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = navigationBarBottomPadding()),
    ) {
        items(recentSearches, key = { it }) { recent ->
            Row(
                Modifier.fillMaxWidth()
                    .heightIn(min = RecentRowMinHeight)
                    .clickable { onSelectRecent(recent) }
                    .padding(start = Dimens.lg, end = Dimens.xs),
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
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                IconButton(onClick = { onRemoveRecent(recent) }) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = "Remove $recent",
                        tint = palette.textTertiary,
                        modifier = Modifier.size(RecentRemoveIconSize),
                    )
                }
            }
            CatalogDivider(color = palette.border)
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
        contentPadding = PaddingValues(bottom = navigationBarBottomPadding()),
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
