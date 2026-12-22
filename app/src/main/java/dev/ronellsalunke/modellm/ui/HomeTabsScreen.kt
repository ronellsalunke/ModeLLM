package dev.ronellsalunke.modellm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.painterResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.ronellsalunke.modellm.R
import dev.ronellsalunke.modellm.data.model.ModelFilters
import dev.ronellsalunke.modellm.ui.components.CatalogDivider
import dev.ronellsalunke.modellm.ui.components.CatalogScreenState
import dev.ronellsalunke.modellm.ui.components.HomeTopAppBar
import dev.ronellsalunke.modellm.ui.components.LocalTabPageActive
import dev.ronellsalunke.modellm.ui.components.TooltipIconButton
import dev.ronellsalunke.modellm.ui.components.scrollToTop
import dev.ronellsalunke.modellm.ui.components.tabScreenPadding
import dev.ronellsalunke.modellm.ui.labs.LabsScreen
import dev.ronellsalunke.modellm.ui.models.ModelFiltersSheet
import dev.ronellsalunke.modellm.ui.models.ModelsListScreen
import dev.ronellsalunke.modellm.ui.models.ModelsUiState
import dev.ronellsalunke.modellm.ui.models.ModelsViewModel
import dev.ronellsalunke.modellm.ui.models.activeFilters
import dev.ronellsalunke.modellm.ui.navigation.AppNavigator
import dev.ronellsalunke.modellm.ui.navigation.CanonicalModelDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.LabDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.ProviderDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.SearchRoute
import dev.ronellsalunke.modellm.ui.navigation.SettingsRoute
import dev.ronellsalunke.modellm.ui.providers.ProvidersListScreen
import dev.ronellsalunke.modellm.ui.theme.Dimens
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import org.koin.androidx.compose.koinViewModel

@Composable
internal fun HomeTabsScreen(
    pagerState: PagerState,
    tabGridStates: List<LazyGridState>,
    navigator: AppNavigator,
    swipeEnabled: Boolean,
    scrollBehavior: FloatingToolbarScrollBehavior,
    modelsViewModel: ModelsViewModel = koinViewModel(),
) {
    val modelsState by modelsViewModel.uiState.collectAsStateWithLifecycle()
    val activeFiltersCount =
        remember(modelsState.filters, modelsState.providers, modelsState.labs) {
            modelsState.filters.activeFilters(modelsState.providers, modelsState.labs).size
        }
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    val activeTab = CatalogTab.entries[pagerState.targetPage]
    val openSearch: () -> Unit = { navigator.navigate(SearchRoute(pagerState.targetPage)) }
    val nestedScrollModifier = if (swipeEnabled) Modifier.nestedScroll(scrollBehavior) else Modifier

    Column(
        Modifier.fillMaxSize()
            .background(LocalAppPalette.current.background)
            .tabScreenPadding(),
    ) {
        HomeTopBar(
            showFilters = activeTab == CatalogTab.Models,
            activeFiltersCount = activeFiltersCount,
            onOpenSearch = openSearch,
            onOpenFilters = { showFilterSheet = true },
            onSettings = { navigator.navigate(SettingsRoute) },
        )
        CatalogDivider()
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth().then(nestedScrollModifier),
            beyondViewportPageCount = CatalogTab.entries.size - 1,
            userScrollEnabled = swipeEnabled,
            key = { it },
        ) { page ->
            // Composed neighbouring pages must not claim focus or shortcuts. Keyed on the settled
            // page so a programmatic tab scroll is not interrupted half way through.
            CompositionLocalProvider(LocalTabPageActive provides (page == pagerState.settledPage)) {
                TabPage(
                    page = page,
                    navigator = navigator,
                    gridState = tabGridStates[page],
                    onOpenSearch = openSearch,
                    modelsViewModel = modelsViewModel,
                )
            }
        }
    }

    HomeFilterSheet(
        visible = showFilterSheet,
        modelsState = modelsState,
        modelsGridState = tabGridStates[CatalogTab.Models.ordinal],
        onDismiss = { showFilterSheet = false },
        onUpdateFilters = modelsViewModel::updateFilters,
        onClearFilters = modelsViewModel::clearFilters,
    )
}

@Composable
private fun HomeFilterSheet(
    visible: Boolean,
    modelsState: ModelsUiState,
    modelsGridState: LazyGridState,
    onDismiss: () -> Unit,
    onUpdateFilters: ((ModelFilters) -> ModelFilters) -> Unit,
    onClearFilters: () -> Unit,
) {
    var lastRequestedFilters by remember { mutableStateOf(modelsState.filters) }
    var lastAppliedFilters by remember { mutableStateOf(modelsState.appliedFilters) }
    var pendingScroll by remember { mutableStateOf(false) }
    var scrollTrigger by remember { mutableIntStateOf(0) }

    LaunchedEffect(modelsState.filters, modelsState.appliedFilters, scrollTrigger) {
        if (modelsState.filters != lastRequestedFilters) {
            lastRequestedFilters = modelsState.filters
            pendingScroll = true
        }
        val applied = modelsState.appliedFilters ?: return@LaunchedEffect
        val previousApplied = lastAppliedFilters
        lastAppliedFilters = applied
        if (previousApplied != null && previousApplied != applied) {
            pendingScroll = true
        }
        if (pendingScroll && applied == modelsState.filters) {
            pendingScroll = false
            if (modelsState.hasLoadedModels()) {
                modelsGridState.scrollToTop()
            }
        }
    }

    if (visible) {
        ModelFiltersSheet(
            filters = modelsState.filters,
            onDismiss = onDismiss,
            onUpdateFilters = { transform ->
                onUpdateFilters(transform)
                pendingScroll = true
                scrollTrigger++
            },
            onReset = {
                onClearFilters()
                pendingScroll = true
                scrollTrigger++
            },
        )
    }
}

private fun ModelsUiState.hasLoadedModels(): Boolean =
    (screenState as? CatalogScreenState.Loaded)?.data?.isNotEmpty() == true

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun HomeTopBar(
    showFilters: Boolean,
    activeFiltersCount: Int,
    onOpenSearch: () -> Unit,
    onOpenFilters: () -> Unit,
    onSettings: () -> Unit,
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
            if (showFilters) {
                FilterBadgeAction(activeFiltersCount, onOpenFilters)
            }
            TooltipIconButton(text = "Search", onClick = onOpenSearch) {
                Icon(
                    Icons.Default.Search,
                    contentDescription = "Search",
                    modifier = Modifier.size(IconButtonDefaults.extraSmallIconSize),
                )
            }
            TooltipIconButton(text = "Settings", onClick = onSettings) {
                Icon(
                    Icons.Default.Settings,
                    contentDescription = "Settings",
                    modifier = Modifier.size(IconButtonDefaults.extraSmallIconSize),
                )
            }
        },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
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
                modifier = Modifier.size(IconButtonDefaults.extraSmallIconSize),
            )
        }
    }
}

@Composable
private fun TabPage(
    page: Int,
    navigator: AppNavigator,
    gridState: LazyGridState,
    onOpenSearch: () -> Unit,
    modelsViewModel: ModelsViewModel,
) {
    when (CatalogTab.entries[page]) {
        CatalogTab.Models ->
            ModelsListScreen(
                onModelClick = { navigator.navigate(CanonicalModelDetailRoute(it.id)) },
                onOpenSearch = onOpenSearch,
                gridState = gridState,
                viewModel = modelsViewModel,
            )
        CatalogTab.Providers ->
            ProvidersListScreen(
                onProviderClick = { navigator.navigate(ProviderDetailRoute(it)) },
                onOpenSearch = onOpenSearch,
                gridState = gridState,
            )
        CatalogTab.Labs ->
            LabsScreen(
                onLabClick = { navigator.navigate(LabDetailRoute(it)) },
                onOpenSearch = onOpenSearch,
                gridState = gridState,
            )
    }
}
