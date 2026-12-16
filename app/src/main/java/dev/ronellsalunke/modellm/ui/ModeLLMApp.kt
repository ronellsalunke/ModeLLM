package dev.ronellsalunke.modellm.ui

import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.FloatingToolbarScrollBehavior
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfoV2
import androidx.compose.material3.adaptive.layout.PaneScaffoldDirective
import androidx.compose.material3.adaptive.layout.calculatePaneScaffoldDirective
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.computedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEvent
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.packInts
import androidx.compose.ui.zIndex
import androidx.window.core.layout.WindowSizeClass
import androidx.lifecycle.viewmodel.navigation3.rememberViewModelStoreNavEntryDecorator
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavEntry
import androidx.navigation3.runtime.NavEntryDecorator
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.rememberNavigationEventState as rememberSceneNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.NavigationEvent
import androidx.navigationevent.NavigationEventInfo
import androidx.navigationevent.NavigationEventTransitionState
import androidx.navigationevent.compose.NavigationBackHandler
import androidx.navigationevent.compose.NavigationEventState
import androidx.navigationevent.compose.rememberNavigationEventState
import dev.ronellsalunke.modellm.ui.components.CatalogShortcutState
import dev.ronellsalunke.modellm.ui.components.FloatingTabBar
import dev.ronellsalunke.modellm.ui.components.FloatingTabBarClearance
import dev.ronellsalunke.modellm.ui.components.FloatingTabItem
import dev.ronellsalunke.modellm.ui.components.FloatingTabRail
import dev.ronellsalunke.modellm.ui.components.LocalCatalogShortcuts
import dev.ronellsalunke.modellm.ui.components.LocalDetailShowsBackButton
import dev.ronellsalunke.modellm.ui.components.LocalNavigationAreaBottomPadding
import dev.ronellsalunke.modellm.ui.components.LocalTabPageActive
import dev.ronellsalunke.modellm.ui.components.LocalWideLayout
import dev.ronellsalunke.modellm.ui.components.isControlShortcut
import dev.ronellsalunke.modellm.ui.components.rememberFloatingTabBarScrollBehavior
import dev.ronellsalunke.modellm.ui.labs.LabDetailScreen
import dev.ronellsalunke.modellm.ui.labs.LabsScreen
import dev.ronellsalunke.modellm.ui.licenses.LicensesScreen
import dev.ronellsalunke.modellm.ui.models.CanonicalModelDetailScreen
import dev.ronellsalunke.modellm.ui.models.ModelsListScreen
import dev.ronellsalunke.modellm.ui.models.ProviderModelDetailScreen
import dev.ronellsalunke.modellm.ui.navigation.AppNavigator
import dev.ronellsalunke.modellm.ui.navigation.CanonicalModelDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.LabDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.LicensesRoute
import dev.ronellsalunke.modellm.ui.navigation.ProviderDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.ProviderModelDetailRoute
import dev.ronellsalunke.modellm.ui.navigation.SettingsRoute
import dev.ronellsalunke.modellm.ui.navigation.TabsRoute
import dev.ronellsalunke.modellm.ui.navigation.assistWebUri
import dev.ronellsalunke.modellm.ui.navigation.pushedContentTransform
import dev.ronellsalunke.modellm.ui.navigation.pushedPopContentTransform
import dev.ronellsalunke.modellm.ui.navigation.rememberScenePopSwipeEdge
import dev.ronellsalunke.modellm.ui.providers.ProviderDetailScreen
import dev.ronellsalunke.modellm.ui.providers.ProvidersListScreen
import dev.ronellsalunke.modellm.ui.settings.SettingsScreen
import dev.ronellsalunke.modellm.ui.theme.LocalAppPalette
import dev.ronellsalunke.modellm.ui.util.ModelsDevLinks
import kotlinx.coroutines.launch

private enum class CatalogTab(
    val item: FloatingTabItem,
    val placeholder: String,
) {
    Models(FloatingTabItem("Models", Icons.Default.SmartToy), "Select a model"),
    Providers(FloatingTabItem("Providers", Icons.Default.Storage), "Select a provider"),
    Labs(FloatingTabItem("Labs", Icons.Default.Science), "Select a lab"),
}

private val TabItems = CatalogTab.entries.map(CatalogTab::item)

private val BackSwipeMaxShift = 24.dp
private const val BackSwipeMinScale = 0.92f

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
fun ModeLLMApp(
    onAssistWebUri: (String?) -> Unit,
    initialCanonicalId: String? = null,
    onCanonicalIdHandled: () -> Unit = {},
) {
    val backStack = rememberNavBackStack(TabsRoute)
    val navigator = remember(backStack) { AppNavigator(backStack) }
    if (initialCanonicalId != null) {
        SideEffect(initialCanonicalId) {
            navigator.navigate(CanonicalModelDetailRoute(initialCanonicalId))
            onCanonicalIdHandled()
        }
    }
    val adaptiveInfo = currentWindowAdaptiveInfoV2()
    val useRail =
        adaptiveInfo.windowSizeClass.isWidthAtLeastBreakpoint(
            WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND,
        )
    val directive = remember(adaptiveInfo) {
        calculatePaneScaffoldDirective(adaptiveInfo).copy(horizontalPartitionSpacerSize = 0.dp)
    }
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = LocalAppPalette.current.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        AppShell(useRail, backStack, navigator, directive, onAssistWebUri)
    }
}

@Composable
private fun AppShell(
    useRail: Boolean,
    backStack: NavBackStack<NavKey>,
    navigator: AppNavigator,
    directive: PaneScaffoldDirective,
    onAssistWebUri: (String?) -> Unit,
) {
    val pagerState = rememberPagerState(pageCount = { CatalogTab.entries.size })
    val modelsGridState = rememberLazyGridState()
    val providersGridState = rememberLazyGridState()
    val labsGridState = rememberLazyGridState()
    val tabGridStates =
        remember(modelsGridState, providersGridState, labsGridState) {
            listOf(modelsGridState, providersGridState, labsGridState)
        }
    val scope = rememberCoroutineScope()
    val shortcuts = remember { CatalogShortcutState() }
    val route = backStack.lastOrNull()
    val webUri =
        if (route is TabsRoute) tabWebUri(pagerState.settledPage) else route?.assistWebUri()
    SideEffect(webUri) { onAssistWebUri(webUri) }
    val onSelectTab: (Int) -> Unit = { page ->
        val wasAtRoot = backStack.size == 1
        navigator.popToRoot()
        scope.launch {
            if (wasAtRoot && !pagerState.isScrollInProgress && page == pagerState.settledPage) {
                val gridState = tabGridStates[page]
                val visibleCount = gridState.layoutInfo.visibleItemsInfo.size
                if (visibleCount > 0 && gridState.firstVisibleItemIndex > visibleCount) {
                    gridState.scrollToItem(visibleCount)
                }
                gridState.animateScrollToItem(index = 0)
            } else {
                pagerState.animateScrollToPage(page)
            }
        }
    }
    // Restore root focus after navigation so app-wide shortcuts keep firing even when the
    // pushed screen holds no focus target of its own.
    SideEffect(backStack.size) { shortcuts.screenFocus.requestFocus() }
    AppShellBody(
        useRail = useRail,
        backStack = backStack,
        navigator = navigator,
        pagerState = pagerState,
        tabGridStates = tabGridStates,
        directive = directive,
        shortcuts = shortcuts,
        onSelectTab = onSelectTab,
        modifier =
            Modifier.fillMaxSize()
                .focusRequester(shortcuts.screenFocus)
                .onPreviewKeyEvent { event -> event.tabShortcut(shortcuts, onSelectTab) }
                .focusable(),
    )
}

@Composable
private fun AppShellBody(
    useRail: Boolean,
    backStack: NavBackStack<NavKey>,
    navigator: AppNavigator,
    pagerState: PagerState,
    tabGridStates: List<LazyGridState>,
    directive: PaneScaffoldDirective,
    shortcuts: CatalogShortcutState,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val backStackSize = backStack.size
    val settledPage = pagerState.settledPage
    val targetPage = pagerState.targetPage
    // Compact detail screens stay full screen, so the bar would cover their content.
    val showBottomBar = !useRail && backStackSize == 1
    // A detail opened from another detail keeps its back button so the parent stays reachable.
    val showsDetailPane = directive.maxHorizontalPartitions >= 2 && backStackSize <= 2
    val activeGridState = tabGridStates[settledPage]
    val canScrollActiveTab by
        remember(activeGridState) {
            computedStateOf {
                activeGridState.canScrollForward || activeGridState.canScrollBackward
            }
        }
    val bottomBarScrollBehavior =
        rememberFloatingTabBarScrollBehavior(
            visible = showBottomBar,
            restoreKey = packInts(settledPage, if (canScrollActiveTab) 1 else 0),
        )
    CompositionLocalProvider(
        LocalCatalogShortcuts provides shortcuts,
        LocalNavigationAreaBottomPadding provides
            if (showBottomBar) FloatingTabBarClearance else 0.dp,
        LocalDetailShowsBackButton provides showsDetailPane.not(),
        LocalWideLayout provides useRail,
    ) {
        Row(modifier, verticalAlignment = Alignment.CenterVertically) {
            if (useRail) {
                FloatingTabRail(
                    items = TabItems,
                    selectedIndex = targetPage,
                    onSelect = onSelectTab,
                    modifier = Modifier.fillMaxHeight(),
                )
            }
            Box(Modifier.weight(1f).fillMaxHeight()) {
                AppNavDisplay(
                    backStack = backStack,
                    navigator = navigator,
                    pagerState = pagerState,
                    tabGridStates = tabGridStates,
                    // The rail is one tap away, and swiping a narrow list pane would
                    // change the tab under an open detail.
                    swipeEnabled = !useRail,
                    directive = directive,
                    bottomBarScrollBehavior = bottomBarScrollBehavior,
                )
                FloatingTabBar(
                    items = TabItems,
                    selectedIndex = targetPage,
                    onSelect = onSelectTab,
                    visible = showBottomBar,
                    pagePosition = {
                        pagerState.currentPage + pagerState.currentPageOffsetFraction
                    },
                    scrollBehavior = bottomBarScrollBehavior,
                    modifier = Modifier.align(Alignment.BottomCenter).zIndex(1f),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
@Composable
private fun AppNavDisplay(
    backStack: NavBackStack<NavKey>,
    navigator: AppNavigator,
    pagerState: PagerState,
    tabGridStates: List<LazyGridState>,
    swipeEnabled: Boolean,
    directive: PaneScaffoldDirective,
    bottomBarScrollBehavior: FloatingToolbarScrollBehavior,
) {
    val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(
        directive = directive,
        // Pop one entry at a time so a detail opened from another detail returns to its parent.
        backNavigationBehavior = BackNavigationBehavior.PopUntilContentChange,
    )
    val scope = rememberCoroutineScope()
    val backEventState = rememberNavigationEventState(currentInfo = NavigationEventInfo.None)
    NavigationBackHandler(
        state = backEventState,
        isBackEnabled = backStack.size == 1 && pagerState.currentPage != CatalogTab.Models.ordinal,
        onBackCompleted = {
            scope.launch { pagerState.animateScrollToPage(CatalogTab.Models.ordinal) }
        },
    )
    val saveableStateDecorator: NavEntryDecorator<NavKey> =
        rememberSaveableStateHolderNavEntryDecorator()
    val viewModelStoreDecorator: NavEntryDecorator<NavKey> =
        rememberViewModelStoreNavEntryDecorator()
    // Hold the decorated entries stable so a pager scroll is not cancelled by a scene rebuild.
    val entryDecorators: List<NavEntryDecorator<NavKey>> =
        remember(saveableStateDecorator, viewModelStoreDecorator) {
            listOf(saveableStateDecorator, viewModelStoreDecorator)
        }
    val entries: (NavKey) -> NavEntry<NavKey> =
        remember(navigator, pagerState, tabGridStates, swipeEnabled, bottomBarScrollBehavior) {
            appEntries(
                navigator = navigator,
                pagerState = pagerState,
                tabGridStates = tabGridStates,
                swipeEnabled = swipeEnabled,
                bottomBarScrollBehavior = bottomBarScrollBehavior,
            )
        }
    val decoratedEntries = rememberDecoratedNavEntries(
        backStack = backStack,
        entryDecorators = entryDecorators,
        entryProvider = entries,
    )
    val sceneState = rememberSceneState(
        entries = decoratedEntries,
        sceneStrategies = remember(listDetailStrategy) { listOf(listDetailStrategy) },
        onBack = { navigator.goBack() },
    )
    val navEventState = rememberSceneNavigationEventState(sceneState)
    val popSwipeEdge = rememberScenePopSwipeEdge(
        sceneState = sceneState,
        navEventState = navEventState,
        onBack = { navigator.goBack() },
    )
    Box(Modifier.fillMaxSize().tabBackSwipe(backEventState)) {
        NavDisplay(
            sceneState = sceneState,
            navigationEventState = navEventState,
            transitionSpec = { pushedContentTransform() },
            popTransitionSpec = {
                pushedPopContentTransform(popSwipeEdge.edgeFor(initialState.key))
            },
            predictivePopTransitionSpec = { edge -> pushedPopContentTransform(edge) },
        )
    }
}

private fun Modifier.tabBackSwipe(
    backEventState: NavigationEventState<out NavigationEventInfo>,
): Modifier = graphicsLayer {
    val event =
        (backEventState.transitionState as? NavigationEventTransitionState.InProgress)?.latestEvent
    val progress = event?.progress ?: 0f
    val scale = 1f - progress * (1f - BackSwipeMinScale)
    val direction = if (event?.swipeEdge == NavigationEvent.EDGE_RIGHT) -1f else 1f
    scaleX = scale
    scaleY = scale
    translationX = direction * progress * BackSwipeMaxShift.toPx()
}

@OptIn(ExperimentalMaterial3AdaptiveApi::class)
private fun appEntries(
    navigator: AppNavigator,
    pagerState: PagerState,
    tabGridStates: List<LazyGridState>,
    swipeEnabled: Boolean,
    bottomBarScrollBehavior: FloatingToolbarScrollBehavior,
) = entryProvider {
    entry(
        key = TabsRoute,
        metadata = ListDetailSceneStrategy.listPane(
            detailPlaceholder = {
                DetailPlaceholder(
                    CatalogTab.entries.getOrNull(pagerState.currentPage)?.placeholder.orEmpty()
                )
            },
        ),
    ) {
        TabsPager(pagerState, tabGridStates, navigator, swipeEnabled, bottomBarScrollBehavior)
    }
    entry<SettingsRoute>(metadata = ListDetailSceneStrategy.detailPane()) {
        SettingsScreen(
            onBack = { navigator.goBack() },
            onLicenses = { navigator.navigate(LicensesRoute) },
        )
    }
    entry<LicensesRoute>(metadata = ListDetailSceneStrategy.detailPane()) {
        LicensesScreen(onBack = { navigator.goBack() })
    }
    entry<CanonicalModelDetailRoute>(metadata = ListDetailSceneStrategy.detailPane()) { route ->
        CanonicalModelDetailScreen(
            route.canonicalId,
            onBack = { navigator.goBack() },
            onProviderModelClick = { providerId, modelId ->
                navigator.navigate(
                    ProviderModelDetailRoute(providerId, modelId, route.canonicalId)
                )
            },
        )
    }
    entry<ProviderModelDetailRoute>(metadata = ListDetailSceneStrategy.detailPane()) { route ->
        ProviderModelDetailScreen(
            route.providerId, route.modelId, onBack = { navigator.goBack() },
        )
    }
    entry<LabDetailRoute>(metadata = ListDetailSceneStrategy.detailPane()) { route ->
        LabDetailScreen(
            route.labId,
            onBack = { navigator.goBack() },
            onModelClick = { navigator.navigate(CanonicalModelDetailRoute(it)) },
        )
    }
    entry<ProviderDetailRoute>(metadata = ListDetailSceneStrategy.detailPane()) { route ->
        ProviderDetailScreen(
            route.providerId,
            onBack = { navigator.goBack() },
            onModelClick = {
                navigator.navigate(
                    ProviderModelDetailRoute(it.providerId, it.id, it.canonicalModelId)
                )
            },
        )
    }
}

@Composable
private fun TabsPager(
    pagerState: PagerState,
    tabGridStates: List<LazyGridState>,
    navigator: AppNavigator,
    swipeEnabled: Boolean,
    scrollBehavior: FloatingToolbarScrollBehavior,
) {
    val nestedScrollModifier = if (swipeEnabled) Modifier.nestedScroll(scrollBehavior) else Modifier
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize().then(nestedScrollModifier),
        beyondViewportPageCount = CatalogTab.entries.size - 1,
        userScrollEnabled = swipeEnabled,
        key = { it },
    ) { page ->
        // Composed neighbouring pages must not claim focus or shortcuts. Keyed on the settled page
        // so a programmatic tab scroll is not interrupted half way through.
        CompositionLocalProvider(LocalTabPageActive provides (page == pagerState.settledPage)) {
            TabPage(page = page, navigator = navigator, gridState = tabGridStates[page])
        }
    }
}

@Composable
private fun TabPage(
    page: Int,
    navigator: AppNavigator,
    gridState: LazyGridState,
) {
    when (CatalogTab.entries[page]) {
        CatalogTab.Models ->
            ModelsListScreen(
                onModelClick = { navigator.navigate(CanonicalModelDetailRoute(it.id)) },
                onSettings = { navigator.navigate(SettingsRoute) },
                gridState = gridState,
            )
        CatalogTab.Providers ->
            ProvidersListScreen(
                onProviderClick = { navigator.navigate(ProviderDetailRoute(it)) },
                gridState = gridState,
            )
        CatalogTab.Labs ->
            LabsScreen(
                onLabClick = { navigator.navigate(LabDetailRoute(it)) },
                gridState = gridState,
            )
    }
}

@Composable
private fun DetailPlaceholder(text: String) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, style = MaterialTheme.typography.titleMedium)
    }
}

private fun tabWebUri(page: Int): String =
    when (CatalogTab.entries[page]) {
        CatalogTab.Models -> ModelsDevLinks.models()
        CatalogTab.Providers -> ModelsDevLinks.providers()
        CatalogTab.Labs -> ModelsDevLinks.labs()
    }

/** Switches tabs with Ctrl+1, Ctrl+2, and Ctrl+3; forwards other Ctrl shortcuts. */
private fun KeyEvent.tabShortcut(
    shortcuts: CatalogShortcutState,
    onSelectTab: (Int) -> Unit,
): Boolean {
    val tab =
        when (key) {
            Key.One -> CatalogTab.Models
            Key.Two -> CatalogTab.Providers
            Key.Three -> CatalogTab.Labs
            else -> null
        }
    return when {
        !isControlShortcut() -> false
        tab == null -> shortcuts.handle(this)
        else -> {
            onSelectTab(tab.ordinal)
            true
        }
    }
}
